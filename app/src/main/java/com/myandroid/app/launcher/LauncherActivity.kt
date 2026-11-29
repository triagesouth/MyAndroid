package com.myandroid.app.launcher

import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.BitmapFactory
import android.graphics.Color
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Process
import android.os.UserManager
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.myandroid.app.MainActivity
import com.myandroid.app.MyAndroidApplication
import com.myandroid.app.R
import com.myandroid.app.data.settings.AppOpenAnimation
import com.myandroid.app.data.settings.AppSettings
import com.myandroid.app.data.settings.DoubleTapAction
import com.myandroid.app.data.settings.IconAnimation
import com.myandroid.app.data.settings.ThemeMode
import com.myandroid.app.data.themes.resolveTheme
import com.myandroid.app.launcher.controlcenter.ControlCenter
import com.myandroid.app.launcher.controlcenter.SystemControls
import com.myandroid.app.launcher.notifications.NotificationHub
import com.myandroid.app.launcher.ui.AppDrawer
import com.myandroid.app.launcher.ui.AppIcon
import com.myandroid.app.launcher.ui.DragSource
import com.myandroid.app.launcher.ui.DragState
import com.myandroid.app.launcher.ui.DropResult
import com.myandroid.app.launcher.ui.DropTargets
import com.myandroid.app.launcher.ui.DropZone
import com.myandroid.app.launcher.ui.EditAppDialog
import com.myandroid.app.launcher.ui.FolderNameDialog
import com.myandroid.app.launcher.ui.FolderOverlay
import com.myandroid.app.launcher.ui.FolderPickerDialog
import com.myandroid.app.launcher.ui.FolderScope
import com.myandroid.app.launcher.ui.HomeEntry
import com.myandroid.app.launcher.ui.HomeScreen
import com.myandroid.app.launcher.ui.HomeWidgets
import com.myandroid.app.launcher.ui.LauncherActions
import com.myandroid.app.launcher.ui.LocalBadges
import com.myandroid.app.launcher.ui.LocalDrawerColumns
import com.myandroid.app.launcher.ui.LocalHaptics
import com.myandroid.app.launcher.ui.LocalHomeColumns
import com.myandroid.app.launcher.ui.LocalIconAnimation
import com.myandroid.app.launcher.ui.LocalIconSize
import com.myandroid.app.launcher.ui.LocalIconStyle
import com.myandroid.app.launcher.ui.LocalLabelShadow
import com.myandroid.app.launcher.ui.LocalShinePhase
import com.myandroid.app.launcher.ui.LocalShowLabels
import com.myandroid.app.launcher.ui.LocalShowPageDots
import com.myandroid.app.launcher.ui.LocalShowSearchPill
import com.myandroid.app.launcher.ui.RecentsOverlay
import com.myandroid.app.launcher.ui.WallpaperGallery
import com.myandroid.app.ui.theme.MyAndroidTheme
import com.myandroid.app.ui.theme.themedTween
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

/** Welcher Namens-Dialog gerade offen ist. */
private sealed interface NameDialog {
    /** Neuer Ordner aus dem Menü ("In Ordner verschieben" → "Neuer Ordner"). */
    data class NewFolder(val app: LauncherApp, val scope: FolderScope) : NameDialog
    data class Rename(val folder: HomeEntry.Folder) : NameDialog
    /** Gerade per Ziehen entstanden: Name vergeben (Abbrechen behält den Standardnamen). */
    data class NameNewFolder(val folderId: String, val scope: FolderScope, val currentName: String) : NameDialog
}

/** Für welche App (und welchen Bereich) gerade die Ordner-Auswahl offen ist. */
private data class FolderPicker(val app: LauncherApp, val scope: FolderScope)

/**
 * Unser Startbildschirm. Android zeigt ihn, wenn du die Home-Taste drückst –
 * aber nur, wenn du MyAndroid als Startbildschirm ausgewählt hast.
 */
/** Paketname von Samsungs "Sicherer Ordner". */
private const val SECURE_FOLDER_PACKAGE = "com.samsung.knox.securefolder"

/** Feste ID des Ordners "Sicherer Ordner" auf dem Startbildschirm. */
private const val SECURE_FOLDER_ID = "__securefolder__"

class LauncherActivity : ComponentActivity() {

    // Was gerade offen ist. Die Home-Taste schließt alles (siehe onNewIntent).
    private var drawerOpen by mutableStateOf(false)
    private var openFolderId by mutableStateOf<String?>(null)
    private var folderPicker by mutableStateOf<FolderPicker?>(null)
    private var nameDialog by mutableStateOf<NameDialog?>(null)
    private var controlCenterOpen by mutableStateOf(false)

    /** App, deren Name/Symbol gerade bearbeitet wird. */
    private var editingApp by mutableStateOf<LauncherApp?>(null)

    /** Soll das Wischen vom oberen Rand unser Control Center öffnen? (aus den Einstellungen) */
    private var replaceShade = true
    private var statusBarVisible = true
    private var lastHideAt = 0L

