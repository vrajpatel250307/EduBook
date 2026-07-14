package com.vraj.edubook.ui.auth

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.vraj.edubook.ui.components.EduPasswordField
import com.vraj.edubook.ui.components.EduPrimaryButton
import com.vraj.edubook.ui.components.EduTextField

@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    onNavigateToRegister: () -> Unit,
    onNavigateToForgotPassword: () -> Unit = {},
    viewModel: AuthViewModel = hiltViewModel()
) {
    val uiState by viewModel.loginState.collectAsState()

    var email    by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var emailError    by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }

    val passwordFocus = remember { FocusRequester() }

    val isLoading = uiState is AuthUiState.Loading
    val apiError  = (uiState as? AuthUiState.Error)?.message

    LaunchedEffect(uiState) {
        if (uiState is AuthUiState.Success) onLoginSuccess()
    }

    Surface(modifier = Modifier.fillMaxSize(), color = Color.White) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 28.dp),
            verticalArrangement = Arrangement.Center
        ) {
            // ── Header ────────────────────────────────────────────────────────
            Spacer(Modifier.height(48.dp))

            Text(
                text = "EduBook",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Learn Medicine & Engineering",
                fontSize = 14.sp,
                color = Color(0xFF9E9E9E)
            )

            Spacer(Modifier.height(48.dp))

            // ── Fields ────────────────────────────────────────────────────────
            EduTextField(
                value = email,
                onValueChange = {
                    email = it
                    emailError = null
                    viewModel.clearLoginError()
                },
                label = "Email",
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next,
                onImeAction = { passwordFocus.requestFocus() },
                isError = emailError != null,
                supportingText = emailError,
                enabled = !isLoading
            )

            Spacer(Modifier.height(12.dp))

            EduPasswordField(
                value = password,
                onValueChange = {
                    password = it
                    passwordError = null
                    viewModel.clearLoginError()
                },
                label = "Password",
                modifier = Modifier.focusRequester(passwordFocus),
                imeAction = ImeAction.Done,
                onImeAction = { submitLogin(email, password, viewModel) { e, p -> emailError = e; passwordError = p } },
                isError = passwordError != null,
                supportingText = passwordError,
                enabled = !isLoading
            )

            // ── Forgot password ───────────────────────────────────────────────
            Box(modifier = Modifier.fillMaxWidth()) {
                TextButton(
                    onClick = onNavigateToForgotPassword,
                    modifier = Modifier.align(Alignment.CenterEnd),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    Text("Forgot Password?", color = Color(0xFF757575), fontSize = 13.sp)
                }
            }

            Spacer(Modifier.height(8.dp))

            // ── Sign in button ────────────────────────────────────────────────
            EduPrimaryButton(
                text = "Sign In",
                onClick = {
                    submitLogin(email, password, viewModel) { e, p ->
                        emailError = e; passwordError = p
                    }
                },
                isLoading = isLoading
            )

            // ── API error ─────────────────────────────────────────────────────
            if (apiError != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = apiError,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(32.dp))

            // ── Register link ─────────────────────────────────────────────────
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = Color(0xFF9E9E9E))) {
                        append("Don't have an account? ")
                    }
                    withStyle(SpanStyle(color = Color.Black, fontWeight = FontWeight.SemiBold)) {
                        append("Register")
                    }
                },
                fontSize = 14.sp,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clickable(onClick = onNavigateToRegister),
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(32.dp))
        }
    }
}

private fun submitLogin(
    email: String,
    password: String,
    viewModel: AuthViewModel,
    setErrors: (String?, String?) -> Unit
) {
    val emailErr = when {
        email.isBlank()                          -> "Email is required"
        !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches() -> "Invalid email format"
        else                                     -> null
    }
    val passErr = if (password.isBlank()) "Password is required" else null

    setErrors(emailErr, passErr)
    if (emailErr == null && passErr == null) viewModel.login(email, password)
}
