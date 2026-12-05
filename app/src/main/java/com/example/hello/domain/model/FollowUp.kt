package com.example.hello.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.Year
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.UUID

enum class FollowUpKind {
    MANUAL,
    BIRTHDAY;

    companion object {
        fun fromStored(value: String?): FollowUpKind =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: MANUAL
    }
}

/**
 * Pure Kotlin domain model representing an actionable stay-in-touch reminder tied to one or more
 * Contacts — either a one-time manual Reminder or a recurring annual Birthday Reminder (ADR-0037, ADR-0043).
 * Presented to users in the UI as a "Reminder" (GLOSSARY.md).
 */
data class FollowUp(
    val id: String = UUID.randomUUID().toString(),
    val contactId: String,
    val participantIds: List<String> = emptyList(),
    val dueAt: Instant,
    val note: String = "",
    val doneAt: Instant? = null,
    val hasExplicitTime: Boolean = false,
    val kind: FollowUpKind = FollowUpKind.MANUAL
) {
    val isDone: Boolean
        get() = doneAt != null

    val isBirthday: Boolean
        get() = kind == FollowUpKind.BIRTHDAY

    fun resolvedParticipantIds(): List<String> =
        participantIds.ifEmpty { listOf(contactId) }.distinct()

    companion object {
        const val BIRTHDAY_TIMELINE_HORIZON_DAYS: Long = 30L
        const val BIRTHDAY_HOME_HORIZON_DAYS: Long = 14L
        private const val BIRTHDAY_ACTIVE_ID_PREFIX = "bday-fu-"
        private const val BIRTHDAY_COMPLETED_ID_PREFIX = "bday-done-"

        fun birthdayFollowUpId(contactId: String): String = "$BIRTHDAY_ACTIVE_ID_PREFIX$contactId"

        fun completedBirthdayFollowUpId(contactId: String): String =
            "$BIRTHDAY_COMPLETED_ID_PREFIX$contactId-${UUID.randomUUID()}"

        fun defaultBirthdayNote(contactName: String): String {
            val clean = contactName.trim().ifEmpty { "Contact" }
            return "Wish $clean a happy birthday"
        }

        fun toYearSafely(birthday: LocalDate, targetYear: Int): LocalDate {
            val day = if (birthday.monthValue == 2 && birthday.dayOfMonth == 29 && !Year.isLeap(targetYear.toLong())) {
                28
            } else {
                birthday.dayOfMonth
            }
            return LocalDate.of(targetYear, birthday.monthValue, day)
        }

        fun nextAnnualBirthday(birthday: LocalDate, onOrAfter: LocalDate = LocalDate.now()): LocalDate {
            val thisYear = toYearSafely(birthday, onOrAfter.year)
            return if (thisYear.isBefore(onOrAfter)) toYearSafely(birthday, onOrAfter.year + 1) else thisYear
        }

        /**
         * Computes the next annual occurrence date after completing a Birthday Reminder.
         * Handles early completion (e.g., marked done 5 days early or edited earlier in the same cycle)
         * as well as snoozed-past-birthday completion without skipping a year.
         */
        fun nextAnnualBirthdayAfterCompletion(
            birthday: LocalDate,
            completedDueDate: LocalDate,
            today: LocalDate = LocalDate.now()
        ): LocalDate {
            val anchor = maxOf(completedDueDate, today)
            val candidate = nextAnnualBirthday(birthday, onOrAfter = anchor.plusDays(1))
            val daysToCandidate = ChronoUnit.DAYS.between(anchor, candidate)
            return if (daysToCandidate <= BIRTHDAY_TIMELINE_HORIZON_DAYS) {
                toYearSafely(birthday, candidate.year + 1)
            } else {
                candidate
            }
        }

        fun computeTurningAge(birthday: LocalDate?, targetDate: LocalDate): Int? {
            if (birthday == null || birthday.year <= 1900) return null
            return (targetDate.year - birthday.year).takeIf { it in 1..130 }
        }

        fun isVisibleWithinHorizon(
            followUp: FollowUp,
            today: LocalDate = LocalDate.now(),
            horizonDays: Long = BIRTHDAY_TIMELINE_HORIZON_DAYS,
            zoneId: ZoneId = ZoneId.systemDefault()
        ): Boolean {
            if (followUp.isDone) return false
            if (!followUp.isBirthday) return true
            val dueDate = followUp.dueAt.atZone(zoneId).toLocalDate()
            val daysUntil = ChronoUnit.DAYS.between(today, dueDate)
            return daysUntil in 0L..horizonDays
        }

        fun computeDueAt(
            date: LocalDate,
            hasExplicitTime: Boolean,
            explicitTime: LocalTime? = null,
            defaultHour: Int = 9,
            defaultMinute: Int = 0,
            zoneId: ZoneId = ZoneId.systemDefault()
        ): Instant {
            val resolvedTime = if (hasExplicitTime && explicitTime != null) {
                explicitTime
            } else {
                LocalTime.of(defaultHour.coerceIn(0, 23), defaultMinute.coerceIn(0, 59))
            }
            return date.atTime(resolvedTime).atZone(zoneId).toInstant()
        }

        fun computeSnoozedDueAt(
            followUp: FollowUp,
            days: Long = 3L,
            defaultHour: Int = 9,
            defaultMinute: Int = 0,
            now: Instant = Instant.now(),
            zoneId: ZoneId = ZoneId.systemDefault()
        ): Instant {
            val today = now.atZone(zoneId).toLocalDate()
            val currentLocal = followUp.dueAt.atZone(zoneId)
            val baseDate = if (currentLocal.toLocalDate().isBefore(today)) today else currentLocal.toLocalDate()
            val targetDate = baseDate.plusDays(days.coerceAtLeast(1L))
            val time = if (followUp.hasExplicitTime) {
                currentLocal.toLocalTime()
            } else {
                LocalTime.of(defaultHour.coerceIn(0, 23), defaultMinute.coerceIn(0, 59))
            }
            return targetDate.atTime(time).atZone(zoneId).toInstant()
        }

        fun shiftDateOnlyDueAt(
            currentDueAt: Instant,
            newHour: Int,
            newMinute: Int,
            zoneId: ZoneId = ZoneId.systemDefault()
        ): Instant {
            val date = currentDueAt.atZone(zoneId).toLocalDate()
            val time = LocalTime.of(newHour.coerceIn(0, 23), newMinute.coerceIn(0, 59))
            return date.atTime(time).atZone(zoneId).toInstant()
        }
    }
}
