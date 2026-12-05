package com.example.hello.platform.portability

import com.example.hello.domain.model.Contact
import com.example.hello.domain.model.Encounter
import com.example.hello.domain.model.FollowUp
import com.example.hello.domain.model.FollowUpKind
import com.example.hello.domain.model.Place
import com.example.hello.domain.model.Tag
import java.time.Instant
import java.time.LocalDate

enum class RestoreMode {
    MERGE,
    REPLACE_ALL
}

data class BackupSnapshot(
    val version: Int = CURRENT_VERSION,
    val exportedAt: String,
    val contacts: List<Contact>,
    val encounters: List<Encounter>,
    val places: List<Place>,
    val tags: List<Tag>,
    val followUps: List<FollowUp>
) {
    companion object {
        const val CURRENT_VERSION = 1
    }
}

/**
 * Pure Kotlin lossless JSON codec for full-fidelity on-device Backup Snapshots (ADR-0046).
 */
object BackupSnapshotCodec {

    fun encode(snapshot: BackupSnapshot): String = buildString {
        append("{\n")
        append("  \"version\": ${snapshot.version},\n")
        append("  \"exportedAt\": ${quoteJson(snapshot.exportedAt)},\n")
        append("  \"contacts\": [\n")
        snapshot.contacts.forEachIndexed { i, c ->
            append("    {\n")
            append("      \"id\": ${quoteJson(c.id)},\n")
            append("      \"name\": ${quoteJson(c.name)},\n")
            append("      \"aliases\": [${c.aliases.joinToString(", ") { quoteJson(it) }}],\n")
            append("      \"role\": ${quoteJson(c.role)},\n")
            append("      \"company\": ${quoteJson(c.company)},\n")
            append("      \"birthday\": ${quoteJson(c.birthday?.toString())},\n")
            append("      \"birthdayReminderEnabled\": ${c.birthdayReminderEnabled},\n")
            append("      \"tagIds\": [${c.tagIds.joinToString(", ") { quoteJson(it) }}],\n")
            append("      \"phone\": ${quoteJson(c.phone)},\n")
            append("      \"email\": ${quoteJson(c.email)},\n")
            append("      \"notes\": ${quoteJson(c.notes)},\n")
            append("      \"photoUri\": ${quoteJson(c.photoUri)},\n")
            append("      \"notionistConfig\": ${quoteJson(c.notionistConfig)},\n")
            append("      \"firstMetAt\": ${quoteJson(c.firstMetAt?.toString())},\n")
            append("      \"lastMetAt\": ${quoteJson(c.lastMetAt?.toString())},\n")
            append("      \"meetCount\": ${c.meetCount},\n")
            append("      \"isArchived\": ${c.isArchived},\n")
            append("      \"isFavorite\": ${c.isFavorite},\n")
            val customEntries = c.customProperties.entries.joinToString(", ") { (k, v) ->
                "${quoteJson(k)}: ${quoteJson(v)}"
            }
            append("      \"customProperties\": {$customEntries}\n")
            append("    }${if (i < snapshot.contacts.size - 1) "," else ""}\n")
        }
        append("  ],\n")

        append("  \"encounters\": [\n")
        snapshot.encounters.forEachIndexed { i, e ->
            append("    {\n")
            append("      \"id\": ${quoteJson(e.id)},\n")
            append("      \"contactId\": ${quoteJson(e.contactId)},\n")
            append("      \"participantIds\": [${e.resolvedParticipantIds().joinToString(", ") { quoteJson(it) }}],\n")
            append("      \"occurredAt\": ${quoteJson(e.occurredAt.toString())},\n")
            append("      \"placeId\": ${quoteJson(e.placeId)},\n")
            append("      \"latitude\": ${e.latitude ?: "null"},\n")
            append("      \"longitude\": ${e.longitude ?: "null"},\n")
            append("      \"eventLabel\": ${quoteJson(e.eventLabel)},\n")
            append("      \"notes\": ${quoteJson(e.notes)}\n")
            append("    }${if (i < snapshot.encounters.size - 1) "," else ""}\n")
        }
        append("  ],\n")

        append("  \"places\": [\n")
        snapshot.places.forEachIndexed { i, p ->
            append("    {\n")
            append("      \"id\": ${quoteJson(p.id)},\n")
            append("      \"label\": ${quoteJson(p.label)},\n")
            append("      \"latitude\": ${p.latitude ?: "null"},\n")
            append("      \"longitude\": ${p.longitude ?: "null"},\n")
            append("      \"useCount\": ${p.useCount},\n")
            append("      \"lastUsedAt\": ${quoteJson(p.lastUsedAt?.toString())}\n")
            append("    }${if (i < snapshot.places.size - 1) "," else ""}\n")
        }
        append("  ],\n")

        append("  \"tags\": [\n")
        snapshot.tags.forEachIndexed { i, t ->
            append("    {\n")
            append("      \"id\": ${quoteJson(t.id)},\n")
            append("      \"name\": ${quoteJson(t.name)},\n")
            append("      \"colorHex\": ${quoteJson(t.colorHex)},\n")
            append("      \"useCount\": ${t.useCount}\n")
            append("    }${if (i < snapshot.tags.size - 1) "," else ""}\n")
        }
        append("  ],\n")

        append("  \"followUps\": [\n")
        snapshot.followUps.forEachIndexed { i, f ->
            append("    {\n")
            append("      \"id\": ${quoteJson(f.id)},\n")
            append("      \"contactId\": ${quoteJson(f.contactId)},\n")
            append("      \"participantIds\": [${f.resolvedParticipantIds().joinToString(", ") { quoteJson(it) }}],\n")
            append("      \"dueAt\": ${quoteJson(f.dueAt.toString())},\n")
            append("      \"note\": ${quoteJson(f.note)},\n")
            append("      \"doneAt\": ${quoteJson(f.doneAt?.toString())},\n")
            append("      \"hasExplicitTime\": ${f.hasExplicitTime},\n")
            append("      \"kind\": ${quoteJson(f.kind.name)}\n")
            append("    }${if (i < snapshot.followUps.size - 1) "," else ""}\n")
        }
        append("  ]\n")
        append("}\n")
    }

