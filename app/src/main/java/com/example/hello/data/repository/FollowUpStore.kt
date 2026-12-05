package com.example.hello.data.repository

import androidx.room.Transactor
import androidx.room.useWriterConnection
import com.example.hello.data.local.HelloDatabase
import com.example.hello.data.local.entity.PersonFollowUpCrossRef
import com.example.hello.data.local.entity.toDomain
import com.example.hello.data.local.entity.toEntity
import com.example.hello.domain.mock.MockDataProvider
import com.example.hello.domain.model.Contact
import com.example.hello.domain.model.FollowUp
import com.example.hello.domain.model.FollowUpKind
import com.example.hello.domain.model.formatParticipantNames
import com.example.hello.platform.notification.FollowUpAlarmScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.UUID

/**
 * Deep FollowUp persistence module owning the reactive FollowUp stream, serialized ACID
 * Room mutations, alarm scheduling, and ADR-0027 FollowUp undo recovery.
 */
class FollowUpStore(
    private val database: HelloDatabase?,
    private val alarmScheduler: FollowUpAlarmScheduler?,
    private val coroutineScope: CoroutineScope,
    private val undoStore: UndoActionStore,
    private val resolveActiveParticipants: (List<String>) -> List<Contact>,
    private val resolveFallbackName: (String) -> String?,
    private val onFollowUpsChanged: (ZoneId) -> Unit,
    private val resolveContact: (String) -> Contact? = { null },
    private val onBirthdayReminderDisabled: (Set<String>) -> Unit = {},
    private val onBirthdayReminderReEnabled: (Set<String>) -> Unit = {},
    initialFollowUps: List<FollowUp> = MockDataProvider.followUps
) {
    private val _followUps = MutableStateFlow(initialFollowUps)
    val followUps: StateFlow<List<FollowUp>> = _followUps.asStateFlow()

    private var lastDbJob: Job? = null

    @Volatile
    private var defaultNotificationHour: Int = 9

    @Volatile
    private var defaultNotificationMinute: Int = 0

    fun setDefaultNotificationTime(hour: Int, minute: Int) {
        defaultNotificationHour = hour.coerceIn(0, 23)
        defaultNotificationMinute = minute.coerceIn(0, 59)
    }

    fun observeDatabase() {
        val db = database ?: return
        coroutineScope.launch {
            combine(
                db.followUpDao().getAllFollowUpsFlow(),
                db.followUpDao().getAllPersonFollowUpsFlow()
            ) { entities, crossRefs ->
                val refsByFollowUp = crossRefs.groupBy({ it.followUpId }, { it.contactId })
                entities.map { it.toDomain(refsByFollowUp[it.id].orEmpty()) }
            }.collect { domainFollowUps ->
                _followUps.value = domainFollowUps
                onFollowUpsChanged(ZoneId.systemDefault())
            }
        }
    }

    fun getFollowUpsForContact(contactId: String): Flow<List<FollowUp>> =
        _followUps.map { list ->
            list.filter { contactId in it.resolvedParticipantIds() }
                .sortedBy { it.dueAt }
        }

    fun replaceInMemory(followUps: List<FollowUp>) {
        _followUps.value = followUps.sortedBy { it.dueAt }
    }

    fun prependInMemory(followUp: FollowUp) {
        _followUps.update { (listOf(followUp) + it).sortedBy { item -> item.dueAt } }
    }

    fun reconcileBirthdayFollowUps(
        contacts: Collection<Contact>,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ) {
        val currentList = _followUps.value
        val currentById = currentList.associateBy { it.id }
        val contactIds = contacts.map { it.id }.toSet()
        val toUpsert = mutableListOf<FollowUp>()
        val toDeleteIds = mutableSetOf<String>()

        for (contact in contacts) {
            val birthdayId = FollowUp.birthdayFollowUpId(contact.id)
            val existing = currentById[birthdayId]
            val birthday = contact.birthday
            if (birthday != null && contact.birthdayReminderEnabled) {
                if (existing == null || existing.isDone) {
                    val nextDate = FollowUp.nextAnnualBirthday(birthday, onOrAfter = today)
                    val dueAt = FollowUp.computeDueAt(
                        date = nextDate,
                        hasExplicitTime = false,
                        defaultHour = defaultNotificationHour,
                        defaultMinute = defaultNotificationMinute,
                        zoneId = zoneId
                    )
                    toUpsert += FollowUp(
                        id = birthdayId,
                        contactId = contact.id,
                        participantIds = listOf(contact.id),
                        dueAt = dueAt,
                        note = FollowUp.defaultBirthdayNote(contact.name),
                        doneAt = null,
                        hasExplicitTime = false,
                        kind = FollowUpKind.BIRTHDAY
                    )
                } else {
                    val currentLocal = existing.dueAt.atZone(zoneId)
                    val currentDueDate = currentLocal.toLocalDate()
                    if (currentDueDate.isBefore(today) || !existing.isBirthday) {
                        val nextDate = if (currentDueDate.isBefore(today)) {
                            FollowUp.nextAnnualBirthday(birthday, onOrAfter = today)
                        } else {
                            currentDueDate
                        }
                        val nextDueAt = FollowUp.computeDueAt(
                            date = nextDate,
                            hasExplicitTime = existing.hasExplicitTime,
                            explicitTime = if (existing.hasExplicitTime) currentLocal.toLocalTime() else null,
                            defaultHour = defaultNotificationHour,
                            defaultMinute = defaultNotificationMinute,
                            zoneId = zoneId
                        )
                        toUpsert += existing.copy(
                            contactId = contact.id,
                            participantIds = listOf(contact.id),
                            dueAt = nextDueAt,
                            kind = FollowUpKind.BIRTHDAY
                        )
                    }
                }
            } else if (existing != null && !existing.isDone) {
                toDeleteIds += existing.id
            }
        }

        currentList.forEach { fu ->
            if (fu.isBirthday && !fu.isDone && fu.contactId !in contactIds) {
                toDeleteIds += fu.id
            }
        }

        if (toUpsert.isEmpty() && toDeleteIds.isEmpty()) return

        val upsertIds = toUpsert.map { it.id }.toSet()
        _followUps.update { list ->
            (list.filterNot { it.id in toDeleteIds || it.id in upsertIds } + toUpsert)
                .sortedBy { it.dueAt }
        }
        onFollowUpsChanged(zoneId)

        toDeleteIds.forEach { alarmScheduler?.cancelAlarm(it) }
        toUpsert.forEach { fu ->
            val activeParticipants = resolveActiveParticipants(fu.resolvedParticipantIds())
            if (activeParticipants.isNotEmpty()) {
                alarmScheduler?.scheduleFollowUp(
                    fu,
                    formatParticipantNames(activeParticipants.map { it.name })
                )
            } else {
                alarmScheduler?.cancelAlarm(fu.id)
            }
        }

        enqueueDbWrite { db ->
            db.withTransactionSafe {
                toDeleteIds.forEach { id ->
                    db.followUpDao().deleteFollowUpById(id)
                    db.followUpDao().deletePersonFollowUpsForFollowUp(id)
                }
                toUpsert.forEach { fu ->
                    db.followUpDao().insertFollowUp(fu.toEntity())
                    db.followUpDao().deletePersonFollowUpsForFollowUp(fu.id)
                    db.followUpDao().insertPersonFollowUps(
                        fu.resolvedParticipantIds().map { pid -> PersonFollowUpCrossRef(fu.id, pid) }
                    )
                }
            }
        }
    }

    fun syncBirthdayFollowUpForContact(
        contact: Contact,
        previousContact: Contact? = null,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ) {
        val birthdayId = FollowUp.birthdayFollowUpId(contact.id)
        val existing = _followUps.value.firstOrNull { it.id == birthdayId && !it.isDone }
        val birthday = contact.birthday

        if (birthday == null || !contact.birthdayReminderEnabled) {
            if (existing != null) {
                _followUps.update { list -> list.filterNot { it.id == birthdayId } }
                onFollowUpsChanged(zoneId)
                alarmScheduler?.cancelAlarm(birthdayId)
                enqueueDbWrite { db ->
                    db.withTransactionSafe {
                        db.followUpDao().deleteFollowUpById(birthdayId)
                        db.followUpDao().deletePersonFollowUpsForFollowUp(birthdayId)
                    }
                }
            }
            return
        }

        val birthdayChanged = previousContact != null && previousContact.birthday != birthday
        val existingLocal = existing?.dueAt?.atZone(zoneId)
        val existingExpired = existingLocal != null && existingLocal.toLocalDate().isBefore(today)
        val shouldResetDate = existing == null || birthdayChanged || existingExpired

        val resolvedNote = when {
            existing == null -> FollowUp.defaultBirthdayNote(contact.name)
            previousContact != null &&
                previousContact.name != contact.name &&
                existing.note == FollowUp.defaultBirthdayNote(previousContact.name) ->
                FollowUp.defaultBirthdayNote(contact.name)
            else -> existing.note
        }

        val resolvedDueAt = if (shouldResetDate) {
            val nextDate = FollowUp.nextAnnualBirthday(birthday, onOrAfter = today)
            FollowUp.computeDueAt(
                date = nextDate,
                hasExplicitTime = existing?.hasExplicitTime == true,
                explicitTime = if (existing?.hasExplicitTime == true) existingLocal?.toLocalTime() else null,
                defaultHour = defaultNotificationHour,
                defaultMinute = defaultNotificationMinute,
                zoneId = zoneId
            )
        } else {
            existing!!.dueAt
        }

        val target = FollowUp(
            id = birthdayId,
            contactId = contact.id,
            participantIds = listOf(contact.id),
            dueAt = resolvedDueAt,
            note = resolvedNote,
            doneAt = null,
            hasExplicitTime = existing?.hasExplicitTime ?: false,
            kind = FollowUpKind.BIRTHDAY
        )

        if (target == existing) return

        _followUps.update { list ->
            (list.filterNot { it.id == birthdayId } + target).sortedBy { it.dueAt }
        }
        onFollowUpsChanged(zoneId)
        if (contact.isArchived) {
            alarmScheduler?.cancelAlarm(birthdayId)
        } else {
            alarmScheduler?.scheduleFollowUp(target, contact.name)
        }

        enqueueDbWrite { db ->
            db.withTransactionSafe {
                db.followUpDao().insertFollowUp(target.toEntity())
                db.followUpDao().deletePersonFollowUpsForFollowUp(birthdayId)
                db.followUpDao().insertPersonFollowUps(listOf(PersonFollowUpCrossRef(birthdayId, contact.id)))
            }
        }
    }

    fun restoreInMemory(followUpsToRestore: List<FollowUp>) {
        if (followUpsToRestore.isEmpty()) return
        val restoredIds = followUpsToRestore.map { it.id }.toSet()
        _followUps.update { followUpsToRestore + it.filterNot { fu -> fu.id in restoredIds } }
    }

    fun removeParticipantsFromMemory(deletedContactIds: Set<String>) {
        _followUps.update { list ->
            list.mapNotNull { fu ->
                val remaining = fu.resolvedParticipantIds().filterNot { it in deletedContactIds }
                when {
                    remaining.isEmpty() -> null
                    remaining.size == fu.resolvedParticipantIds().size -> fu
                    else -> fu.copy(contactId = remaining.first(), participantIds = remaining)
                }
            }
        }
    }

    fun addFollowUp(
        contactId: String,
        dueDate: LocalDate,
        note: String,
        hasExplicitTime: Boolean = false,
        explicitTime: LocalTime? = null,
        defaultHour: Int = defaultNotificationHour,
        defaultMinute: Int = defaultNotificationMinute,
        zoneId: ZoneId = ZoneId.systemDefault(),
        participantIds: List<String> = listOf(contactId)
    ): FollowUp {
        val allIds = (participantIds.ifEmpty { listOf(contactId) }).distinct()
        val primaryId = allIds.first()
        val activeParticipants = resolveActiveParticipants(allIds)
        val displayNames = activeParticipants.map { it.name }.ifEmpty {
            allIds.mapNotNull(resolveFallbackName)
        }
        val formattedParticipants = formatParticipantNames(displayNames)
        val resolvedNote = note.trim().ifEmpty { "Follow up with $formattedParticipants" }
        val resolvedDueAt = FollowUp.computeDueAt(
            date = dueDate,
            hasExplicitTime = hasExplicitTime,
            explicitTime = explicitTime,
            defaultHour = defaultHour,
            defaultMinute = defaultMinute,
            zoneId = zoneId
        )
        val followUp = FollowUp(
            id = "fu-${UUID.randomUUID()}",
            contactId = primaryId,
            participantIds = allIds,
            dueAt = resolvedDueAt,
            note = resolvedNote,
            hasExplicitTime = hasExplicitTime
        )
        _followUps.update { (it + followUp).sortedBy { item -> item.dueAt } }
        onFollowUpsChanged(zoneId)
        if (activeParticipants.isNotEmpty()) {
            alarmScheduler?.scheduleFollowUp(followUp, formattedParticipants)
        }

        enqueueDbWrite { db ->
            db.withTransactionSafe {
                db.followUpDao().insertFollowUp(followUp.toEntity())
                db.followUpDao().insertPersonFollowUps(
                    allIds.map { pid -> PersonFollowUpCrossRef(followUp.id, pid) }
                )
            }
        }
        return followUp
    }

    fun updateFollowUp(
        followUpId: String,
        dueDate: LocalDate,
        note: String,
        hasExplicitTime: Boolean,
        explicitTime: LocalTime? = null,
        defaultHour: Int = defaultNotificationHour,
        defaultMinute: Int = defaultNotificationMinute,
        zoneId: ZoneId = ZoneId.systemDefault(),
        participantIds: List<String>? = null
    ): FollowUp? {
        val existing = _followUps.value.firstOrNull { it.id == followUpId } ?: return null
        val allIds = if (existing.isBirthday) {
            listOf(existing.contactId)
        } else {
            (participantIds?.ifEmpty { existing.resolvedParticipantIds() }
                ?: existing.resolvedParticipantIds()).distinct()
        }
        val activeParticipants = resolveActiveParticipants(allIds)
        val displayNames = activeParticipants.map { it.name }.ifEmpty {
            allIds.mapNotNull(resolveFallbackName)
        }
        val formattedParticipants = formatParticipantNames(displayNames)
        val resolvedNote = note.trim().ifEmpty {
            if (existing.isBirthday) {
                FollowUp.defaultBirthdayNote(formattedParticipants)
            } else {
                "Follow up with $formattedParticipants"
            }
        }
        val resolvedDueAt = FollowUp.computeDueAt(
            date = dueDate,
            hasExplicitTime = hasExplicitTime,
            explicitTime = explicitTime,
            defaultHour = defaultHour,
            defaultMinute = defaultMinute,
            zoneId = zoneId
        )
        val updated = existing.copy(
            contactId = allIds.first(),
            participantIds = allIds,
            dueAt = resolvedDueAt,
            note = resolvedNote,
            hasExplicitTime = hasExplicitTime
        )
        _followUps.update { list ->
            list.map { if (it.id == followUpId) updated else it }.sortedBy { it.dueAt }
        }
        onFollowUpsChanged(zoneId)
        if (activeParticipants.isEmpty()) {
            alarmScheduler?.cancelAlarm(followUpId)
        } else {
            alarmScheduler?.scheduleFollowUp(updated, formattedParticipants)
        }

        enqueueDbWrite { db ->
            db.withTransactionSafe {
                db.followUpDao().updateFollowUp(updated.toEntity())
                db.followUpDao().deletePersonFollowUpsForFollowUp(followUpId)
                db.followUpDao().insertPersonFollowUps(
                    allIds.map { pid -> PersonFollowUpCrossRef(followUpId, pid) }
                )
            }
        }
        return updated
    }

    fun deleteFollowUps(followUpIds: Set<String>) {
        if (followUpIds.isEmpty()) return
        val deleted = _followUps.value.filter { it.id in followUpIds }
        val disabledBirthdayContactIds = deleted
            .filter { it.isBirthday && !it.isDone }
            .map { it.contactId }
            .toSet()
        undoStore.recordFollowUpMutation(
            followUps = deleted,
            wasCompleted = false,
            disabledBirthdayContactIds = disabledBirthdayContactIds
        )
        _followUps.update { followUps -> followUps.filterNot { it.id in followUpIds } }
        if (disabledBirthdayContactIds.isNotEmpty()) {
            onBirthdayReminderDisabled(disabledBirthdayContactIds)
        }
        onFollowUpsChanged(ZoneId.systemDefault())
        followUpIds.forEach { alarmScheduler?.cancelAlarm(it) }

        enqueueDbWrite { db ->
            db.withTransactionSafe {
                followUpIds.forEach { followUpId ->
                    db.followUpDao().deleteFollowUpById(followUpId)
                    db.followUpDao().deletePersonFollowUpsForFollowUp(followUpId)
                }
            }
        }
    }

    fun markFollowUpDone(
        alertId: String,
        doneAt: Instant = Instant.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ) {
        val existing = _followUps.value.firstOrNull { it.id == alertId }
        if (existing != null && existing.isBirthday && !existing.isDone) {
            val today = doneAt.atZone(zoneId).toLocalDate()
            val existingLocal = existing.dueAt.atZone(zoneId)
            val completedDueDate = existingLocal.toLocalDate()
            val contact = resolveContact(existing.contactId)
            val nextBirthdayDate = contact?.birthday?.let { birthday ->
                FollowUp.nextAnnualBirthdayAfterCompletion(
                    birthday = birthday,
                    completedDueDate = completedDueDate,
                    today = today
                )
            } ?: completedDueDate.plusYears(1)
            val nextDueAt = FollowUp.computeDueAt(
                date = nextBirthdayDate,
                hasExplicitTime = existing.hasExplicitTime,
                explicitTime = if (existing.hasExplicitTime) existingLocal.toLocalTime() else null,
                defaultHour = defaultNotificationHour,
                defaultMinute = defaultNotificationMinute,
                zoneId = zoneId
            )
            val advanced = existing.copy(dueAt = nextDueAt, doneAt = null)
            val completedEntry = FollowUp(
                id = FollowUp.completedBirthdayFollowUpId(existing.contactId),
                contactId = existing.contactId,
                participantIds = existing.resolvedParticipantIds(),
                dueAt = existing.dueAt,
                note = existing.note,
                doneAt = doneAt,
                hasExplicitTime = existing.hasExplicitTime,
                kind = FollowUpKind.BIRTHDAY
            )
            undoStore.recordFollowUpMutation(
                followUps = listOf(existing),
                wasCompleted = true,
                createdCompletedIds = setOf(completedEntry.id)
            )
            _followUps.update { list ->
                (list.map { if (it.id == alertId) advanced else it } + completedEntry)
                    .sortedBy { it.dueAt }
            }
            onFollowUpsChanged(zoneId)
            val activeParticipants = resolveActiveParticipants(advanced.resolvedParticipantIds())
            if (activeParticipants.isNotEmpty()) {
                alarmScheduler?.scheduleFollowUp(
                    advanced,
                    formatParticipantNames(activeParticipants.map { it.name })
                )
            } else {
                alarmScheduler?.cancelAlarm(alertId)
            }

            enqueueDbWrite { db ->
                db.withTransactionSafe {
                    db.followUpDao().updateFollowUp(advanced.toEntity())
                    db.followUpDao().insertFollowUp(completedEntry.toEntity())
                    db.followUpDao().insertPersonFollowUps(
                        completedEntry.resolvedParticipantIds().map { pid ->
                            PersonFollowUpCrossRef(completedEntry.id, pid)
                        }
                    )
                }
            }
            return
        }

        if (existing != null) {
            undoStore.recordFollowUpMutation(listOf(existing), wasCompleted = true)
        }
        _followUps.update { followUps ->
            followUps.map { if (it.id == alertId) it.copy(doneAt = doneAt) else it }
        }
        onFollowUpsChanged(zoneId)
        alarmScheduler?.cancelAlarm(alertId)

        enqueueDbWrite { db ->
            db.followUpDao().markDone(alertId, doneAt)
        }
    }

    fun reopenFollowUp(alertId: String) {
        val existing = _followUps.value.firstOrNull { it.id == alertId } ?: return
        if (existing.isBirthday && existing.isDone) {
            val activeId = FollowUp.birthdayFollowUpId(existing.contactId)
            val restoredActive = FollowUp(
                id = activeId,
                contactId = existing.contactId,
                participantIds = listOf(existing.contactId),
                dueAt = existing.dueAt,
                note = existing.note,
                doneAt = null,
                hasExplicitTime = existing.hasExplicitTime,
                kind = FollowUpKind.BIRTHDAY
            )
            onBirthdayReminderReEnabled(setOf(existing.contactId))
            _followUps.update { list ->
                (list.filterNot { it.id == alertId || it.id == activeId } + restoredActive)
                    .sortedBy { it.dueAt }
            }
            onFollowUpsChanged(ZoneId.systemDefault())
            val activeParticipants = resolveActiveParticipants(restoredActive.resolvedParticipantIds())
            if (activeParticipants.isNotEmpty()) {
                alarmScheduler?.scheduleFollowUp(
                    restoredActive,
                    formatParticipantNames(activeParticipants.map { it.name })
                )
            }
            enqueueDbWrite { db ->
                db.withTransactionSafe {
                    db.followUpDao().deleteFollowUpById(alertId)
                    db.followUpDao().deletePersonFollowUpsForFollowUp(alertId)
                    db.followUpDao().insertFollowUp(restoredActive.toEntity())
                    db.followUpDao().deletePersonFollowUpsForFollowUp(activeId)
                    db.followUpDao().insertPersonFollowUps(
                        listOf(PersonFollowUpCrossRef(activeId, existing.contactId))
                    )
                }
            }
            return
        }

        val reopened = existing.copy(doneAt = null)
        _followUps.update { followUps ->
            followUps.map { if (it.id == alertId) reopened else it }.sortedBy { it.dueAt }
        }
        onFollowUpsChanged(ZoneId.systemDefault())

        val activeParticipants = resolveActiveParticipants(reopened.resolvedParticipantIds())
        if (activeParticipants.isNotEmpty()) {
            alarmScheduler?.scheduleFollowUp(
                reopened,
                formatParticipantNames(activeParticipants.map { it.name })
            )
        }

        enqueueDbWrite { db ->
            db.followUpDao().clearDone(alertId)
        }
    }

    fun undoLastMutation(): Boolean {
        val snapshot = undoStore.consumeFollowUpMutation() ?: return false
        val toRestore = snapshot.followUps
        if (toRestore.isEmpty()) return false

        if (snapshot.disabledBirthdayContactIds.isNotEmpty()) {
            onBirthdayReminderReEnabled(snapshot.disabledBirthdayContactIds)
        }

        val restoredIds = toRestore.map { it.id }.toSet()
        val removedIds = restoredIds + snapshot.createdCompletedIds
        val restoredFollowUps = toRestore.map { fu ->
            if (snapshot.wasCompleted) fu.copy(doneAt = null) else fu
        }
        _followUps.update { current ->
            (current.filterNot { it.id in removedIds } + restoredFollowUps)
                .sortedBy { it.dueAt }
        }
        onFollowUpsChanged(ZoneId.systemDefault())

        for (fu in restoredFollowUps) {
            if (!fu.isDone) {
                val activeParticipants = resolveActiveParticipants(fu.resolvedParticipantIds())
                if (activeParticipants.isNotEmpty()) {
                    alarmScheduler?.scheduleFollowUp(
                        fu,
                        formatParticipantNames(activeParticipants.map { it.name })
                    )
                }
            }
        }

        enqueueDbWrite { db ->
            db.withTransactionSafe {
                snapshot.createdCompletedIds.forEach { completedId ->
                    db.followUpDao().deleteFollowUpById(completedId)
                    db.followUpDao().deletePersonFollowUpsForFollowUp(completedId)
                }
                restoredFollowUps.forEach { fu ->
                    if (snapshot.wasCompleted && !fu.isBirthday) {
                        db.followUpDao().clearDone(fu.id)
                    } else {
                        db.followUpDao().insertFollowUp(fu.toEntity())
                        db.followUpDao().deletePersonFollowUpsForFollowUp(fu.id)
                        db.followUpDao().insertPersonFollowUps(
                            fu.resolvedParticipantIds().map { pid -> PersonFollowUpCrossRef(fu.id, pid) }
                        )
                    }
                }
            }
        }
        return true
    }

    fun snoozeFollowUp(
        alertId: String,
        days: Long = 3,
        defaultHour: Int = defaultNotificationHour,
        defaultMinute: Int = defaultNotificationMinute,
        zoneId: ZoneId = ZoneId.systemDefault()
    ) {
        val targetFollowUp = _followUps.value.firstOrNull { it.id == alertId }
        val newDueAt = if (targetFollowUp != null) {
            FollowUp.computeSnoozedDueAt(
                followUp = targetFollowUp,
                days = days,
                defaultHour = defaultHour,
                defaultMinute = defaultMinute,
                zoneId = zoneId
            )
        } else {
            Instant.now().plus(days, ChronoUnit.DAYS)
        }
        if (targetFollowUp != null) {
            val activeParticipants = resolveActiveParticipants(targetFollowUp.resolvedParticipantIds())
            if (activeParticipants.isNotEmpty()) {
                alarmScheduler?.scheduleAlarm(
                    followUpId = alertId,
                    contactId = activeParticipants.first().id,
                    contactName = formatParticipantNames(activeParticipants.map { it.name }),
                    note = targetFollowUp.note,
                    dueAt = newDueAt
                )
            }
        }

        _followUps.update { followUps ->
            followUps.map {
                if (it.id == alertId) it.copy(dueAt = newDueAt) else it
            }.sortedBy { it.dueAt }
        }
        onFollowUpsChanged(zoneId)

        enqueueDbWrite { db ->
            db.followUpDao().snooze(alertId, newDueAt)
        }
    }

    fun rescheduleDateOnlyFollowUps(
        hour: Int,
        minute: Int,
        zoneId: ZoneId = ZoneId.systemDefault()
    ) {
        setDefaultNotificationTime(hour, minute)
        val shifted = mutableListOf<FollowUp>()
        _followUps.update { current ->
            current.map { fu ->
                if (!fu.isDone && !fu.hasExplicitTime) {
                    val updated = fu.copy(
                        dueAt = FollowUp.shiftDateOnlyDueAt(
                            currentDueAt = fu.dueAt,
                            newHour = defaultNotificationHour,
                            newMinute = defaultNotificationMinute,
                            zoneId = zoneId
                        )
                    )
                    shifted.add(updated)
                    updated
                } else {
                    fu
                }
            }.sortedBy { it.dueAt }
        }
        onFollowUpsChanged(zoneId)

        for (fu in shifted) {
            val activeParticipants = resolveActiveParticipants(fu.resolvedParticipantIds())
            if (activeParticipants.isNotEmpty()) {
                alarmScheduler?.scheduleFollowUp(fu, formatParticipantNames(activeParticipants.map { it.name }))
            }
        }

        if (shifted.isNotEmpty()) {
            enqueueDbWrite { db ->
                db.withTransactionSafe {
                    shifted.forEach { fu ->
                        db.followUpDao().updateFollowUp(fu.toEntity())
                    }
                }
            }
        }
    }

    private fun enqueueDbWrite(block: suspend (HelloDatabase) -> Unit) {
        val db = database ?: return
        val previousJob = lastDbJob
        lastDbJob = coroutineScope.launch {
            previousJob?.join()
            block(db)
        }
    }

    private suspend fun <R> HelloDatabase.withTransactionSafe(block: suspend () -> R): R =
        this.useWriterConnection { transactor ->
            transactor.withTransaction(Transactor.SQLiteTransactionType.IMMEDIATE) {
                block()
            }
        }
}
