package com.vraj.edubook.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val FieldShape = RoundedCornerShape(8.dp)

private val EduFieldColors
    @Composable get() = OutlinedTextFieldDefaults.colors(
        focusedBorderColor   = Color.Black,
        unfocusedBorderColor = Color(0xFFBDBDBD),
        focusedLabelColor    = Color.Black,
        unfocusedLabelColor  = Color(0xFF9E9E9E),
        cursorColor          = Color.Black,
        focusedTextColor     = Color.Black,
        unfocusedTextColor   = Color.Black
    )

@Composable
fun EduTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: () -> Unit = {},
    isError: Boolean = false,
    supportingText: String? = null,
    enabled: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = modifier.fillMaxWidth(),
        shape = FieldShape,
        colors = EduFieldColors,
        singleLine = true,
        enabled = enabled,
        isError = isError,
        supportingText = if (isError && supportingText != null) {
            { Text(supportingText, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
        } else null,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        keyboardActions = KeyboardActions(
            onNext = { onImeAction() },
            onDone = { onImeAction() }
        )
    )
}

@Composable
fun EduPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    imeAction: ImeAction = ImeAction.Done,
    onImeAction: () -> Unit = {},
    isError: Boolean = false,
    supportingText: String? = null,
    enabled: Boolean = true
) {
    var visible by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = modifier.fillMaxWidth(),
        shape = FieldShape,
        colors = EduFieldColors,
        singleLine = true,
        enabled = enabled,
        isError = isError,
        supportingText = if (isError && supportingText != null) {
            { Text(supportingText, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
        } else null,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    imageVector = if (visible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                    contentDescription = if (visible) "Hide password" else "Show password",
                    tint = Color(0xFF9E9E9E)
                )
            }
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = imeAction
        ),
        keyboardActions = KeyboardActions(
            onNext = { onImeAction() },
            onDone = { onImeAction() }
        )
    )
}

@Composable
fun EduPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        enabled = enabled && !isLoading,
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor         = Color.Black,
            contentColor           = Color.White,
            disabledContainerColor = Color(0xFF9E9E9E),
            disabledContentColor   = Color.White
        )
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = Color.White
            )
        } else {
            Text(text, fontSize = 16.sp)
        }
    }
}

/** Password strength indicator bar — shown below the password field on register. */
@Composable
fun PasswordStrengthIndicator(password: String, modifier: Modifier = Modifier) {
    val strength = when {
        password.length < 6 -> 0
        password.length < 8 -> 1
        password.length >= 8 &&
                password.any { it.isDigit() } &&
                password.any { it.isUpperCase() } -> 3
        else -> 2
    }
    val (label, color) = when (strength) {
        0    -> "" to Color.Transparent
        1    -> "Weak" to Color(0xFFE53935)
        2    -> "Medium" to Color(0xFFF57C00)
        else -> "Strong" to Color(0xFF2E7D32)
    }

    if (password.isEmpty()) return

    Column(modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            repeat(3) { i ->
                val filled = i < strength
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .border(
                            width = 0.dp,
                            color = Color.Transparent,
                            shape = RoundedCornerShape(2.dp)
                        )
                ) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(2.dp),
                        color = if (filled) color else Color(0xFFE0E0E0)
                    ) {}
                }
            }
        }
        if (label.isNotEmpty()) {
            Spacer(Modifier.height(2.dp))
            Text(label, color = color, fontSize = 11.sp)
        }
    }
}
