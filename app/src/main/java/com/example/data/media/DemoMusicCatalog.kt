package com.example.data.media

import android.content.Context
import android.net.Uri
import com.example.R
import com.example.domain.model.LyricLine
import com.example.domain.model.LyricWord
import com.example.domain.model.Track

/**
 * Bundled 100% offline synthesized stereo WAV demo tracks so users can test playback,
 * EQ, Crossfeed, Tube Warmth, Vocal Reducer, Beat Haptics, Enhanced LRC Karaoke,
 * A-B Loop, BPM Crossfade, and Music Wrapped immediately with zero external files.
 */
object DemoMusicCatalog {
    const val DEMO_ID_LOFI = -901L
    const val DEMO_ID_SYNTH = -902L
    const val DEMO_ID_ACOUSTIC = -903L
    const val DEMO_ID_AMBIENT = -904L

    fun isDemoTrackId(id: Long): Boolean = id in DEMO_ID_AMBIENT..DEMO_ID_LOFI

    fun buildDemoTracks(context: Context): List<Track> {
        val pkg = context.packageName
        val nowSec = System.currentTimeMillis() / 1000L
        return listOf(
            Track(
                id = DEMO_ID_LOFI,
                contentUri = Uri.parse("android.resource://$pkg/${R.raw.demo_midnight_lofi}"),
                title = "Midnight Coffee (Demo)",
                artist = "Studio Velvet",
                album = "DARK-PLAYER Demo Pack",
                albumId = -9001L,
                albumArtUri = Uri.parse("android.resource://$pkg/${R.drawable.cover_midnight_lofi_1797676063464}"),
                genre = "Lo-Fi Chill",
                folderPath = "/Built-in Demo Pack",
                folderName = "Demo Pack",
                filePath = "demo_midnight_lofi.wav",
                durationMs = 18_000L,
                dateAddedSec = nowSec - 10,
                year = 2026,
                sizeBytes = 1_587_644L,
                mimeType = "audio/wav",
                bitrateKbps = 706,
                sampleRateHz = 22050,
                bitDepth = 16,
                replayGainDb = -0.8f,
                bpm = 86,
                discNumber = 1,
                isDemo = true
            ),
            Track(
                id = DEMO_ID_SYNTH,
                contentUri = Uri.parse("android.resource://$pkg/${R.raw.demo_neon_pulse}"),
                title = "Neon Pulse (Demo)",
                artist = "Volt Drift",
                album = "DARK-PLAYER Demo Pack",
                albumId = -9001L,
                albumArtUri = Uri.parse("android.resource://$pkg/${R.drawable.cover_neon_pulse_1797676062692}"),
                genre = "Electronic",
                folderPath = "/Built-in Demo Pack",
                folderName = "Demo Pack",
                filePath = "demo_neon_pulse.wav",
                durationMs = 18_000L,
                dateAddedSec = nowSec - 20,
                year = 2026,
                sizeBytes = 1_587_644L,
                mimeType = "audio/wav",
                bitrateKbps = 706,
                sampleRateHz = 22050,
                bitDepth = 16,
                replayGainDb = -1.6f,
                bpm = 124,
                discNumber = 1,
                isDemo = true
            ),
            Track(
                id = DEMO_ID_ACOUSTIC,
                contentUri = Uri.parse("android.resource://$pkg/${R.raw.demo_golden_hour}"),
                title = "Golden Hour Acoustic (Demo)",
                artist = "Aria Sol",
                album = "Acoustic Sessions (Demo)",
                albumId = -9002L,
                albumArtUri = Uri.parse("android.resource://$pkg/${R.drawable.cover_golden_hour_1797676065025}"),
                genre = "Acoustic",
                folderPath = "/Built-in Demo Pack",
                folderName = "Demo Pack",
                filePath = "demo_golden_hour.wav",
                durationMs = 18_000L,
                dateAddedSec = nowSec - 30,
                year = 2025,
                sizeBytes = 1_587_644L,
                mimeType = "audio/wav",
                bitrateKbps = 706,
                sampleRateHz = 22050,
                bitDepth = 16,
                replayGainDb = -0.4f,
                bpm = 96,
                discNumber = 1,
                isDemo = true
            ),
            Track(
                id = DEMO_ID_AMBIENT,
                contentUri = Uri.parse("android.resource://$pkg/${R.raw.demo_deep_orbit}"),
                title = "Deep Orbit (Demo)",
                artist = "Kora Ambient",
                album = "Acoustic Sessions (Demo)",
                albumId = -9002L,
                albumArtUri = Uri.parse("android.resource://$pkg/${R.drawable.cover_deep_orbit_1797676064494}"),
                genre = "Ambient",
                folderPath = "/Built-in Demo Pack",
                folderName = "Demo Pack",
                filePath = "demo_deep_orbit.wav",
                durationMs = 18_000L,
                dateAddedSec = nowSec - 40,
                year = 2026,
                sizeBytes = 1_587_644L,
                mimeType = "audio/wav",
                bitrateKbps = 706,
                sampleRateHz = 22050,
                bitDepth = 16,
                replayGainDb = -0.2f,
                bpm = 72,
                discNumber = 2,
                isDemo = true
            )
        )
    }

