package com.davidadrianrg.atril.core.sync.cloud

import com.squareup.moshi.JsonReader
import okio.Buffer

/**
 * Parser JSON mínimo sobre Moshi `JsonReader` (que ya es dependencia de
 * `:core`): devuelve Map/List/String/Double/Boolean/null. Evita org.json
 * para que `:core` siga siendo puro JVM (escritorio no trae org.json).
 */
internal object MiniJson {

    fun parse(text: String): Map<String, Any?> {
        val reader = JsonReader.of(Buffer().writeUtf8(text))
        reader.use { r ->
            r.beginObject()
            val result = readObject(r)
            return result
        }
    }

    private fun readObject(r: JsonReader): Map<String, Any?> {
        val map = LinkedHashMap<String, Any?>()
        while (r.hasNext()) {
            map[r.nextName()] = readValue(r)
        }
        r.endObject()
        return map
    }

    private fun readArray(r: JsonReader): List<Any?> {
        val list = mutableListOf<Any?>()
        while (r.hasNext()) list.add(readValue(r))
        r.endArray()
        return list
    }

    private fun readValue(r: JsonReader): Any? = when (r.peek()) {
        JsonReader.Token.BEGIN_OBJECT -> readObject(r)
        JsonReader.Token.BEGIN_ARRAY -> readArray(r)
        JsonReader.Token.STRING -> r.nextString()
        JsonReader.Token.BOOLEAN -> r.nextBoolean()
        JsonReader.Token.NUMBER -> r.nextDouble()
        JsonReader.Token.NULL -> r.nextNull<Unit>()
        else -> r.skipValue().let { null }
    }

    @Suppress("UNCHECKED_CAST")
    fun obj(any: Any?): Map<String, Any?>? = any as? Map<String, Any?>

    fun arr(any: Any?): List<Any?>? = any as? List<Any?>
}
