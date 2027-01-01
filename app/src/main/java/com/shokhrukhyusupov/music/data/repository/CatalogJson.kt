package com.shokhrukhyusupov.music.data.repository

import com.shokhrukhyusupov.music.domain.model.LibraryFolder
import com.shokhrukhyusupov.music.domain.model.Listening
import com.shokhrukhyusupov.music.domain.model.ScanOptions
import kotlinx.serialization.json.*

internal object CatalogJson {
    private val json = Json { ignoreUnknownKeys = true }

    private fun parse(raw: String?) = try {
        raw?.let(json::parseToJsonElement)
    } catch (_: IllegalArgumentException) {
        null
    }

    private inline fun <reified T> decode(element: JsonElement?): T? = try {
        (element as? JsonObject)?.let { json.decodeFromJsonElement<T>(it) }
    } catch (_: IllegalArgumentException) {
        null
    }

    fun options(raw: String?) = decode<ScanOptions>(parse(raw)) ?: ScanOptions()

    fun history(raw: String?): Map<String, Listening> =
        (parse(raw) as? JsonObject).orEmpty().mapNotNull { (id, value) ->
            decode<Listening>(value)?.let { id to it }
        }.toMap()

    fun folders(raw: String?) = (parse(raw) as? JsonArray).orEmpty()
        .mapNotNull { decode<LibraryFolder>(it) }
        .filter { it.id.isNotBlank() && it.name.isNotBlank() }
        .distinctBy { it.id }

    fun order(raw: String?) = (parse(raw) as? JsonArray).orEmpty()
        .mapNotNull { (it as? JsonPrimitive)?.takeIf { value -> value.isString }?.content }
        .distinct()
}
