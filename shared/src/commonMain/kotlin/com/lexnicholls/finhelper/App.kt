package com.lexnicholls.finhelper

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.lexnicholls.finhelper.theme.*
import com.lexnicholls.finhelper.ui.navigation.MainScreen
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, SupabaseExperimental::class)
@Composable
fun App() {
    ResponsiveAppWrapper {
        MaterialTheme(colorScheme = OledColorScheme) {
            val sessionStatus by Backend.sessionStatus.collectAsState(initial = SessionStatus.NotAuthenticated(false))
            val scope = rememberCoroutineScope()

        val isAuthenticated = sessionStatus is SessionStatus.Authenticated
        val userEmail = Backend.currentUserEmail()

        LaunchedEffect(sessionStatus) {
            if (sessionStatus is SessionStatus.Authenticated) {
                Backend.syncUserProfileAndHousehold()
                Backend.refreshAllData()
            }
        }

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
                    LoginScreen(
                        onGoogleLogin = { scope.launch { Backend.signInWithGoogle() } },
                        onEmailLogin = { email, pass, onError ->
                            scope.launch {
                                try {
                                    Backend.signInWithEmail(email, pass)
                                } catch (e: Exception) {
                                    onError(e.message ?: "Error al iniciar sesión")
                                }
                            }
                        },
                        onEmailSignUp = { email, pass, onError ->
                            scope.launch {
                                try {
                                    Backend.signUpWithEmail(email, pass)
                                } catch (e: Exception) {
                                    onError(e.message ?: "Error al registrarse")
                                }
                            }
                        }
                    )
                } else {
                    MainScreen(userEmail = userEmail ?: "Usuario")
                }
            }
        }
    }
}

}


@Composable
fun LoginScreen(
    onGoogleLogin: () -> Unit,
    onEmailLogin: (String, String, (String) -> Unit) -> Unit,
    onEmailSignUp: (String, String, (String) -> Unit) -> Unit
) {
    var isSignUp by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OLED_BG)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Bienvenido a FinHelper",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = OLED_TEXT_PRIMARY
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Finanzas personales compartidas en tiempo real",
                style = MaterialTheme.typography.bodyMedium,
                color = OLED_TEXT_MUTED
            )

            Spacer(modifier = Modifier.height(28.dp))

            // Selector Tab
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(OLED_SURFACE, shape = RoundedCornerShape(8.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Surface(
                    onClick = {
                        isSignUp = false
                        errorMessage = null
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(6.dp),
                    color = if (!isSignUp) OLED_INPUT_BG else Color.Transparent
                ) {
                    Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Iniciar Sesión",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (!isSignUp) FontWeight.Bold else FontWeight.Normal,
                            color = if (!isSignUp) OLED_TEXT_PRIMARY else OLED_TEXT_MUTED
                        )
                    }
                }
                Surface(
                    onClick = {
                        isSignUp = true
                        errorMessage = null
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(6.dp),
                    color = if (isSignUp) OLED_INPUT_BG else Color.Transparent
                ) {
                    Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Registrarse",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSignUp) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSignUp) OLED_TEXT_PRIMARY else OLED_TEXT_MUTED
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            OutlinedTextField(
                value = email,
                onValueChange = {
                    email = it
                    errorMessage = null
                },
                label = { Text("Correo electrónico", color = OLED_TEXT_MUTED) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = OLED_INPUT_BG,
                    unfocusedContainerColor = OLED_INPUT_BG,
                    focusedBorderColor = OLED_GREEN,
                    unfocusedBorderColor = OLED_BORDER,
                    focusedTextColor = OLED_TEXT_PRIMARY,
                    unfocusedTextColor = OLED_TEXT_PRIMARY
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    errorMessage = null
                },
                label = { Text("Contraseña", color = OLED_TEXT_MUTED) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = OLED_INPUT_BG,
                    unfocusedContainerColor = OLED_INPUT_BG,
                    focusedBorderColor = OLED_GREEN,
                    unfocusedBorderColor = OLED_BORDER,
                    focusedTextColor = OLED_TEXT_PRIMARY,
                    unfocusedTextColor = OLED_TEXT_PRIMARY
                ),
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = errorMessage!!,
                    color = OLED_RED,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = {
                    if (email.isBlank() || password.isBlank()) {
                        errorMessage = "Por favor completa todos los campos"
                        return@Button
                    }
                    if (isSignUp) {
                        onEmailSignUp(email.trim(), password.trim()) { err -> errorMessage = err }
                    } else {
                        onEmailLogin(email.trim(), password.trim()) { err -> errorMessage = err }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = OLED_GREEN, contentColor = OLED_BG),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(
                    text = if (isSignUp) "Crear cuenta" else "Iniciar sesión",
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = OLED_BORDER)
                Text(
                    text = "  o  ",
                    color = OLED_TEXT_MUTED,
                    style = MaterialTheme.typography.bodySmall
                )
                HorizontalDivider(modifier = Modifier.weight(1f), color = OLED_BORDER)
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedButton(
                onClick = onGoogleLogin,
                border = BorderStroke(1.dp, OLED_BORDER),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = OLED_TEXT_PRIMARY),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Continuar con Google", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
