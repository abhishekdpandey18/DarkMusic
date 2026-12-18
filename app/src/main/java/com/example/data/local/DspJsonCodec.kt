package com.example.data.local

import com.example.domain.model.DEFAULT_PARAMETRIC_BANDS
import com.example.domain.model.ParametricBand
import com.example.domain.model.ParametricFilterType
import org.json.JSONArray
import org.json.JSONObject

object DspJsonCodec {
    fun encodeParametricBands(bands: List<ParametricBand>): String {
        val arr = JSONArray()
        bands.forEach { b ->
            arr.put(JSONObject().apply {
                put("id", b.id)
                put("f", b.freqHz.toDouble())
                put("g", b.gainDb.toDouble())
                put("q", b.q.toDouble())
                put("t", b.filterType.name)
                put("e", b.enabled)
            })
        }
        return arr.toString()
    }

    fun decodeParametricBands(raw: String?): List<ParametricBand> {
        if (raw.isNullOrBlank()) return DEFAULT_PARAMETRIC_BANDS
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val type = o.optString("t").let { tn ->
                        ParametricFilterType.entries.firstOrNull { it.name == tn }
                    } ?: ParametricFilterType.PEAKING
                    add(
                        ParametricBand(
                            id = o.optInt("id", i + 1),
                            freqHz = o.optDouble("f", 1000.0).toFloat(),
                            gainDb = o.optDouble("g", 0.0).toFloat(),
                            q = o.optDouble("q", 1.4).toFloat(),
                            filterType = type,
                            enabled = o.optBoolean("e", true)
                        )
                    )
                }
            }.ifEmpty { DEFAULT_PARAMETRIC_BANDS }
        }.getOrDefault(DEFAULT_PARAMETRIC_BANDS)
    }

    fun encodeFloatList(values: List<Float>): String =
        values.joinToString(",") { String.format(java.util.Locale.US, "%.2f", it) }

    fun decodeFloatList(raw: String?, size: Int): List<Float> {
        if (raw.isNullOrBlank()) return List(size) { 0f }
        val parsed = raw.split(",").mapNotNull { it.toFloatOrNull() }
        return List(size) { i -> parsed.getOrElse(i) { 0f } }
    }
}