    fun demoLyricsFor(trackId: Long): List<LyricLine> = when (trackId) {
        DEMO_ID_LOFI -> listOf(
            line(400L, "Warm rain tapping on the midnight glass", "Lluvia tibia golpeando el cristal de medianoche", 0.45f, 3600L),
            line(4200L, "Amber light glows on the spinning vinyl", "La luz ámbar brilla sobre el vinilo girando", 0.65f, 3800L),
            line(8400L, "Slow Rhodes chords drift into the room", "Acordes suaves flotan por la habitación", 0.78f, 3800L),
            line(12600L, "Try Crossfeed, Tube Warmth, and vinyl crackle", "Prueba Crossfeed, calidez de tubo y vinilo", 0.60f, 4400L)
        )
        DEMO_ID_SYNTH -> listOf(
            line(400L, "Sub bass hits below eighty hertz", "El subgrave golpea bajo ochenta hercios", 0.85f, 3600L),
            line(4200L, "Neon rings ripple over obsidian tide", "Anillos de neón brillan sobre la marea oscura", 0.96f, 3800L),
            line(8400L, "Feel the stereo arps cross left to right", "Siente los arpegios cruzar de izquierda a derecha", 0.92f, 3800L),
            line(12600L, "Beat haptics pulsing at one-two-four BPM", "Háptica latiendo a ciento veinticuatro BPM", 0.88f, 4400L)
        )
        DEMO_ID_ACOUSTIC -> listOf(
            line(400L, "Golden rays fall across six cedar strings", "Rayos dorados caen sobre seis cuerdas de cedro", 0.55f, 3600L),
            line(4200L, "Centered lead voice ready for karaoke test", "Voz central lista para prueba de karaoke", 0.82f, 3800L),
            line(8400L, "Toggle Vocal Reducer to fade the center", "Activa Reductor Vocal para atenuar el centro", 0.76f, 3800L),
            line(12600L, "Flip this sleeve to read recording notes", "Voltea la portada para leer las notas", 0.52f, 4400L)
        )
        DEMO_ID_AMBIENT -> listOf(
            line(400L, "Floating softly through a quiet indigo sky", "Flotando suave bajo un cielo índigo sereno", 0.42f, 3600L),
            line(4200L, "Night Mode lifts the whispers in the dark", "Modo Noche realza los susurros en la oscuridad", 0.58f, 3800L),
            line(8400L, "Binaural chimes drift gently in orbit", "Campanas binaurales flotan en órbita", 0.72f, 3800L),
            line(12600L, "Rest easy with logarithmic fade to silence", "Descansa con desvanecimiento logarítmico", 0.35f, 4400L)
        )
        else -> emptyList()
    }

    fun demoLinerNotesFor(trackId: Long): String = when (trackId) {
        DEMO_ID_LOFI -> "Produced offline in DARK-PLAYER Audio Lab • 86 BPM • 16-bit / 22.05 kHz Stereo WAV.\nDesigned to audition Crossfeed, Tube Warmth, Vinyl Crackle, and Silence Trimming."
        DEMO_ID_SYNTH -> "Synthesized offline • 124 BPM • 4-on-the-floor <80 Hz sub-kick + wide L/R arpeggio.\nDesigned to audition Beat-Synced Haptics, Stage Width, EQ presets, and BPM Crossfade."
        DEMO_ID_ACOUSTIC -> "Synthesized offline • 96 BPM • Hard-centered melody with stereo plucked overtones.\nDesigned to audition Vocal Reducer/Boost, Harmonic Warmth, and A-B Looping."
        DEMO_ID_AMBIENT -> "Synthesized offline • 72 BPM • Detuned binaural pads and decaying harmonic chimes.\nDesigned to audition Night Compressor, Fletcher-Munson Loudness, Reverb & Sleep Fade."
        else -> ""
    }

    private fun line(
        startMs: Long,
        text: String,
        translation: String,
        energy: Float,
        durationMs: Long
    ): LyricLine {
        val tokens = text.split(" ").filter { it.isNotBlank() }
        val step = (durationMs / tokens.size.coerceAtLeast(1)).coerceAtLeast(180L)
        val words = tokens.mapIndexed { idx, w ->
            LyricWord(
                text = w,
                startMs = startMs + idx * step,
                endMs = startMs + (idx + 1) * step
            )
        }
        return LyricLine(
            timeMs = startMs,
            text = text,
            words = words,
            translation = translation,
            energy = energy
        )
    }
}
