package space.oryvi.app

import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import space.oryvi.app.ui.OryviApp

class MainActivity : FragmentActivity() {
    private val model: OryviModel by viewModels()
    private var unlocked by mutableStateOf(false)
    private var leftAt = 0L
    /** What a widget opened the app for. It waits behind the lock like everything else. */
    private var asked by mutableStateOf<LogAsk?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Hides Oryvi in screenshots, screen recordings and the recent apps list.
        // Test builds leave it off, so problems can be shown in a picture.
        if (!BuildConfig.DEBUG) window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge()
        // Coming back to a screen Android rebuilt isn't a new tap on the widget.
        if (savedInstanceState == null) asked = LogAsk.of(intent)
        setContent { OryviApp(model, unlocked, ::unlock, ::canLock, asked) { asked = null } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        LogAsk.of(intent)?.let { asked = it }
    }

    override fun onStart() {
        super.onStart()
        if (leftAt != 0L && SystemClock.elapsedRealtime() - leftAt > 60_000) unlocked = false
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) { leftAt = SystemClock.elapsedRealtime(); model.backUpIfPending() }
    }

    private fun canLock() =
        BiometricManager.from(this).canAuthenticate(BIOMETRIC_WEAK or DEVICE_CREDENTIAL) == BiometricManager.BIOMETRIC_SUCCESS

    /** Asks for fingerprint, face, or the phone's own PIN. */
    private fun unlock(done: () -> Unit) {
        val prompt = BiometricPrompt(this, ContextCompat.getMainExecutor(this), object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) { unlocked = true; done() }
        })
        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder().setTitle(tr("Unlock Oryvi"))
                .setAllowedAuthenticators(BIOMETRIC_WEAK or DEVICE_CREDENTIAL).build(),
        )
    }
}
