package com.example.hello

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.animation.PathInterpolator
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.WorkManager
import com.example.hello.data.preferences.CheckInDigestFrequency
import com.example.hello.data.preferences.DataStoreUserPreferencesRepository
import com.example.hello.data.preferences.ThemeMode
import com.example.hello.data.preferences.ThemeStyle
import com.example.hello.data.preferences.helloDataStore
import com.example.hello.platform.notification.CheckInDigestScheduler
import com.example.hello.platform.notification.FollowUpAlarmScheduler
import com.example.hello.platform.notification.FollowUpNotificationHelper
import com.example.hello.ui.ContactDeepLinkRequest
import com.example.hello.ui.MainAppShell
import com.example.hello.ui.theme.HelloTheme
import com.example.hello.ui.theme.MotionTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Coordinates Android system splash release across DataStore preferences, Room initial snapshot,
 * and initial Compose shell composition so Home fades in already populated (ADR-0041).
 */
internal class SplashHandoffGate {
    @Volatile
    private var hasActivityPreferences = false

    @Volatile
    private var hasRepositoryInitialLoad = false

    @Volatile
    private var hasShellContent = false

    @Volatile
    private var isTimedOut = false

    val isReady: Boolean
        get() = isTimedOut || (hasActivityPreferences && hasRepositoryInitialLoad && hasShellContent)

    fun markActivityPreferencesReady() {
        hasActivityPreferences = true
    }

    fun markRepositoryInitialLoadReady() {
        hasRepositoryInitialLoad = true
    }

    fun markShellContentReady() {
        hasShellContent = true
    }

    fun markTimedOut() {
        isTimedOut = true
    }
}

/**
 * Computes how long to wait before starting the native Android 12+ splash exit fade so the
 * AnimatedVectorDrawable squiggle write-on and settle hold finish before fading into Home.
 * Returns 0 ms on API < 31 (where Compose fallback animates) or under Reduced Motion.
 */
internal fun computeSplashExitFadeDelayMs(
    sdkInt: Int,
    isReducedMotion: Boolean,
    iconAnimationStartMillis: Long,
    iconAnimationDurationMillis: Long,
    holdAfterAnimationMs: Long,
    nowMillis: Long
): Long {
    if (sdkInt < Build.VERSION_CODES.S || isReducedMotion) return 0L
    if (iconAnimationStartMillis <= 0L || iconAnimationDurationMillis <= 0L) return 0L
    val maxWaitMs = (iconAnimationDurationMillis + holdAfterAnimationMs).coerceAtLeast(0L)
    val remainingMs = (iconAnimationStartMillis + maxWaitMs) - nowMillis
    return remainingMs.coerceIn(0L, maxWaitMs)
}

internal fun parseContactDeepLinkRequest(
    action: String?,
    contactId: String?,
    clearToHome: Boolean,
    nonce: Long
): ContactDeepLinkRequest? {
    if (action != FollowUpNotificationHelper.ACTION_VIEW_CONTACT) return null
    val trimmed = contactId?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return ContactDeepLinkRequest(
        contactId = trimmed,
        clearToHome = clearToHome,
        nonce = nonce
    )
}

internal fun extractContactDeepLinkRequest(
    intent: Intent?,
    nonce: Long
): ContactDeepLinkRequest? = parseContactDeepLinkRequest(
    action = intent?.action,
    contactId = intent?.getStringExtra(FollowUpNotificationHelper.EXTRA_CONTACT_ID),
    clearToHome = intent?.getBooleanExtra(FollowUpNotificationHelper.EXTRA_CLEAR_BACK_STACK_TO_HOME, false) == true,
    nonce = nonce
)

class MainActivity : ComponentActivity() {

    private val deepLinkRequestState = mutableStateOf<ContactDeepLinkRequest?>(null)
    private var nextDeepLinkNonce: Long = 1L
    private val splashHandoffGate = SplashHandoffGate()

    @Volatile
    private var isReducedMotionEnabled = false

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = HelloApplication.from(applicationContext)
        val preferencesRepository = app?.userPreferencesRepository
            ?: DataStoreUserPreferencesRepository(applicationContext.helloDataStore)

        // Hold the system splash until DataStore preferences, initial Room snapshot, and Compose Home frame are ready
        splashScreen.setKeepOnScreenCondition { !splashHandoffGate.isReady }

