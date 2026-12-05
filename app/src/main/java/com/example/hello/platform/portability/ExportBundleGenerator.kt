package com.example.hello.platform.portability

import com.example.hello.domain.model.Contact
import com.example.hello.domain.model.Encounter
import com.example.hello.domain.model.FollowUp
import com.example.hello.domain.model.Place
import com.example.hello.domain.model.Tag
import com.example.hello.domain.model.formatWithOthersLabel
import com.example.hello.platform.avatar.AvatarStorageManager
import java.io.File
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.time.format.DateTimeFormatter
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Pure Kotlin multi-format generator compiling SQLite data into a portable Export Bundle (ADR-0006).
 * Produces:
 * 1. Lossless machine-readable JSON files (*.json)
 * 2. Individual human-readable Obsidian/PKM notes (contacts/[name].md with YAML frontmatter)
 * 3. Tabular CSV files (*.csv) for spreadsheet analysis
 */
object ExportBundleGenerator {

    /**
     * Generates machine-readable JSON schemas for all entities.
     */
    fun generateJsonFiles(
        contacts: List<Contact>,
        encounters: List<Encounter>,
        places: List<Place>,
        tags: List<Tag>,
        followUps: List<FollowUp>
    ): Map<String, String> {
        val files = mutableMapOf<String, String>()

        // contacts.json
        files["contacts.json"] = buildString {
            append("[\n")
            contacts.forEachIndexed { i, c ->
                append("  {\n")
                append("    \"id\": ${quoteJson(c.id)},\n")
                append("    \"name\": ${quoteJson(c.name)},\n")
                append("    \"aliases\": [${c.aliases.joinToString(", ") { quoteJson(it) }}],\n")
                append("    \"role\": ${quoteJson(c.role)},\n")
                append("    \"company\": ${quoteJson(c.company)},\n")
                append("    \"birthday\": ${quoteJson(c.birthday?.toString())},\n")
                append("    \"birthdayReminderEnabled\": ${c.birthdayReminderEnabled},\n")
                append("    \"tagIds\": [${c.tagIds.joinToString(", ") { quoteJson(it) }}],\n")
                append("    \"phone\": ${quoteJson(c.phone)},\n")
                append("    \"email\": ${quoteJson(c.email)},\n")
                append("    \"notes\": ${quoteJson(c.notes)},\n")
                val exportedAvatarRelPath = resolveExportAvatarEntry(c)?.first
                append("    \"photoUri\": ${quoteJson(exportedAvatarRelPath)},\n")
                append("    \"notionistConfig\": ${quoteJson(c.notionistConfig)},\n")
                append("    \"firstMetAt\": ${quoteJson(c.firstMetAt?.toString())},\n")
                append("    \"lastMetAt\": ${quoteJson(c.lastMetAt?.toString())},\n")
                append("    \"meetCount\": ${c.meetCount},\n")
                append("    \"isArchived\": ${c.isArchived},\n")
                val customEntries = c.customProperties.entries.joinToString(", ") { "\"${it.key}\": ${quoteJson(it.value)}" }
                append("    \"customProperties\": {$customEntries}\n")
                append("  }${if (i < contacts.size - 1) "," else ""}\n")
            }
            append("]\n")
        }

        // encounters.json
        files["encounters.json"] = buildString {
            append("[\n")
            encounters.forEachIndexed { i, e ->
                append("  {\n")
                append("    \"id\": ${quoteJson(e.id)},\n")
                append("    \"contactId\": ${quoteJson(e.contactId)},\n")
                append("    \"participantIds\": [${e.resolvedParticipantIds().joinToString(", ") { quoteJson(it) }}],\n")
                append("    \"occurredAt\": ${quoteJson(e.occurredAt.toString())},\n")
                append("    \"placeId\": ${quoteJson(e.placeId)},\n")
                append("    \"latitude\": ${e.latitude ?: "null"},\n")
                append("    \"longitude\": ${e.longitude ?: "null"},\n")
                append("    \"eventLabel\": ${quoteJson(e.eventLabel)},\n")
                append("    \"notes\": ${quoteJson(e.notes)}\n")
                append("  }${if (i < encounters.size - 1) "," else ""}\n")
            }
            append("]\n")
        }

        // places.json
        files["places.json"] = buildString {
            append("[\n")
            places.forEachIndexed { i, p ->
                append("  {\n")
                append("    \"id\": ${quoteJson(p.id)},\n")
                append("    \"label\": ${quoteJson(p.label)},\n")
                append("    \"latitude\": ${p.latitude ?: "null"},\n")
                append("    \"longitude\": ${p.longitude ?: "null"},\n")
                append("    \"useCount\": ${p.useCount},\n")
                append("    \"lastUsedAt\": ${quoteJson(p.lastUsedAt?.toString())}\n")
                append("  }${if (i < places.size - 1) "," else ""}\n")
            }
            append("]\n")
        }

        // tags.json
        files["tags.json"] = buildString {
            append("[\n")
            tags.forEachIndexed { i, t ->
                append("  {\n")
                append("    \"id\": ${quoteJson(t.id)},\n")
                append("    \"name\": ${quoteJson(t.name.trim().removePrefix("#"))},\n")
                append("    \"colorHex\": ${quoteJson(t.colorHex)},\n")
                append("    \"useCount\": ${t.useCount},\n")
                append("    \"lastUsedAt\": ${quoteJson(t.lastUsedAt?.toString())}\n")
                append("  }${if (i < tags.size - 1) "," else ""}\n")
            }
            append("]\n")
        }

        // followups.json
        files["followups.json"] = buildString {
            append("[\n")
            followUps.forEachIndexed { i, fu ->
                append("  {\n")
                append("    \"id\": ${quoteJson(fu.id)},\n")
                append("    \"contactId\": ${quoteJson(fu.contactId)},\n")
                append("    \"participantIds\": [${fu.resolvedParticipantIds().joinToString(", ") { quoteJson(it) }}],\n")
                append("    \"dueAt\": ${quoteJson(fu.dueAt.toString())},\n")
                append("    \"note\": ${quoteJson(fu.note)},\n")
                append("    \"hasExplicitTime\": ${fu.hasExplicitTime},\n")
                append("    \"kind\": ${quoteJson(fu.kind.name)},\n")
                append("    \"doneAt\": ${quoteJson(fu.doneAt?.toString())}\n")
                append("  }${if (i < followUps.size - 1) "," else ""}\n")
            }
            append("]\n")
        }

        return files
    }

    /**
     * Generates individual Markdown files with YAML frontmatter for each Contact.
     * Saved under contacts/{Contact Name}.md for native Obsidian / Logseq interoperability.
     */
    fun generateMarkdownNotes(
        contacts: List<Contact>,
        encounters: List<Encounter>,
        places: List<Place>,
        tags: List<Tag>
    ): Map<String, String> {
        val contactNameMap = contacts.associate { it.id to it.name }
        val tagMap = tags.associate { it.id to it.name.trim().removePrefix("#") }
        val placeMap = places.associate { it.id to it.label }
        val notesMap = mutableMapOf<String, String>()

        contacts.forEach { contact ->
            val contactEncounters = encounters
                .filter { contact.id in it.resolvedParticipantIds() }
                .sortedByDescending { it.occurredAt }

            val resolvedTags = contact.tagIds.mapNotNull { tagMap[it] }

            val content = buildString {
                append("---\n")
                append("id: \"${contact.id}\"\n")
                append("name: \"${contact.name}\"\n")
                if (contact.aliases.isNotEmpty()) {
                    append("aliases: [${contact.aliases.joinToString(", ") { "\"$it\"" }}]\n")
                }
                if (!contact.role.isNullOrBlank()) {
                    append("role: \"${contact.role}\"\n")
                }
                if (!contact.company.isNullOrBlank()) {
                    append("company: \"${contact.company}\"\n")
                }
                if (contact.birthday != null) {
                    append("birthday: \"${contact.birthday}\"\n")
                }
                if (resolvedTags.isNotEmpty()) {
                    append("tags: [${resolvedTags.joinToString(", ") { "\"$it\"" }}]\n")
                }
                if (!contact.phone.isNullOrBlank()) {
                    append("phone: \"${contact.phone}\"\n")
                }
                if (!contact.email.isNullOrBlank()) {
                    append("email: \"${contact.email}\"\n")
                }
                val exportedAvatarRelPath = resolveExportAvatarEntry(contact)?.first
                if (!exportedAvatarRelPath.isNullOrBlank()) {
                    append("avatar: \"$exportedAvatarRelPath\"\n")
                }
                if (!contact.notionistConfig.isNullOrBlank()) {
                    append("notionist_config: ${quoteJson(contact.notionistConfig)}\n")
                }
                contact.customProperties.forEach { (key, value) ->
                    if (value.isNotBlank()) {
                        append("$key: \"$value\"\n")
                    }
                }
                append("meet_count: ${contact.meetCount}\n")
                if (contact.firstMetAt != null) {
                    append("first_met_at: \"${contact.firstMetAt}\"\n")
                }
                if (contact.lastMetAt != null) {
                    append("last_met_at: \"${contact.lastMetAt}\"\n")
                }
                append("---\n\n")

