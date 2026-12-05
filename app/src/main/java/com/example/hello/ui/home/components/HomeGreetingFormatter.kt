package com.example.hello.ui.home.components

import java.time.LocalTime

/**
 * Editorial stacked greeting parts for the Home Tab header.
 * When [nameLine] is non-null, [greetingLine] carries the trailing comma (e.g. `"Good Evening,"` + `"Ram"`).
 * When [nameLine] is null (blank user name), [greetingLine] omits the comma cleanly (e.g. `"Good Evening"`).
 */
data class StackedHomeGreeting(
    val greetingLine: String,
    val nameLine: String?
)

/**
 * Shared local-clock time-of-day greeting formatter used by both the Home Tab header
 * and Onboarding's Home Preview card (zero permissions, zero network calls).
 */
object HomeGreetingFormatter {

    fun greetingPrefixForHour(hour: Int): String {
        val normalized = ((hour % 24) + 24) % 24
        return when (normalized) {
            in 5..11 -> "Good Morning"
            in 12..16 -> "Good Afternoon"
            else -> "Good Evening"
        }
    }

    fun currentLocalHour(): Int = LocalTime.now().hour

    fun resolveStackedGreeting(hour: Int, userName: String): StackedHomeGreeting {
        val prefix = greetingPrefixForHour(hour)
        val trimmed = userName.trim()
        return if (trimmed.isNotEmpty()) {
            StackedHomeGreeting(greetingLine = "$prefix,", nameLine = trimmed)
        } else {
            StackedHomeGreeting(greetingLine = prefix, nameLine = null)
        }
    }

    fun formatInlineGreeting(hour: Int, userName: String): String {
        val prefix = greetingPrefixForHour(hour)
        val trimmed = userName.trim()
        return if (trimmed.isNotEmpty()) "$prefix, $trimmed" else prefix
    }
}
