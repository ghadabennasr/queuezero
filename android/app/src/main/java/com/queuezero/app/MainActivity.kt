package com.queuezero.app

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.queuezero.app.notifications.AlertWorker
import com.queuezero.app.notifications.PhoneNotifications
import com.queuezero.app.ui.navigation.AuthNavHost
import com.queuezero.app.ui.navigation.MainNavHost
import com.queuezero.app.ui.theme.QueueZeroTheme
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    // No action needed on the result: if the user refuses, calls to the backend simply fail
    // and the screens show their normal "can't reach the server" error with a retry button.
    private val localNetworkPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    /** The office of a tapped notification, until its page is open. */
    private var officeToOpen by mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestLocalNetworkPermissionIfNeeded()
        // After a rotation the page is already open.
        if (savedInstanceState == null) officeToOpen = intent.officeId()
        checkAlertsWhileVisible()
        val repository = (application as QueueZeroApp).container.authRepository
        setContent {
            QueueZeroTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    // null = still reading the stored token, true = logged in, false = logged out
                    val loggedIn by repository.isLoggedIn
                        .collectAsStateWithLifecycle<Boolean?>(initialValue = null)
                    val contentModifier = Modifier.padding(innerPadding)
                    when (loggedIn) {
                        null -> Box(
                            modifier = contentModifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) { CircularProgressIndicator() }
                        true -> MainNavHost(
                            officeToOpen = officeToOpen,
                            onOfficeOpened = { officeToOpen = null },
                            modifier = contentModifier
                        )
                        false -> AuthNavHost(modifier = contentModifier)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        officeToOpen = intent.officeId()
    }

    private fun Intent.officeId(): Long? =
        getLongExtra(PhoneNotifications.EXTRA_LOCATION_ID, 0).takeIf { it > 0 }

    /** Every 20 seconds while the app is on screen. AlertWorker takes over when it is not. */
    private fun checkAlertsWhileVisible() {
        val container = (application as QueueZeroApp).container
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                container.authRepository.isLoggedIn.distinctUntilChanged().collectLatest { loggedIn ->
                    if (!loggedIn) {
                        AlertWorker.stop(this@MainActivity)
                        container.phoneNotifications.removeAll()
                        return@collectLatest
                    }
                    AlertWorker.start(this@MainActivity)
                    while (true) {
                        container.alertChecker.check()
                        delay(20.seconds)
                    }
                }
            }
        }
    }

    private fun requestLocalNetworkPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < 37) return
        val permission = "android.permission.ACCESS_LOCAL_NETWORK"
        if (checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
            localNetworkPermission.launch(permission)
        }
    }
}
