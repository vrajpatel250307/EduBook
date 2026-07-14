package com.vraj.edubook.ui.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.vraj.edubook.ui.components.EduPrimaryButton
import com.vraj.edubook.ui.components.EduTextField

@Composable
fun ForgotPasswordScreen(
    onBack: () -> Unit,
    onResetSuccess: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val state by viewModel.forgotState.collectAsState()

    Surface(modifier = Modifier.fillMaxSize(), color = Color.White) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 28.dp)
        ) {
            Spacer(Modifier.height(16.dp))
            IconButton(onClick = {
                viewModel.resetForgotState()
                onBack()
            }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.Black
                )
            }

            Spacer(Modifier.height(16.dp))

            AnimatedContent(
                targetState = state.step,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "forgot_step"
            ) { step ->
                when (step) {
                    ForgotStep.EMAIL -> EmailStep(
                        isLoading = state.isLoading,
                        error = state.error,
                        onSend = { email -> viewModel.sendForgotPasswordOtp(email) }
                    )
                    ForgotStep.EMAIL_SENT -> EmailSentStep(
                        onBackToLogin = {
                            viewModel.resetForgotState()
                            onResetSuccess()
                        }
                    )
                }
            }
        }
    }
}

// ── Step 1: Enter email ───────────────────────────────────────────────────────

@Composable
private fun EmailStep(
    isLoading: Boolean,
    error: String?,
    onSend: (String) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var emailError by remember { mutableStateOf<String?>(null) }

    Column {
        Text("Forgot Password?", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.Black)
        Spacer(Modifier.height(6.dp))
        Text(
            "Enter your email and we'll send you a reset link.",
            fontSize = 14.sp, color = Color(0xFF9E9E9E), lineHeight = 20.sp
        )

        Spacer(Modifier.height(36.dp))

        EduTextField(
            value = email,
            onValueChange = { email = it; emailError = null },
            label = "Email",
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Done,
            onImeAction = { validateAndSend(email, onSend) { emailError = it } },
            isError = emailError != null,
            supportingText = emailError,
            enabled = !isLoading
        )

        Spacer(Modifier.height(24.dp))

        EduPrimaryButton(
            text = "Send Reset Email",
            onClick = { validateAndSend(email, onSend) { emailError = it } },
            isLoading = isLoading
        )

        if (error != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                error,
                color = MaterialTheme.colorScheme.error,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun validateAndSend(email: String, onSend: (String) -> Unit, setError: (String?) -> Unit) {
    when {
        email.isBlank() -> setError("Email is required")
        !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches() -> setError("Invalid email format")
        else -> { setError(null); onSend(email) }
    }
}

// ── Step 2: Confirmation ──────────────────────────────────────────────────────

@Composable
private fun EmailSentStep(onBackToLogin: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Spacer(Modifier.height(24.dp))
        Icon(
            Icons.Default.MarkEmailRead,
            contentDescription = null,
            modifier = Modifier.size(72.dp),
            tint = Color.Black
        )
        Spacer(Modifier.height(24.dp))
        Text("Check Your Email", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.Black)
        Spacer(Modifier.height(10.dp))
        Text(
            "We've sent a password reset link to your email address. " +
            "Click the link in the email to set a new password, then sign in again.",
            fontSize = 14.sp,
            color = Color(0xFF9E9E9E),
            lineHeight = 22.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(36.dp))
        EduPrimaryButton(text = "Back to Sign In", onClick = onBackToLogin)
    }
}
