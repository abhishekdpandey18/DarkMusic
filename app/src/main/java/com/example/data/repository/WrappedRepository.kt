package com.example.data.repository

import com.example.data.local.DarkPlayerDao
import com.example.data.local.PlaySessionEntity
import com.example.domain.model.PlayCountThreshold
import com.example.domain.model.RankedWrappedItem
import com.example.domain.model.ShareBreakdownItem
import com.example.domain.model.SpeedTimeMode
import com.example.domain.model.WrappedConfig
import com.example.domain.model.WrappedPeriod
import com.example.domain.model.WrappedPeriodType
import com.example.domain.model.WrappedSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class WrappedRepository(private val dao: DarkPlayerDao) {

    suspend fun loadSummary(
        period: WrappedPeriod,
        config: WrappedConfig,
        hiddenFolders: Set<String>
    ): WrappedSummary = withContext(Dispatchers.IO) {
        val (startMs, endMs, prevStartMs, prevEndMs, label) = resolvePeriodBounds(period)
        val rawCurrent = if (period.type == WrappedPeriodType.ALL_TIME) {
            dao.getAllPlaySessions()
        } else {
            dao.getPlaySessionsInRange(startMs, endMs)
        }
        val rawPrev = if (period.type == WrappedPeriodType.ALL_TIME) {
            emptyList()
        } else {
            dao.getPlaySessionsInRange(prevStartMs, prevEndMs)
        }

        val current = filterSessions(rawCurrent, config, hiddenFolders)
        val prev = filterSessions(rawPrev, config, hiddenFolders)

        fun effectiveMs(s: PlaySessionEntity): Long = when (config.speedTimeMode) {
            SpeedTimeMode.WALL_CLOCK -> s.listenedMs
            SpeedTimeMode.AUDIO_EQUIVALENT -> (s.listenedMs * s.playbackSpeed.coerceIn(0.5f, 2.0f)).toLong()
        }

        fun countsAsPlay(s: PlaySessionEntity): Boolean {
            val dur = s.trackDurationMs
            return when (config.playThreshold) {
                PlayCountThreshold.SEC_15 -> s.listenedMs >= 15_000L
                PlayCountThreshold.SEC_30 -> s.listenedMs >= 30_000L
                PlayCountThreshold.PCT_50 -> dur > 0L && s.listenedMs >= (dur * 0.5f).toLong()
                PlayCountThreshold.PCT_100 -> s.completedCount > 0 || (dur > 0L && s.listenedMs >= (dur * 0.96f).toLong())
            }
        }

        val totalMs = current.sumOf(::effectiveMs)
        val prevMs = prev.sumOf(::effectiveMs)
        val deltaPct = if (period.type != WrappedPeriodType.ALL_TIME && prevMs > 0L) {
            (((totalMs - prevMs).toFloat() / prevMs.toFloat()) * 100f).roundToInt()
        } else null

        val totalPlays = current.count(::countsAsPlay)
        val uniqueTrackKeys = current.map { it.trackUri }.toSet()

        val topTracks = current.groupBy { it.trackUri }
            .map { (_, list) ->
                val sample = list.first()
                RankedWrappedItem(
                    title = sample.title,
                    subtitle = sample.artist,
                    playCount = list.count(::countsAsPlay),
                    totalMs = list.sumOf(::effectiveMs),
                    artworkUri = list.firstNotNullOfOrNull { it.artworkUri }
                )
            }
            .sortedWith(compareByDescending<RankedWrappedItem> { it.totalMs }.thenByDescending { it.playCount })
            .take(10)

        val topArtists = current.groupBy { it.artist.ifBlank { "Unknown Artist" } }
            .map { (artist, list) ->
                RankedWrappedItem(
                    title = artist,
                    subtitle = "${list.map { it.trackUri }.distinct().size} tracks",
                    playCount = list.count(::countsAsPlay),
                    totalMs = list.sumOf(::effectiveMs),
                    artworkUri = list.firstNotNullOfOrNull { it.artworkUri }
                )
            }
            .sortedWith(compareByDescending<RankedWrappedItem> { it.totalMs }.thenByDescending { it.playCount })
            .take(10)

        val topAlbums = current.groupBy { "${it.album}||${it.artist}" }
            .map { (_, list) ->
                val sample = list.first()
                RankedWrappedItem(
                    title = sample.album.ifBlank { "Unknown Album" },
                    subtitle = sample.artist,
                    playCount = list.count(::countsAsPlay),
                    totalMs = list.sumOf(::effectiveMs),
                    artworkUri = list.firstNotNullOfOrNull { it.artworkUri }
                )
            }
            .sortedWith(compareByDescending<RankedWrappedItem> { it.totalMs }.thenByDescending { it.playCount })
            .take(8)

        val topGenres = current.groupBy { it.genre.ifBlank { "Unknown" } }
            .map { (genre, list) ->
                RankedWrappedItem(
                    title = genre,
                    subtitle = "${list.count(::countsAsPlay)} plays",
                    playCount = list.count(::countsAsPlay),
                    totalMs = list.sumOf(::effectiveMs),
                    artworkUri = list.firstNotNullOfOrNull { it.artworkUri }
                )
            }
            .sortedByDescending { it.totalMs }
            .take(6)

        val losslessFormats = setOf("FLAC", "WAV", "ALAC", "APE", "DSD")
        val formatMap = current.groupBy { it.format.uppercase(Locale.US).ifBlank { "AUDIO" } }
        val formatBreakdown = formatMap.map { (fmt, list) ->
            val ms = list.sumOf(::effectiveMs)
            ShareBreakdownItem(fmt, ms, if (totalMs > 0L) (ms * 100f / totalMs) else 0f)
        }.sortedByDescending { it.totalMs }
        val losslessMs = current.filter { it.format.uppercase(Locale.US) in losslessFormats }.sumOf(::effectiveMs)
        val losslessSharePct = if (totalMs > 0L) (losslessMs * 100f / totalMs) else 0f

        val bitrateSamples = current.filter { it.bitrateKbps > 0 }
        val avgBitrate = if (bitrateSamples.isNotEmpty()) {
            bitrateSamples.map { it.bitrateKbps }.average().roundToInt()
        } else 0

        val routeBreakdown = current.groupBy { it.outputRoute.ifBlank { "Speaker" } }
            .map { (route, list) ->
                val ms = list.sumOf(::effectiveMs)
                ShareBreakdownItem(route, ms, if (totalMs > 0L) (ms * 100f / totalMs) else 0f)
            }.sortedByDescending { it.totalMs }

        val hourlyMs = LongArray(24)
        var weekdayMs = 0L
        var weekendMs = 0L
        val cal = Calendar.getInstance()
        val activeDayKeys = mutableSetOf<Int>()
        val perDayTrackCounts = mutableMapOf<Pair<Int, String>, MutableList<PlaySessionEntity>>()

        current.forEach { s ->
            cal.timeInMillis = s.startedAtEpochMs
            val ms = effectiveMs(s)
            val hour = cal.get(Calendar.HOUR_OF_DAY).coerceIn(0, 23)
            hourlyMs[hour] += ms
            val dow = cal.get(Calendar.DAY_OF_WEEK)
            if (dow == Calendar.SATURDAY || dow == Calendar.SUNDAY) weekendMs += ms else weekdayMs += ms
            val dayKey = cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
            activeDayKeys.add(dayKey)
            if (countsAsPlay(s)) {
                perDayTrackCounts.getOrPut(dayKey to s.trackUri) { mutableListOf() }.add(s)
            }
        }

        val peakHour = hourlyMs.indices.maxByOrNull { hourlyMs[it] } ?: 20
        val longestStreak = computeLongestStreak(activeDayKeys)

        val topSingleDay = perDayTrackCounts.maxByOrNull { it.value.size }
        val topSingleDaySample = topSingleDay?.value?.firstOrNull()

        // Discovery rate: tracks appearing for the first time in this period vs. seen before startMs
        val seenBefore = if (period.type == WrappedPeriodType.ALL_TIME) {
            emptySet()
        } else {
            dao.getPlaySessionsInRange(0L, (startMs - 1L).coerceAtLeast(0L)).map { it.trackUri }.toSet()
        }
        val newTracks = uniqueTrackKeys.count { it !in seenBefore }
        val repeatTracks = uniqueTrackKeys.size - newTracks
        val discoveryPct = if (uniqueTrackKeys.isNotEmpty()) (newTracks * 100f / uniqueTrackKeys.size) else 0f

        WrappedSummary(
            periodLabel = label,
            totalMs = totalMs,
            prevPeriodMs = prevMs,
            deltaPercent = deltaPct,
            totalPlays = totalPlays,
            uniqueTracks = uniqueTrackKeys.size,
            sessionCount = current.size,
            topTracks = topTracks,
            topArtists = topArtists,
            topAlbums = topAlbums,
            topGenres = topGenres,
            formatBreakdown = formatBreakdown,
            losslessSharePct = losslessSharePct,
            avgBitrateKbps = avgBitrate,
            outputRouteBreakdown = routeBreakdown,
            topOutputRoute = routeBreakdown.firstOrNull()?.label ?: "—",
            hourlyMs = hourlyMs.toList(),
            peakHour = peakHour,
            weekdayMs = weekdayMs,
            weekendMs = weekendMs,
            longestStreakDays = longestStreak,
            activeDays = activeDayKeys.size,
            mostReplayedSingleDayTitle = topSingleDaySample?.title.orEmpty(),
            mostReplayedSingleDayArtist = topSingleDaySample?.artist.orEmpty(),
            mostReplayedSingleDayCount = topSingleDay?.value?.size ?: 0,
            newTracksCount = newTracks,
            repeatTracksCount = repeatTracks,
            discoveryRatePct = discoveryPct,
            topArtUri = topTracks.firstOrNull { !it.artworkUri.isNullOrBlank() }?.artworkUri
                ?: topArtists.firstOrNull { !it.artworkUri.isNullOrBlank() }?.artworkUri
        )
    }

    suspend fun clearPeriod(period: WrappedPeriod) = withContext(Dispatchers.IO) {
        if (period.type == WrappedPeriodType.ALL_TIME) {
            dao.clearAllPlaySessions()
        } else {
            val bounds = resolvePeriodBounds(period)
            dao.deletePlaySessionsInRange(bounds.startMs, bounds.endMs)
        }
    }

    suspend fun computeCurrentStreakDays(): Int = withContext(Dispatchers.IO) {
        val since = System.currentTimeMillis() - 90L * 86_400_000L
        val sessions = dao.getPlaySessionsInRange(since, System.currentTimeMillis())
        if (sessions.isEmpty()) return@withContext 0
        val cal = Calendar.getInstance()
        val days = sessions.map {
            cal.timeInMillis = it.startedAtEpochMs
            cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
        }.toSet()
        computeLongestStreak(days)
    }

    private fun filterSessions(
        sessions: List<PlaySessionEntity>,
        config: WrappedConfig,
        hiddenFolders: Set<String>
    ): List<PlaySessionEntity> = sessions.filter { s ->
        if (!config.includeHiddenFolders && s.folderPath in hiddenFolders) return@filter false
        if (config.excludedArtists.any { it.equals(s.artist, ignoreCase = true) }) return@filter false
        if (config.excludedFolders.any { s.folderPath.startsWith(it, ignoreCase = true) }) return@filter false
        true
    }

    private fun computeLongestStreak(dayKeys: Set<Int>): Int {
        if (dayKeys.isEmpty()) return 0
        val sortedDays = dayKeys.sorted()
        var best = 1
        var current = 1
        for (i in 1 until sortedDays.size) {
            val prev = sortedDays[i - 1]
            val cur = sortedDays[i]
            val isConsecutive = (cur == prev + 1) ||
                ((cur / 1000 == prev / 1000 + 1) && (cur % 1000 == 1) && (prev % 1000 >= 365))
            if (isConsecutive) {
                current++
                if (current > best) best = current
            } else {
                current = 1
            }
        }
        return best
    }

    private data class PeriodBounds(
        val startMs: Long,
        val endMs: Long,
        val prevStartMs: Long,
        val prevEndMs: Long,
        val label: String
    )

    private fun resolvePeriodBounds(period: WrappedPeriod): PeriodBounds {
        val cal = Calendar.getInstance()
        return when (period.type) {
            WrappedPeriodType.MONTHLY -> {
                cal.set(period.year, period.monthZeroBased, 1, 0, 0, 0)
                cal.set(Calendar.MILLISECOND, 0)
                val start = cal.timeInMillis
                cal.add(Calendar.MONTH, 1)
                val end = cal.timeInMillis - 1L
                val prevEnd = start - 1L
                cal.set(period.year, period.monthZeroBased, 1, 0, 0, 0)
                cal.add(Calendar.MONTH, -1)
                val prevStart = cal.timeInMillis
                val label = SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(Date(start))
                PeriodBounds(start, end, prevStart, prevEnd, label)
            }
            WrappedPeriodType.YEARLY -> {
                cal.set(period.year, Calendar.JANUARY, 1, 0, 0, 0)
                cal.set(Calendar.MILLISECOND, 0)
                val start = cal.timeInMillis
                cal.set(period.year + 1, Calendar.JANUARY, 1, 0, 0, 0)
                val end = cal.timeInMillis - 1L
                cal.set(period.year - 1, Calendar.JANUARY, 1, 0, 0, 0)
                val prevStart = cal.timeInMillis
                val prevEnd = start - 1L
                PeriodBounds(start, end, prevStart, prevEnd, period.year.toString())
            }
            WrappedPeriodType.ALL_TIME -> PeriodBounds(0L, Long.MAX_VALUE, 0L, 0L, "All-Time")
            WrappedPeriodType.CUSTOM -> {
                val start = minOf(period.customStartMs, period.customEndMs)
                val end = maxOf(period.customStartMs, period.customEndMs)
                val span = (end - start).coerceAtLeast(86_400_000L)
                val fmt = SimpleDateFormat("MMM d", Locale.getDefault())
                PeriodBounds(
                    startMs = start,
                    endMs = end,
                    prevStartMs = (start - span).coerceAtLeast(0L),
                    prevEndMs = (start - 1L).coerceAtLeast(0L),
                    label = "${fmt.format(Date(start))} – ${fmt.format(Date(end))}"
                )
            }
        }
    }
}
