package com.myandroid.app.launcher.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalViewConfiguration
import com.myandroid.app.launcher.LauncherApp

/**
 * Woher eine gezogene App kommt. Ziehen wirkt nur im selben Bereich:
 * auf dem Startbildschirm nur auf Startbildschirm-Ziele, in der App-Liste nur auf App-Listen-Ziele.
 */
enum class DragSource(val prefix: String) { HOME("home:"), DRAWER("drawer:") }

/**
 * Wo genau auf dem Ziel losgelassen wurde:
 * Mitte = Ordner bilden / hinein, linker oder rechter Rand = davor / dahinter einsortieren.
 */
enum class DropZone { BEFORE, CENTER, AFTER }

/** Ergebnis beim Loslassen: welche App, woher, worauf und wo darauf sie fallen gelassen wurde. */
data class DropResult(val app: LauncherApp, val source: DragSource, val targetId: String?, val zone: DropZone)

/** Namen für Ziele, auf die man Apps fallen lassen kann. */
object DropTargets {
    const val DOCK = "home:dock"
    fun app(source: DragSource, key: String) = "${source.prefix}app:$key"
    fun folder(source: DragSource, id: String) = "${source.prefix}folder:$id"
}

/**
 * Merkt sich, was gerade gezogen wird und wo der Finger ist.
 * Ziele (Apps, Ordner, Dock) melden hier ihre Position an.
 */
class DragState {
    var app by mutableStateOf<LauncherApp?>(null)
        private set
    var source by mutableStateOf(DragSource.HOME)
        private set
    /** Fingerposition auf dem Bildschirm. */
    var position by mutableStateOf(Offset.Zero)
        private set

    private val targets = mutableMapOf<String, Rect>()

    /** Das Ziel unter dem Finger – nur im selben Bereich und nicht die gezogene App selbst. */
    val hoverTarget: String? by derivedStateOf {
        val dragged = app ?: return@derivedStateOf null
        val self = DropTargets.app(source, dragged.key)
        targets.entries.firstOrNull { (id, bounds) ->
            id.startsWith(source.prefix) && id != self && bounds.contains(position)
        }?.key
    }

    /** Mitte oder Rand des Ziels unter dem Finger. */
    val hoverZone: DropZone by derivedStateOf {
        val bounds = hoverTarget?.let { targets[it] } ?: return@derivedStateOf DropZone.CENTER
        val fraction = (position.x - bounds.left) / bounds.width
        when {
            fraction < 0.28f -> DropZone.BEFORE
            fraction > 0.72f -> DropZone.AFTER
            else -> DropZone.CENTER
        }
    }

    fun register(id: String, bounds: Rect) { targets[id] = bounds }
    fun unregister(id: String) { targets.remove(id) }

    fun start(app: LauncherApp, source: DragSource, at: Offset) {
        this.app = app
        this.source = source
        position = at
    }

    fun moveBy(delta: Offset) { position += delta }

    /** Loslassen: gibt zurück, worauf die App gefallen ist, und beendet das Ziehen. */
    fun end(): DropResult? {
        val dragged = app ?: return null
        val result = DropResult(dragged, source, hoverTarget, hoverZone)
        app = null
        return result
    }

    fun cancel() { app = null }
}

/**
 * Merkt sich, ob die App gerade lange gedrückt wurde. Dann soll das Loslassen
 * die App NICHT öffnen (nur ein kurzer Tipp öffnet sie).
 */
class LongPressGuard {
    internal var fired = false

    /** true = es war ein langes Drücken → diesen "Klick" ignorieren. */
    fun consume(): Boolean = fired.also { fired = false }
}

@Composable
fun rememberLongPressGuard(): LongPressGuard = remember { LongPressGuard() }

/** Wird größer, wenn gerade eine App darüber gezogen wird. */
@Composable
fun hoverScale(drag: DragState, targetId: String, allowReorder: Boolean = true): Float {
    val target = when {
        drag.hoverTarget != targetId -> 1f
        !allowReorder || drag.hoverZone == DropZone.CENTER -> 1.18f // Ordner bilden
        else -> 0.88f // Platz machen zum Einsortieren
    }
    val scale by animateFloatAsState(target, label = "hover")
    return scale
}

/**
 * Macht ein App-Symbol "ziehbar":
 * - Gedrückt halten → [onLongPress] (zeigt das Menü)
 * - Danach den Finger bewegen → [onDragStarted] (Menü zu) und die App hängt am Finger
 * - Loslassen → [onDrop]
 */
@Composable
fun Modifier.draggableApp(
    app: LauncherApp,
    source: DragSource,
    drag: DragState,
    guard: LongPressGuard,
    onLongPress: () -> Unit,
    onDragStarted: () -> Unit,
    onDrop: (DropResult) -> Unit,
): Modifier {
    val origin = remember { mutableStateOf(Offset.Zero) }
    val touchSlop = LocalViewConfiguration.current.touchSlop
    // Immer die neuesten Funktionen benutzen, auch wenn sich der Bildschirm neu aufbaut.
    val currentOnLongPress by rememberUpdatedState(onLongPress)
    val currentOnDragStarted by rememberUpdatedState(onDragStarted)
    val currentOnDrop by rememberUpdatedState(onDrop)
    val currentApp by rememberUpdatedState(app)

    return this
        .onGloballyPositioned { origin.value = it.positionInRoot() }
        // Jede neue Berührung beginnt "frisch".
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                guard.fired = false
            }
        }
        .pointerInput(app.key, source) {
            var pressPoint = Offset.Zero
            var moved = Offset.Zero
            var dragging = false
            detectDragGesturesAfterLongPress(
                onDragStart = { local ->
                    pressPoint = local
                    moved = Offset.Zero
                    dragging = false
                    guard.fired = true
                    currentOnLongPress()
                },
                onDrag = { change, amount ->
                    change.consume()
                    moved += amount
                    if (!dragging && moved.getDistance() > touchSlop) {
                        dragging = true
                        currentOnDragStarted()
                        drag.start(currentApp, source, origin.value + pressPoint + moved)
                    } else if (dragging) {
                        drag.moveBy(amount)
                    }
                },
                onDragEnd = { if (dragging) drag.end()?.let(currentOnDrop) },
                onDragCancel = { if (dragging) drag.cancel() },
            )
        }
}

/** Meldet diese Fläche als Ziel zum Fallenlassen an (z. B. eine App oder ein Ordner). */
@Composable
fun Modifier.dropTarget(id: String, drag: DragState): Modifier {
    DisposableEffect(id) {
        onDispose { drag.unregister(id) }
    }
    return onGloballyPositioned { drag.register(id, it.boundsInRoot()) }
}