    /** Hintergrund-Galerie offen? */
    private var galleryOpen by mutableStateOf(false)

    /** "Zuletzt benutzt"-Ansicht offen? */
    private var recentsOpen by mutableStateOf(false)

    /** Privater Ordner in dieser Sitzung schon entsperrt? (Wird beim Verlassen wieder gesperrt.) */
    private var privateUnlocked = false

    /** Zählt hoch, wann immer der Startbildschirm wieder erscheint → Einflug-Animation. */
    private var entranceKey by mutableIntStateOf(0)

    /** Taschenlampe, Helligkeit, Lautstärke … für das Control Center. */
    private val systemControls by lazy { SystemControls(this) }

    /** Was gerade mit dem Finger gezogen wird. */
    private val drag = DragState()

    private val myApp get() = application as MyAndroidApplication
    private val layoutRepo get() = myApp.launcherLayoutRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setupShadeReplacement()
        ShadeGuard.openControlCenter = { controlCenterOpen = true }

        setContent {
            val settings: AppSettings? by myApp.settingsRepository.settings.collectAsState(initial = null)
            val layout: LauncherLayout? by layoutRepo.layout.collectAsState(initial = null)
            val data by myApp.appRepository.data.collectAsState()
            val customThemes by myApp.themeRepository.customThemes.collectAsState(initial = emptyList())
            val customizations by myApp.customizationRepository.customizations.collectAsState(initial = emptyMap())
            val pinned by myApp.pinnedShortcutRepository.shortcuts.collectAsState(initial = emptyList())
            pinnedShortcuts = pinned
            val current = settings ?: return@setContent

            // Lichtschimmer-Takt: EIN gemeinsamer Takt für alle Symbole (nur wenn eingeschaltet).
            val shinePhase = if (current.extras.iconAnimation == IconAnimation.SHINE && current.animationScale > 0f) {
                rememberInfiniteTransition(label = "shine").animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(tween(7000, easing = LinearEasing), RepeatMode.Restart),
                    label = "shinePhase",
                )
            } else {
                null
            }

            // Samsungs Menü ersetzen an/aus (siehe setupShadeReplacement)
            LaunchedEffect(current.extras.replaceShade) {
                replaceShade = current.extras.replaceShade
                applyStatusBarMode()
            }

