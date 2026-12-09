package com.example.farming

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val USERNAME_OK = Regex("^[a-z0-9_]{3,20}$")

@Composable
fun AuthScreen(vm: AuthViewModel) {
    var username by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var registerMode by rememberSaveable { mutableStateOf(false) }
    var showPassword by rememberSaveable { mutableStateOf(false) }

    val usernameValid = USERNAME_OK.matches(username)
    val passwordValid = password.length in 6..72
    val canSubmit = !vm.loading && (
            if (registerMode) usernameValid && passwordValid
            else username.isNotBlank() && password.isNotBlank()
            )

    val submit = {
        if (registerMode) vm.register(username, password) else vm.login(username, password)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFE8F5E9), Color(0xFFA5D6A7), Color(0xFF66BB6A))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("🌾", fontSize = 72.sp)
            Text(
                "Farming",
                style = MaterialTheme.typography.headlineLarge,
                color = Color(0xFF1B5E20)
            )
            Text(
                "Share your harvest. Grow your farm.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF2E7D32),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        if (!registerMode) {
                            Button(
                                onClick = { },
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 4.dp)
                            ) { Text("Log in") }
                            OutlinedButton(
                                onClick = {
                                    registerMode = true
                                    vm.clearError()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 4.dp)
                            ) { Text("Register") }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    registerMode = false
                                    vm.clearError()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 4.dp)
                            ) { Text("Log in") }
                            Button(
                                onClick = { },
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 4.dp)
                            ) { Text("Register") }
                        }
                    }

                    Text(
                        if (registerMode) "Create your account" else "Welcome back",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                    )

                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it.lowercase().trim() },
                        label = { Text("Username") },
                        leadingIcon = { Text("👤") },
                        singleLine = true,
                        isError = registerMode && username.isNotEmpty() && !usernameValid,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (registerMode) {
                        Text(
                            "3-20 characters: a-z, 0-9 and _",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (username.isEmpty() || usernameValid)
                                MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.error
                        )
                    }

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        leadingIcon = { Text("🔒") },
                        trailingIcon = {
                            TextButton(onClick = { showPassword = !showPassword }) {
                                Text(if (showPassword) "🙈" else "👁")
                            }
                        },
                        singleLine = true,
                        visualTransformation = if (showPassword) VisualTransformation.None
                        else PasswordVisualTransformation(),
                        isError = registerMode && password.isNotEmpty() && !passwordValid,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    )
                    if (registerMode) {
                        Text(
                            "At least 6 characters",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (password.isEmpty() || passwordValid)
                                MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.error
                        )
                    }

                    vm.error?.let {
                        Text(
                            "⚠ " + it,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }

                    Button(
                        onClick = { submit() },
                        enabled = canSubmit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp)
                            .height(50.dp)
                    ) {
                        if (vm.loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text(if (registerMode) "Create account" else "Log in")
                        }
                    }
                }
            }

            TextButton(
                onClick = { vm.continueAsVisitor() },
                modifier = Modifier.padding(top = 12.dp)
            ) {
                Text("👀 Continue as visitor", color = Color(0xFF1B5E20))
            }
        }
    }
}