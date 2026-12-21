package io.github.collin440.tsebo

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private data class Choice(val key: String, val label: String)

private val Roles = listOf(
    Choice("student", "student"),
    Choice("developer", "developer"),
    Choice("engineer", "engineer"),
    Choice("researcher", "researcher"),
    Choice("professor", "professor (self-declared)"),
)

private val Lenses = listOf(
    Choice("student", "student"),
    Choice("builder", "builder"),
    Choice("engineer", "engineer"),
    Choice("research", "research"),
)

/** The lens that usually fits a role. The person can still choose any lens. */
private fun defaultLens(role: String): String = when (role) {
    "developer" -> "builder"
    "researcher", "professor" -> "research"
    else -> role
}

@Composable
fun OnboardingScreen(
    hubs: List<HubSummary>,
    onSave: suspend (role: String, lens: String, interests: List<String>) -> String?,
    onSignOut: () -> Unit,
) {
    var role by remember { mutableStateOf<String?>(null) }
    var lens by remember { mutableStateOf<String?>(null) }
    var lensChosen by remember { mutableStateOf(false) }
    var interests by remember { mutableStateOf<List<String>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val canSave = role != null && lens != null && !busy

    fun save() {
        val chosenRole = role ?: return
        val chosenLens = lens ?: return
        if (busy) return
        error = null
        busy = true
        scope.launch {
            val message = onSave(chosenRole, chosenLens, interests)
            busy = false
            if (message != null) error = message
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
        Text("set up your lens", color = TseboColors.Text, fontSize = 18.sp, fontFamily = FontFamily.Monospace)

        Spacer(Modifier.height(20.dp))
        SectionLabel("who are you")
        Roles.forEach { choice ->
            OptionRow(
                label = choice.label,
                selected = role == choice.key,
                multi = false,
                enabled = !busy,
            ) {
                role = choice.key
                if (!lensChosen) lens = defaultLens(choice.key)
            }
        }

        Spacer(Modifier.height(20.dp))
        SectionLabel("what do you read (optional)")
        if (hubs.isEmpty()) {
            Text(
                "hubs are not available right now. You can choose interests later.",
                color = TseboColors.Muted,
                fontSize = 13.sp,
                fontFamily = FontFamily.Monospace,
            )
        }
        hubs.forEach { hub ->
            OptionRow(
                label = hub.title,
                selected = hub.id in interests,
                multi = true,
                enabled = !busy,
            ) {
                interests = if (hub.id in interests) interests - hub.id else interests + hub.id
            }
        }

        Spacer(Modifier.height(20.dp))
        SectionLabel("your lens")
        Lenses.forEach { choice ->
            OptionRow(
                label = choice.label,
                selected = lens == choice.key,
                multi = false,
                enabled = !busy,
            ) {
                lens = choice.key
                lensChosen = true
            }
        }

        error?.let {
            Spacer(Modifier.height(12.dp))
            Text("! $it", color = TseboColors.Error, fontSize = 13.sp, fontFamily = FontFamily.Monospace)
        }

        Spacer(Modifier.height(24.dp))
        Text(
            text = if (busy) "saving..." else "> save and continue",
            color = if (canSave || busy) TseboColors.Teal else TseboColors.Muted,
            fontSize = 16.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .clickable(enabled = canSave, role = Role.Button) { save() }
                .padding(vertical = 8.dp),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "> sign out",
            color = if (busy) TseboColors.Muted else TseboColors.Purple,
            fontSize = 14.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .clickable(enabled = !busy, onClick = onSignOut)
                .padding(vertical = 8.dp),
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, color = TseboColors.Muted, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
    Spacer(Modifier.height(4.dp))
}

@Composable
private fun OptionRow(
    label: String,
    selected: Boolean,
    multi: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val mark = if (multi) {
        if (selected) "[x]" else "[ ]"
    } else {
        if (selected) "(x)" else "( )"
    }
    val semantics = if (multi) {
        Modifier.toggleable(value = selected, enabled = enabled, role = Role.Checkbox, onValueChange = { onClick() })
    } else {
        Modifier.selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(semantics)
            .padding(vertical = 8.dp),
    ) {
        Text(
            mark,
            color = if (selected) TseboColors.Teal else TseboColors.Muted,
            fontSize = 15.sp,
            fontFamily = FontFamily.Monospace,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            label,
            color = if (selected) TseboColors.Text else TseboColors.Muted,
            fontSize = 15.sp,
            fontFamily = FontFamily.Monospace,
        )
    }
}