        // Hardware-accelerated exit fade on API 31+ after the native AVD squiggle finishes; instant handoff on API < 31
        splashScreen.setOnExitAnimationListener { splashScreenView ->
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                splashScreenView.remove()
                return@setOnExitAnimationListener
            }
            val delayMs = computeSplashExitFadeDelayMs(
                sdkInt = Build.VERSION.SDK_INT,
                isReducedMotion = isReducedMotionEnabled,
                iconAnimationStartMillis = splashScreenView.iconAnimationStartMillis,
                iconAnimationDurationMillis = splashScreenView.iconAnimationDurationMillis,
                holdAfterAnimationMs = MotionTokens.HelloMarkMotion.LAUNCH_HOLD_MS.toLong(),
                nowMillis = System.currentTimeMillis()
            )
            ObjectAnimator.ofFloat(splashScreenView.view, View.ALPHA, 1f, 0f).apply {
                startDelay = delayMs
                duration = MotionTokens.HelloMarkMotion.LAUNCH_EXIT_FADE_MS.toLong()
                interpolator = PathInterpolator(0.22f, 1f, 0.36f, 1f)
                addListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        splashScreenView.remove()
                    }

                    override fun onAnimationCancel(animation: Animator) {
                        splashScreenView.remove()
                    }
                })
                start()
            }
        }

        // Defensive ceiling so the system splash can never hang on abnormal storage latency
        lifecycleScope.launch {
            delay(SPLASH_SAFETY_TIMEOUT_MS)
            splashHandoffGate.markTimedOut()
        }

        deepLinkRequestState.value = extractContactDeepLinkRequest(intent, nextDeepLinkNonce++)

        // Warm Room + ContactRepository on Dispatchers.IO while the native AVD plays in SystemUI
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val repo = app?.contactRepository
                if (repo != null) {
                    repo.isInitialLoadComplete.first { it }
                }
            } catch (_: Exception) {
                // Non-critical; release splash gate in finally
            } finally {
                splashHandoffGate.markRepositoryInitialLoadReady()
            }
        }

        // Reconcile pending FollowUp alarms & Check-in Digest schedule off the main thread
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                FollowUpAlarmScheduler.rescheduleAllPendingFromDatabase(applicationContext)
                val prefs = preferencesRepository.userPreferencesFlow.first()
                if (prefs.checkInDigestFrequency != CheckInDigestFrequency.OFF) {
                    runCatching {
                        CheckInDigestScheduler.syncSchedule(
                            workManager = WorkManager.getInstance(applicationContext),
                            frequency = prefs.checkInDigestFrequency,
                            preferredHour = prefs.notificationHour,
                            preferredMinute = prefs.notificationMinute,
                            preferredDayOfWeek = prefs.checkInDigestWeekday,
                            existingPeriodicWorkPolicy = ExistingPeriodicWorkPolicy.KEEP
                        )
                    }
                }
            } catch (_: Exception) {
                // Non-critical startup reconciliation
            }
        }

        setContent {
            val userPreferences by preferencesRepository.userPreferencesFlow.collectAsStateWithLifecycle(initialValue = null)
            SideEffect {
                val prefs = userPreferences
                if (prefs != null) {
                    isReducedMotionEnabled = prefs.reduceAnimations
                    splashHandoffGate.markActivityPreferencesReady()
                }
            }
            val isDark = when (userPreferences?.themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                else -> isSystemInDarkTheme()
            }
            val dynamicColor = userPreferences?.dynamicColor ?: false
            val themeStyle = userPreferences?.themeStyle ?: ThemeStyle.MONOCHROME

            HelloTheme(
                darkTheme = isDark,
                dynamicColor = dynamicColor,
                themeStyle = themeStyle
            ) {
                MainAppShell(
                    preferencesRepository = preferencesRepository,
                    deepLinkRequest = deepLinkRequestState.value,
                    onDeepLinkConsumed = { deepLinkRequestState.value = null },
                    onInitialContentReady = { splashHandoffGate.markShellContentReady() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractContactDeepLinkRequest(intent, nextDeepLinkNonce++)?.let { request ->
            deepLinkRequestState.value = request
        }
    }

    companion object {
        private const val SPLASH_SAFETY_TIMEOUT_MS = 2500L
    }
}