            val darkTheme = when (current.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            val spec = resolveTheme(current.activeThemeId, customThemes)
            val iconShape = current.extras.iconShapeOverride ?: spec.iconShape

            // Gespeicherte App-Namen in echte Apps übersetzen. Gelöschte Apps fallen einfach weg.
            val allLoaded = data?.apps.orEmpty()
            val extras = current.extras
            // Samsungs "Sicherer Ordner"-Symbol: nur sichtbar, wenn du ihn im Control Center freischaltest.
            val secureFolderApp = allLoaded.firstOrNull { it.component.packageName == SECURE_FOLDER_PACKAGE }
            val searchableApps = allLoaded.filter {
                it.profile != AppProfile.PRIVATE && it.component.packageName != SECURE_FOLDER_PACKAGE
            }
            // Ausgeblendete Apps erscheinen nirgends – nur noch in der Suche.
            val apps = searchableApps.filter { it.key !in extras.hiddenApps }
            val workApps = apps.filter { it.profile == AppProfile.WORK }
            val privateApps = allLoaded.filter { it.profile == AppProfile.PRIVATE }
            val byKey = remember(apps) { apps.associateBy { it.key } }
            val defaultFolderName = stringResource(R.string.folder_default_name)

            fun resolveFolder(item: HomeItem.Folder, scope: FolderScope): HomeEntry.Folder? {
                val folderApps = item.apps.mapNotNull { byKey[it] }
                if (folderApps.isEmpty()) return null
                return HomeEntry.Folder(item.id, item.name.ifBlank { defaultFolderName }, folderApps, scope)
            }

            // Startbildschirm (mit Ordnern). Freigeschalteter Sicherer Ordner steht ganz vorne.
            // Sicherer Ordner: Ordner mit Samsungs Ordner-App + allen Apps, die du daraus "zum Startbildschirm hinzugefügt" hast
            val shortcutApps = remember(pinned) { pinned.mapNotNull { it.toLauncherApp() } }
            // Samsungs eigener Schalter ("Sicherer Ordner" im Schnellmenü / Einstellungen → Symbol anzeigen):
            // Schaltest du ihn dort an oder aus, erscheint bzw. verschwindet unser Ordner automatisch mit.
            val samsungVisible = secureFolderApp != null
            LaunchedEffect(data != null, samsungVisible) {
                if (data != null && samsungVisible != extras.samsungSecureVisible) {
                    myApp.settingsRepository.updateExtras {
                        it.copy(secureFolderShown = samsungVisible, samsungSecureVisible = samsungVisible)
                    }
                }
            }
            val secureFolderEntry = if (extras.secureFolderShown) {
                HomeEntry.Folder(
                    SECURE_FOLDER_ID,
                    stringResource(R.string.secure_folder),
                    // Immer unsere eigene Kachel: Samsungs eigenes Symbol lässt sich von außen nicht starten
                    listOfNotNull(remember { syntheticSecureFolderApp() } ?: secureFolderApp) + shortcutApps,
                    FolderScope.HOME,
                )
            } else {
                null
            }
            val homeEntries: List<HomeEntry> =
                listOfNotNull(secureFolderEntry) +
                    layout?.home.orEmpty().mapNotNull { item ->
                        when (item) {
                            is HomeItem.App -> byKey[item.key]?.let { HomeEntry.App(it) }
                            is HomeItem.Folder -> resolveFolder(item, FolderScope.HOME)
                        }
                    }
            val homeFolders = homeEntries.filterIsInstance<HomeEntry.Folder>()

            // App-Liste: nur einzelne Apps, alphabetisch – keine Ordner.
            val drawerFolders = emptyList<HomeEntry.Folder>()
            val drawerEntries: List<HomeEntry>? = data?.let {
                apps.sortedBy { it.label.lowercase() }.map { HomeEntry.App(it) }
            }

            // Mitteilungen (für Punkte an Symbolen und die Liste im Control Center)
            val notifications by NotificationHub.notifications.collectAsState()
            val badges = if (extras.showBadges) notifications.map { it.packageName }.toSet() else emptySet()
            val byPackage = remember(allLoaded) { allLoaded.groupBy { it.component.packageName } }

            val dockApps = layout?.dock?.mapNotNull { byKey[it] } ?: data?.dock.orEmpty()
            val dockKeys = dockApps.map { it.key }

            // Wie beim iPhone: alle Apps automatisch auf den Startbildschirm, neue Apps kommen dazu.
            LaunchedEffect(apps.map { it.key }, layout != null) {
                if (layout != null && apps.isNotEmpty()) {
                    layoutRepo.syncApps(apps.map { it.key }, dockKeys.toSet(), current.autoAddNewApps)
                }
            }

            // Vorschläge: die 4 am häufigsten geöffneten Apps.
            val suggestions = layout?.launchCounts.orEmpty().entries
                .sortedByDescending { it.value }
                .mapNotNull { byKey[it.key] }
                .take(4)

            // Die App-Liste folgt dem Finger: 0 = geschlossen, 1 = ganz offen.
            val drawerProgress = remember { Animatable(0f) }
            val uiScope = rememberCoroutineScope()
            val screenHeightPx = LocalWindowInfo.current.containerSize.height.toFloat().coerceAtLeast(1f)
            val drawerSpring = spring<Float>(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow / current.animationScale.coerceAtLeast(0.3f))
            LaunchedEffect(drawerOpen) {
                if (current.animationScale == 0f) {
                    drawerProgress.snapTo(if (drawerOpen) 1f else 0f)
                } else {
                    drawerProgress.animateTo(if (drawerOpen) 1f else 0f, drawerSpring)
                }
            }
            // Nur neu zeichnen, wenn die Liste sichtbar/unsichtbar wird – nicht bei jedem Bild der Animation.
            val drawerVisible by remember { derivedStateOf { drawerProgress.value > 0.001f } }
            // Beim Ziehen sofort (nicht verzögert) mitgehen – sonst überholen sich Ziehen und
            // Loslassen, und die Liste springt zurück oder bleibt halb stehen.
            val dragDrawer: (Float) -> Unit = { deltaPx ->
                uiScope.launch(start = CoroutineStart.UNDISPATCHED) {
                    drawerProgress.snapTo((drawerProgress.value - deltaPx / screenHeightPx * 2.2f).coerceIn(0f, 1f))
                }
            }
            val releaseDrawer: (Float) -> Unit = { velocity ->
                // Schwung nach oben öffnet, nach unten schließt; sonst reicht ein kleines Stück (10 %).
                val p = drawerProgress.value
                val open = when {
                    velocity < -400f -> true
                    velocity > 400f -> false
                    drawerOpen -> p > 0.9f
                    else -> p > 0.1f
                }
                drawerOpen = open
                uiScope.launch(start = CoroutineStart.UNDISPATCHED) {
                    drawerProgress.animateTo(if (open) 1f else 0f, drawerSpring, initialVelocity = -velocity / screenHeightPx)
                }
            }

            fun foldersOf(scope: FolderScope) = if (scope == FolderScope.HOME) homeFolders else drawerFolders

            // Auf dem Hintergrundbild: helle Symbole. In der hellen App-Liste: dunkle Symbole.
            val lightBars = drawerOpen && !darkTheme
            DisposableEffect(lightBars) {
                val style = if (lightBars) {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                } else {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }

            val actions = LauncherActions(
                launch = { app, bounds ->
                    launchApp(app, bounds, current)
                    drawerOpen = false
                    openFolderId = null
                },
                openDrawer = { drawerOpen = true },
                openMyAndroid = { galleryOpen = true },
                addToHome = { app -> addToHome(app) },
                removeFromHome = { app -> lifecycleScope.launch { layoutRepo.removeFromHome(app.key) } },
                addToDock = { app -> addToDock(app, dockKeys) },
                removeFromDock = { app -> lifecycleScope.launch { layoutRepo.removeFromDock(app.key, dockKeys) } },
                chooseFolder = { app, scope ->
                    // Noch keine Ordner in diesem Bereich? Dann direkt einen neuen anlegen.
                    if (foldersOf(scope).isEmpty()) {
                        nameDialog = NameDialog.NewFolder(app, scope)
                    } else {
                        folderPicker = FolderPicker(app, scope)
                    }
                },
                openFolder = { folder -> openFolderId = folder.id },
                renameFolder = { folder -> if (folder.id != SECURE_FOLDER_ID) nameDialog = NameDialog.Rename(folder) },
                dissolveFolder = dissolve@{ folder ->
                    if (folder.id == SECURE_FOLDER_ID) return@dissolve
                    openFolderId = null
                    lifecycleScope.launch {
                        when (folder.scope) {
                            FolderScope.HOME -> layoutRepo.dissolveFolder(folder.id)
                            FolderScope.DRAWER -> layoutRepo.drawerDissolveFolder(folder.id)
                        }
                    }
                },
                removeFromFolder = remove@{ app, folder ->
                    // Sicherer Ordner: hinzugefügte Verknüpfung wieder entfernen
                    if (folder.id == SECURE_FOLDER_ID) {
                        val cls = app.component.className
                        if (cls.startsWith("shortcut:")) {
                            lifecycleScope.launch { myApp.pinnedShortcutRepository.remove(cls.removePrefix("shortcut:")) }
                        }
                        return@remove
                    }
                    lifecycleScope.launch {
                        when (folder.scope) {
                            FolderScope.HOME -> if (!layoutRepo.removeFromFolder(app.key, folder.id)) {
                                toast(getString(R.string.toast_no_space_home))
                            }
                            FolderScope.DRAWER -> layoutRepo.drawerRemoveFromFolder(app.key, folder.id)
                        }
                    }
                },
                appSettings = { app -> myApp.appRepository.openAppSettings(app) },
                uninstall = { app -> myApp.appRepository.uninstall(app) },
                hideApp = { app ->
                    lifecycleScope.launch { myApp.settingsRepository.updateExtras { it.copy(hiddenApps = it.hiddenApps + app.key) } }
                },
                editApp = { app -> editingApp = app },
            )

            val onDrop: (DropResult) -> Unit = { result -> handleDrop(result, dockKeys, defaultFolderName) }

            MyAndroidTheme(spec = spec, darkTheme = darkTheme, animationScale = current.animationScale) {
              // Aussehen der Symbole für den ganzen Launcher festlegen.
              CompositionLocalProvider(
                  LocalIconStyle provides current.iconStyle,
                  LocalIconSize provides current.iconSizeDp.dp,
                  LocalShowLabels provides current.showLabels,
                  LocalHomeColumns provides extras.homeColumns,
                  LocalDrawerColumns provides extras.drawerColumns,
                  LocalShowSearchPill provides extras.showSearchPill,
                  LocalShowPageDots provides extras.showPageDots,
                  LocalLabelShadow provides extras.labelShadow,
                  LocalHaptics provides extras.haptics,
                  LocalIconAnimation provides extras.iconAnimation,
                  LocalShinePhase provides shinePhase,
                  LocalBadges provides badges,
              ) {
                Box(Modifier.fillMaxSize()) {
                    // Hintergrundbild abdunkeln (für bessere Lesbarkeit)
                    if (extras.wallpaperDim > 0f) {
                        Box(Modifier.fillMaxSize().background(ComposeColor.Black.copy(alpha = extras.wallpaperDim)))
                    }
                    HomeScreen(
                        entries = homeEntries,
                        dock = dockApps,
                        iconShape = iconShape,
                        actions = actions,
                        drag = drag,
                        onDrop = onDrop,
                        onOpenControlCenter = { controlCenterOpen = true },
                        onDrawerDrag = dragDrawer,
                        onDrawerRelease = releaseDrawer,
                        onDoubleTap = {
                            when (current.extras.doubleTap) {
                                DoubleTapAction.CONTROL_CENTER -> controlCenterOpen = true
                                DoubleTapAction.APP_LIST -> drawerOpen = true
                                DoubleTapAction.MY_ANDROID -> openMyAndroid()
                                DoubleTapAction.RECENTS -> recentsOpen = true
                                DoubleTapAction.NONE -> Unit
                            }
                        },
                        homeStyle = current.homeStyle,
                        dockStyle = current.dockStyle,
                        clock = current.clock,
                        entranceKey = entranceKey,
                        widgets = {
                            HomeWidgets(settings = current, modifier = Modifier.padding(horizontal = 8.dp))
                        },
                    )

                    DisposableEffect(controlCenterOpen) {
                        setWallpaperBlur(controlCenterOpen)
                        onDispose { }
                    }
                    AnimatedVisibility(
                        visible = controlCenterOpen,
                        enter = slideInVertically(themedTween(300)) { -it / 3 } + fadeIn(themedTween(300)),
                        exit = slideOutVertically(themedTween(220)) { -it / 3 } + fadeOut(themedTween(220)),
                    ) {
                        ControlCenter(
                            onOpenRecents = { recentsOpen = true },
                            notifications = notifications,
                            appFor = { pkg -> byPackage[pkg]?.firstOrNull() },
                            iconShape = iconShape,
                            privateVisible = extras.secureFolderShown,
                            onTogglePrivate = { toggleSecureFolder(extras.secureFolderShown, data?.privateSpace) },
                            controls = systemControls,
                            hiddenTiles = current.ccHiddenTiles,
                            onOpenMyAndroid = { openMyAndroid() },
                            onClose = { controlCenterOpen = false },
                        )
                    }

                    // App-Liste: gleitet mit dem Finger von unten herein.
                    if (drawerVisible) {
                        AppDrawer(
                            entries = drawerEntries,
                            allApps = searchableApps,
                            iconShape = iconShape,
                            actions = actions,
                            drag = drag,
                            onDrop = onDrop,
                            onClose = { drawerOpen = false },
                            suggestions = suggestions,
                            onHandleDrag = dragDrawer,
                            onHandleRelease = releaseDrawer,
                            workApps = workApps,
                            privateApps = privateApps,
                            privateSpace = data?.privateSpace,
                            onPrivateLocked = { locked ->
                                data?.privateSpace?.let { myApp.appRepository.setPrivateSpaceLocked(it, locked) }
                            },
                            asList = current.drawerAsList,
                            modifier = Modifier.graphicsLayer {
                                val p = drawerProgress.value
                                translationY = (1f - p) * size.height * 0.6f
                                alpha = (p * 1.6f).coerceAtMost(1f)
                            },
                        )
                    }

                    // Hintergrund-Galerie (Startbildschirm gedrückt halten)
                    AnimatedVisibility(
                        visible = galleryOpen,
                        enter = fadeIn(themedTween(220)) + scaleIn(themedTween(280), initialScale = 1.06f),
                        exit = fadeOut(themedTween(180)) + scaleOut(themedTween(180), targetScale = 1.06f),
                    ) {
                        WallpaperGallery(
                            onOpenSettings = {
                                galleryOpen = false
                                openMyAndroid()
                            },
                            onClose = { galleryOpen = false },
                        )
                    }

                    // "Zuletzt benutzt"
                    AnimatedVisibility(
                        visible = recentsOpen,
                        enter = fadeIn(themedTween(220)) + scaleIn(themedTween(260), initialScale = 1.08f),
                        exit = fadeOut(themedTween(180)) + scaleOut(themedTween(180), targetScale = 1.08f),
                    ) {
                        RecentsOverlay(
                            apps = apps,
                            iconShape = iconShape,
                            onLaunch = { app ->
                                recentsOpen = false
                                launchApp(app, null, current)
                            },
                            onClose = { recentsOpen = false },
                        )
                    }

                    val openFolder = (homeFolders + drawerFolders).firstOrNull { it.id == openFolderId }
                    AnimatedVisibility(
                        visible = openFolder != null,
                        enter = fadeIn(themedTween(250)) + scaleIn(themedTween(250), initialScale = 0.92f),
                        exit = fadeOut(themedTween(200)) + scaleOut(themedTween(200), targetScale = 0.92f),
                    ) {
                        // Beim Schließen merken wir uns den Ordner, damit die Animation ihn noch zeigen kann.
                        val shown = remember { openFolder }
                        val folder = openFolder ?: shown
                        if (folder != null) {
                            FolderOverlay(
                                folder = folder,
                                iconShape = iconShape,
                                actions = actions,
                                onClose = { openFolderId = null },
                            )
                        }
                    }

                    // Die gezogene App hängt am Finger.
                    drag.app?.let { app ->
                        val halfPx = with(LocalDensity.current) { 30.dp.toPx() }
                        AppIcon(
                            app = app,
                            size = 60.dp,
                            shape = iconShape,
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (drag.position.x - halfPx).roundToInt(),
                                        (drag.position.y - halfPx).roundToInt(),
                                    )
                                }
                                .graphicsLayer {
                                    scaleX = 1.1f
                                    scaleY = 1.1f
                                    alpha = 0.95f
                                },
                        )
                    }

                    folderPicker?.let { picker ->
                        FolderPickerDialog(
                            folders = foldersOf(picker.scope),
                            onPick = { folderId ->
                                folderPicker = null
                                lifecycleScope.launch {
                                    when (picker.scope) {
                                        FolderScope.HOME -> {
                                            layoutRepo.moveToFolder(picker.app.key, folderId)
                                            drawerOpen = false
                                        }
                                        FolderScope.DRAWER -> layoutRepo.drawerMoveToFolder(picker.app.key, folderId)
                                    }
                                }
                            },
                            onNewFolder = {
                                folderPicker = null
                                nameDialog = NameDialog.NewFolder(picker.app, picker.scope)
                            },
                            onDismiss = { folderPicker = null },
                        )
                    }

                    editingApp?.let { app ->
                        EditAppDialog(
                            app = app,
                            current = customizations[app.key],
                            repository = myApp.appRepository,
                            activeIconPack = current.iconPack,
                            onSave = { custom ->
                                editingApp = null
                                lifecycleScope.launch { myApp.customizationRepository.set(app.key, custom) }
                            },
                            onDismiss = { editingApp = null },
                        )
                    }

                    when (val dialog = nameDialog) {
                        is NameDialog.NewFolder -> FolderNameDialog(
                            title = stringResource(R.string.folder_new),
                            initialName = defaultFolderName,
                            onConfirm = { name ->
                                nameDialog = null
                                when (dialog.scope) {
                                    FolderScope.HOME -> createHomeFolder(dialog.app, name)
                                    FolderScope.DRAWER -> lifecycleScope.launch {
                                        layoutRepo.drawerCreateFolder(listOf(dialog.app.key), name)
                                    }
                                }
                            },
                            onDismiss = { nameDialog = null },
                        )
                        is NameDialog.Rename -> FolderNameDialog(
                            title = stringResource(R.string.folder_rename_title),
                            initialName = dialog.folder.name,
                            onConfirm = { name ->
                                nameDialog = null
                                renameFolder(dialog.folder.id, dialog.folder.scope, name)
                            },
                            onDismiss = { nameDialog = null },
                        )
                        is NameDialog.NameNewFolder -> FolderNameDialog(
                            title = stringResource(R.string.folder_new),
                            initialName = dialog.currentName,
                            onConfirm = { name ->
                                nameDialog = null
                                renameFolder(dialog.folderId, dialog.scope, name)
                            },
                            onDismiss = { nameDialog = null },
                        )
                        null -> Unit
                    }
                }
              }
            }
        }
    }

    /**
     * Hintergrundbild hinter dem Control Center weichzeichnen (Android 12+),
     * falls das Handy das unterstützt. Sonst bleibt es nur abgedunkelt.
     */
    private fun setWallpaperBlur(on: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        if (!windowManager.isCrossWindowBlurEnabled) return
        runCatching { window.setBackgroundBlurRadius(if (on) (resources.displayMetrics.density * 30).toInt() else 0) }
    }

    /**
     * Privaten Ordner entsperren: Android fragt nach Fingerabdruck, Gesicht oder PIN.
     * Ohne Display-Sperre am Handy öffnet er direkt (dann gibt es nichts zum Prüfen).
     */
    private fun unlockPrivate(onUnlocked: () -> Unit) {
        if (privateUnlocked) {
            onUnlocked()
            return
        }
        val prompt = BiometricPrompt.Builder(this)
            .setTitle(getString(R.string.private_folder))
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL,
            )
            .build()
        prompt.authenticate(
            CancellationSignal(),
            mainExecutor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    privateUnlocked = true
                    onUnlocked()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (errorCode == BiometricPrompt.BIOMETRIC_ERROR_NO_DEVICE_CREDENTIAL) {
                        privateUnlocked = true
                        onUnlocked()
                    }
                }
            },
        )
    }

    /**
     * Kachel "Sicherer Ordner" im Control Center:
     * - versteckt → Fingerabdruck/PIN → Samsungs Sicherer Ordner erscheint vorne auf dem Startbildschirm
     * - sichtbar → das Symbol verschwindet komplett (und der Ordner wird gesperrt, wenn Android das erlaubt)
     */
    private fun toggleSecureFolder(currentlyShown: Boolean, space: PrivateSpace?) {
        if (currentlyShown) {
            lifecycleScope.launch { myApp.settingsRepository.updateExtras { it.copy(secureFolderShown = false) } }
            if (space != null && !space.locked) myApp.appRepository.setPrivateSpaceLocked(space, true)
            controlCenterOpen = false
        } else {
            unlockPrivate {
                lifecycleScope.launch { myApp.settingsRepository.updateExtras { it.copy(secureFolderShown = true) } }
                controlCenterOpen = false
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // Beim Verlassen wieder sperren und den privaten Ordner schließen.
        privateUnlocked = false
    }

    /**
     * Der Trick gegen Samsungs Menü: Auf dem Startbildschirm ist die Statusleiste ausgeblendet.
     * Wischt man vom oberen Rand, zeigt Android zuerst nur die Statusleiste – genau dann
     * öffnen wir unser Control Center und blenden die Leiste wieder aus. Samsungs Menü
     * käme erst bei einem zweiten Wisch über die sichtbare Leiste.
     */
    private fun setupShadeReplacement() {
        window.decorView.setOnApplyWindowInsetsListener { view, insets ->
            val visible = insets.isVisible(WindowInsets.Type.statusBars())
            val settled = android.os.SystemClock.uptimeMillis() - lastHideAt > 600
            if (replaceShade && visible && !statusBarVisible && hasWindowFocus() && settled) {
                controlCenterOpen = true
                view.post { applyStatusBarMode() }
            }
            statusBarVisible = visible
            view.onApplyWindowInsets(insets)
        }
    }

    private fun applyStatusBarMode() {
        val controller = window.insetsController ?: return
        if (replaceShade) {
            lastHideAt = android.os.SystemClock.uptimeMillis()
            controller.systemBarsBehavior = WindowInsetsController.BEHAVIOR_DEFAULT
            controller.hide(WindowInsets.Type.statusBars())
        } else {
            controller.show(WindowInsets.Type.statusBars())
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applyStatusBarMode()
    }

    /** Zuletzt geladene Verknüpfungen (zum Starten). */
    private var pinnedShortcuts: List<PinnedShortcut> = emptyList()

    /** Verknüpfung → Eintrag wie eine App (Symbol aus der gespeicherten Bild-Datei). */
    private fun PinnedShortcut.toLauncherApp(): LauncherApp? {
        val bitmap = BitmapFactory.decodeFile(iconFile)?.asImageBitmap() ?: return null
        return LauncherApp(
            label = label,
            component = ComponentName(packageName.ifBlank { "shortcut" }, "shortcut:$key"),
            user = Process.myUserHandle(),
            userSerial = userSerial,
            icon = bitmap,
            adaptiveIcon = false,
            isSystemApp = true,
            profile = AppProfile.PRIVATE,
        )
    }

    /** Falls Samsung das Ordner-Symbol nicht als App zeigt: selbst eins bauen. */
    private fun syntheticSecureFolderApp(): LauncherApp? = runCatching {
        val drawable = packageManager.getApplicationIcon(SECURE_FOLDER_PACKAGE)
        val size = (resources.displayMetrics.density * 64).toInt()
        val bitmap = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(android.graphics.Canvas(bitmap))
        LauncherApp(
            label = getString(R.string.secure_folder),
            component = ComponentName(SECURE_FOLDER_PACKAGE, "launch:"),
            user = Process.myUserHandle(),
            userSerial = 0,
            icon = bitmap.asImageBitmap(),
            adaptiveIcon = false,
            isSystemApp = true,
        )
    }.getOrNull()

    /**
     * Samsungs Sicheren Ordner öffnen. Der normale Start ist bei fremden Startbildschirmen
     * abgeschaltet – Samsung lässt aber einen alten, offenen Einstieg ("switcher") übrig.
     */
    private fun openSecureFolder(options: Bundle?) {
        val candidates = listOf(
            Intent(Intent.ACTION_MAIN).setClassName(SECURE_FOLDER_PACKAGE, "$SECURE_FOLDER_PACKAGE.switcher.SecureFolderShortcutActivity"),
            Intent(Intent.ACTION_MAIN).setClassName(SECURE_FOLDER_PACKAGE, "$SECURE_FOLDER_PACKAGE.presentation.switcher.view.SecureFolderShortcutActivity"),
            packageManager.getLaunchIntentForPackage(SECURE_FOLDER_PACKAGE),
        )
        val opened = candidates.filterNotNull().any { intent ->
            runCatching {
                startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), options)
                true
            }.getOrDefault(false)
        }
        if (!opened) toast(getString(R.string.toast_open_failed))
    }

    /** Gespeicherte Verknüpfung starten. */
    private fun launchPinned(key: String, bounds: android.graphics.Rect?, options: Bundle?) {
        val shortcut = pinnedShortcuts.firstOrNull { it.key == key } ?: return
        runCatching {
            if (shortcut.shortcutId != null) {
                val user = getSystemService(UserManager::class.java).getUserForSerialNumber(shortcut.userSerial)
                    ?: Process.myUserHandle()
                getSystemService(LauncherApps::class.java).startShortcut(shortcut.packageName, shortcut.shortcutId, bounds, options, user)
            } else if (shortcut.intentUri != null) {
                startActivity(Intent.parseUri(shortcut.intentUri, Intent.URI_INTENT_SCHEME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }.onFailure { toast(getString(R.string.toast_open_failed)) }
    }

    override fun onResume() {
        super.onResume()
        ShadeGuard.launcherOnTop = true
    }

    override fun onPause() {
        super.onPause()
        ShadeGuard.launcherOnTop = false
    }

    override fun onDestroy() {
        super.onDestroy()
        ShadeGuard.openControlCenter = null
    }

    override fun onStart() {
        super.onStart()
        // Zurück zum Startbildschirm (nach einer App oder beim Entsperren): Einflug-Animation.
        entranceKey++
    }

    /**
     * Eine gezogene App wurde losgelassen. Das Ziehen wirkt nur im eigenen Bereich:
     * - auf einer App → neuer Ordner mit beiden (danach Name vergeben)
     * - auf einem Ordner → hinein
     * - auf dem Dock (nur Startbildschirm) → ins Dock
     * - ins Freie → bleibt, wo sie war
     * - am linken/rechten Rand einer App (Startbildschirm) → davor/dahinter einsortieren
     */
    private fun handleDrop(result: DropResult, dockKeys: List<String>, defaultFolderName: String) {
        val app = result.app
        val target = result.targetId?.removePrefix(result.source.prefix) ?: return
        val scope = if (result.source == DragSource.HOME) FolderScope.HOME else FolderScope.DRAWER

        // Am Rand losgelassen (nur Startbildschirm): umsortieren statt Ordner.
        if (scope == FolderScope.HOME && result.zone != DropZone.CENTER && result.targetId != DropTargets.DOCK) {
            val targetRef = target.removePrefix("app:").removePrefix("folder:")
            lifecycleScope.launch { layoutRepo.moveHomeApp(app.key, targetRef, after = result.zone == DropZone.AFTER) }
            return
        }

        when {
            result.targetId == DropTargets.DOCK -> addToDock(app, dockKeys)
            target.startsWith("folder:") -> lifecycleScope.launch {
                val folderId = target.removePrefix("folder:")
                when (scope) {
                    FolderScope.HOME -> layoutRepo.moveToFolder(app.key, folderId)
                    FolderScope.DRAWER -> layoutRepo.drawerMoveToFolder(app.key, folderId)
                }
            }
            target.startsWith("app:") -> lifecycleScope.launch {
                val targetKey = target.removePrefix("app:")
                val folderId = when (scope) {
                    FolderScope.HOME -> layoutRepo.createFolderFromApps(targetKey, app.key, defaultFolderName)
                    FolderScope.DRAWER -> layoutRepo.drawerCreateFolder(listOf(targetKey, app.key), defaultFolderName)
                }
                if (folderId != null) nameDialog = NameDialog.NameNewFolder(folderId, scope, defaultFolderName)
            }
        }
    }

    /**
     * Öffnet eine App mit der eingestellten Animation:
     * aus dem Symbol herauswachsen, vom Symbol aus aufdecken – oder Samsungs Standard.
     */
    private fun launchApp(app: LauncherApp, bounds: Rect?, settings: AppSettings) {
        val sourceRect = bounds?.let {
            android.graphics.Rect(it.left.toInt(), it.top.toInt(), it.right.toInt(), it.bottom.toInt())
        }
        val view = window.decorView
        val options = when {
            sourceRect == null || settings.animationScale == 0f -> null
            settings.appOpenAnimation == AppOpenAnimation.SCALE -> ActivityOptions.makeScaleUpAnimation(
                view, sourceRect.left, sourceRect.top, sourceRect.width(), sourceRect.height(),
            )
            settings.appOpenAnimation == AppOpenAnimation.REVEAL -> ActivityOptions.makeClipRevealAnimation(
                view, sourceRect.left, sourceRect.top, sourceRect.width(), sourceRect.height(),
            )
            else -> null
        }
        val cls = app.component.className
        when {
            // Verknüpfung (z. B. TikTok aus dem Sicheren Ordner)
            cls.startsWith("shortcut:") -> launchPinned(cls.removePrefix("shortcut:"), sourceRect, options?.toBundle())
            // Samsungs Sicherer Ordner selbst
            cls == "launch:" -> openSecureFolder(options?.toBundle())
            else -> myApp.appRepository.launch(app, sourceRect, options?.toBundle())
        }
        lifecycleScope.launch { layoutRepo.recordLaunch(app.key) }
    }

    private fun renameFolder(folderId: String, scope: FolderScope, name: String) {
        lifecycleScope.launch {
            when (scope) {
                FolderScope.HOME -> layoutRepo.renameFolder(folderId, name)
                FolderScope.DRAWER -> layoutRepo.drawerRenameFolder(folderId, name)
            }
        }
    }

    private fun addToHome(app: LauncherApp) {
        lifecycleScope.launch {
            if (layoutRepo.addToHome(app.key)) {
                drawerOpen = false // zurück zum Startbildschirm, damit man die App gleich sieht
                openFolderId = null
            } else {
                toast(getString(R.string.toast_home_full, LauncherLayoutRepository.MAX_HOME))
            }
        }
    }

    private fun createHomeFolder(app: LauncherApp, name: String) {
        lifecycleScope.launch {
            if (layoutRepo.createFolder(app.key, name)) {
                drawerOpen = false
            } else {
                toast(getString(R.string.toast_home_full, LauncherLayoutRepository.MAX_HOME))
            }
        }
    }

    private fun addToDock(app: LauncherApp, currentDock: List<String>) {
        lifecycleScope.launch {
            if (layoutRepo.addToDock(app.key, currentDock)) {
                drawerOpen = false
                openFolderId = null
            } else {
                toast(getString(R.string.toast_dock_full, LauncherLayoutRepository.MAX_DOCK))
            }
        }
    }

    private fun toast(text: String) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
    }

    /** Home-Taste gedrückt, während wir schon sichtbar sind: alles schließen. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        drawerOpen = false
        openFolderId = null
        folderPicker = null
        nameDialog = null
        controlCenterOpen = false
        editingApp = null
        recentsOpen = false
        galleryOpen = false
        drag.cancel()
    }

    private fun openMyAndroid() {
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
