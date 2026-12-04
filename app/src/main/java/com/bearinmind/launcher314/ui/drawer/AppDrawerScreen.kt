package com.bearinmind.launcher314.ui.drawer

import android.util.Log
import androidx.activity.compose.BackHandler
import com.bearinmind.launcher314.data.HomeAppInfo
import com.bearinmind.launcher314.data.loadAppCustomizations
import com.bearinmind.launcher314.data.setCustomization
import com.bearinmind.launcher314.data.removeCustomization
import com.bearinmind.launcher314.ui.home.AppCustomizeDialog
import com.bearinmind.launcher314.helpers.clearCachedIconsForPackage
import androidx.compose.runtime.snapshotFlow
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import android.content.IntentFilter
import android.os.Build
import com.bearinmind.launcher314.helpers.uninstallApp
import com.bearinmind.launcher314.helpers.openAppInfo
import com.bearinmind.launcher314.data.getGridSize
import com.bearinmind.launcher314.data.getDrawerIconSizePercent
import com.bearinmind.launcher314.data.getIconTextSizePercent
import com.bearinmind.launcher314.data.getScrollbarWidthPercent
import com.bearinmind.launcher314.data.getScrollbarHeightPercent
import com.bearinmind.launcher314.data.getScrollbarColor
import com.bearinmind.launcher314.data.getScrollbarIntensity
import com.bearinmind.launcher314.helpers.getDrawerTransparency
import com.bearinmind.launcher314.data.getDrawerGridRows
import com.bearinmind.launcher314.data.getDrawerPagedMode
import com.bearinmind.launcher314.data.getGlobalIconShape
import com.bearinmind.launcher314.data.getGlobalIconBgColor
import com.bearinmind.launcher314.helpers.FontManager
import com.bearinmind.launcher314.helpers.getIconShape
import androidx.compose.ui.text.font.FontFamily
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import android.net.Uri
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.outlined.ArrowCircleDown
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GetApp
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material.icons.outlined.SortByAlpha
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.*
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.bearinmind.launcher314.R
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import kotlin.math.sqrt
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.bearinmind.launcher314.ui.components.AnimatedPopup
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import com.bearinmind.launcher314.helpers.rememberHapticFeedback
import com.bearinmind.launcher314.ui.components.GridCellHoverIndicator
import com.bearinmind.launcher314.ui.components.LazyGridScrollbar
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import androidx.compose.ui.zIndex
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import com.bearinmind.launcher314.data.SortOption
import com.bearinmind.launcher314.data.AppInfo
import com.bearinmind.launcher314.data.AppFolder
import com.bearinmind.launcher314.data.DrawerData
import com.bearinmind.launcher314.data.HomeDragCallbacks
import com.bearinmind.launcher314.data.EscapeHoverState
import com.bearinmind.launcher314.data.loadDrawerData
import com.bearinmind.launcher314.data.saveDrawerData
import com.bearinmind.launcher314.data.getInstalledApps
import com.bearinmind.launcher314.data.drawableToBitmap
import com.bearinmind.launcher314.data.saveBitmapToFile
import com.bearinmind.launcher314.data.launchApp

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun AppDrawerScreen(
    onSearchActiveChanged: (Boolean) -> Unit = {},
    dismissSearchTrigger: Int = 0,
    closeFolderTrigger: Int = 0,
    isDrawerFullyOpen: () -> Boolean = { false },
    onSettingsClick: () -> Unit = {},
    onAddToHome: (AppInfo) -> Unit = {},
    onAddFolderToHome: (AppFolder) -> Unit = {},
    homeDragCallbacks: HomeDragCallbacks = HomeDragCallbacks(),
    drawBackground: Boolean = true,
    defaultLabelColor: Color = Color.White
) {
    val onDragToHome = homeDragCallbacks.onDragToHome
    val onDragToHomeMove = homeDragCallbacks.onDragToHomeMove
    val onDragToHomeDrop = homeDragCallbacks.onDragToHomeDrop
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    // Seed from the cross-open cache so re-opening the drawer paints instantly
    // instead of showing a spinner while every package is re-enumerated.
    var allApps by remember {
        mutableStateOf(com.bearinmind.launcher314.data.DrawerAppCache.memoryApps() ?: emptyList())
    }
    var isLoading by remember {
        mutableStateOf(com.bearinmind.launcher314.data.DrawerAppCache.memoryApps().isNullOrEmpty())
    }
    var searchQuery by remember { mutableStateOf("") }

    // Grid size and icon size from settings
    var gridSize by remember { mutableStateOf(getGridSize(context)) }
    var iconSizePercent by remember { mutableStateOf(getDrawerIconSizePercent(context)) }
    var drawerGridRows by remember { mutableStateOf(getDrawerGridRows(context)) }
    var isPagedMode by remember { mutableStateOf(getDrawerPagedMode(context)) }
    var iconTextSizePercent by remember { mutableStateOf(getIconTextSizePercent(context)) }
    var selectedFontFamily by remember { mutableStateOf(FontManager.getSelectedFontFamily(context)) }
    var globalIconShape by remember { mutableStateOf(getGlobalIconShape(context)) }
    var globalIconBgColor by remember { mutableStateOf(getGlobalIconBgColor(context)) }
    var globalTextColor by remember { mutableStateOf(com.bearinmind.launcher314.data.getGlobalTextColor(context)) }
    var globalTextColorIntensity by remember { mutableIntStateOf(com.bearinmind.launcher314.data.getGlobalTextColorIntensity(context)) }
    var searchFuzziness by remember { mutableIntStateOf(com.bearinmind.launcher314.data.getDrawerSearchFuzziness(context)) }
    var fuzzySearchEnabled by remember { mutableStateOf(com.bearinmind.launcher314.data.isFuzzySearchEnabled(context)) }
    var recentFirstSearch by remember { mutableStateOf(com.bearinmind.launcher314.data.isRecentFirstSearchEnabled(context)) }
    // Last-opened timestamps for the "recently used first" search order (#64).
    // Re-read on resume (below) so a just-launched app ranks up on next open.
    var lastOpenedMap by remember { mutableStateOf(com.bearinmind.launcher314.data.getLastOpenedMap(context)) }
    // Suggested apps card (frecency-ranked) state.
    var suggestedAppsEnabled by remember { mutableStateOf(com.bearinmind.launcher314.data.isSuggestedAppsEnabled(context)) }
    var launchCountMap by remember { mutableStateOf(com.bearinmind.launcher314.data.getLaunchCountMap(context)) }
    // Re-read on every composition entry
    globalTextColor = com.bearinmind.launcher314.data.getGlobalTextColor(context)
    globalTextColorIntensity = com.bearinmind.launcher314.data.getGlobalTextColorIntensity(context)

    // Customize dialog state for drawer apps
    var customizingDrawerApp by remember { mutableStateOf<AppInfo?>(null) }
    var appCustomizations by remember { mutableStateOf(loadAppCustomizations(context)) }

    customizingDrawerApp?.let { app ->
        val homeAppInfo = HomeAppInfo(
            name = app.name,
            packageName = app.packageName,
            iconPath = app.iconPath,
            customization = appCustomizations.customizations[app.packageName]
        )
        AppCustomizeDialog(
            context = context,
            appInfo = homeAppInfo,
            currentCustomization = appCustomizations.customizations[app.packageName],
            globalIconSizePercent = iconSizePercent,
            globalIconTextSizePercent = iconTextSizePercent,
            globalIconShape = globalIconShape,
            globalIconBgColor = globalIconBgColor,
            onSave = { newCustomization ->
                appCustomizations = setCustomization(context, appCustomizations, app.packageName, newCustomization)
                customizingDrawerApp = null
            },
            onReset = {
                appCustomizations = removeCustomization(context, appCustomizations, app.packageName)
                customizingDrawerApp = null
            },
            onDismiss = { customizingDrawerApp = null }
        )
    }

    // Compute icon dp from percentage using fixed reference (screenWidth / 4)
    // Uses reference column count of 4 so icon size is consistent across screens regardless of actual column count
    val screenWidthDp = LocalConfiguration.current.screenWidthDp.toFloat()
    // Issue #89: icon size off the SHORT edge so landscape icons match portrait (Launcher3 rule).
    val drawerShortEdgeDp = minOf(screenWidthDp, LocalConfiguration.current.screenHeightDp.toFloat())
    val iconSize = (drawerShortEdgeDp / 4f * 0.55f * iconSizePercent / 100f).toInt()
    val appLabelFontSize = 12.sp * iconTextSizePercent / 100f

    // Trigger to refresh the app list (incremented on resume and package changes)
    var appRefreshTrigger by remember { mutableIntStateOf(0) }

    // Refresh settings when screen becomes visible (coming back from settings)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                gridSize = getGridSize(context)
                iconSizePercent = getDrawerIconSizePercent(context)
                drawerGridRows = getDrawerGridRows(context)
                isPagedMode = getDrawerPagedMode(context)
                iconTextSizePercent = getIconTextSizePercent(context)
                selectedFontFamily = FontManager.getSelectedFontFamily(context)
                globalIconShape = getGlobalIconShape(context)
                globalIconBgColor = getGlobalIconBgColor(context)
                globalTextColor = com.bearinmind.launcher314.data.getGlobalTextColor(context)
                globalTextColorIntensity = com.bearinmind.launcher314.data.getGlobalTextColorIntensity(context)
                recentFirstSearch = com.bearinmind.launcher314.data.isRecentFirstSearchEnabled(context)
                searchFuzziness = com.bearinmind.launcher314.data.getDrawerSearchFuzziness(context)
                fuzzySearchEnabled = com.bearinmind.launcher314.data.isFuzzySearchEnabled(context)
                lastOpenedMap = com.bearinmind.launcher314.data.getLastOpenedMap(context)
                suggestedAppsEnabled = com.bearinmind.launcher314.data.isSuggestedAppsEnabled(context)
                launchCountMap = com.bearinmind.launcher314.data.getLaunchCountMap(context)
                // NOTE: no app-list re-query here. Installs / uninstalls / profile
                // changes already trigger a refresh via the package-change
                // BroadcastReceiver + LauncherApps.Callback below, so forcing a
                // full enumeration on every resume was redundant work that spiked
                // CPU right as the drawer opened (scroll jank on slow devices).
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Listen for package install/uninstall broadcasts to refresh the app list.
    // Personal-profile only — for work / managed / cloned profiles use the
    // LauncherApps.Callback below, which fires per-user.
    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                // Clear cached icons for the changed package so they regenerate fresh
                val packageName = intent.data?.schemeSpecificPart
                if (packageName != null) {
                    clearCachedIconsForPackage(ctx, packageName)
                    // On a real uninstall (not an update), drop the app's usage so
                    // it doesn't linger in recency/frecency ranking.
                    if (intent.action == Intent.ACTION_PACKAGE_REMOVED &&
                        !intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)) {
                        com.bearinmind.launcher314.data.forgetAppUsage(ctx, packageName)
                    }
                }
                appRefreshTrigger++
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }
        onDispose {
            context.unregisterReceiver(receiver)
        }
    }

    // LauncherApps.Callback — per-user package change events. Required to
    // pick up installs/removals/changes inside work / managed / cloned
    // profiles since the standard ACTION_PACKAGE_* broadcasts are scoped
    // to the receiver's own user.
    DisposableEffect(Unit) {
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as android.content.pm.LauncherApps
        val um = context.getSystemService(Context.USER_SERVICE) as android.os.UserManager
        val callback = object : android.content.pm.LauncherApps.Callback() {
            private fun invalidate(pkg: String, user: android.os.UserHandle) {
                val serial = if (user == android.os.Process.myUserHandle()) null
                    else um.getSerialNumberForUser(user)
                com.bearinmind.launcher314.helpers.LauncherAppsHelper
                    .invalidateIconCache(context, pkg, serial)
                appRefreshTrigger++
            }
            override fun onPackageAdded(packageName: String, user: android.os.UserHandle) = invalidate(packageName, user)
            override fun onPackageRemoved(packageName: String, user: android.os.UserHandle) = invalidate(packageName, user)
            override fun onPackageChanged(packageName: String, user: android.os.UserHandle) = invalidate(packageName, user)
            override fun onPackagesAvailable(packageNames: Array<out String>, user: android.os.UserHandle, replacing: Boolean) {
                packageNames.forEach { invalidate(it, user) }
            }
            override fun onPackagesUnavailable(packageNames: Array<out String>, user: android.os.UserHandle, replacing: Boolean) {
                packageNames.forEach { invalidate(it, user) }
            }
        }
        launcherApps.registerCallback(callback)
        onDispose { launcherApps.unregisterCallback(callback) }
    }

    // Managed-profile lifecycle broadcasts — fire when the user adds, removes,
    // pauses ("Pause work apps"), or unpauses a work profile. Any of those
    // changes the set of apps we should enumerate, so trigger a refresh.
    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                appRefreshTrigger++
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_MANAGED_PROFILE_ADDED)
            addAction(Intent.ACTION_MANAGED_PROFILE_REMOVED)
            addAction(Intent.ACTION_MANAGED_PROFILE_AVAILABLE)
            addAction(Intent.ACTION_MANAGED_PROFILE_UNAVAILABLE)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }
        onDispose { context.unregisterReceiver(receiver) }
    }

    // Dialog states
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var appsToMoveToNewFolder by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    var openFolder by remember { mutableStateOf<AppFolder?>(null) }
    // Parent-folder ids above the currently open folder (sub-folder navigation).
    var folderNavStack by remember { mutableStateOf<List<String>>(emptyList()) }

    // Trigger to clear selection in MainDrawerContent after folder creation
    var clearSelectionTrigger by remember { mutableIntStateOf(0) }

    // Global folder menu expanded state - shared between drawer and folder screens
    var globalFolderMenuExpanded by remember { mutableStateOf(false) }

    // Folder animation state
    var folderPositions by remember { mutableStateOf<Map<String, Offset>>(emptyMap()) }
    var clickedFolderPosition by remember { mutableStateOf(Offset.Zero) }
    var isFolderVisible by remember { mutableStateOf(false) }

    // Folder escape drag state — when an app is dragged out of a folder back to the drawer
    var folderEscapedApp by remember { mutableStateOf<AppInfo?>(null) }
    var folderEscapedFromFolderId by remember { mutableStateOf<String?>(null) }
    var folderEscapeDragPos by remember { mutableStateOf(Offset.Zero) }
    val folderEscapeScope = rememberCoroutineScope()

    // Visual-only escape close animation (separate from interactive overlay to avoid pointer crashes)
    val escapeCloseAnim = remember { Animatable(0f) }
    var escapeCloseOriginX by remember { mutableFloatStateOf(0.5f) }
    var escapeCloseOriginY by remember { mutableFloatStateOf(0.5f) }
    var escapeCloseFolderName by remember { mutableStateOf("") }
    var escapeCloseApps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }

    // Drop animation for escaped app icon (flies from release point to grid cell or shrinks into folder)
    val escapeDropAnim = remember { Animatable(0f) }
    var escapeDropApp by remember { mutableStateOf<AppInfo?>(null) }
    var escapeDropStartPos by remember { mutableStateOf(Offset.Zero) }
    var escapeDropTargetPos by remember { mutableStateOf<Offset?>(null) }
    var escapeDropTargetSize by remember { mutableStateOf(IntSize.Zero) }
    var escapeDropToFolder by remember { mutableStateOf(false) } // true = shrink into folder

    // Folder hover during escape drag (hovering escaped app over another folder)
    var escapeHoveredFolderId by remember { mutableStateOf<String?>(null) }

    // Drop zone bounds (shared with MainDrawerContent) for escape drag-to-home
    val drawerDropZoneBoundsState = remember { mutableStateOf(Rect.Zero) }
    var escapeTransferredToHome by remember { mutableStateOf(false) }
    var escapePendingHomeJob by remember { mutableStateOf<Job?>(null) }
    var escapeInDropZone by remember { mutableStateOf(false) }

    // Sort state — initialized from saved prefs so the user's choice persists across
    // open/close and returning from the dock (issue #4). Defaults to Name / ascending.
    val sortFoldersEnabled = remember { com.bearinmind.launcher314.data.getSortFoldersEnabled(context) }
    var currentSortOption by remember { mutableStateOf(com.bearinmind.launcher314.data.getDrawerSortOption(context)) }
    var isSortAscending by remember { mutableStateOf(com.bearinmind.launcher314.data.getDrawerSortAscending(context)) }

    // Drawer tabs (user categories) — persisted; selection restored across sessions.
    // Re-read fresh whenever this composition starts (navigating to Settings and
    // back disposes/recreates the drawer, so edits made there are picked up).
    val drawerTabsEnabled = remember { isDrawerTabsEnabled(context) }
    val hideTabbedFromAll = remember { isHideTabbedAppsFromAll(context) }
    val swipeTabsEnabled = remember { isSwipeTabsEnabled(context) }
    var drawerTabs by remember { mutableStateOf(loadDrawerTabs(context)) }
    var selectedDrawerTabId by remember {
        // Never restore a LOCKED tab as the startup selection — that would show
        // its contents without authentication. Fall back to "All".
        val tabs = loadDrawerTabs(context)
        // Issue #96: a configured default tab ("" = All) overrides the last-used one.
        val startId = when (val def = getDefaultDrawerTabId(context)) {
            null -> getSelectedDrawerTabId(context)
            "" -> null
            else -> if (tabs.any { it.id == def }) def else null
        }
        val startLocked = startId != null &&
            tabs.firstOrNull { it.id == startId }?.locked == true
        mutableStateOf(if (startLocked) null else startId)
    }
    // Locked tabs the user has authenticated for in THIS drawer session.
    // Intentionally not persisted — recreating the drawer re-locks them.
    var unlockedTabIds by remember { mutableStateOf(setOf<String>()) }
    // A locked tab pending password entry (its unlock dialog is showing).
    var tabPendingUnlock by remember { mutableStateOf<com.bearinmind.launcher314.ui.drawer.DrawerTab?>(null) }

    // Screen dimensions for animation calculations
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }

    // Folders state
    // Load folders SYNCHRONOUSLY for the initial value (same as drawerTabs
    // above; loadDrawerData is a tiny JSON read). If folders start empty and
    // populate a frame later, apps that live inside folders flash into the grid
    // on open and then vanish once `appsInFolders` fills in — shifting every
    // other icon. That reshuffle read as the drawer "re-sorting" on every open,
    // and became visible once the app-list cache removed the loading spinner
    // that used to mask the folder-load window. The drawer composition is
    // recreated on each open, so this re-reads fresh from disk every time.
    var folders by remember { mutableStateOf(loadDrawerData(context).folders) }

    // Back button: pop to the parent folder first, then close.
    BackHandler(enabled = openFolder != null) {
        val parentId = folderNavStack.lastOrNull()
        if (parentId != null) {
            folderNavStack = folderNavStack.dropLast(1)
            openFolder = folders.firstOrNull { it.id == parentId }
        } else {
            openFolder = null
        }
    }
    // Folder UI fully closed (tap-outside, launch, etc.) → reset the nav stack.
    LaunchedEffect(openFolder) {
        if (openFolder == null) folderNavStack = emptyList()
    }
    // Issue #80: Home button closes an open drawer folder.
    LaunchedEffect(closeFolderTrigger) { if (closeFolderTrigger > 0) openFolder = null }

    // Save folders when changed
    fun saveFolders(newFolders: List<AppFolder>) {
        Log.d("FolderDebug", "saveFolders: saving ${newFolders.size} folders")
        newFolders.forEach { f -> Log.d("FolderDebug", "  folder '${f.name}' (${f.id}): apps=${f.appPackageNames}") }
        folders = newFolders
        saveDrawerData(context, DrawerData(folders = newFolders))
    }

    // Issue #77: a folder created while a custom tab is selected is assigned to that tab so it appears in place.
    fun assignFolderToCurrentTab(folderId: String) {
        val tabId = selectedDrawerTabId ?: return
        val updated = drawerTabs.map { t ->
            if (t.id == tabId) t.copy(packages = t.packages + com.bearinmind.launcher314.data.folderEntry(folderId)) else t
        }
        drawerTabs = updated
        saveDrawerTabs(context, updated)
    }

    // Delete a folder and strip any parent's reference to it; its own
    // sub-folders return to top level.
    fun deleteFolder(folderId: String) {
        val ref = com.bearinmind.launcher314.data.folderEntry(folderId)
        saveFolders(folders.filter { it.id != folderId }.map { f ->
            if (ref in f.appPackageNames) f.copy(appPackageNames = f.appPackageNames - ref) else f
        })
    }

    // Load/refresh app list whenever trigger changes (initial load, package changes).
    LaunchedEffect(appRefreshTrigger) {
        // One icon switch fires several package events; let them settle so a single rescan runs once the final icon is in place (issue #148).
        if (appRefreshTrigger > 0) kotlinx.coroutines.delay(400)
        withContext(Dispatchers.IO) {
            // Cold start with nothing in memory: drop the spinner ASAP by
            // painting the on-disk cache first, then refresh with live truth.
            if (allApps.isEmpty()) {
                val disk = com.bearinmind.launcher314.data.DrawerAppCache.diskApps(context)
                if (disk != null) withContext(Dispatchers.Main) {
                    allApps = disk
                    isLoading = false
                }
            }
            // Issue #151: new pack icons for work-only apps change the icon-pack folder, which makes the check below rescan.
            com.bearinmind.launcher314.helpers.IconPackManager.cacheMissingOtherProfileIcons(context)
            // Issue #115: the drawer is rebuilt after every close; skip the full rescan when nothing changed.
            if (appRefreshTrigger == 0 && allApps.isNotEmpty() &&
                com.bearinmind.launcher314.data.DrawerAppCache.isFresh(context)) return@withContext
            val scanSeq = com.bearinmind.launcher314.data.DrawerAppCache.beginScan(context)
            val apps = getInstalledApps(context)
            com.bearinmind.launcher314.data.DrawerAppCache.update(context, apps)
            com.bearinmind.launcher314.data.DrawerAppCache.markScanned(context, scanSeq)
            // Issue #104: prune tab entries whose package is individually confirmed gone — stored lists drift as apps get uninstalled.
            val pm = context.packageManager
            val installedNow = apps.map { it.packageName }.toSet()
            val prunedTabs = drawerTabs.map { tab ->
                tab.copy(packages = tab.packages.filter { p ->
                    com.bearinmind.launcher314.data.isFolderEntry(p) || p in installedNow ||
                        runCatching { pm.getPackageInfo(p, 0) }.isSuccess
                })
            }
            // Issue #139: uninstalled apps leave drawer folders too, so the apps after them shift back instead of leaving a hole.
            val goneFromFolders = com.bearinmind.launcher314.data.HomeAppScan.goneAmong(
                context, folders.flatMap { it.appPackageNames }, installedNow
            )
            withContext(Dispatchers.Main) {
                allApps = apps
                // Issue #148: an app that switched its icon got a new file at the same path; let icons on screen reload it.
                if (appRefreshTrigger > 0) com.bearinmind.launcher314.data.IconStore.epoch++
                if (prunedTabs != drawerTabs) {
                    drawerTabs = prunedTabs
                    saveDrawerTabs(context, prunedTabs)
                }
                com.bearinmind.launcher314.data.HomeAppScan.pruneDrawerFolders(folders, goneFromFolders)?.let { pruned ->
                    saveFolders(pruned)
                    openFolder = openFolder?.let { open -> pruned.firstOrNull { it.id == open.id } }
                }
                isLoading = false
            }
        }
    }

    // Issue #87: apply per-app renames so the drawer shows, sorts and searches by the custom label.
    val renamedApps by remember {
        derivedStateOf {
            com.bearinmind.launcher314.data.AppCustomizationsVersion.state.intValue
            val custs = com.bearinmind.launcher314.data.loadAppCustomizations(context).customizations
            if (custs.isEmpty()) allApps else allApps.map { a ->
                custs[a.packageName]?.customLabel?.takeIf { it.isNotEmpty() }?.let { a.copy(name = it) } ?: a
            }
        }
    }

    // Get apps that are in folders
    val appsInFolders by remember {
        derivedStateOf {
            folders.flatMap { it.appPackageNames }.toSet()
        }
    }

    // Folders on screen now: all of them on "All", else the ones assigned to the
    // selected tab (stored as "folder:<id>" entries in the tab's packages).
    val visibleFolders by remember {
        derivedStateOf {
            val nested = com.bearinmind.launcher314.data.nestedFolderIds(folders)
            val topLevel = folders.filter { it.id !in nested }
            val tabId = selectedDrawerTabId
            if (drawerTabsEnabled && tabId != null) {
                val ids = drawerTabs.firstOrNull { it.id == tabId }?.packages.orEmpty()
                    .filter { com.bearinmind.launcher314.data.isFolderEntry(it) }
                    .map { com.bearinmind.launcher314.data.folderEntryId(it) }
                    .toSet()
                topLevel.filter { it.id in ids }
            } else topLevel
        }
    }

    // Only apps reachable from those folders leave the grid, so an app tucked in
    // a folder on "All" still shows on a tab it was added to.
    val appsInVisibleFolders by remember {
        derivedStateOf {
            visibleFolders
                .flatMap { com.bearinmind.launcher314.data.folderAndDescendantIds(folders, it.id) }
                .toSet()
                .mapNotNull { id -> folders.firstOrNull { it.id == id } }
                .flatMap { f ->
                    f.appPackageNames.filter {
                        it.isNotEmpty() && !com.bearinmind.launcher314.data.isFolderEntry(it)
                    }
                }
                .toSet()
        }
    }

    // Filter hidden apps and sort based on search query
    // When searching, include apps from folders so they appear in results
    val hiddenApps = remember { com.bearinmind.launcher314.data.getHiddenApps(context) }
    // Pinned apps lead the drawer list (after folders) in the user's drag order.
    val pinnedOrder = remember { com.bearinmind.launcher314.data.getPinnedAppsOrder(context) }
    val pinnedApps = remember { pinnedOrder.toSet() }
    // Issue #79: auto-hide home screen apps from the drawer (search / custom tabs still show them).
    val hideHomeScreenApps = remember { com.bearinmind.launcher314.data.getHideHomeScreenApps(context) }
    val homeScreenPkgs by remember {
        derivedStateOf {
            // Version read subscribes this to every home edit (derived state, not a stale capture).
            com.bearinmind.launcher314.data.HomeScreenDataVersion.state.intValue
            if (hideHomeScreenApps) com.bearinmind.launcher314.data.loadHomeScreenPackages(context) else emptySet()
        }
    }
    val isSearching by remember { derivedStateOf { searchQuery.isNotBlank() } }
    // Per-profile-type chip strip — Personal / Work / Cloned / Private,
    // Kvaesitso-style. Only types with at least one app get a chip; users
    // without a work profile see no chips at all. While searching, the
    // filter is bypassed so results span every profile.
    var selectedProfile by rememberSaveable { mutableStateOf(com.bearinmind.launcher314.helpers.ProfileType.PERSONAL) }
    val availableProfiles by remember {
        derivedStateOf {
            // Stable order: Personal, Work, Cloned, Private, Other.
            val order = listOf(
                com.bearinmind.launcher314.helpers.ProfileType.PERSONAL,
                com.bearinmind.launcher314.helpers.ProfileType.WORK,
                com.bearinmind.launcher314.helpers.ProfileType.CLONE,
                com.bearinmind.launcher314.helpers.ProfileType.PRIVATE,
                com.bearinmind.launcher314.helpers.ProfileType.OTHER
            )
            val present = allApps.map { it.profileType }.toSet()
            order.filter { it in present }
        }
    }
    val hasWorkApps by remember { derivedStateOf { availableProfiles.size > 1 } }
    // Reset to Personal if the currently selected profile disappears
    // (e.g., work profile removed while we were viewing it).
    LaunchedEffect(availableProfiles) {
        if (selectedProfile !in availableProfiles) {
            selectedProfile = com.bearinmind.launcher314.helpers.ProfileType.PERSONAL
        }
    }
    val filteredApps by remember {
        derivedStateOf {
            val availableApps = if (searchQuery.isBlank()) {
                // Pinned apps are exempt from the folder swallow — a pin always shows at the top.
                // Issue #140: folders only show on Personal, so they never swallow a work/clone copy of the same package.
                renamedApps.filter { (it.profileType != com.bearinmind.launcher314.helpers.ProfileType.PERSONAL || it.packageName !in appsInVisibleFolders || it.packageName in pinnedApps) && it.packageName !in hiddenApps }
            } else {
                // When searching, include all apps (even those in folders) so they appear in results
                renamedApps.filter { it.packageName !in hiddenApps }
            }
            // Apply profile filter unless we're searching (search spans all).
            val profileFiltered = if (searchQuery.isBlank() && hasWorkApps) {
                availableApps.filter { it.profileType == selectedProfile }
            } else availableApps
            // Apply drawer-tab filter (user categories) — like profiles, search
            // spans all tabs, so it only applies when not searching.
            val tabFiltered = if (searchQuery.isBlank() && drawerTabsEnabled) {
                if (selectedDrawerTabId != null) {
                    val tabPkgs = drawerTabs.firstOrNull { it.id == selectedDrawerTabId }
                        ?.packages?.toSet()
                    if (tabPkgs != null) profileFiltered.filter { it.packageName in tabPkgs }
                    else profileFiltered
                } else {
                    // "All" tab with the global "Hide added apps from all" mode on:
                    // drop every app that belongs to any tab (pins exempt). Search still finds them.
                    if (!hideTabbedFromAll) profileFiltered
                    else {
                        // Issue #77: apps inside folders assigned to tabs leave "All" too, not just direct tab entries.
                        val hiddenByTabs = drawerTabs.flatMap { t ->
                            t.packages.flatMap { p ->
                                if (com.bearinmind.launcher314.data.isFolderEntry(p)) {
                                    com.bearinmind.launcher314.data.folderAndDescendantIds(folders, com.bearinmind.launcher314.data.folderEntryId(p))
                                        .mapNotNull { id -> folders.firstOrNull { f -> f.id == id } }
                                        .flatMap { f -> f.appPackageNames.filterNot { com.bearinmind.launcher314.data.isFolderEntry(it) } }
                                } else listOf(p)
                            }
                        }.toSet()
                        if (hiddenByTabs.isEmpty()) profileFiltered
                        else profileFiltered.filter { it.packageName !in hiddenByTabs || it.packageName in pinnedApps }
                    }
                }
            } else profileFiltered
            // Issue #79: drop home screen apps from the browsing list only (pins exempt; tabs/search unaffected).
            val homeFiltered = if (searchQuery.isBlank() && homeScreenPkgs.isNotEmpty() &&
                (!drawerTabsEnabled || selectedDrawerTabId == null)) {
                // Issue #140: home rows are personal copies, so a work/clone copy stays.
                tabFiltered.filter { it.profileType != com.bearinmind.launcher314.helpers.ProfileType.PERSONAL || it.packageName !in homeScreenPkgs || it.packageName in pinnedApps }
            } else tabFiltered
            // Choose the search set. Fuzzy matcher only when the user opted in;
            // otherwise the classic case-insensitive substring search. Fuzzy
            // sorts by relevance; classic keeps the user's manual sort.
            val searched = when {
                searchQuery.isBlank() -> homeFiltered
                fuzzySearchEnabled ->
                    com.bearinmind.launcher314.helpers.DrawerSearchMatcher.searchApps(
                        homeFiltered, searchQuery, searchFuzziness,
                        // Recency only feeds the tiebreak when the option is on.
                        if (recentFirstSearch) lastOpenedMap else emptyMap()
                    )
                else -> homeFiltered.filter { app -> app.name.contains(searchQuery, ignoreCase = true) }
            }
            val sorted = when {
                // Fuzzy results are already relevance-ranked (recency baked in).
                searchQuery.isNotBlank() && fuzzySearchEnabled -> searched
                // Search + "recently used first" (#64): most-recently-opened
                // matches first, alphabetical as the tiebreak.
                searchQuery.isNotBlank() && recentFirstSearch -> searched.sortedWith(
                    compareByDescending<AppInfo> {
                        lastOpenedMap[com.bearinmind.launcher314.data.lastOpenedKey(it.packageName, it.userSerial)] ?: 0L
                    }.thenBy { it.name.lowercase() }
                )
                // No query, or classic search without recency: honor the sort option.
                else -> when (currentSortOption) {
                    SortOption.NAME -> if (isSortAscending) searched.sortedBy { it.name.lowercase() } else searched.sortedByDescending { it.name.lowercase() }
                    SortOption.INSTALLED -> if (isSortAscending) searched.sortedBy { it.installTime } else searched.sortedByDescending { it.installTime }
                    SortOption.UPDATED -> if (isSortAscending) searched.sortedBy { it.lastUpdateTime } else searched.sortedByDescending { it.lastUpdateTime }
                    SortOption.SIZE -> if (isSortAscending) searched.sortedBy { it.sizeBytes } else searched.sortedByDescending { it.sizeBytes }
                    SortOption.MANUAL -> if (isSortAscending) searched.sortedBy { it.name.lowercase() } else searched.sortedByDescending { it.name.lowercase() }
                }
            }
            // Pinned apps lead the browsing list (user's drag order); sort applies to the rest, search unaffected.
            if (searchQuery.isBlank() && pinnedApps.isNotEmpty() &&
                (!drawerTabsEnabled || selectedDrawerTabId == null)) {
                val (pinned, rest) = sorted.partition { it.packageName in pinnedApps }
                pinned.sortedBy { pinnedOrder.indexOf(it.packageName) } + rest
            } else sorted
        }
    }

    // Suggested apps (frecency-ranked) for the top-of-drawer card. Personal,
    // non-hidden apps only. The bar is one column narrower than the drawer grid,
    // one row tall; empty when disabled.
    val suggestedApps by remember {
        derivedStateOf {
            if (!suggestedAppsEnabled) return@derivedStateOf emptyList<AppInfo>()
            val now = System.currentTimeMillis()
            val limit = (gridSize - 1).coerceAtLeast(1) // (drawer columns - 1) × 1 row
            renamedApps.asSequence()
                .filter {
                    it.profileType == com.bearinmind.launcher314.helpers.ProfileType.PERSONAL &&
                        it.packageName !in hiddenApps
                }
                .map { app ->
                    val key = com.bearinmind.launcher314.data.lastOpenedKey(app.packageName, app.userSerial)
                    app to com.bearinmind.launcher314.data.frecencyScore(
                        launchCountMap[key] ?: 0, lastOpenedMap[key] ?: 0L, now
                    )
                }
                .filter { it.second > 0.0 }
                .sortedByDescending { it.second }
                .take(limit)
                .map { it.first }
                .toList()
        }
    }

    // Auto-launch single search match after a short typing pause. The
    // LaunchedEffect cancels and restarts on every keystroke, so the
    // delay only completes when the user has stopped typing.
    val autoLaunchSearchEnabled = remember {
        com.bearinmind.launcher314.data.getAutoLaunchSearchResult(context)
    }
    LaunchedEffect(searchQuery, filteredApps, autoLaunchSearchEnabled) {
        if (!autoLaunchSearchEnabled) return@LaunchedEffect
        if (searchQuery.isBlank()) return@LaunchedEffect
        if (filteredApps.size != 1) return@LaunchedEffect
        kotlinx.coroutines.delay(500)
        val target = filteredApps.singleOrNull() ?: return@LaunchedEffect
        launchApp(context, target.packageName, target.userSerial)
    }

    // Animation values
    val animationProgress by animateFloatAsState(
        targetValue = if (isFolderVisible) 1f else 0f,
        // Match Lawnchair's smooth spring-based folder animation.
        // FolderSpringAnimatorSet.kt:
        //   STIFFNESS_SHAPE_POSITION = 380f, DAMPING_SHAPE_POSITION = 0.8f
        animationSpec = spring(
            dampingRatio = 0.8f,
            stiffness = 380f,
            visibilityThreshold = 0.001f
        ),
        label = "folder_animation"
    )

    // Calculate transform origin based on folder position
    val transformOriginX = if (screenWidthPx > 0) clickedFolderPosition.x / screenWidthPx else 0.5f
    val transformOriginY = if (screenHeightPx > 0) clickedFolderPosition.y / screenHeightPx else 0.5f

    // Trigger visual-only close animation when escape starts (uses snapshotFlow
    // so the animation runs to completion even after state changes)
    LaunchedEffect(Unit) {
        snapshotFlow { folderEscapedApp }
            .collect { escaped ->
                if (escaped != null) {
                    // Capture current state for visual animation
                    // Note: compute from State vars directly (not transformOriginX/Y which are
                    // regular vals captured stale by LaunchedEffect(Unit))
                    escapeCloseOriginX = if (screenWidthPx > 0) clickedFolderPosition.x / screenWidthPx else 0.5f
                    escapeCloseOriginY = if (screenHeightPx > 0) clickedFolderPosition.y / screenHeightPx else 0.5f
                    escapeCloseFolderName = openFolder?.name ?: ""
                    escapeCloseApps = openFolder?.appPackageNames
                        ?.filter { it.isNotEmpty() && it != escaped.packageName }
                        ?.mapNotNull { pkg -> allApps.find { it.packageName == pkg } }
                        ?: emptyList()
                    escapeCloseAnim.snapTo(1f)
                    escapeCloseAnim.animateTo(0f, tween(300))
                }
            }
    }

    // Update folder visibility when openFolder changes
    LaunchedEffect(openFolder) {
        if (openFolder != null) {
            // Store the position of the clicked folder
            clickedFolderPosition = folderPositions[openFolder!!.id] ?: Offset(screenWidthPx / 2, screenHeightPx / 2)
            isFolderVisible = true
        }
    }

    // Calculate background with transparency setting
    // 0% = fully opaque (no transparency, solid black background)
    // 100% = fully transparent (see through to home screen behind)
    val drawerTransparency = getDrawerTransparency(LocalContext.current)
    val backgroundAlpha = (100 - drawerTransparency) / 100f
    // When drawBackground = false the host (LauncherWithDrawer) paints the dark
    // all-apps scrim as a separate, non-translating layer (Launcher3 staggers
    // scrim fade vs content fade), so the drawer itself stays transparent.
    val drawerBackground = if (drawBackground)
        Color(0xFF121212).copy(alpha = backgroundAlpha)
    else Color.Transparent

    val resolvedTextColor = run {
        if (globalTextColor != null) {
            val i = globalTextColorIntensity / 100f
            val b = Color(globalTextColor!!)
            Color(b.red * i, b.green * i, b.blue * i, b.alpha)
        } else defaultLabelColor   // contrasts the dynamic Material-You scrim
    }

    val drawerFolderBorder = run {
        val bgc = com.bearinmind.launcher314.data.getGlobalIconBgColor(context)
        val intensity = com.bearinmind.launcher314.data.getGlobalIconBgIntensity(context)
        if (bgc != null) Color(bgc).copy(alpha = (intensity / 100f).coerceIn(0f, 1f))
        else Color.White.copy(alpha = 0.3f)
    }
    val drawerHideIconText = com.bearinmind.launcher314.data.getHideIconTextDrawer(context)
    var folderCustomizationVersion by remember { mutableIntStateOf(0) }
    androidx.compose.runtime.CompositionLocalProvider(
        com.bearinmind.launcher314.ui.theme.LocalLabelTextColor provides resolvedTextColor,
        com.bearinmind.launcher314.ui.theme.LocalFolderBorderColor provides drawerFolderBorder,
        com.bearinmind.launcher314.ui.theme.LocalHideIconText provides drawerHideIconText,
        com.bearinmind.launcher314.ui.theme.LocalFolderCustomizationVersion provides folderCustomizationVersion
    ) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(drawerBackground)
    ) {
        // Main drawer content (always rendered)
        // During escape drag, filter the escaped app out of the source folder's
        // preview. Only the folders belonging to the current view are shown.
        val visibleFolderIds = visibleFolders.map { it.id }.toSet()
        val displayFolders = (if (folderEscapedApp != null && folderEscapedFromFolderId != null) {
            folders.map { f ->
                if (f.id == folderEscapedFromFolderId) {
                    f.copy(appPackageNames = f.appPackageNames - folderEscapedApp!!.packageName)
                } else f
            }
        } else folders).filter { it.id in visibleFolderIds }

        // Folders follow the app sort dropdown; MANUAL falls back to alphabetical
        // on the app side too, so folders match.
        val sortedDisplayFolders = if (!sortFoldersEnabled) displayFolders else when (currentSortOption) {
            SortOption.NAME, SortOption.MANUAL -> if (isSortAscending)
                displayFolders.sortedBy { it.name.lowercase() }
                else displayFolders.sortedByDescending { it.name.lowercase() }
            SortOption.SIZE -> {
                val count = { f: AppFolder -> f.appPackageNames.count { it.isNotEmpty() } }
                if (isSortAscending) displayFolders.sortedBy(count) else displayFolders.sortedByDescending(count)
            }
            // No timestamps on a folder — stored order is creation order.
            SortOption.INSTALLED, SortOption.UPDATED ->
                if (isSortAscending) displayFolders else displayFolders.reversed()
        }

        MainDrawerContent(
            searchQuery = searchQuery,
            onSearchQueryChange = { searchQuery = it },
            isDrawerFullyOpen = isDrawerFullyOpen,
            dismissSearchTrigger = dismissSearchTrigger,
            onSearchFocusChanged = { focused ->
                onSearchActiveChanged(focused)
                // Prevent keyboard from resizing the drawer layout
                val window = (context as? android.app.Activity)?.window
                if (focused) {
                    @Suppress("DEPRECATION")
                    window?.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
                } else {
                    @Suppress("DEPRECATION")
                    window?.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
                }
            },
            isLoading = isLoading,
            // Folders are personal-only (they're created from drawer's personal
            // apps and don't carry a userSerial). Hide them on any non-personal
            // tab so each profile view only shows its own apps. Also hidden
            // during search (search uses a flat app list).
            folders = if (isSearching ||
                    selectedProfile != com.bearinmind.launcher314.helpers.ProfileType.PERSONAL)
                emptyList()
                else sortedDisplayFolders.map { folder ->
                    folder.copy(appPackageNames = folder.appPackageNames.filter { it !in hiddenApps })
                },
            filteredApps = filteredApps,
            allApps = renamedApps,
            gridSize = gridSize,
            iconSize = iconSize,
            labelFontSize = appLabelFontSize,
            labelFontFamily = selectedFontFamily,
            iconConfig = DrawerIconConfig(
                iconClipShape = getIconShape(globalIconShape),
                iconBgColor = globalIconBgColor,
                globalIconShapeName = globalIconShape
            ),
            drawerGridRows = drawerGridRows,
            isPagedMode = isPagedMode,
            currentSortOption = currentSortOption,
            onSortOptionChanged = { currentSortOption = it; com.bearinmind.launcher314.data.setDrawerSortOption(context, it) },
            isSortAscending = isSortAscending,
            onSortDirectionChanged = { isSortAscending = it; com.bearinmind.launcher314.data.setDrawerSortAscending(context, it) },
            onFolderClick = { clickedFolder ->
                // Always use the latest folder from state (UI item may be stale after recent adds)
                val latestFolder = folders.find { it.id == clickedFolder.id } ?: clickedFolder
                Log.d("FolderDebug", "onFolderClick: opening folder '${latestFolder.name}' (${latestFolder.id})")
                Log.d("FolderDebug", "  apps in folder: ${latestFolder.appPackageNames}")
                clickedFolderPosition = folderPositions[latestFolder.id] ?: Offset(screenWidthPx / 2, screenHeightPx / 2)
                openFolder = latestFolder
            },
            onAppClick = { launchApp(context, it.packageName, it.userSerial) },
            onImeSearch = {
                if (autoLaunchSearchEnabled) {
                    filteredApps.firstOrNull()?.let { launchApp(context, it.packageName, it.userSerial) }
                }
            },
            onUninstallApp = { app -> uninstallApp(context, app.packageName) },
            onAppInfo = { app -> openAppInfo(context, app.packageName) },
            onSettingsClick = onSettingsClick,
            onCreateFolderClick = { showCreateFolderDialog = true },
            homeDragCallbacks = HomeDragCallbacks(
                onDragToHome = onDragToHome,
                onDragToHomeMove = onDragToHomeMove,
                onDragToHomeDrop = onDragToHomeDrop
            ),
            isFolderMenuExpanded = globalFolderMenuExpanded,
            onFolderMenuExpandedChange = { globalFolderMenuExpanded = it },
            clearSelectionTrigger = clearSelectionTrigger,
            dropAnimatingPackage = escapeDropApp?.packageName,
            extraCallbacks = DrawerExtraCallbacks(
                onCreateFolderWithApps = { apps ->
                    val newFolder = AppFolder(
                        name = "Folder",
                        appPackageNames = apps.map { it.packageName }
                    )
                    saveFolders(folders + newFolder)
                    assignFolderToCurrentTab(newFolder.id)
                },
                onFolderPositioned = { folderId, position ->
                    folderPositions = folderPositions + (folderId to position)
                },
                onAddAppToFolder = { app, folder ->
                    val updatedFolder = folder.copy(
                        appPackageNames = folder.appPackageNames + app.packageName
                    )
                    Log.d("FolderDebug", "onAddAppToFolder: adding ${app.packageName} to folder '${folder.name}' (${folder.id})")
                    Log.d("FolderDebug", "  old apps: ${folder.appPackageNames}")
                    Log.d("FolderDebug", "  new apps: ${updatedFolder.appPackageNames}")
                    saveFolders(folders.map { if (it.id == folder.id) updatedFolder else it })
                    if (openFolder?.id == folder.id) {
                        openFolder = updatedFolder
                    }
                },
                onDeleteFolder = { folder ->
                    deleteFolder(folder.id)
                },
                onMoveFolderToFolder = { child, parent ->
                    // Nest `child` inside `parent` (guard against cycles/self).
                    val blocked = com.bearinmind.launcher314.data.folderAndDescendantIds(folders, child.id)
                    if (parent.id !in blocked) {
                        val ref = com.bearinmind.launcher314.data.folderEntry(child.id)
                        saveFolders(folders.map { f ->
                            if (f.id == parent.id && ref !in f.appPackageNames)
                                f.copy(appPackageNames = f.appPackageNames + ref)
                            else f
                        })
                    }
                },
                allFolders = folders,
                sortFoldersWithApps = sortFoldersEnabled,
                onFolderCustomizationChanged = { folderCustomizationVersion++ },
                onAddToHome = onAddToHome,
                onAddFolderToHome = onAddFolderToHome,
                onBulkAddToFolder = { apps, folder ->
                    val updatedFolder = folder.copy(
                        appPackageNames = folder.appPackageNames + apps.map { it.packageName }
                    )
                    saveFolders(folders.map { if (it.id == folder.id) updatedFolder else it })
                    if (openFolder?.id == folder.id) {
                        openFolder = updatedFolder
                    }
                },
                onDropTargetPositioned = { pos, size ->
                    if (escapeDropApp != null && escapeDropTargetPos == null) {
                        escapeDropTargetPos = pos
                        escapeDropTargetSize = size
                        folderEscapeScope.launch {
                            escapeDropAnim.snapTo(0f)
                            escapeDropAnim.animateTo(1f, tween(300, easing = FastOutSlowInEasing))
                            escapeDropApp = null
                        }
                    }
                },
                onCustomizeApp = { app -> customizingDrawerApp = app },
                availableProfiles = availableProfiles,
                selectedProfile = selectedProfile,
                onSelectedProfileChange = { selectedProfile = it },
                tabsEnabled = drawerTabsEnabled,
                swipeTabsEnabled = swipeTabsEnabled,
                drawerTabs = drawerTabs,
                selectedTabId = selectedDrawerTabId,
                onTabSelected = { id ->
                    // Central lock gate — chips AND swipe-between-tabs land here.
                    val target = if (id != null) drawerTabs.firstOrNull { it.id == id } else null
                    if (target?.locked == true && id !in unlockedTabIds) {
                        tabPendingUnlock = target
                    } else {
                        selectedDrawerTabId = id
                        setSelectedDrawerTabId(context, id)
                    }
                },
                onTabsChanged = { updated ->
                    drawerTabs = updated
                    saveDrawerTabs(context, updated)
                    // If the selected tab was deleted, fall back to "All".
                    if (selectedDrawerTabId != null && updated.none { it.id == selectedDrawerTabId }) {
                        selectedDrawerTabId = null
                        setSelectedDrawerTabId(context, null)
                    }
                },
                suggestedApps = suggestedApps,
                suggestedColumns = (gridSize - 1).coerceAtLeast(1)
            ),
            escapeHoverState = EscapeHoverState(
                folderId = if (escapeHoveredFolderId != null && folderEscapedApp != null) escapeHoveredFolderId else null,
                iconPath = if (escapeHoveredFolderId != null && folderEscapedApp != null) folderEscapedApp?.iconPath else null,
                dropZoneBoundsRef = drawerDropZoneBoundsState,
                isEscapeDragActive = folderEscapedApp != null,
                isInDropZone = escapeInDropZone
            )
        )

        // Password prompt for opening a locked tab (chips + swipe both route here).
        tabPendingUnlock?.let { tab ->
            com.bearinmind.launcher314.ui.drawer.UnlockTabDialog(
                tab = tab,
                onSuccess = {
                    unlockedTabIds = unlockedTabIds + tab.id
                    selectedDrawerTabId = tab.id
                    setSelectedDrawerTabId(context, tab.id)
                    tabPendingUnlock = null
                },
                onDismiss = { tabPendingUnlock = null }
            )
        }

        // Folder content overlay — Lawnchair / Neo Launcher style: a bounded
        // rounded card opens near the tapped folder icon, wallpaper + drawer
        // stay visible behind a 50% dim. Card is 85% of screen width capped
        // at 400dp; height fixed at 65% so the inner header (33%) + grid
        // (67%) layout keeps its proportions.
        if (openFolder != null || animationProgress > 0f) {
            openFolder?.let { currentFolder ->
                val drawerFolderDensity = LocalDensity.current
                val drawerFolderConfig = LocalConfiguration.current
                val fScreenWpx = with(drawerFolderDensity) { drawerFolderConfig.screenWidthDp.dp.toPx() }
                val fScreenHpx = with(drawerFolderDensity) { drawerFolderConfig.screenHeightDp.dp.toPx() }
                val fMaxWpx = with(drawerFolderDensity) { 320.dp.toPx() }
                val fPopupWpx = (fScreenWpx * 0.72f).coerceAtMost(fMaxWpx)
                val fTitleBarPx = with(drawerFolderDensity) { 52.dp.toPx() }
                val fPopupHpx = fScreenHpx * 0.38f + fTitleBarPx
                val fSafePx = with(drawerFolderDensity) { 16.dp.toPx() }
                val fIconSidePx = with(drawerFolderDensity) { iconSize.dp.toPx() }
                val fIconTopPx = clickedFolderPosition.y - fIconSidePx / 2f
                val fIconBottomPx = clickedFolderPosition.y + fIconSidePx / 2f
                val fGoesAbove = fIconTopPx - fPopupHpx - fSafePx >= fSafePx ||
                    (fIconBottomPx + fPopupHpx + fSafePx > fScreenHpx - fSafePx)
                val fPopupY = if (fGoesAbove) {
                    (fIconBottomPx - fPopupHpx).coerceAtLeast(fSafePx)
                } else {
                    fIconTopPx.coerceAtMost(fScreenHpx - fPopupHpx - fSafePx)
                }
                val fCenteredLeft = clickedFolderPosition.x - fPopupWpx / 2f
                val fPopupX = fCenteredLeft.coerceIn(fSafePx, (fScreenWpx - fPopupWpx - fSafePx).coerceAtLeast(fSafePx))
                // Pivot at icon center, initial scale = icon-size / popup-size
                // for the rect-reveal-from-icon effect.
                val fPivotPxX = (clickedFolderPosition.x - fPopupX).coerceIn(0f, fPopupWpx)
                val fPivotPxY = (clickedFolderPosition.y - fPopupY).coerceIn(0f, fPopupHpx)
                val fPivotX = if (fPopupWpx > 0f) fPivotPxX / fPopupWpx else 0.5f
                val fPivotY = if (fPopupHpx > 0f) fPivotPxY / fPopupHpx else 0.5f
                val fInitialScaleX = if (fPopupWpx > 0f)
                    (fIconSidePx / fPopupWpx).coerceIn(0.01f, 1f) else 0.1f
                val fInitialScaleY = if (fPopupHpx > 0f)
                    (fIconSidePx / fPopupHpx).coerceIn(0.01f, 1f) else 0.1f

                // Dim backdrop — tap-outside closes the folder. Dim alpha
                // tracks progress directly so dim + popup animate in sync,
                // no two-step.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = animationProgress }
                        .background(Color.Black.copy(alpha = 0.5f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { isFolderVisible = false }
                )
                Box(
                    modifier = Modifier
                        .offset { IntOffset(fPopupX.roundToInt(), fPopupY.roundToInt()) }
                        .size(
                            width = with(drawerFolderDensity) { fPopupWpx.toDp() },
                            height = with(drawerFolderDensity) { fPopupHpx.toDp() }
                        )
                        // graphicsLayer MUST come before .clip and
                        // .background — otherwise the bg is drawn OUTSIDE
                        // the layer and snaps to full opacity instantly
                        // while only the apps inside animate.
                        .graphicsLayer {
                            // During escape drag: freeze scale at 1 to avoid
                            // pointer coordinate distortion, hide with alpha=0.
                            if (folderEscapedApp != null) {
                                scaleX = 1f
                                scaleY = 1f
                                alpha = 0f
                            } else {
                                transformOrigin = TransformOrigin(fPivotX, fPivotY)
                                scaleX = fInitialScaleX + (1f - fInitialScaleX) * animationProgress
                                scaleY = fInitialScaleY + (1f - fInitialScaleY) * animationProgress
                                alpha = animationProgress
                            }
                        }
                        .clip(RoundedCornerShape(20.dp))
                        // Issue #112: same folder transparency as the home popup.
                        .background(MaterialTheme.colorScheme.background.copy(
                            alpha = com.bearinmind.launcher314.data.folderCardAlpha(context)
                        ))
                ) {
                    FolderContentScreen(
                        folder = currentFolder.copy(
                            appPackageNames = currentFolder.appPackageNames.filter { it !in hiddenApps }
                        ),
                        allApps = renamedApps,
                        gridSize = gridSize,
                        drawerIconSize = iconSize,
                        popupWidthDp = with(drawerFolderDensity) { fPopupWpx.toDp().value },
                        popupHeightDp = with(drawerFolderDensity) { fPopupHpx.toDp().value },
                        labelFontSize = appLabelFontSize,
                        labelFontFamily = selectedFontFamily,
                        iconClipShape = getIconShape(globalIconShape),
                        iconBgColor = globalIconBgColor,
                        globalIconShapeName = globalIconShape,
                        onBack = {
                            isFolderVisible = false
                            // Delay clearing openFolder until animation completes
                        },
                        onRemoveApp = { packageName ->
                            val updatedFolder = currentFolder.copy(
                                appPackageNames = currentFolder.appPackageNames - packageName
                            )
                            saveFolders(folders.map { if (it.id == updatedFolder.id) updatedFolder else it })
                            openFolder = updatedFolder
                        },
                        onRemoveApps = { packageNames ->
                            val updatedFolder = currentFolder.copy(
                                appPackageNames = currentFolder.appPackageNames - packageNames.toSet()
                            )
                            saveFolders(folders.map { if (it.id == updatedFolder.id) updatedFolder else it })
                            openFolder = updatedFolder
                        },
                        onUninstallApp = { app -> uninstallApp(context, app.packageName) },
                        onAppInfo = { app -> openAppInfo(context, app.packageName) },
                        onCustomizeApp = { app -> customizingDrawerApp = app },
                        onDeleteFolder = {
                            deleteFolder(currentFolder.id)
                            isFolderVisible = false
                        },
                        onRenameFolder = { newName ->
                            val updatedFolder = currentFolder.copy(name = newName)
                            saveFolders(folders.map { if (it.id == updatedFolder.id) updatedFolder else it })
                            openFolder = updatedFolder
                        },
                        folders = folders,
                        onOpenSubFolder = { subFolder ->
                            folderNavStack = folderNavStack + currentFolder.id
                            openFolder = folders.firstOrNull { it.id == subFolder.id } ?: subFolder
                        },
                        onRemoveSubFolder = { subFolderId ->
                            // Un-nest: drop the reference; the sub-folder reappears at top level.
                            val ref = com.bearinmind.launcher314.data.folderEntry(subFolderId)
                            val updatedFolder = currentFolder.copy(
                                appPackageNames = currentFolder.appPackageNames - ref
                            )
                            saveFolders(folders.map { if (it.id == updatedFolder.id) updatedFolder else it })
                            openFolder = updatedFolder
                        },
                        onCreateSubFolder = { draggedPkg, targetPkg ->
                            // Center drop on an app: fold both into a new sub-folder at the target's slot.
                            val newSub = AppFolder(name = "Folder", appPackageNames = listOf(targetPkg, draggedPkg))
                            val updatedFolder = currentFolder.copy(
                                appPackageNames = currentFolder.appPackageNames
                                    .map { if (it == targetPkg) com.bearinmind.launcher314.data.folderEntry(newSub.id) else it }
                                    .map { if (it == draggedPkg) "" else it }
                                    .dropLastWhile { it.isEmpty() }
                            )
                            saveFolders(folders.map { if (it.id == updatedFolder.id) updatedFolder else it } + newSub)
                            openFolder = updatedFolder
                        },
                        onMoveToFolder = { packageName, targetFolder ->
                            // Remove from current folder
                            val updatedCurrentFolder = currentFolder.copy(
                                appPackageNames = currentFolder.appPackageNames - packageName
                            )
                            // Add to target folder
                            val updatedTargetFolder = targetFolder.copy(
                                appPackageNames = targetFolder.appPackageNames + packageName
                            )
                            // Update both folders
                            saveFolders(folders.map { folder ->
                                when (folder.id) {
                                    currentFolder.id -> updatedCurrentFolder
                                    targetFolder.id -> updatedTargetFolder
                                    else -> folder
                                }
                            })
                            openFolder = updatedCurrentFolder
                        },
                        onMoveAppsToFolder = { packageNames, targetFolder ->
                            // Remove from current folder
                            val updatedCurrentFolder = currentFolder.copy(
                                appPackageNames = currentFolder.appPackageNames - packageNames.toSet()
                            )
                            // Add to target folder
                            val updatedTargetFolder = targetFolder.copy(
                                appPackageNames = targetFolder.appPackageNames + packageNames
                            )
                            // Update both folders
                            saveFolders(folders.map { folder ->
                                when (folder.id) {
                                    currentFolder.id -> updatedCurrentFolder
                                    targetFolder.id -> updatedTargetFolder
                                    else -> folder
                                }
                            })
                            openFolder = updatedCurrentFolder
                        },
                        isFolderMenuExpanded = globalFolderMenuExpanded,
                        onFolderMenuExpandedChange = { globalFolderMenuExpanded = it },
                        onAddToHome = onAddToHome,
                        onReorderApps = { newAppNames ->
                            val updatedFolder = currentFolder.copy(appPackageNames = newAppNames)
                            saveFolders(folders.map { if (it.id == updatedFolder.id) updatedFolder else it })
                            openFolder = updatedFolder
                        },
                        onEscapeToDrawer = { app, dragAbsPos ->
                            // Start escape: show overlay on finger, start folder close animation
                            folderEscapedApp = app
                            folderEscapedFromFolderId = currentFolder.id
                            folderEscapeDragPos = dragAbsPos
                            // Start smooth close animation immediately
                            isFolderVisible = false
                        },
                        onEscapeDragMove = { absPos ->
                            folderEscapeDragPos = absPos
                            if (escapeTransferredToHome) {
                                // Already transferred — forward position to home screen
                                onDragToHomeMove(absPos)
                            } else {
                                // Check drop zone (drag-to-home)
                                val wasInZone = escapeInDropZone
                                val dzBounds = drawerDropZoneBoundsState.value
                                escapeInDropZone = dzBounds != Rect.Zero &&
                                    dzBounds.contains(absPos)
                                if (escapeInDropZone && !wasInZone) {
                                    escapeHoveredFolderId = null
                                    escapePendingHomeJob?.cancel()
                                    escapePendingHomeJob = folderEscapeScope.launch {
                                        delay(600)
                                        if (escapeInDropZone && folderEscapedApp != null) {
                                            onDragToHome(folderEscapedApp!!, absPos)
                                            escapeTransferredToHome = true
                                        }
                                    }
                                } else if (!escapeInDropZone && wasInZone) {
                                    escapePendingHomeJob?.cancel()
                                    escapePendingHomeJob = null
                                }
                                // Detect folder hover (only when not in drop zone)
                                if (!escapeInDropZone) {
                                    val cellApproxSize = with(density) { iconSize.dp.toPx() } * 1.5f
                                    escapeHoveredFolderId = folderPositions.entries.firstOrNull { (folderId, centerPos) ->
                                        val half = cellApproxSize / 2f
                                        absPos.x in (centerPos.x - half)..(centerPos.x + half) &&
                                            absPos.y in (centerPos.y - half)..(centerPos.y + half)
                                    }?.key
                                }
                            }
                        },
                        onEscapeDragEnd = {
                            val escapedApp = folderEscapedApp
                            val folderId = folderEscapedFromFolderId
                            val targetFolderId = escapeHoveredFolderId

                            // Cancel any pending home transfer
                            escapePendingHomeJob?.cancel()
                            escapePendingHomeJob = null

                            if (escapeTransferredToHome) {
                                // Dropped on home screen — keep app in folder, just signal drop
                                onDragToHomeDrop()
                                escapeTransferredToHome = false
                                escapeInDropZone = false
                                escapeHoveredFolderId = null
                                folderEscapedFromFolderId = null
                                folderEscapedApp = null
                                openFolder = null
                            } else if (targetFolderId != null) {
                                // Persist folder changes
                                if (escapedApp != null && folderId != null) {
                                    if (targetFolderId != folderId) {
                                        val updatedFolders = folders.map { f ->
                                            when {
                                                f.id == folderId ->
                                                    f.copy(appPackageNames = f.appPackageNames - escapedApp.packageName)
                                                f.id == targetFolderId && escapedApp.packageName !in f.appPackageNames ->
                                                    f.copy(appPackageNames = f.appPackageNames + escapedApp.packageName)
                                                else -> f
                                            }
                                        }
                                        saveFolders(updatedFolders)
                                    }
                                }
                                // Shrink animation into folder
                                val folderCenter = folderPositions[targetFolderId]
                                escapeDropApp = folderEscapedApp
                                escapeDropStartPos = folderEscapeDragPos
                                escapeDropTargetPos = folderCenter
                                escapeDropTargetSize = IntSize.Zero
                                escapeDropToFolder = true
                                folderEscapeScope.launch {
                                    escapeDropAnim.snapTo(0f)
                                    escapeDropAnim.animateTo(1f, tween(400, easing = FastOutSlowInEasing))
                                    escapeDropApp = null
                                    escapeDropToFolder = false
                                }
                                escapeInDropZone = false
                                escapeHoveredFolderId = null
                                folderEscapedFromFolderId = null
                                folderEscapedApp = null
                                openFolder = null
                            } else {
                                // Dropped on drawer — remove from folder, animate to grid cell
                                if (escapedApp != null && folderId != null) {
                                    val folder = folders.find { it.id == folderId }
                                    if (folder != null) {
                                        val updatedFolder = folder.copy(
                                            appPackageNames = folder.appPackageNames - escapedApp.packageName
                                        )
                                        saveFolders(folders.map { if (it.id == folderId) updatedFolder else it })
                                    }
                                }
                                escapeDropApp = folderEscapedApp
                                escapeDropStartPos = folderEscapeDragPos
                                escapeDropTargetPos = null
                                escapeInDropZone = false
                                folderEscapedFromFolderId = null
                                folderEscapedApp = null
                                openFolder = null
                            }
                        }
                    )
                }
            }
        }

        // Visual-only escape close animation — separate from interactive overlay
        // so the close animation can scale/fade without distorting pointer coordinates
        if (escapeCloseAnim.value > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = escapeCloseAnim.value
                        scaleX = p
                        scaleY = p
                        alpha = p
                        transformOrigin = TransformOrigin(
                            escapeCloseOriginX.coerceIn(0f, 1f),
                            escapeCloseOriginY.coerceIn(0f, 1f)
                        )
                    }
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Header area (visual only)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(0.33f)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = escapeCloseFolderName,
                            fontSize = 42.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    // Content area with app icons (visual only)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp)
                        ) {
                            val cols = gridSize
                            val rows = maxOf(cols, (escapeCloseApps.size + cols - 1) / cols)
                            for (row in 0 until rows) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                ) {
                                    for (col in 0 until cols) {
                                        val idx = row * cols + col
                                        val app = escapeCloseApps.getOrNull(idx)
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (app != null) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    AsyncImage(
                                                        model = java.io.File(app.iconPath),
                                                        contentDescription = app.name,
                                                        contentScale = ContentScale.Fit,
                                                        modifier = Modifier.size(iconSize.dp)
                                                    )
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = app.name,
                                                        fontSize = appLabelFontSize,
                                                        fontFamily = selectedFontFamily ?: FontFamily.Default,
                                                        color = Color.White,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        textAlign = TextAlign.Center,
                                                        modifier = Modifier.fillMaxWidth()
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Drag overlay for app escaped from folder — rendered above everything
        // Hidden when transferred to home screen (home screen renders its own overlay)
        if (folderEscapedApp != null && !escapeTransferredToHome) {
            val escapedApp = folderEscapedApp!!
            val dragDensity = LocalDensity.current
            val escIconSize = with(dragDensity) { iconSize.dp.toPx() }
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (folderEscapeDragPos.x - escIconSize / 2).toInt(),
                            (folderEscapeDragPos.y - escIconSize / 2).toInt()
                        )
                    }
                    .size(iconSize.dp)
                    .zIndex(1000f)
                    .graphicsLayer {
                        scaleX = 1.1f
                        scaleY = 1.1f
                        alpha = 0.9f
                    }
            ) {
                AsyncImage(
                    model = java.io.File(escapedApp.iconPath),
                    contentDescription = escapedApp.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Drop animation — icon flies to grid cell, shrinks into folder, or fades to bottom-center
        if (escapeDropApp != null) {
            val dropApp = escapeDropApp!!
            val dropDensity = LocalDensity.current
            val escIconSizePx = with(dropDensity) { iconSize.dp.toPx() }
            val p = escapeDropAnim.value
            val targetPos = escapeDropTargetPos
            val isFolderDrop = escapeDropToFolder && targetPos != null
            val isOffPage = !escapeDropToFolder && targetPos != null && escapeDropTargetSize == IntSize.Zero
            // Interpolate position
            val currentX = if (targetPos != null) {
                val endX = when {
                    isFolderDrop -> targetPos.x  // folder center
                    isOffPage -> targetPos.x     // bottom-center
                    else -> targetPos.x + escapeDropTargetSize.width / 2f  // grid cell center
                }
                escapeDropStartPos.x + (endX - escapeDropStartPos.x) * p
            } else escapeDropStartPos.x
            val currentY = if (targetPos != null) {
                val endY = when {
                    isFolderDrop -> targetPos.y  // folder center
                    isOffPage -> targetPos.y     // bottom-center
                    else -> targetPos.y + escapeDropTargetSize.height / 3f  // grid cell
                }
                escapeDropStartPos.y + (endY - escapeDropStartPos.y) * p
            } else escapeDropStartPos.y
            // Scale
            val currentScale = when {
                isFolderDrop -> 1.1f * (1f - p * 0.75f) // shrink from 1.1 to ~0.275 (like normal folder drop)
                isOffPage -> 1.1f * (1f - p)             // shrink to 0
                else -> 1.1f - 0.1f * p                  // 1.1 → 1.0
            }
            // Alpha
            val currentAlpha = when {
                isFolderDrop -> (1f - p).coerceAtLeast(0f)  // fade out
                isOffPage -> (1f - p).coerceAtLeast(0f)     // fade out
                else -> 0.9f + 0.1f * p                     // 0.9 → 1.0
            }
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (currentX - escIconSizePx / 2).toInt(),
                            (currentY - escIconSizePx / 2).toInt()
                        )
                    }
                    .size(iconSize.dp)
                    .zIndex(999f)
                    .graphicsLayer {
                        scaleX = currentScale
                        scaleY = currentScale
                        alpha = currentAlpha
                    }
            ) {
                AsyncImage(
                    model = java.io.File(dropApp.iconPath),
                    contentDescription = dropApp.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    // Fallback: if the drop target cell isn't composed (e.g., on a different page in paged mode),
    // onDropTargetPositioned will never fire. Animate icon toward bottom-center and fade out.
    LaunchedEffect(escapeDropApp) {
        if (escapeDropApp != null) {
            delay(100) // give composition time to fire onDropTargetPositioned
            if (escapeDropTargetPos == null) {
                // Target cell not visible — animate toward bottom-center (page dots area)
                escapeDropTargetPos = Offset(screenWidthPx / 2f, screenHeightPx)
                escapeDropTargetSize = IntSize.Zero
                folderEscapeScope.launch {
                    escapeDropAnim.snapTo(0f)
                    escapeDropAnim.animateTo(1f, tween(600, easing = FastOutSlowInEasing))
                    escapeDropApp = null
                }
            }
        }
    }

    // Clear openFolder after close animation completes — but NOT during an
    // active escape drag (removing the composable while pointer is down crashes)
    LaunchedEffect(animationProgress) {
        if (animationProgress == 0f && !isFolderVisible && openFolder != null && folderEscapedApp == null) {
            openFolder = null
        }
    }

    // Create Folder Dialog
    if (showCreateFolderDialog) {
        CreateFolderDialog(
            onDismiss = {
                showCreateFolderDialog = false
                appsToMoveToNewFolder = emptyList()
                clearSelectionTrigger++
            },
            onCreate = { folderName ->
                // Create folder with apps if any were selected/highlighted
                val newFolder = AppFolder(
                    name = folderName,
                    appPackageNames = appsToMoveToNewFolder.map { it.packageName }
                )
                saveFolders(folders + newFolder)
                assignFolderToCurrentTab(newFolder.id)
                showCreateFolderDialog = false
                appsToMoveToNewFolder = emptyList()
                clearSelectionTrigger++
            }
        )
    }
    } // CompositionLocalProvider
}

// MainDrawerContent moved to MainDrawerContent.kt
// FolderItem, FolderPreviewIcon, SelectableAppItem, CreateFolderDialog moved to DrawerAppItems.kt
// FolderContentScreen moved to DrawerFolderContent.kt


// Storage functions moved to data/DrawerStorage.kt
// drawableToBitmap, saveBitmapToFile moved to data/HomeScreenStorage.kt
// launchApp moved to data/HomeScreenStorage.kt

