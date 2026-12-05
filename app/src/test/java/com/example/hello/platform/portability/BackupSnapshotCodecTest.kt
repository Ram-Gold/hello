package com.example.hello.platform.portability

import com.example.hello.domain.model.Contact
import com.example.hello.domain.model.Encounter
import com.example.hello.domain.model.FollowUp
import com.example.hello.domain.model.FollowUpKind
import com.example.hello.domain.model.Place
import com.example.hello.domain.model.Tag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class BackupSnapshotCodecTest {

    @Test
    fun encodeAndDecode_roundTripsAllEntitiesLosslessly() {
        val snapshot = BackupSnapshot(
            version = 1,
            exportedAt = "2026-12-02T07:00:00Z",
            contacts = listOf(
                Contact(
                    id = "c1",
                    name = "Maya \"Lin\"",
                    aliases = listOf("May", "M"),
                    role = "Architect",
                    company = "Studio\nNorth",
                    birthday = LocalDate.of(1992, 5, 14),
                    birthdayReminderEnabled = true,
                    tagIds = listOf("t1"),
                    phone = "+1-555-0100",
                    email = "maya@example.com",
                    notes = "Met at \"Design\" summit",
                    firstMetAt = Instant.parse("2025-01-10T10:00:00Z"),
                    lastMetAt = Instant.parse("2026-11-01T15:30:00Z"),
                    meetCount = 3,
                    isArchived = false,
                    isFavorite = true,
                    customProperties = mapOf("city" to "Tokyo", "coffee" to "Oat latte")
                )
            ),
            encounters = listOf(
                Encounter(
                    id = "e1",
                    contactId = "c1",
                    participantIds = listOf("c1"),
                    occurredAt = Instant.parse("2026-11-01T15:30:00Z"),
                    placeId = "p1",
                    latitude = 35.6762,
                    longitude = 139.6503,
                    eventLabel = "Coffee",
                    notes = "Talked about timber"
                )
            ),
            places = listOf(
                Place(
                    id = "p1",
                    label = "Kissa",
                    latitude = 35.6762,
                    longitude = 139.6503,
                    useCount = 2,
                    lastUsedAt = Instant.parse("2026-11-01T15:30:00Z")
                )
            ),
            tags = listOf(
                Tag(id = "t1", name = "Design", colorHex = "#1E293B", useCount = 1)
            ),
            followUps = listOf(
                FollowUp(
                    id = "f1",
                    contactId = "c1",
                    participantIds = listOf("c1"),
                    dueAt = Instant.parse("2026-12-10T09:00:00Z"),
                    note = "Send book link",
                    hasExplicitTime = true,
                    kind = FollowUpKind.MANUAL
                )
            )
        )

        val json = BackupSnapshotCodec.encode(snapshot)
        val decoded = BackupSnapshotCodec.decode(json)

        assertEquals(snapshot.version, decoded.version)
        assertEquals(snapshot.exportedAt, decoded.exportedAt)
        assertEquals(snapshot.contacts, decoded.contacts)
        assertEquals(snapshot.encounters, decoded.encounters)
        assertEquals(snapshot.places, decoded.places)
        assertEquals(snapshot.tags, decoded.tags)
        assertEquals(snapshot.followUps, decoded.followUps)
    }

    @Test
    fun decode_malformedJson_throwsIllegalArgumentException() {
        val result = runCatching { BackupSnapshotCodec.decode("{ not valid json") }
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun decode_missingIsFavoriteField_defaultsToFalseForBackwardCompatibility() {
        val legacyJson = """
            {
              "version": 1,
              "exportedAt": "2026-12-01T00:00:00Z",
              "contacts": [
                {
                  "id": "legacy-1",
                  "name": "Legacy Contact",
                  "isArchived": false
                }
              ],
              "encounters": [],
              "places": [],
              "tags": [],
              "followUps": []
            }
        """.trimIndent()

        val decoded = BackupSnapshotCodec.decode(legacyJson)
        assertEquals(1, decoded.contacts.size)
        assertEquals(false, decoded.contacts.first().isFavorite)
    }
}
