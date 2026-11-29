package com.myandroid.app.launcher.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.myandroid.app.ui.theme.opaqueSurfaceColor

/** Ein Eintrag im Menü, das beim Gedrückthalten einer App erscheint. */
data class AppMenuAction(val label: String, val onClick: () -> Unit)

/** Steuert das Menü: öffnen (mit kurzer Vibration) und schließen (z. B. wenn man zu ziehen beginnt). */
class MenuControl(val open: () -> Unit, val close: () -> Unit)

/**
 * Hüllt ein App-Symbol ein und zeigt beim Gedrückthalten ein Menü.
 * [content] bekommt ein [MenuControl], um das Menü zu öffnen oder zu schließen.
 */
@Composable
fun AppWithMenu(
    actions: List<AppMenuAction>,
    modifier: Modifier = Modifier,
    content: @Composable (menu: MenuControl) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val hapticsOn = LocalHaptics.current
    val control = remember(hapticsOn) {
        MenuControl(
            open = {
                if (hapticsOn) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                open = true
            },
            close = { open = false },
        )
    }

    Box(modifier) {
        content(control)
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            shape = MaterialTheme.shapes.medium,
            // Immer voll deckend, auch bei durchsichtigen Themes wie Glas.
            containerColor = opaqueSurfaceColor(),
            shadowElevation = 8.dp,
        ) {
            actions.forEach { action ->
                DropdownMenuItem(
                    text = { Text(action.label, color = MaterialTheme.colorScheme.onSurface) },
                    onClick = {
                        open = false
                        action.onClick()
                    },
                )
            }
        }
    }
}
