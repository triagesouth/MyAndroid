package com.myandroid.app.launcher.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import com.myandroid.app.engine.theme.IconShape
import com.myandroid.app.launcher.LauncherApp

/** Übersetzt die Symbol-Form aus dem Theme in eine echte Form. */
fun IconShape.toShape(): Shape = when (this) {
    IconShape.CIRCLE -> CircleShape
    IconShape.SQUIRCLE -> RoundedCornerShape(percent = 34)
    IconShape.ROUNDED -> RoundedCornerShape(percent = 23)
    IconShape.SQUARE -> RoundedCornerShape(percent = 10)
}

/** Ein App-Symbol in der Form des aktiven Themes. */
@Composable
fun AppIcon(app: LauncherApp, size: Dp, shape: IconShape, modifier: Modifier = Modifier) {
    Image(
        bitmap = app.icon,
        contentDescription = app.label,
        modifier = modifier
            .size(size)
            // Alte Symbole (nicht "adaptiv") haben ihre eigene Form – die lassen wir in Ruhe.
            .then(if (app.adaptiveIcon) Modifier.clip(shape.toShape()) else Modifier),
    )
}
