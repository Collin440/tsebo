package io.github.collin440.tsebo

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private const val MIN_PASSWORD_LENGTH = 8

/** A light check so obvious typos are caught before sending. Supabase does the real validation. */
private fun looksLikeEmail(value: String): Boolean {
    val text = value.trim()
    val at = text.indexOf('@')
    return at > 0 && text.indexOf('.', at) > at + 1 && text.last() != '.' && ' ' !in text
}

@Composable
fun SignUpScreen(
    onSignUp: suspend (email: String, password: String) -> AuthResult,
    onGoToSignIn: () -> Unit,
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    val longEnough = password.length >= MIN_PASSWORD_LENGTH
    val matches = password == confirm
    val canSubmit = looksLikeEmail(email) && longEnough && confirm.isNotEmpty() && matches && !busy

    fun submit() {
        if (!canSubmit) return
        focusManager.clearFocus()
        error = null
        notice = null
        busy = true
        scope.launch {
            val result = onSignUp(email, password)
            busy = false
            when (result) {
                AuthResult.Success ->
                    notice = "Account created. If nothing happens, check your email to confirm it, then sign in."
                is AuthResult.Failure -> error = result.message
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TseboColors.Background)
            .safeContentPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Text(
            "TSEBO",
            color = TseboColors.Text,
            fontSize = 22.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
        )
        Text(
            "research. discover. engineer.",
            color = TseboColors.Muted,
            fontSize = 14.sp,
            fontFamily = FontFamily.Monospace,
        )
        Spacer(Modifier.height(16.dp))
        SonaGrid(seed = editionSeed(6), rows = 2)
        Spacer(Modifier.height(24.dp))
        Text("create an account", color = TseboColors.Text, fontSize = 18.sp, fontFamily = FontFamily.Monospace)
        Spacer(Modifier.height(16.dp))

        TerminalField(
            label = "email",
            value = email,
            onValueChange = { email = it },
            enabled = !busy,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
        )
        Spacer(Modifier.height(16.dp))
        TerminalField(
            label = "password",
            value = password,
            onValueChange = { password = it },
            enabled = !busy,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailing = {
                Text(
                    text = if (showPassword) "hide" else "show",
                    color = TseboColors.Teal,
                    fontSize = 13.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier
                        .clickable(role = Role.Button) { showPassword = !showPassword }
                        .padding(start = 12.dp),
                )
            },
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "at least $MIN_PASSWORD_LENGTH characters",
            color = if (password.isEmpty() || longEnough) TseboColors.Muted else TseboColors.Error,
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
        )
        Spacer(Modifier.height(16.dp))
        TerminalField(
            label = "confirm password",
            value = confirm,
            onValueChange = { confirm = it },
            enabled = !busy,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
        )
        if (confirm.isNotEmpty() && !matches) {
            Spacer(Modifier.height(4.dp))
            Text(
                "! passwords do not match",
                color = TseboColors.Error,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
            )
        }

        error?.let {
            Spacer(Modifier.height(12.dp))
            Text("! $it", color = TseboColors.Error, fontSize = 13.sp, fontFamily = FontFamily.Monospace)
        }
        notice?.let {
            Spacer(Modifier.height(12.dp))
            Text(it, color = TseboColors.Teal, fontSize = 13.sp, fontFamily = FontFamily.Monospace)
        }

        Spacer(Modifier.height(24.dp))
        Text(
            text = if (busy) "creating account..." else "> create account",
            color = if (canSubmit || busy) TseboColors.Teal else TseboColors.Muted,
            fontSize = 16.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .clickable(enabled = canSubmit, role = Role.Button) { submit() }
                .padding(vertical = 8.dp),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "< back to sign in",
            color = if (busy) TseboColors.Muted else TseboColors.Purple,
            fontSize = 14.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .clickable(enabled = !busy, onClick = onGoToSignIn)
                .padding(vertical = 8.dp),
        )
    }
}