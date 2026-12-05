package com.example.hello.data.repository

import com.example.hello.domain.model.Contact
import com.example.hello.domain.model.FollowUp
import com.example.hello.domain.model.FollowUpKind
import com.example.hello.domain.model.UpcomingAlert
import com.example.hello.platform.portability.ExportBundleGenerator
import com.example.hello.ui.detail.PersonDetailViewModel
import com.example.hello.ui.edit.PersonEditUiEvent
import com.example.hello.ui.edit.PersonEditViewModel
import com.example.hello.ui.timeline.FutureTimelineNode
import com.example.hello.ui.timeline.PastEncounterBadge
import com.example.hello.ui.timeline.TimelineViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.MonthDay
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class UnifiedBirthdayReminderTest {

    private val utc = ZoneOffset.UTC

    @Before
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun ram137_hidesBirthdaysBeyond30DaysAndAutoExpiresDayAfter() {
        val repository = ContactRepository(database = null, ioDispatcher = Dispatchers.Unconfined)
        val today = LocalDate.now()

        // Create a contact whose birthday was yesterday -> next annual occurrence is 364/365 days out
        val yesterday = today.minusDays(1)
        val yesterdaySummary = repository.addContactWithInitialEncounter(
            name = "Yesterday Friend",
            tagIds = emptySet(),
            placeId = null,
            customPlaceName = null,
            note = "Met at meetup",
            followUpDays = null,
            birthday = LocalDate.of(1995, yesterday.monthValue, yesterday.dayOfMonth)
        )

        // Create a contact whose birthday is in 20 days -> visible on Timeline & Profile, hidden on Home
        val in20Days = today.plusDays(20)
        val soonSummary = repository.addContactWithInitialEncounter(
            name = "Soon Friend",
            tagIds = emptySet(),
            placeId = null,
            customPlaceName = null,
            note = "",
            followUpDays = null,
            birthday = LocalDate.of(1994, in20Days.monthValue, in20Days.dayOfMonth)
        )

        val (futureNodes, _) = TimelineViewModel.buildTimelineNodes(
            contactsMap = repository.fullContacts.value,
            encounters = repository.encounters.value,
            placesMap = emptyMap(),
            followUps = repository.followUps.value,
            today = today,
            zoneId = utc
        )

        // Yesterday's birthday must NOT appear as "In 364 days"
        assertTrue(
            "Yesterday's birthday should stay hidden until 30 days before next year",
            futureNodes.none { it.contactId == yesterdaySummary.id && it is FutureTimelineNode.BirthdayNode }
        )

        // 20-day birthday appears on Timeline with its materialized followUpId
        val soonNode = futureNodes.filterIsInstance<FutureTimelineNode.BirthdayNode>()
            .firstOrNull { it.contactId == soonSummary.id }
        assertNotNull("Birthday within 30 days should appear on Timeline", soonNode)
        assertEquals(FollowUp.birthdayFollowUpId(soonSummary.id), soonNode?.followUpId)

        // Auto-expiry: simulate yesterday's birthday reminder still sitting on yesterday's due date
        val bdayId = FollowUp.birthdayFollowUpId(soonSummary.id)
        repository.updateFollowUp(
            followUpId = bdayId,
            dueDate = yesterday,
            note = "Wish Soon Friend a happy birthday",
            hasExplicitTime = false,
            zoneId = utc
        )
        repository.reconcileBirthdayReminders(today = today, zoneId = utc)
        val rolled = repository.followUps.value.first { it.id == bdayId }
        val rolledDate = rolled.dueAt.atZone(utc).toLocalDate()
        assertFalse("Expired birthday reminder must auto-roll forward and never stay in the past", rolledDate.isBefore(today))
    }

    @Test
    fun homeUpcomingFeed_enforces14DayHorizonAndDoesNotSuppressSerendipityForDistantBirthdays() {
        val engine = UpcomingAlertEngine()
        val today = LocalDate.of(2026, 11, 1)

        val nearContact = Contact(
            id = "c-near",
            name = "Near Bday",
            birthday = LocalDate.of(1996, 11, 10), // 9 days away -> visible on Home
            lastMetAt = today.minusDays(40).atStartOfDay(utc).toInstant()
        )
        val distantContact = Contact(
            id = "c-far",
            name = "Distant Bday",
            birthday = LocalDate.of(1996, 11, 25), // 24 days away -> hidden on Home (>14d), eligible for Serendipity
            lastMetAt = today.minusDays(40).atStartOfDay(utc).toInstant()
        )
        val nearFu = FollowUp(
            id = FollowUp.birthdayFollowUpId(nearContact.id),
            contactId = nearContact.id,
            participantIds = listOf(nearContact.id),
            dueAt = LocalDate.of(2026, 11, 10).atTime(9, 0).atZone(utc).toInstant(),
            note = FollowUp.defaultBirthdayNote(nearContact.name),
            kind = FollowUpKind.BIRTHDAY
        )
        val distantFu = FollowUp(
            id = FollowUp.birthdayFollowUpId(distantContact.id),
            contactId = distantContact.id,
            participantIds = listOf(distantContact.id),
            dueAt = LocalDate.of(2026, 11, 25).atTime(9, 0).atZone(utc).toInstant(),
            note = FollowUp.defaultBirthdayNote(distantContact.name),
            kind = FollowUpKind.BIRTHDAY
        )

        val alerts = engine.buildFollowUpAlerts(
            followUps = listOf(nearFu, distantFu),
            contactsMap = mapOf(nearContact.id to nearContact, distantContact.id to distantContact),
            today = today,
            zoneId = utc
        )
        val bdayAlerts = alerts.filterIsInstance<UpcomingAlert.BirthdayAlert>()
        assertEquals(listOf(nearFu.id), bdayAlerts.map { it.id })
        assertEquals(30, bdayAlerts.first().turningAge)

        val serendipity = engine.computeSerendipityPrompts(
            contacts = listOf(nearContact, distantContact),
            encounters = emptyList(),
            pendingFollowUps = listOf(nearFu, distantFu),
            today = today,
            zoneId = utc
        )
        assertTrue("Distant birthday reminder must NOT suppress SerendipityPrompt", serendipity.any { it.contactId == distantContact.id })
        assertFalse("Visible near-term birthday reminder suppresses duplicate SerendipityPrompt", serendipity.any { it.contactId == nearContact.id })
    }

    @Test
    fun markBirthdayReminderDone_logsCompletedReminderWithoutInflatingMeetCountAndAdvancesToNextYear() {
        val repository = ContactRepository(database = null, ioDispatcher = Dispatchers.Unconfined)
        val today = LocalDate.now()
        val birthdayDate = today.plusDays(3)

        val added = repository.addContactWithInitialEncounter(
            name = "Clara Barton",
            tagIds = emptySet(),
            placeId = null,
            customPlaceName = null,
            note = "Met at summit",
            followUpDays = null,
            birthday = LocalDate.of(1992, birthdayDate.monthValue, birthdayDate.dayOfMonth)
        )
        val beforeContact = repository.getContact(added.id)!!
        val beforeMeetCount = beforeContact.meetCount
        val beforeLastMetAt = beforeContact.lastMetAt
        val beforeEncounterCount = repository.encounters.value.size
        val bdayId = FollowUp.birthdayFollowUpId(added.id)

        val doneAt = Instant.now()
        repository.markFollowUpDone(bdayId, doneAt = doneAt)

        // 1. Contact meetCount, lastMetAt, and encounters are untouched
        val afterContact = repository.getContact(added.id)!!
        assertEquals(beforeMeetCount, afterContact.meetCount)
        assertEquals(beforeLastMetAt, afterContact.lastMetAt)
        assertEquals(beforeEncounterCount, repository.encounters.value.size)

        // 2. Completed birthday reminder entry exists in Past Timeline (Global & Profile)
        val completedBirthdayEntries = repository.followUps.value.filter {
            it.contactId == added.id && it.isBirthday && it.isDone
        }
        assertEquals(1, completedBirthdayEntries.size)

        val (futureNodes, pastNodes) = TimelineViewModel.buildTimelineNodes(
            contactsMap = repository.fullContacts.value,
            encounters = repository.encounters.value,
            placesMap = emptyMap(),
            followUps = repository.followUps.value,
            today = today
        )
        assertTrue(
            "Completed birthday reminder must appear in Global Past Timeline",
            pastNodes.any { it.contactId == added.id && it.badge == PastEncounterBadge.COMPLETED_REMINDER && it.isBirthday }
        )
        assertTrue(
            "Active birthday reminder must disappear from Global Future Timeline after Done",
            futureNodes.none { it.contactId == added.id && it is FutureTimelineNode.BirthdayNode }
        )

        // 3. Active birthday reminder row advanced to next year
        val activeBday = repository.followUps.value.first { it.id == bdayId }
        assertFalse(activeBday.isDone)
        assertEquals(birthdayDate.year + 1, activeBday.dueAt.atZone(java.time.ZoneId.systemDefault()).toLocalDate().year)

        // 4. Undo reverses BOTH the completed entry and next-year advance
        assertTrue(repository.undoLastFollowUpMutation())
        assertTrue(repository.followUps.value.none { it.contactId == added.id && it.isBirthday && it.isDone })
        val restored = repository.followUps.value.first { it.id == bdayId }
        assertEquals(birthdayDate, restored.dueAt.atZone(java.time.ZoneId.systemDefault()).toLocalDate())
    }

    @Test
    fun nextAnnualBirthdayAfterCompletion_handlesEarlyEditedEarlyAndSnoozedPastCases() {
        val birthday = LocalDate.of(1995, 12, 5)

        // Marked done 5 days early (Nov 30 for Dec 5 birthday) -> Dec 5, 2027
        assertEquals(
            LocalDate.of(2027, 12, 5),
            FollowUp.nextAnnualBirthdayAfterCompletion(
                birthday = birthday,
                completedDueDate = LocalDate.of(2026, 12, 5),
                today = LocalDate.of(2026, 11, 30)
            )
        )

        // Edited 10 days early (moved due to Nov 25, marked done Nov 25) -> Dec 5, 2027 (not Dec 5, 2026!)
        assertEquals(
            LocalDate.of(2027, 12, 5),
            FollowUp.nextAnnualBirthdayAfterCompletion(
                birthday = birthday,
                completedDueDate = LocalDate.of(2026, 11, 25),
                today = LocalDate.of(2026, 11, 25)
            )
        )

        // Snoozed 3 days past birthday (due Dec 8, marked done Dec 8) -> Dec 5, 2027 (must not skip 2027!)
        assertEquals(
            LocalDate.of(2027, 12, 5),
            FollowUp.nextAnnualBirthdayAfterCompletion(
                birthday = birthday,
                completedDueDate = LocalDate.of(2026, 12, 8),
                today = LocalDate.of(2026, 12, 8)
            )
        )
    }

    @Test
    fun snoozeAndEditBirthdayReminder_shiftsOnlyThisYearWithoutMutatingContactBirthday() {
        val repository = ContactRepository(database = null, ioDispatcher = Dispatchers.Unconfined)
        val today = LocalDate.now()
        val birthdayDate = today.plusDays(10)
        val originalBirthday = LocalDate.of(1993, birthdayDate.monthValue, birthdayDate.dayOfMonth)

        val added = repository.addContactWithInitialEncounter(
            name = "Alan Turing",
            tagIds = emptySet(),
            placeId = null,
            customPlaceName = null,
            note = "",
            followUpDays = null,
            birthday = originalBirthday
        )
        val bdayId = FollowUp.birthdayFollowUpId(added.id)

        // Edit this year's reminder to 3 days early with custom note & time
        val customDueDate = birthdayDate.minusDays(3)
        repository.updateFollowUp(
            followUpId = bdayId,
            dueDate = customDueDate,
            note = "Buy Alan a gift",
            hasExplicitTime = true,
            explicitTime = LocalTime.of(14, 30),
            zoneId = utc
        )

        // Contact.birthday MUST remain untouched
        assertEquals(originalBirthday, repository.getContact(added.id)!!.birthday)
        val edited = repository.followUps.value.first { it.id == bdayId }
        assertEquals(customDueDate, edited.dueAt.atZone(utc).toLocalDate())
        assertEquals("Buy Alan a gift", edited.note)
        assertTrue(edited.isBirthday)

        // Snooze shifts only dueAt, Contact.birthday stays untouched
        repository.snoozeFollowUp(bdayId, days = 3L, zoneId = utc)
        assertEquals(originalBirthday, repository.getContact(added.id)!!.birthday)
        val snoozed = repository.followUps.value.first { it.id == bdayId }
        assertEquals(customDueDate.plusDays(3), snoozed.dueAt.atZone(utc).toLocalDate())
    }

    @Test
    fun deleteBirthdayReminder_disablesWithoutErasingContactBirthday_andUndoAndEditReEnable() {
        val repository = ContactRepository(database = null, ioDispatcher = Dispatchers.Unconfined)
        val today = LocalDate.now()
        val birthdayDate = today.plusDays(5)
        val originalBirthday = LocalDate.of(1991, birthdayDate.monthValue, birthdayDate.dayOfMonth)

        val added = repository.addContactWithInitialEncounter(
            name = "Ada Lovelace",
            tagIds = emptySet(),
            placeId = null,
            customPlaceName = null,
            note = "",
            followUpDays = null,
            birthday = originalBirthday
        )
        val bdayId = FollowUp.birthdayFollowUpId(added.id)
        assertTrue(repository.followUps.value.any { it.id == bdayId })

        // Delete active birthday reminder
        repository.deleteFollowUp(bdayId)
        assertFalse(repository.followUps.value.any { it.id == bdayId })
        val afterDelete = repository.getContact(added.id)!!
        assertEquals(originalBirthday, afterDelete.birthday)
        assertFalse(afterDelete.birthdayReminderEnabled)

        // Calendar dots exclude disabled birthday reminders
        val calendarDots = TimelineViewModel.computeRecurringBirthdayMonthDays(mapOf(afterDelete.id to afterDelete))
        assertFalse(MonthDay.of(originalBirthday.monthValue, originalBirthday.dayOfMonth) in calendarDots)

        // Undo restores BOTH active reminder and birthdayReminderEnabled = true
        assertTrue(repository.undoLastFollowUpMutation())
        assertTrue(repository.followUps.value.any { it.id == bdayId })
        assertTrue(repository.getContact(added.id)!!.birthdayReminderEnabled)

        // Delete again, then re-enable via Edit Contact toggle
        repository.deleteFollowUp(bdayId)
        assertFalse(repository.getContact(added.id)!!.birthdayReminderEnabled)

        val editVm = PersonEditViewModel(contactId = added.id, repository = repository)
        assertFalse(editVm.uiState.value.birthdayReminderEnabled)
        editVm.onEvent(PersonEditUiEvent.OnBirthdayReminderEnabledChange(true))
        assertTrue(editVm.uiState.value.isModified)
        editVm.onEvent(PersonEditUiEvent.OnSaveClick)

        assertTrue(repository.getContact(added.id)!!.birthdayReminderEnabled)
        assertTrue(repository.followUps.value.any { it.id == bdayId && !it.isDone })

        // Delete again, then change Contact.birthday to a new date -> auto re-enables!
        repository.deleteFollowUp(bdayId)
        assertFalse(repository.getContact(added.id)!!.birthdayReminderEnabled)
        val editVm2 = PersonEditViewModel(contactId = added.id, repository = repository)
        val newBirthday = originalBirthday.plusDays(2)
        editVm2.onEvent(PersonEditUiEvent.OnBirthdayChange(newBirthday))
        assertTrue("Changing birthday date must auto re-enable birthdayReminderEnabled", editVm2.uiState.value.birthdayReminderEnabled)
        editVm2.onEvent(PersonEditUiEvent.OnSaveClick)
        assertTrue(repository.getContact(added.id)!!.birthdayReminderEnabled)
        assertTrue(repository.followUps.value.any { it.id == bdayId && !it.isDone })
    }

    @Test
    fun leapYearBirthday_rollsSafelyBetweenFeb28AndFeb29() {
        val feb29 = LocalDate.of(1996, 2, 29)
        // Non-leap year 2027 -> Feb 28
        assertEquals(
            LocalDate.of(2027, 2, 28),
            FollowUp.nextAnnualBirthday(feb29, onOrAfter = LocalDate.of(2026, 3, 1))
        )
        // Leap year 2028 -> Feb 29
        assertEquals(
            LocalDate.of(2028, 2, 29),
            FollowUp.nextAnnualBirthday(feb29, onOrAfter = LocalDate.of(2027, 3, 1))
        )
    }

    @Test
    fun personDetailViewModel_hidesDistantBirthdayRemindersBeyond30Days() {
        val repository = ContactRepository(database = null, ioDispatcher = Dispatchers.Unconfined)
        val today = LocalDate.now()
        val farDate = today.plusDays(90)
        val added = repository.addContactWithInitialEncounter(
            name = "Distant Profile",
            tagIds = emptySet(),
            placeId = null,
            customPlaceName = null,
            note = "",
            followUpDays = null,
            birthday = LocalDate.of(1990, farDate.monthValue, farDate.dayOfMonth)
        )

        val detailVm = PersonDetailViewModel(contactId = added.id, repository = repository)
        assertTrue(
            "Birthday >30 days away must stay hidden on Contact Profile Living Timeline",
            detailVm.uiState.value.reminders.none { it.isBirthday }
        )
    }

    @Test
    fun exportBundle_preservesBirthdayAndEmitsAdditiveMetadata() {
        val contact = Contact(
            id = "c-exp",
            name = "Export Friend",
            birthday = LocalDate.of(1995, 6, 15),
            birthdayReminderEnabled = false
        )
        val bdayFollowUp = FollowUp(
            id = FollowUp.birthdayFollowUpId(contact.id),
            contactId = contact.id,
            participantIds = listOf(contact.id),
            dueAt = LocalDate.of(2027, 6, 15).atTime(9, 0).atZone(utc).toInstant(),
            note = FollowUp.defaultBirthdayNote(contact.name),
            kind = FollowUpKind.BIRTHDAY
        )

        val json = ExportBundleGenerator.generateJsonFiles(
            contacts = listOf(contact),
            encounters = emptyList(),
            places = emptyList(),
            tags = emptyList(),
            followUps = listOf(bdayFollowUp)
        )
        assertTrue(json.getValue("contacts.json").contains("\"birthday\": \"1995-06-15\""))
        assertTrue(json.getValue("contacts.json").contains("\"birthdayReminderEnabled\": false"))
        assertTrue(json.getValue("followups.json").contains("\"kind\": \"BIRTHDAY\""))
    }
}