                if (contact.notes.isNotBlank()) {
                    append("${contact.notes.trim()}\n\n")
                }

                if (contactEncounters.isNotEmpty()) {
                    append("## Encounters\n\n")
                    contactEncounters.forEach { encounter ->
                        val dateStr = DateTimeFormatter.ISO_INSTANT.format(encounter.occurredAt).take(10)
                        val placeLabel = encounter.placeId?.let { placeMap[it] } ?: encounter.eventLabel
                        val otherNames = encounter.resolvedParticipantIds()
                            .filterNot { it == contact.id }
                            .mapNotNull { contactNameMap[it] }
                        val withSuffix = formatWithOthersLabel(otherNames)?.let { " ($it)" }.orEmpty()
                        val header = if (placeLabel != null) "### $dateStr - $placeLabel$withSuffix" else "### $dateStr$withSuffix"
                        append("$header\n")
                        if (encounter.notes.isNotBlank()) {
                            append("${encounter.notes.trim()}\n")
                        }
                        append("\n")
                    }
                }
            }

            val sanitizedName = contact.name.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim()
            val filename = "contacts/${sanitizedName.ifEmpty { contact.id }}.md"
            notesMap[filename] = content
        }

        return notesMap
    }

    /**
     * Generates tabular CSV sheets for spreadsheet and data science analysis.
     */
    fun generateCsvFiles(
        contacts: List<Contact>,
        encounters: List<Encounter>
    ): Map<String, String> {
        val files = mutableMapOf<String, String>()

        // contacts.csv
        files["contacts.csv"] = buildString {
            append("id,name,phone,email,notes,meet_count,last_met_at,role,company,birthday\n")
            contacts.forEach { c ->
                append("${escapeCsv(c.id)},")
                append("${escapeCsv(c.name)},")
                append("${escapeCsv(c.phone.orEmpty())},")
                append("${escapeCsv(c.email.orEmpty())},")
                append("${escapeCsv(c.notes)},")
                append("${c.meetCount},")
                append("${escapeCsv(c.lastMetAt?.toString().orEmpty())},")
                append("${escapeCsv(c.role.orEmpty())},")
                append("${escapeCsv(c.company.orEmpty())},")
                append("${escapeCsv(c.birthday?.toString().orEmpty())}\n")
            }
        }

        // encounters.csv
        files["encounters.csv"] = buildString {
            append("id,contact_id,occurred_at,event_label,notes,latitude,longitude,participant_ids\n")
            encounters.forEach { e ->
                append("${escapeCsv(e.id)},")
                append("${escapeCsv(e.contactId)},")
                append("${escapeCsv(e.occurredAt.toString())},")
                append("${escapeCsv(e.eventLabel.orEmpty())},")
                append("${escapeCsv(e.notes)},")
                append("${e.latitude ?: ""},")
                append("${e.longitude ?: ""},")
                append("${escapeCsv(e.resolvedParticipantIds().joinToString(";"))}\n")
            }
        }

        return files
    }

    /**
     * Compiles all generated JSON, Markdown, and CSV files into a compressed ZIP stream.
     */
    fun buildZipBundle(
        outputStream: OutputStream,
        contacts: List<Contact>,
        encounters: List<Encounter>,
        places: List<Place>,
        tags: List<Tag>,
        followUps: List<FollowUp>
    ) {
        val jsonFiles = generateJsonFiles(contacts, encounters, places, tags, followUps)
        val markdownFiles = generateMarkdownNotes(contacts, encounters, places, tags)
        val csvFiles = generateCsvFiles(contacts, encounters)

        val allFiles = jsonFiles + markdownFiles + csvFiles

        ZipOutputStream(outputStream).use { zipOut ->
            allFiles.forEach { (path, content) ->
                val entry = ZipEntry(path)
                zipOut.putNextEntry(entry)
                zipOut.write(content.toByteArray(StandardCharsets.UTF_8))
                zipOut.closeEntry()
            }
            contacts.forEach { contact ->
                val avatarEntry = resolveExportAvatarEntry(contact)
                if (avatarEntry != null) {
                    val (relPath, file) = avatarEntry
                    val entry = ZipEntry(relPath)
                    zipOut.putNextEntry(entry)
                    zipOut.write(file.readBytes())
                    zipOut.closeEntry()
                }
            }
            zipOut.finish()
        }
    }

    private fun resolveExportAvatarEntry(contact: Contact): Pair<String, File>? {
        val file = AvatarStorageManager.resolveFile(contact.photoUri) ?: return null
        if (!file.exists() || !file.isFile) return null
        val sanitizedId = AvatarStorageManager.sanitizeContactId(contact.id)
        return "avatars/$sanitizedId.png" to file
    }

    private fun quoteJson(value: String?): String {
        if (value == null) return "null"
        val escaped = value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\b", "\\b")
            .replace("\u000C", "\\f")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t")
        return "\"$escaped\""
    }

    private fun escapeCsv(value: String): String {
        return if (value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }
}
