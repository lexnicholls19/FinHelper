package com.lexnicholls.finhelper

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lexnicholls.finhelper.theme.*
import com.lexnicholls.finhelper.ui.navigation.MainScreen
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, SupabaseExperimental::class)
@Composable
fun App() {
    MaterialTheme(colorScheme = OledColorScheme) {
        val sessionStatus by Backend.sessionStatus.collectAsState(initial = SessionStatus.NotAuthenticated(false))
        val scope = rememberCoroutineScope()

        val isAuthenticated = sessionStatus is SessionStatus.Authenticated
        val userEmail = Backend.currentUserEmail()

<<<<<<< Updated upstream
=======
        LaunchedEffect(sessionStatus) {
            if (sessionStatus is SessionStatus.Authenticated) {
                Backend.syncUserProfileAndHouseholdAsync()
            }
        }

>>>>>>> Stashed changes
        Scaffold(
            containerColor = OLED_BG,
            modifier = Modifier.statusBarsPadding()
        ) { innerPad ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(OLED_BG)
                    .padding(top = (innerPad.calculateTopPadding() / 2).coerceAtMost(4.dp))
            ) {
                if (!isAuthenticated) {
                    LoginScreen(onGoogleLogin = { scope.launch { Backend.signInWithGoogle() } })
                } else {
                    MainScreen(userEmail = userEmail ?: "Usuario")
                }
            }
        }
    }
}

@Composable
fun LoginScreen(onGoogleLogin: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Bienvenido a FinHelper",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = OLED_TEXT_PRIMARY
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Finanzas personales compartidas en tiempo real",
            style = MaterialTheme.typography.bodyMedium,
            color = OLED_TEXT_MUTED
        )
        Spacer(modifier = Modifier.height(32.dp))
        Button(
            onClick = onGoogleLogin,
            colors = ButtonDefaults.buttonColors(containerColor = OLED_GREEN, contentColor = OLED_BG),
            modifier = Modifier.fillMaxWidth(0.8f)
        ) {
            Text("Iniciar sesión con Google", fontWeight = FontWeight.Bold)
        }
    }
}