    fun decode(json: String): BackupSnapshot {
        val root = JsonParser(json).parseRootObject()
        val version = (root["version"] as? Number)?.toInt()
            ?: throw IllegalArgumentException("Missing backup version")
        val exportedAt = root["exportedAt"] as? String ?: ""

        val contacts = root.arrayOfObjects("contacts").map { obj ->
            Contact(
                id = obj.requireString("id"),
                name = obj.requireString("name"),
                aliases = obj.stringList("aliases"),
                role = obj.optionalString("role"),
                company = obj.optionalString("company"),
                birthday = obj.optionalString("birthday")?.let { LocalDate.parse(it) },
                birthdayReminderEnabled = obj.optionalBoolean("birthdayReminderEnabled", true),
                tagIds = obj.stringList("tagIds"),
                phone = obj.optionalString("phone"),
                email = obj.optionalString("email"),
                notes = obj.optionalString("notes") ?: "",
                photoUri = obj.optionalString("photoUri"),
                notionistConfig = obj.optionalString("notionistConfig"),
                firstMetAt = obj.optionalString("firstMetAt")?.let { Instant.parse(it) },
                lastMetAt = obj.optionalString("lastMetAt")?.let { Instant.parse(it) },
                meetCount = (obj["meetCount"] as? Number)?.toInt() ?: 1,
                isArchived = obj.optionalBoolean("isArchived", false),
                isFavorite = obj.optionalBoolean("isFavorite", false),
                customProperties = obj.stringMap("customProperties")
            )
        }

        val encounters = root.arrayOfObjects("encounters").map { obj ->
            val contactId = obj.requireString("contactId")
            val participants = obj.stringList("participantIds").ifEmpty { listOf(contactId) }
            Encounter(
                id = obj.requireString("id"),
                contactId = contactId,
                participantIds = participants,
                occurredAt = Instant.parse(obj.requireString("occurredAt")),
                placeId = obj.optionalString("placeId"),
                latitude = (obj["latitude"] as? Number)?.toDouble(),
                longitude = (obj["longitude"] as? Number)?.toDouble(),
                eventLabel = obj.optionalString("eventLabel"),
                notes = obj.optionalString("notes") ?: ""
            )
        }

        val places = root.arrayOfObjects("places").map { obj ->
            Place(
                id = obj.requireString("id"),
                label = obj.requireString("label"),
                latitude = (obj["latitude"] as? Number)?.toDouble(),
                longitude = (obj["longitude"] as? Number)?.toDouble(),
                useCount = (obj["useCount"] as? Number)?.toInt() ?: 1,
                lastUsedAt = obj.optionalString("lastUsedAt")?.let { Instant.parse(it) }
            )
        }

        val tags = root.arrayOfObjects("tags").map { obj ->
            Tag(
                id = obj.requireString("id"),
                name = obj.requireString("name"),
                colorHex = obj.optionalString("colorHex") ?: "#1E293B",
                useCount = (obj["useCount"] as? Number)?.toInt() ?: 0
            )
        }

        val followUps = root.arrayOfObjects("followUps").map { obj ->
            val contactId = obj.requireString("contactId")
            val participants = obj.stringList("participantIds").ifEmpty { listOf(contactId) }
            FollowUp(
                id = obj.requireString("id"),
                contactId = contactId,
                participantIds = participants,
                dueAt = Instant.parse(obj.requireString("dueAt")),
                note = obj.optionalString("note") ?: "",
                doneAt = obj.optionalString("doneAt")?.let { Instant.parse(it) },
                hasExplicitTime = obj.optionalBoolean("hasExplicitTime", false),
                kind = FollowUpKind.fromStored(obj.optionalString("kind"))
            )
        }

        return BackupSnapshot(
            version = version,
            exportedAt = exportedAt,
            contacts = contacts,
            encounters = encounters,
            places = places,
            tags = tags,
            followUps = followUps
        )
    }

