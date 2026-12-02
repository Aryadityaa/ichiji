package com.kirito.ichiji.data

import android.content.Context
import android.net.Uri
import android.util.JsonReader
import android.util.JsonToken
import android.util.JsonWriter
import com.kirito.ichiji.domain.LearningStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.io.InputStreamReader
import java.io.Reader
import java.io.StringReader
import java.io.Writer
import java.nio.charset.CharacterCodingException
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class ProgressSnapshot(val states: List<LearningEntity>, val days: List<StudyDayEntity>)

internal class InvalidProgressBackup : Exception()
internal class UnsupportedProgressBackup : Exception()

internal class ProgressBackup @Inject constructor(
    @ApplicationContext context: Context,
    database: KanjiDatabase
) {
    private val resolver = context.contentResolver
    private val dao = database.learningDao()

    suspend fun exportTo(uri: Uri) = withContext(Dispatchers.IO) {
        val snapshot = dao.snapshot()
        val stream = resolver.openOutputStream(uri, "wt") ?: throw IOException()
        stream.bufferedWriter(Charsets.UTF_8).use { ProgressJson.write(it, snapshot) }
    }

    suspend fun importFrom(uri: Uri) = withContext(Dispatchers.IO) {
        val stream = resolver.openInputStream(uri) ?: throw IOException()
        val decoder = Charsets.UTF_8.newDecoder()
        val source = try {
            InputStreamReader(stream, decoder).buffered().use(ProgressJson::read)
        } catch (_: CharacterCodingException) {
            throw InvalidProgressBackup()
        }
        dao.restore(source)
    }
}

internal object ProgressJson {
    private const val Version = 1
    private const val MaxChars = 8 * 1024 * 1024
    private val earliestDay = LocalDate.MIN.toEpochDay()
    private val latestDay = LocalDate.MAX.toEpochDay()

    fun write(destination: Writer, snapshot: ProgressSnapshot) {
        val json = JsonWriter(destination)
        with(json) {
            beginObject()
            name("version").value(Version.toLong())
            name("learning").beginArray()
            for (state in snapshot.states) {
                beginObject()
                name("literal").value(state.literal)
                name("status").value(state.status)
                name("ease").value(state.ease)
                name("interval").value(state.interval.toLong())
                name("nextReviewDay")
                val next = state.nextReviewDay
                if (next == null) nullValue() else value(next)
                name("reviewCount").value(state.reviewCount.toLong())
                endObject()
            }
            endArray()
            name("studyDays").beginArray()
            for (day in snapshot.days) {
                beginObject()
                name("day").value(day.day)
                name("newCards").value(day.newCards.toLong())
                name("reviews").value(day.reviews.toLong())
                endObject()
            }
            endArray()
            endObject()
            flush()
        }
    }

    fun read(source: Reader): ProgressSnapshot {
        val content = readLimited(source)
        return try {
            val version = JsonReader(StringReader(content)).use { json ->
                var version: Long? = null
                json.beginObject()
                while (json.hasNext()) {
                    if (json.nextName() == "version") {
                        verify(version == null)
                        version = json.integer()
                    } else {
                        json.skipValue()
                    }
                }
                json.endObject()
                verify(json.peek() == JsonToken.END_DOCUMENT)
                version ?: throw InvalidProgressBackup()
            }
            if (version != Version.toLong()) throw UnsupportedProgressBackup()
            JsonReader(StringReader(content)).use(::readSnapshot)
        } catch (_: IOException) {
            throw InvalidProgressBackup()
        } catch (_: IllegalStateException) {
            throw InvalidProgressBackup()
        }
    }

    private fun readLimited(source: Reader): String {
        val content = StringBuilder()
        val buffer = CharArray(8192)
        while (true) {
            val count = source.read(buffer)
            if (count == -1) return content.toString()
            verify(content.length + count <= MaxChars)
            content.append(buffer, 0, count)
        }
    }

