package github.oftx.cameracontroller.data.remote

import com.google.gson.TypeAdapter
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import com.google.gson.stream.JsonWriter
import java.io.IOException
import java.time.Instant
import java.time.format.DateTimeFormatter

class InstantTypeAdapter : TypeAdapter<Instant>() {
    @Throws(IOException::class)
    override fun write(out: JsonWriter, value: Instant?) {
        if (value == null) {
            out.nullValue()
            return
        }
        out.value(DateTimeFormatter.ISO_INSTANT.format(value))
    }

    @Throws(IOException::class)
    override fun read(`in`: JsonReader): Instant? {
        if (`in`.peek() == JsonToken.NULL) {
            `in`.nextNull()
            return null
        }
        val dateString = `in`.nextString()
        return try {
            Instant.parse(dateString)
        } catch (e: Exception) {
            null
        }
    }
}