    private fun quoteJson(value: String?): String {
        if (value == null) return "null"
        val escaped = value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t")
        return "\"$escaped\""
    }

    private fun Map<String, Any?>.requireString(key: String): String =
        (this[key] as? String) ?: throw IllegalArgumentException("Missing string field '$key'")

    private fun Map<String, Any?>.optionalString(key: String): String? =
        this[key] as? String

    private fun Map<String, Any?>.optionalBoolean(key: String, default: Boolean): Boolean =
        (this[key] as? Boolean) ?: default

    private fun Map<String, Any?>.stringList(key: String): List<String> =
        (this[key] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()

    private fun Map<String, Any?>.stringMap(key: String): Map<String, String> =
        (this[key] as? Map<*, *>)?.entries
            ?.mapNotNull { (k, v) -> if (k is String && v is String) k to v else null }
            ?.toMap()
            ?: emptyMap()

    private fun Map<String, Any?>.arrayOfObjects(key: String): List<Map<String, Any?>> {
        val raw = this[key] ?: return emptyList()
        val list = raw as? List<*> ?: throw IllegalArgumentException("Expected array for '$key'")
        return list.map { item ->
            @Suppress("UNCHECKED_CAST")
            item as? Map<String, Any?> ?: throw IllegalArgumentException("Expected object in '$key'")
        }
    }

    private class JsonParser(private val src: String) {
        private var pos = 0

        fun parseRootObject(): Map<String, Any?> {
            skipWhitespace()
            val obj = parseObject()
            skipWhitespace()
            if (pos != src.length) {
                throw IllegalArgumentException("Unexpected trailing characters at index $pos")
            }
            return obj
        }

        private fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= src.length) throw IllegalArgumentException("Unexpected end of JSON")
            return when (val c = src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> parseLiteral("true", true)
                'f' -> parseLiteral("false", false)
                'n' -> parseLiteral("null", null)
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Unexpected char '$c' at index $pos")
            }
        }

        private fun parseObject(): Map<String, Any?> {
            expect('{')
            skipWhitespace()
            val map = linkedMapOf<String, Any?>()
            if (peek('}')) {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                expect(':')
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                when {
                    peek(',') -> pos++
                    peek('}') -> {
                        pos++
                        return map
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at index $pos")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            expect('[')
            skipWhitespace()
            val list = mutableListOf<Any?>()
            if (peek(']')) {
                pos++
                return list
            }
            while (true) {
                list.add(parseValue())
                skipWhitespace()
                when {
                    peek(',') -> pos++
                    peek(']') -> {
                        pos++
                        return list
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at index $pos")
                }
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < src.length) {
                val c = src[pos++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) throw IllegalArgumentException("Unterminated escape")
                        when (val esc = src[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > src.length) throw IllegalArgumentException("Invalid unicode escape")
                                val hex = src.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                            else -> throw IllegalArgumentException("Invalid escape '\\$esc'")
                        }
                    }
                    else -> sb.append(c)
                }
            }
            throw IllegalArgumentException("Unterminated string")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (src[pos] == '-') pos++
            while (pos < src.length && src[pos] in '0'..'9') pos++
            var isFloat = false
            if (pos < src.length && src[pos] == '.') {
                isFloat = true
                pos++
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                isFloat = true
                pos++
                if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            val token = src.substring(start, pos)
            return if (isFloat) {
                token.toDoubleOrNull() ?: throw IllegalArgumentException("Invalid number '$token'")
            } else {
                token.toLongOrNull() ?: throw IllegalArgumentException("Invalid number '$token'")
            }
        }

        private fun <T> parseLiteral(literal: String, value: T): T {
            if (!src.startsWith(literal, pos)) {
                throw IllegalArgumentException("Expected '$literal' at index $pos")
            }
            pos += literal.length
            return value
        }

        private fun expect(expected: Char) {
            if (pos >= src.length || src[pos] != expected) {
                throw IllegalArgumentException("Expected '$expected' at index $pos")
            }
            pos++
        }

        private fun peek(expected: Char): Boolean = pos < src.length && src[pos] == expected

        private fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }
    }
}