    private fun readSnapshot(json: JsonReader): ProgressSnapshot {
        var states: List<LearningEntity>? = null
        var days: List<StudyDayEntity>? = null
        json.beginObject()
        while (json.hasNext()) {
            when (json.nextName()) {
                "version" -> json.skipValue()
                "learning" -> {
                    verify(states == null)
                    states = json.records(::learningState)
                    verify(states.distinctBy { it.literal }.size == states.size)
                }
                "studyDays" -> {
                    verify(days == null)
                    days = json.records(::studyDay)
                    verify(days.distinctBy { it.day }.size == days.size)
                }
                else -> throw InvalidProgressBackup()
            }
        }
        json.endObject()
        return ProgressSnapshot(states ?: throw InvalidProgressBackup(), days ?: throw InvalidProgressBackup())
    }

    private fun learningState(json: JsonReader): LearningEntity {
        val fields = json.fields()
        verify(fields.keys == setOf("literal", "status", "ease", "interval", "nextReviewDay", "reviewCount"))
        val literal = fields.string("literal")
        val status = fields.string("status")
        val ease = fields.number("ease").toDoubleOrNull()
        verify(ease != null && ease in 1.3..3.5)
        val interval = fields.count("interval")
        val next = fields["nextReviewDay"]?.let { fields.day("nextReviewDay") }
        val reviews = fields.count("reviewCount")
        verify(interval <= 36_500 && reviews < Int.MAX_VALUE)
        when (status) {
            LearningStatus.LEARNING.name -> verify(next != null && interval == 1 && reviews > 0)
            LearningStatus.REVIEW.name -> verify(next != null && interval in 2..20 && reviews > 0)
            LearningStatus.MASTERED.name -> verify(
                when {
                    next != null -> interval >= 21 && reviews > 0
                    reviews == 0 -> interval == 0 && ease == 2.5
                    else -> interval > 0
                }
            )
            else -> throw InvalidProgressBackup()
        }
        return LearningEntity(literal, status, checkNotNull(ease), interval, next, reviews)
    }

    private fun studyDay(json: JsonReader): StudyDayEntity {
        val fields = json.fields()
        verify(fields.keys == setOf("day", "newCards", "reviews"))
        return StudyDayEntity(fields.day("day"), fields.count("newCards"), fields.count("reviews"))
    }

    private data class Field(val type: JsonToken, val value: String)

    private fun JsonReader.fields(): Map<String, Field?> = buildMap {
        beginObject()
        while (hasNext()) {
            val name = nextName()
            verify(!containsKey(name))
            val type = peek()
            val field = when (type) {
                JsonToken.STRING, JsonToken.NUMBER -> Field(type, nextString())
                JsonToken.NULL -> {
                    nextNull()
                    null
                }
                else -> throw InvalidProgressBackup()
            }
            put(name, field)
        }
        endObject()
    }

    private fun Map<String, Field?>.string(name: String): String =
        this[name]?.takeIf { it.type == JsonToken.STRING }?.value ?: throw InvalidProgressBackup()

    private fun Map<String, Field?>.number(name: String): String =
        this[name]?.takeIf { it.type == JsonToken.NUMBER }?.value ?: throw InvalidProgressBackup()

    private fun Map<String, Field?>.count(name: String): Int =
        number(name).toIntOrNull()?.takeIf { it >= 0 } ?: throw InvalidProgressBackup()

    private fun Map<String, Field?>.day(name: String): Long =
        number(name).toLongOrNull()?.takeIf { it in earliestDay..latestDay } ?: throw InvalidProgressBackup()

    private fun JsonReader.integer(): Long {
        verify(peek() == JsonToken.NUMBER)
        return nextString().toLongOrNull() ?: throw InvalidProgressBackup()
    }

    private fun <T> JsonReader.records(read: (JsonReader) -> T): List<T> = buildList {
        beginArray()
        while (hasNext()) add(read(this@records))
        endArray()
    }

    private fun verify(condition: Boolean) {
        if (!condition) throw InvalidProgressBackup()
    }
}
