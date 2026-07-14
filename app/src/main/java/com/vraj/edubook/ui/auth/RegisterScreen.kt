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
import com.vraj.edubook.ui.components.PasswordStrengthIndicator

@Composable
fun RegisterScreen(
    onRegisterSuccess: () -> Unit,
    onNavigateToLogin: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val uiState by viewModel.registerState.collectAsState()

    var name            by remember { mutableStateOf("") }
    var email           by remember { mutableStateOf("") }
    var password        by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    var nameError    by remember { mutableStateOf<String?>(null) }
    var emailError   by remember { mutableStateOf<String?>(null) }
    var passError    by remember { mutableStateOf<String?>(null) }
    var confirmError by remember { mutableStateOf<String?>(null) }

    val emailFocus   = remember { FocusRequester() }
    val passFocus    = remember { FocusRequester() }
    val confirmFocus = remember { FocusRequester() }

    val isLoading = uiState is AuthUiState.Loading
    val apiError  = (uiState as? AuthUiState.Error)?.message

    LaunchedEffect(uiState) {
        if (uiState is AuthUiState.Success) onRegisterSuccess()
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
            Spacer(Modifier.height(48.dp))

            // ── Header ────────────────────────────────────────────────────────
            Text("Create Account", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.Black)
            Spacer(Modifier.height(4.dp))
            Text("Join EduBook and start learning", fontSize = 14.sp, color = Color(0xFF9E9E9E))

            Spacer(Modifier.height(40.dp))

            // ── Name ──────────────────────────────────────────────────────────
            EduTextField(
                value = name,
                onValueChange = { name = it; nameError = null; viewModel.clearRegisterError() },
                label = "Full Name",
                imeAction = ImeAction.Next,
                onImeAction = { emailFocus.requestFocus() },
                isError = nameError != null,
                supportingText = nameError,
                enabled = !isLoading
            )

            Spacer(Modifier.height(12.dp))

            // ── Email ─────────────────────────────────────────────────────────
            EduTextField(
                value = email,
                onValueChange = { email = it; emailError = null; viewModel.clearRegisterError() },
                label = "Email",
                keyboardType = KeyboardType.Email,
                modifier = Modifier.focusRequester(emailFocus),
                imeAction = ImeAction.Next,
                onImeAction = { passFocus.requestFocus() },
                isError = emailError != null,
                supportingText = emailError,
                enabled = !isLoading
            )

            Spacer(Modifier.height(12.dp))

            // ── Password ──────────────────────────────────────────────────────
            EduPasswordField(
                value = password,
                onValueChange = { password = it; passError = null; confirmError = null; viewModel.clearRegisterError() },
                label = "Password",
                modifier = Modifier.focusRequester(passFocus),
                imeAction = ImeAction.Next,
                onImeAction = { confirmFocus.requestFocus() },
                isError = passError != null,
                supportingText = passError,
                enabled = !isLoading
            )

            if (password.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                PasswordStrengthIndicator(password = password, modifier = Modifier.padding(horizontal = 4.dp))
            }

            Spacer(Modifier.height(12.dp))

            // ── Confirm password ──────────────────────────────────────────────
            EduPasswordField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it; confirmError = null },
                label = "Confirm Password",
                modifier = Modifier.focusRequester(confirmFocus),
                imeAction = ImeAction.Done,
                onImeAction = {
                    submitRegister(name, email, password, confirmPassword, viewModel) { n, e, p, c ->
                        nameError = n; emailError = e; passError = p; confirmError = c
                    }
                },
                isError = confirmError != null,
                supportingText = confirmError,
                enabled = !isLoading
            )

            Spacer(Modifier.height(24.dp))

            // ── Submit ────────────────────────────────────────────────────────
            EduPrimaryButton(
                text = "Create Account",
                onClick = {
                    submitRegister(name, email, password, confirmPassword, viewModel) { n, e, p, c ->
                        nameError = n; emailError = e; passError = p; confirmError = c
                    }
                },
                isLoading = isLoading
            )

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

            // ── Sign in link ──────────────────────────────────────────────────
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = Color(0xFF9E9E9E))) { append("Already have an account? ") }
                    withStyle(SpanStyle(color = Color.Black, fontWeight = FontWeight.SemiBold)) { append("Sign In") }
                },
                fontSize = 14.sp,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clickable(onClick = onNavigateToLogin),
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(32.dp))
        }
    }
}

private fun submitRegister(
    name: String,
    email: String,
    password: String,
    confirm: String,
    viewModel: AuthViewModel,
    setErrors: (String?, String?, String?, String?) -> Unit
) {
    val trimmedName  = name.trim()
    val trimmedEmail = email.trim()

    val nameErr = if (trimmedName.isBlank()) "Name is required" else null
    val emailErr = when {
        trimmedEmail.isBlank() -> "Email is required"
        !android.util.Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches() -> "Invalid email format"
        else -> null
    }
    val passErr = when {
        password.isBlank()   -> "Password is required"
        password.length < 8  -> "Password must be at least 8 characters"
        else                 -> null
    }
    val confirmErr = when {
        confirm.isBlank()       -> "Please confirm your password"
        confirm != password     -> "Passwords do not match"
        else                    -> null
    }

    setErrors(nameErr, emailErr, passErr, confirmErr)
    if (listOf(nameErr, emailErr, passErr, confirmErr).all { it == null }) {
        viewModel.register(trimmedName, trimmedEmail, password)
    }
}
