package com.bearinmind.launcher314.ui.drawer

import android.util.Log
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.bearinmind.launcher314.data.AppFolder
import com.bearinmind.launcher314.data.AppInfo
import com.bearinmind.launcher314.data.launchApp
import com.bearinmind.launcher314.helpers.getOrGenerateBgColorShapedIcon
import com.bearinmind.launcher314.helpers.getOrGenerateGlobalShapedIcon
import com.bearinmind.launcher314.helpers.rememberHapticFeedback
import com.bearinmind.launcher314.ui.components.AnimatedPopup
import com.bearinmind.launcher314.ui.components.IconBoundsRef
import com.bearinmind.launcher314.ui.components.GridCellHoverIndicator
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
internal fun FolderContentScreen(
    folder: AppFolder,
    allApps: List<AppInfo>,
    gridSize: Int,
    drawerIconSize: Int,
    // Issue #114: the popup's real size — cells were computed against full screen width.
    popupWidthDp: Float = 0f,
    popupHeightDp: Float = 0f,
    labelFontSize: androidx.compose.ui.unit.TextUnit = 12.sp,
    labelFontFamily: FontFamily? = null,
    onBack: () -> Unit,
    onRemoveApp: (String) -> Unit,
    onRemoveApps: (List<String>) -> Unit = {},
    onUninstallApp: (AppInfo) -> Unit = {},
    onAppInfo: (AppInfo) -> Unit = {},
    onCustomizeApp: (AppInfo) -> Unit = {},
    onDeleteFolder: () -> Unit,
    onRenameFolder: (String) -> Unit,
    folders: List<AppFolder> = emptyList(),
    onMoveToFolder: (String, AppFolder) -> Unit = { _, _ -> },
    onMoveAppsToFolder: (List<String>, AppFolder) -> Unit = { _, _ -> },
    // Sub-folders (issue #71): tap opens, long-press menu un-nests.
    onOpenSubFolder: (AppFolder) -> Unit = {},
    onRemoveSubFolder: (String) -> Unit = {},
    // Drop on an app's CENTER makes a sub-folder of the two (dragged, target).
    onCreateSubFolder: (String, String) -> Unit = { _, _ -> },
    isFolderMenuExpanded: Boolean = false,
    onFolderMenuExpandedChange: (Boolean) -> Unit = {},
    onAddToHome: (AppInfo) -> Unit = {},
    onReorderApps: (List<String>) -> Unit = {},
    onEscapeToDrawer: (AppInfo, Offset) -> Unit = { _, _ -> },
    onEscapeDragMove: (Offset) -> Unit = {},
    onEscapeDragEnd: () -> Unit = {},
    iconClipShape: androidx.compose.ui.graphics.Shape? = null,
    iconBgColor: Int? = null,
    globalIconShapeName: String? = null
) {
    val context = LocalContext.current
    // Folder card text: custom label color if set, else contrast with the card
    val cardTextColor = if (com.bearinmind.launcher314.data.getGlobalTextColor(context) != null) com.bearinmind.launcher314.ui.theme.LocalLabelTextColor.current else MaterialTheme.colorScheme.onBackground
    val hapticFeedback = rememberHapticFeedback()
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val currentOnEscapeToDrawer by rememberUpdatedState(onEscapeToDrawer)
    val currentOnEscapeDragMove by rememberUpdatedState(onEscapeDragMove)
    val currentOnEscapeDragEnd by rememberUpdatedState(onEscapeDragEnd)

    // Multi-select state for apps in folder
    var selectedAppPackages by remember { mutableStateOf<Set<String>>(emptySet()) }

    // Inline editing state
    var isEditing by remember { mutableStateOf(false) }
    var editedName by remember(folder.name) {
        mutableStateOf(TextFieldValue(folder.name, TextRange(folder.name.length)))
    }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    // Auto-save folder name as user types (debounced)
    LaunchedEffect(editedName.text) {
        if (editedName.text != folder.name && editedName.text.isNotBlank()) {
            kotlinx.coroutines.delay(300)
            onRenameFolder(editedName.text)
        }
    }

    val folderApps = remember(folder, allApps) {
        allApps.filter { it.packageName in folder.appPackageNames }
    }

    // Position-based cell map: cellIndex → packageName (supports empty cells/gaps)
    var folderCellMap by remember(folder.id) {
        val map = folder.appPackageNames.withIndex()
            .filter { it.value.isNotEmpty() }
            .associate { it.index to it.value }
        Log.d("FolderDebug", "FolderContentScreen remember(${folder.id}): init cellMap from ${folder.appPackageNames} -> $map")
        mutableStateOf(map)
    }
    LaunchedEffect(folder.appPackageNames) {
        val map = folder.appPackageNames.withIndex()
            .filter { it.value.isNotEmpty() }
            .associate { it.index to it.value }
        Log.d("FolderDebug", "FolderContentScreen LaunchedEffect: updating cellMap from ${folder.appPackageNames} -> $map")
        folderCellMap = map
    }

    // Save helper: convert cell map back to ordered list
    fun saveCellMap(map: Map<Int, String>) {
        val maxIdx = if (map.isEmpty()) -1 else map.keys.max()
        val ordered = if (maxIdx >= 0) {
            (0..maxIdx).map { idx -> map[idx] ?: "" }.dropLastWhile { it.isEmpty() }
        } else emptyList()
        onReorderApps(ordered)
    }

    // Issue #114: the popup is ~72% of the screen, so the drawer's column count starves the cells — cap to what fits.
    val screenWidthDp = configuration.screenWidthDp.toFloat()
    val screenHeightDp = configuration.screenHeightDp.toFloat()
    val contentWidthDp = if (popupWidthDp > 0f) popupWidthDp else screenWidthDp
    val folderContentHeight = if (popupHeightDp > 0f) popupHeightDp - 52f else screenHeightDp * 0.67f
    val gridColumns = ((contentWidthDp - 32f) / (drawerIconSize + 8f)).toInt()
        .coerceIn(2, gridSize.coerceAtLeast(2))
    val maxOccupied = if (folderCellMap.isEmpty()) 0 else folderCellMap.keys.max() + 1
    val gridRows = ((maxOccupied + gridColumns - 1) / gridColumns + 1).coerceAtLeast(2)
    val cellWidth = (contentWidthDp - 32f) / gridColumns
    val fitCellHeight = (folderContentHeight - 32f) / gridRows
    // Icons shrink to their cell (home's rule) instead of overflowing onto the row above, unless the user turned shrinking off.
    val shrinkIcons = com.bearinmind.launcher314.data.getFolderShrinkIcons(context)
    val fullIconSize = if (shrinkIcons) minOf(drawerIconSize.toFloat(), cellWidth * 0.82f) else drawerIconSize.toFloat()
    // Issue #114: big folders squeezed icons to a third with labels overlapping — below 80% icon + its label, scroll instead.
    val minIconSize = if (shrinkIcons) fullIconSize * 0.8f else fullIconSize
    val labelLineDp = maxOf(16f, (if (labelFontSize.isSp) labelFontSize.value else 12f) * 1.25f) * density.fontScale
    val minCellHeight = maxOf(minIconSize / 0.58f, minIconSize + 4f + labelLineDp + 12f)
    val folderScrolls = fitCellHeight < minCellHeight
    val cellHeight = if (folderScrolls) minCellHeight else fitCellHeight
    val iconSize = (if (shrinkIcons) minOf(fullIconSize, cellHeight * 0.58f) else fullIconSize)
        .toInt().coerceAtLeast(1)
    val folderScroll = remember(folder.id) { androidx.compose.foundation.ScrollState(0) }
    // Leftover folder scroll must not reach the drawer: a slow drag past the folder's top closed the whole drawer.
    val folderScrollBlocker = remember {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource) = available
            override suspend fun onPostFling(consumed: androidx.compose.ui.unit.Velocity, available: androidx.compose.ui.unit.Velocity) = available
        }
    }
    // A scrolled folder isn't "at the top": a swipe-down scrolls it back instead of closing the drawer.
    DisposableEffect(folderScroll, folderScrolls) {
        com.bearinmind.launcher314.ui.components.DrawerListState.folderCanScrollUp = { folderScrolls && folderScroll.value > 0 }
        onDispose { com.bearinmind.launcher314.ui.components.DrawerListState.folderCanScrollUp = { false } }
    }
    val cellBasis = minOf(cellWidth, cellHeight)
    val markerHalfSize = (cellBasis * 0.073f).dp
    val plusMarkerSize = (cellBasis * 0.146f).dp
    val plusMarkerFont = (cellBasis * 0.122f).sp
    val hoverCornerRadius = (cellBasis * 0.146f).dp

    // Drag state
    val folderScope = rememberCoroutineScope()
    var draggedPkg by remember { mutableStateOf<String?>(null) }
    var draggedCellIdx by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var dragOriginalCellPos by remember { mutableStateOf<Offset?>(null) }
    var hoveredCell by remember { mutableStateOf<Int?>(null) }
    val cellPositions = remember { mutableStateMapOf<Int, Offset>() }
    var cellSize by remember { mutableStateOf(IntSize.Zero) }
    // Launcher3's fold zone: within 0.55x icon size of an occupied cell's center = make/join a sub-folder.
    var folderCreateTargetCell by remember { mutableStateOf<Int?>(null) }
    val folderCreateRadiusPx = with(density) { (iconSize * 0.55f).dp.toPx() }
    // Drop animation
    var isDropAnimating by remember { mutableStateOf(false) }
    val dropAnimProgress = remember { Animatable(0f) }
    var dropStartOffset by remember { mutableStateOf(Offset.Zero) }
    var dropTargetOffset by remember { mutableStateOf(Offset.Zero) }
    val isDraggingInFolder = draggedPkg != null && !isDropAnimating
    var escapedToDrawer by remember { mutableStateOf(false) }

    // Context menu state
    var contextMenuCellIdx by remember { mutableStateOf<Int?>(null) }

    // Root overlay position
    var folderRootPos by remember { mutableStateOf(Offset.Zero) }

    // Header drop zone — drag app here to remove from folder
    var headerBottomY by remember { mutableStateOf(0f) }
    var dragOverHeader by remember { mutableStateOf(false) }
    var appsAreaHeightPx by remember { mutableStateOf(0f) }

    // Hovered cell / fold target for a drag centered at [dragCenter] (root px). Also re-run while auto-scrolling (issue #114).
    fun updateDragHover(dragCenter: Offset) {
        val hovered = cellPositions.entries.firstOrNull { (_, pos) ->
            dragCenter.x >= pos.x && dragCenter.x < pos.x + cellSize.width &&
            dragCenter.y >= pos.y && dragCenter.y < pos.y + cellSize.height
        }?.key
        var createTarget: Int? = null
        if (hovered != null && hovered != draggedCellIdx && folderCellMap[hovered] != null) {
            val pos = cellPositions[hovered]
            if (pos != null) {
                // Icon-center anchor + L3-style hysteretic exit at 0.8x.
                val center = Offset(
                    pos.x + cellSize.width / 2f,
                    pos.y + cellSize.height / 2f - with(density) { 10.dp.toPx() }
                )
                val dist = (dragCenter - center).getDistance()
                val exitR = folderCreateRadiusPx * (0.8f / 0.55f)
                val wasTarget = folderCreateTargetCell == hovered
                if (dist < folderCreateRadiusPx || (wasTarget && dist < exitR)) createTarget = hovered
            }
        }
        folderCreateTargetCell = createTarget
        hoveredCell = if (createTarget != null) null else hovered
        com.bearinmind.launcher314.ui.home.FolderReorderPreview.updateHover(hoveredCell)
    }

    // Issue #114: holding a dragged app near the top/bottom edge of a scrolling folder scrolls it (after a short pause).
    LaunchedEffect(isDraggingInFolder, folderScrolls) {
        if (!isDraggingInFolder || !folderScrolls) return@LaunchedEffect
        val edgePx = with(density) { 48.dp.toPx() }
        val maxStepPx = with(density) { 10.dp.toPx() }
        var inZoneSince = 0L
        while (true) {
            val now = withFrameMillis { it }
            val orig = dragOriginalCellPos
            if (orig == null || escapedToDrawer || cellSize.height == 0 || appsAreaHeightPx <= 0f) { inZoneSince = 0L; continue }
            val center = Offset(orig.x + cellSize.width / 2f, orig.y + cellSize.height / 2f) + dragOffset
            val top = folderRootPos.y
            val bottom = top + appsAreaHeightPx
            val step = when {
                center.y < top + edgePx -> -maxStepPx * ((top + edgePx - center.y) / edgePx).coerceIn(0.25f, 1f)
                center.y > bottom - edgePx -> maxStepPx * ((center.y - (bottom - edgePx)) / edgePx).coerceIn(0.25f, 1f)
                else -> 0f
            }
            if (step == 0f) { inZoneSince = 0L; continue }
            if (inZoneSince == 0L) inZoneSince = now
            if (now - inZoneSince >= 300L && folderScroll.scrollBy(step) != 0f) updateDragHover(center)
        }
    }

    // Request focus when entering edit mode
    LaunchedEffect(isEditing) {
        if (isEditing) {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Compact title bar — folder name centered (tap-to-edit), overflow
        // menu on the right with "Remove". No own background; the outer
        // popup Box in AppDrawerScreen draws it. Dragging an app upward
        // past the bar's bottom still pulls it out of the folder.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .onGloballyPositioned { coords ->
                    val pos = coords.positionInRoot()
                    headerBottomY = pos.y + coords.size.height
                },
            contentAlignment = Alignment.Center
        ) {
            if (isEditing) {
                BasicTextField(
                    value = editedName,
                    onValueChange = { editedName = it },
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = cardTextColor,
                        textAlign = TextAlign.Center
                    ),
                    singleLine = true,
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (editedName.text.isNotBlank()) onRenameFolder(editedName.text)
                            isEditing = false
                            keyboardController?.hide()
                            focusManager.clearFocus()
                        }
                    ),
                    modifier = Modifier
                        .focusRequester(focusRequester)
                        .widthIn(min = 100.dp, max = 240.dp),
                    decorationBox = { innerTextField -> innerTextField() }
                )
            } else {
                Text(
                    text = folder.name,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = cardTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .padding(horizontal = 56.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            editedName = TextFieldValue(folder.name, TextRange(folder.name.length))
                            isEditing = true
                        }
                )
            }
            var headerMenuOpen by remember { mutableStateOf(false) }
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 4.dp)
            ) {
                IconButton(onClick = { headerMenuOpen = true }) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = "Folder options",
                        tint = cardTextColor
                    )
                }
                DropdownMenu(
                    expanded = headerMenuOpen,
                    onDismissRequest = { headerMenuOpen = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Remove") },
                        leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
                        onClick = {
                            headerMenuOpen = false
                            showDeleteConfirm = true
                        }
                    )
                }
            }
        }

        // Apps area — fills the rest of the popup below the title bar.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .onGloballyPositioned {
                    folderRootPos = it.positionInRoot()
                    appsAreaHeightPx = it.size.height.toFloat()
                }
        ) {
            if (folderCellMap.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Folder is empty",
                        color = cardTextColor
                    )
                }
            } else {
                // Fixed Column/Row grid with drag-and-drop (matches home screen folder); scrolls when too tall (issue #114).
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (folderScrolls) Modifier.nestedScroll(folderScrollBlocker).verticalScroll(folderScroll) else Modifier)
                        .padding(16.dp)
                        .graphicsLayer { clip = false }
                ) {
                    for (row in 0 until gridRows) {
                        Row(
                            modifier = Modifier
                                .then(if (folderScrolls) Modifier.height(cellHeight.dp) else Modifier.weight(1f))
                                .fillMaxWidth()
                                .graphicsLayer { clip = false }
                        ) {
                            for (col in 0 until gridColumns) {
                                val cellIdx = row * gridColumns + col
                                val pkg = folderCellMap[cellIdx]
                                val cellApp = pkg?.let { p -> allApps.find { it.packageName == p } }
                                // "folder:<id>" entry → this cell is a nested sub-folder.
                                val cellSubFolder = pkg
                                    ?.takeIf { com.bearinmind.launcher314.data.isFolderEntry(it) }
                                    ?.let { e -> folders.firstOrNull { f -> f.id == com.bearinmind.launcher314.data.folderEntryId(e) } }
                                val isDragged = cellApp != null && draggedPkg == cellApp.packageName

                                // Per-cell press feedback — mirrors the home-screen folder cell
                                // pattern. `isFingerDown` shows a 25%-black overlay while the
                                // finger is on the cell, `flashOverlay` is a one-shot 40% pulse
                                // fired on long-press (matches the home-screen "did the menu
                                // arm?" flash). The combined alpha is whichever is brighter.
                                var isFingerDown by remember(cellIdx) { mutableStateOf(false) }
                                var flashOverlay by remember(cellIdx) { mutableStateOf(false) }
                                val flashAlpha by animateFloatAsState(
                                    targetValue = if (flashOverlay) 0.4f else 0f,
                                    animationSpec = if (flashOverlay) tween(durationMillis = 80)
                                        else tween(durationMillis = 150),
                                    label = "drawerFolderFlashAlpha_$cellIdx",
                                    finishedListener = { if (flashOverlay) flashOverlay = false }
                                )
                                val cellOverlayAlpha = maxOf(if (isFingerDown) 0.25f else 0f, flashAlpha)
                                // Scale-up when this cell is the long-press target (context menu
                                // open or being dragged). Same 1.265 scale as HomeFolderAppItem.
                                val cellScale by animateFloatAsState(
                                    targetValue = if (contextMenuCellIdx == cellIdx || isDragged) 1.265f else 1f,
                                    animationSpec = tween(durationMillis = 150),
                                    label = "drawerFolderCellScale_$cellIdx"
                                )
                                // Fade the app-name label out when the icon scales up — same
                                // pattern the closed drawer-folder cell (FolderItem) and the
                                // home-screen folder cell (AppGridMovement.kt:1012) use, so
                                // the larger icon doesn't visually crowd into its label.
                                val cellLabelAlpha by animateFloatAsState(
                                    targetValue = if (contextMenuCellIdx == cellIdx || isDragged) 0f else 1f,
                                    animationSpec = tween(durationMillis = 150),
                                    label = "drawerFolderCellLabelAlpha_$cellIdx"
                                )
                                // Per-cell icon bounds (already scaled to 1.265×) so AnimatedPopup
                                // can anchor the long-press menu tight to the icon — same fix
                                // applied to the home-screen folder cell + drawer folder cell.
                                val cellIconBounds = remember(cellIdx) { IconBoundsRef() } // Issue #115: not state — see IconBoundsRef

                                // Issue #88: slide to the would-be slot while a drag hovers (same preview as home folders).
                                val reorderShift = remember { androidx.compose.animation.core.Animatable(Offset.Zero, Offset.VectorConverter) }
                                val reorderTarget = com.bearinmind.launcher314.ui.home.folderReorderPreviewShift(cellIdx, folderCellMap[cellIdx])
                                LaunchedEffect(reorderTarget) {
                                    if (reorderTarget != null) {
                                        // Launcher3 ripple: cells closest to the hovered slot start first.
                                        if (reorderTarget != Offset.Zero && com.bearinmind.launcher314.ui.home.FolderReorderPreview.hoverIdx >= 0) {
                                            kotlinx.coroutines.delay(kotlin.math.abs(cellIdx - com.bearinmind.launcher314.ui.home.FolderReorderPreview.hoverIdx).coerceAtMost(8) * 22L)
                                        }
                                        reorderShift.animateTo(reorderTarget, tween(230, easing = FastOutSlowInEasing))
                                    } else reorderShift.snapTo(Offset.Zero)
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .graphicsLayer { clip = false }
                                        .onGloballyPositioned { coords ->
                                            cellPositions[cellIdx] = coords.positionInRoot()
                                            cellSize = coords.size
                                        }
                                        .pointerInput(Unit) {
                                            val touchSlop = viewConfiguration.touchSlop
                                            awaitEachGesture {
                                                val down = awaitFirstDown(requireUnconsumed = false)
                                                val startPosition = down.position

                                                // Only process if touch is within this cell
                                                if (startPosition.x < 0 || startPosition.x > size.width ||
                                                    startPosition.y < 0 || startPosition.y > size.height
                                                ) return@awaitEachGesture

                                                isFingerDown = true

                                                val longPress = awaitLongPressOrCancellation(down.id)

                                                if (longPress != null) {
                                                    val currentCellApp = folderCellMap[cellIdx]?.let { p -> allApps.find { it.packageName == p } }
                                                    if (currentCellApp != null && draggedPkg == null) {
                                                        // Long press on app cell - show context menu
                                                        hapticFeedback.performLongPress()
                                                        flashOverlay = true
                                                        contextMenuCellIdx = cellIdx

                                                        var dragStarted = false
                                                        // Root coords: this cell moves when the folder auto-scrolls (issue #114).
                                                        var lastDragRoot = Offset.Zero

                                                        try {
                                                            while (true) {
                                                                val event = awaitPointerEvent()
                                                                val change = event.changes.firstOrNull() ?: break

                                                                if (change.pressed) {
                                                                    val dx = change.position.x - startPosition.x
                                                                    val dy = change.position.y - startPosition.y
                                                                    val distance = kotlin.math.sqrt(dx * dx + dy * dy)

                                                                    if (distance > touchSlop && !dragStarted) {
                                                                        // Movement after long press → start drag, hide menu
                                                                        dragStarted = true
                                                                        contextMenuCellIdx = null
                                                                        draggedPkg = currentCellApp.packageName
                                                                        draggedCellIdx = cellIdx
                                                                        dragOffset = Offset.Zero
                                                                        dragOriginalCellPos = cellPositions[cellIdx]
                                                                        lastDragRoot = (cellPositions[cellIdx] ?: Offset.Zero) + change.position
                                                                        com.bearinmind.launcher314.ui.home.FolderReorderPreview.let { p ->
                                                                            p.fromIdx = cellIdx
                                                                            p.draggedPkg = currentCellApp.packageName
                                                                            p.cellMap = folderCellMap
                                                                            p.positions = cellPositions.toMap()
                                                                            p.hoverIdx = -1
                                                                            p.pendingHover = -1
                                                                            p.active = true
                                                                        }
                                                                    }

                                                                    if (dragStarted && draggedCellIdx == cellIdx) {
                                                                        val dragRoot = (cellPositions[cellIdx] ?: Offset.Zero) + change.position
                                                                        val delta = dragRoot - lastDragRoot
                                                                        lastDragRoot = dragRoot
                                                                        change.consume()

                                                                        if (escapedToDrawer) {
                                                                            // Already escaped — forward movement to drawer
                                                                            val cellPos = dragOriginalCellPos
                                                                            if (cellPos != null) {
                                                                                val absPos = Offset(
                                                                                    cellPos.x + cellSize.width / 2f + dragOffset.x + delta.x,
                                                                                    cellPos.y + cellSize.height / 2f + dragOffset.y + delta.y
                                                                                )
                                                                                dragOffset += delta
                                                                                currentOnEscapeDragMove(absPos)
                                                                            }
                                                                        } else {
                                                                            dragOffset += delta

                                                                            // Compute hovered cell & header detection
                                                                            val cellPos = dragOriginalCellPos
                                                                            if (cellPos != null && cellSize.width > 0) {
                                                                                val dragCenter = Offset(
                                                                                    cellPos.x + cellSize.width / 2f + dragOffset.x,
                                                                                    cellPos.y + cellSize.height / 2f + dragOffset.y
                                                                                )

                                                                                // If dragged into header area → escape to drawer
                                                                                if (dragCenter.y < headerBottomY && currentCellApp != null) {
                                                                                    escapedToDrawer = true
                                                                                    hoveredCell = null
                                                                                    folderCreateTargetCell = null
                                                                                    dragOverHeader = false
                                                                                    com.bearinmind.launcher314.ui.home.FolderReorderPreview.active = false
                                                                                    // Cell is already invisible (isDragged alpha=0) and
                                                                                    // folder overlay is fading out — no need to modify cellMap
                                                                                    // here (would crash: layout node removed mid-gesture)
                                                                                    currentOnEscapeToDrawer(currentCellApp, dragCenter)
                                                                                } else {
                                                                                    updateDragHover(dragCenter)
                                                                                }
                                                                            }
                                                                        }
                                                                    }
                                                                } else {
                                                                    // Finger released
                                                                    if (dragStarted && draggedCellIdx == cellIdx) {
                                                                        // If we escaped to drawer, forward the release
                                                                        if (escapedToDrawer) {
                                                                            escapedToDrawer = false
                                                                            draggedPkg = null
                                                                            draggedCellIdx = null
                                                                            dragOffset = Offset.Zero
                                                                            dragOriginalCellPos = null
                                                                            hoveredCell = null
                                                                            folderCreateTargetCell = null
                                                                            com.bearinmind.launcher314.ui.home.FolderReorderPreview.active = false
                                                                            currentOnEscapeDragEnd()
                                                                            break
                                                                        }
                                                                        val droppedPkg = draggedPkg
                                                                        val fromIdx = draggedCellIdx
                                                                        val toIdx = hoveredCell
                                                                        val originalPos = dragOriginalCellPos
                                                                        val createIdx = folderCreateTargetCell
                                                                        val createEntry = createIdx?.let { folderCellMap[it] }

                                                                        if (createIdx != null && createEntry != null && fromIdx != null &&
                                                                            droppedPkg != null && originalPos != null && !isDropAnimating
                                                                        ) {
                                                                            // Center drop: fold into a sub-folder (new, or join an existing one).
                                                                            val targetPos = cellPositions[createIdx]
                                                                            dropStartOffset = dragOffset
                                                                            dropTargetOffset = if (targetPos != null) {
                                                                                Offset(targetPos.x - originalPos.x, targetPos.y - originalPos.y)
                                                                            } else Offset.Zero
                                                                            isDropAnimating = true
                                                                            hoveredCell = null
                                                                            folderCreateTargetCell = null
                                                                            com.bearinmind.launcher314.ui.home.FolderReorderPreview.foldingDrop = true

                                                                            folderScope.launch {
                                                                                dropAnimProgress.snapTo(0f)
                                                                                dropAnimProgress.animateTo(1f, tween(400, easing = FastOutSlowInEasing))
                                                                                if (com.bearinmind.launcher314.data.isFolderEntry(createEntry)) {
                                                                                    folders.firstOrNull { it.id == com.bearinmind.launcher314.data.folderEntryId(createEntry) }
                                                                                        ?.let { onMoveToFolder(droppedPkg, it) }
                                                                                } else {
                                                                                    onCreateSubFolder(droppedPkg, createEntry)
                                                                                }
                                                                                draggedPkg = null
                                                                                draggedCellIdx = null
                                                                                dragOffset = Offset.Zero
                                                                                dragOriginalCellPos = null
                                                                                isDropAnimating = false
                                                                                com.bearinmind.launcher314.ui.home.FolderReorderPreview.active = false
                                                                                com.bearinmind.launcher314.ui.home.FolderReorderPreview.foldingDrop = false
                                                                            }
                                                                        } else if (fromIdx != null && toIdx != null && fromIdx != toIdx &&
                                                                            droppedPkg != null && originalPos != null && !isDropAnimating
                                                                        ) {
                                                                            // Animate to target cell
                                                                            val targetPos = cellPositions[toIdx]
                                                                            val targetOffset = if (targetPos != null) {
                                                                                Offset(targetPos.x - originalPos.x, targetPos.y - originalPos.y)
                                                                            } else Offset.Zero

                                                                            dropStartOffset = dragOffset
                                                                            dropTargetOffset = targetOffset
                                                                            isDropAnimating = true
                                                                            hoveredCell = null

                                                                            folderScope.launch {
                                                                                dropAnimProgress.snapTo(0f)
                                                                                dropAnimProgress.animateTo(
                                                                                    1f,
                                                                                    tween(400, easing = FastOutSlowInEasing)
                                                                                )
                                                                                // Insert-and-shift, not swap (issue #88)
                                                                                val newMap = com.bearinmind.launcher314.data.insertIntoFolderCellMap(folderCellMap, fromIdx, toIdx, droppedPkg)
                                                                                folderCellMap = newMap
                                                                                com.bearinmind.launcher314.ui.home.FolderReorderPreview.active = false
                                                                                saveCellMap(newMap)

                                                                                draggedPkg = null
                                                                                draggedCellIdx = null
                                                                                dragOffset = Offset.Zero
                                                                                dragOriginalCellPos = null
                                                                                isDropAnimating = false
                                                                            }
                                                                        } else {
                                                                            // Drop back to original position
                                                                            if (originalPos != null && !isDropAnimating) {
                                                                                dropStartOffset = dragOffset
                                                                                dropTargetOffset = Offset.Zero
                                                                                isDropAnimating = true
                                                                                hoveredCell = null
                                                                                com.bearinmind.launcher314.ui.home.FolderReorderPreview.hoverIdx = -1

                                                                                folderScope.launch {
                                                                                    dropAnimProgress.snapTo(0f)
                                                                                    dropAnimProgress.animateTo(
                                                                                        1f,
                                                                                        tween(300, easing = FastOutSlowInEasing)
                                                                                    )
                                                                                    draggedPkg = null
                                                                                    draggedCellIdx = null
                                                                                    dragOffset = Offset.Zero
                                                                                    dragOriginalCellPos = null
                                                                                    isDropAnimating = false
                                                                                    com.bearinmind.launcher314.ui.home.FolderReorderPreview.active = false
                                                                                }
                                                                            } else {
                                                                                draggedPkg = null
                                                                                draggedCellIdx = null
                                                                                dragOffset = Offset.Zero
                                                                                dragOriginalCellPos = null
                                                                                hoveredCell = null
                                                                                folderCreateTargetCell = null
                                                                                dragOverHeader = false
                                                                                com.bearinmind.launcher314.ui.home.FolderReorderPreview.active = false
                                                                            }
                                                                        }
                                                                    }
                                                                    break
                                                                }
                                                            }
                                                        } catch (e: Exception) {
                                                            com.bearinmind.launcher314.ui.home.FolderReorderPreview.active = false
                                                            folderCreateTargetCell = null
                                                            if (escapedToDrawer) {
                                                                escapedToDrawer = false
                                                                currentOnEscapeDragEnd()
                                                            }
                                                            if (dragStarted && draggedCellIdx == cellIdx) {
                                                                draggedPkg = null
                                                                draggedCellIdx = null
                                                                dragOffset = Offset.Zero
                                                                dragOriginalCellPos = null
                                                                hoveredCell = null
                                                                dragOverHeader = false
                                                            }
                                                        } finally {
                                                            isFingerDown = false
                                                        }
                                                    } else if (cellSubFolder != null && draggedPkg == null) {
                                                        // Long press on a sub-folder cell → context menu.
                                                        hapticFeedback.performLongPress()
                                                        flashOverlay = true
                                                        contextMenuCellIdx = cellIdx
                                                        isFingerDown = false
                                                    } else {
                                                        // Long-press fired but cell wasn't an app (or
                                                        // a drag was already in progress). Still need
                                                        // to clear press feedback.
                                                        isFingerDown = false
                                                    }
                                                } else {
                                                    // Long press cancelled — either finger lifted (tap) or
                                                    // moved past slop. The UP event was the one that caused
                                                    // awaitLongPressOrCancellation to return null, so it has
                                                    // already been delivered. We must NOT call
                                                    // waitForUpOrCancellation here: that would suspend until
                                                    // the NEXT pointer event, which only arrives on the next
                                                    // tap — and the gesture closes out before that, so the
                                                    // first tap is silently dropped (issue: drawer-folder
                                                    // app icons need multiple taps to launch). Read the most
                                                    // recent change off `currentEvent` instead — same
                                                    // pattern HomeFolderAppItem in the launcher uses.
                                                    val upEvent = currentEvent.changes.firstOrNull()
                                                    if (upEvent != null && !upEvent.pressed) {
                                                        val dx = upEvent.position.x - startPosition.x
                                                        val dy = upEvent.position.y - startPosition.y
                                                        val dist = kotlin.math.sqrt(dx * dx + dy * dy)
                                                        if (dist < touchSlop * 2) {
                                                            val currentCellApp = folderCellMap[cellIdx]?.let { p -> allApps.find { it.packageName == p } }
                                                            if (currentCellApp != null && draggedPkg == null) {
                                                                flashOverlay = true
                                                                launchApp(context, currentCellApp.packageName, currentCellApp.userSerial)
                                                            } else if (cellSubFolder != null && draggedPkg == null) {
                                                                flashOverlay = true
                                                                onOpenSubFolder(cellSubFolder)
                                                            }
                                                        }
                                                    }
                                                    isFingerDown = false
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    // Hover indicator — always composed (condition drives isHovered) so the fade plays.
                                    GridCellHoverIndicator(
                                        isHovered = isDraggingInFolder && hoveredCell == cellIdx,
                                        markerHalfSize = markerHalfSize,
                                        cornerRadius = hoverCornerRadius
                                    )

                                    // Fold ring for center-hovered EXISTING sub-folders (app targets show the mini preview instead).
                                    val ringAlpha by animateFloatAsState(
                                        targetValue = if (folderCreateTargetCell == cellIdx &&
                                            folderCellMap[cellIdx]?.let { com.bearinmind.launcher314.data.isFolderEntry(it) } == true) 1f else 0f,
                                        animationSpec = tween(120),
                                        label = "foldRing_$cellIdx"
                                    )
                                    if (ringAlpha > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .size((iconSize * 1.25f).dp)
                                                .graphicsLayer { alpha = ringAlpha }
                                                .border(2.dp, cardTextColor.copy(alpha = 0.7f), RoundedCornerShape((iconSize * 0.36f).dp))
                                        )
                                    }

                                    // "+" marker at bottom-right corner (interior intersections only)
                                    val showBottomRightMarker = (row < gridRows - 1) && (col < gridColumns - 1)
                                    val markerAlpha by animateFloatAsState(
                                        targetValue = if (isDraggingInFolder && showBottomRightMarker) 1f else 0f,
                                        animationSpec = tween(durationMillis = 200),
                                        label = "markerAlpha_$cellIdx"
                                    )
                                    if (markerAlpha > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .offset(x = markerHalfSize, y = markerHalfSize)
                                                .size(plusMarkerSize)
                                                .graphicsLayer { alpha = markerAlpha },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "+",
                                                fontSize = plusMarkerFont,
                                                color = cardTextColor.copy(alpha = 0.5f)
                                            )
                                        }
                                    }

                                    // App content (hidden when being dragged - overlay renders it instead)
                                    if (cellApp != null) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                // Issue #88 preview shift — app content only ("+" markers stay put).
                                                .graphicsLayer {
                                                    val s = if (com.bearinmind.launcher314.ui.home.FolderReorderPreview.active) reorderShift.value else Offset.Zero
                                                    translationX = s.x
                                                    translationY = s.y
                                                }
                                                .padding(markerHalfSize)
                                                .graphicsLayer {
                                                    clip = false
                                                    alpha = if (isDragged) 0f else 1f
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .wrapContentHeight(unbounded = true)
                                                    .graphicsLayer { clip = false },
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                val shapedPath = if (globalIconShapeName != null) {
                                                    try {
                                                        if (iconBgColor != null) getOrGenerateBgColorShapedIcon(context, cellApp.packageName, globalIconShapeName, iconBgColor)
                                                        else getOrGenerateGlobalShapedIcon(context, cellApp.packageName, globalIconShapeName)
                                                    } catch (_: Exception) { null }
                                                } else null
                                                val displayPath = shapedPath ?: cellApp.iconPath
                                                val isShaped = shapedPath != null
                                                // Center-hover morph: the target icon cross-fades into a mini
                                                // sub-folder preview of the two apps (same look as folder icons).
                                                val foldProgress by animateFloatAsState(
                                                    targetValue = if (folderCreateTargetCell == cellIdx && draggedPkg != null) 1f else 0f,
                                                    animationSpec = tween(200),
                                                    label = "foldPreview_$cellIdx"
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .size(iconSize.dp)
                                                        .onGloballyPositioned { coords ->
                                                            // Always use the final target scale (1.265f) so
                                                            // the popup anchors to where the icon WILL be,
                                                            // not where it is mid-animation.
                                                            val targetScale = 1.265f
                                                            val pos = coords.positionInRoot()
                                                            val w = coords.size.width * targetScale
                                                            val h = coords.size.height * targetScale
                                                            val offsetX = (coords.size.width - w) / 2f
                                                            val offsetY = (coords.size.height - h) / 2f
                                                            cellIconBounds.rect = androidx.compose.ui.geometry.Rect(
                                                                pos.x + offsetX, pos.y + offsetY,
                                                                pos.x + offsetX + w, pos.y + offsetY + h
                                                            )
                                                        }
                                                        .graphicsLayer {
                                                            scaleX = cellScale
                                                            scaleY = cellScale
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    AsyncImage(
                                                        model = com.bearinmind.launcher314.data.IconStore.model(displayPath),
                                                        contentDescription = cellApp.name,
                                                        contentScale = if (isShaped) ContentScale.Fit else if (iconClipShape != null) ContentScale.Crop else ContentScale.Fit,
                                                        modifier = Modifier
                                                            .matchParentSize()
                                                            .graphicsLayer { alpha = 1f - foldProgress }
                                                            .then(if (!isShaped && iconClipShape != null) Modifier.clip(iconClipShape) else Modifier)
                                                    )
                                                    if (foldProgress > 0f) {
                                                        val previewSubFolder = remember(cellApp.packageName, draggedPkg) {
                                                            AppFolder(name = "", appPackageNames = listOf(cellApp.packageName, draggedPkg ?: ""))
                                                        }
                                                        MiniFolderBox(
                                                            folder = previewSubFolder,
                                                            allApps = allApps,
                                                            size = iconSize.dp,
                                                            iconClipShape = iconClipShape,
                                                            iconBgColor = iconBgColor,
                                                            globalIconShapeName = globalIconShapeName,
                                                            alpha = foldProgress
                                                        )
                                                    }
                                                    // Press / flash dim overlay — same alpha math as
                                                    // home-screen folder cells, scoped to the icon so
                                                    // the label below doesn't flash with it.
                                                    if (cellOverlayAlpha > 0f) {
                                                        Box(
                                                            modifier = Modifier
                                                                .matchParentSize()
                                                                .graphicsLayer { alpha = cellOverlayAlpha }
                                                                .then(if (iconClipShape != null) Modifier.clip(iconClipShape) else Modifier)
                                                                .background(Color.Black)
                                                        )
                                                    }
                                                }
                                                if (!com.bearinmind.launcher314.ui.theme.LocalHideIconText.current) { // honor Hide text
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = cellApp.name,
                                                        fontSize = labelFontSize,
                                                        fontFamily = labelFontFamily ?: FontFamily.Default,
                                                        color = cardTextColor,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        textAlign = TextAlign.Center,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .graphicsLayer { alpha = cellLabelAlpha },
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            shadow = com.bearinmind.launcher314.ui.theme.labelShadowFor(cardTextColor)
                                                        )
                                                    )
                                                }
                                            }
                                        }

                                        // Context menu (shown on long press without drag)
                                            AnimatedPopup(
                                                visible = contextMenuCellIdx == cellIdx &&
                                                    cellIconBounds.rect != androidx.compose.ui.geometry.Rect.Zero,
                                                onDismissRequest = { contextMenuCellIdx = null },
                                                iconBoundsInRoot = cellIconBounds.rect
                                            ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .defaultMinSize(minHeight = 48.dp)
                                                                .padding(horizontal = 16.dp),
                                                            contentAlignment = Alignment.CenterStart
                                                        ) {
                                                            Text(
                                                                text = cellApp.name,
                                                                fontWeight = FontWeight.Bold,
                                                                lineHeight = 22.sp,
                                                                maxLines = 2,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                        Divider()
                                                        DropdownMenuItem(
                                                            text = { Text("Add to home") },
                                                            leadingIcon = {
                                                                Icon(Icons.Outlined.Home, contentDescription = null)
                                                            },
                                                            onClick = {
                                                                contextMenuCellIdx = null
                                                                onAddToHome(cellApp)
                                                            }
                                                        )
                                                        DropdownMenuItem(
                                                            text = { Text("Remove from folder") },
                                                            leadingIcon = {
                                                                Icon(Icons.Outlined.Delete, contentDescription = null)
                                                            },
                                                            onClick = {
                                                                contextMenuCellIdx = null
                                                                onRemoveApp(cellApp.packageName)
                                                            }
                                                        )
                                                        DropdownMenuItem(
                                                            text = { Text("Customize") },
                                                            leadingIcon = {
                                                                Icon(Icons.Outlined.Edit, contentDescription = null)
                                                            },
                                                            onClick = {
                                                                contextMenuCellIdx = null
                                                                onCustomizeApp(cellApp)
                                                            }
                                                        )
                                                        val otherFolders = folders.filter { it.id != folder.id }
                                                        if (otherFolders.isNotEmpty()) {
                                                            otherFolders.forEach { targetFolder ->
                                                                DropdownMenuItem(
                                                                    text = { Text("Move to ${targetFolder.name}") },
                                                                    leadingIcon = {
                                                                        Icon(Icons.Outlined.Folder, contentDescription = null)
                                                                    },
                                                                    onClick = {
                                                                        contextMenuCellIdx = null
                                                                        onMoveToFolder(cellApp.packageName, targetFolder)
                                                                    }
                                                                )
                                                            }
                                                        }
                                                        DropdownMenuItem(
                                                            text = { Text("App info") },
                                                            leadingIcon = {
                                                                Icon(Icons.Outlined.Info, contentDescription = null)
                                                            },
                                                            onClick = {
                                                                contextMenuCellIdx = null
                                                                onAppInfo(cellApp)
                                                            }
                                                        )
                                                        DropdownMenuItem(
                                                            text = { Text("Uninstall") },
                                                            leadingIcon = {
                                                                Icon(Icons.Outlined.Delete, contentDescription = null)
                                                            },
                                                            onClick = {
                                                                contextMenuCellIdx = null
                                                                onUninstallApp(cellApp)
                                                            }
                                                        )
                                            }
                                    } else if (cellSubFolder != null) {
                                        // Sub-folder cell — exact same folder-icon look via MiniFolderBox.
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(markerHalfSize),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .wrapContentHeight(unbounded = true)
                                                    .graphicsLayer { clip = false },
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .onGloballyPositioned { coords ->
                                                            val targetScale = 1.265f
                                                            val pos = coords.positionInRoot()
                                                            val w = coords.size.width * targetScale
                                                            val h = coords.size.height * targetScale
                                                            val offX = (coords.size.width - w) / 2f
                                                            val offY = (coords.size.height - h) / 2f
                                                            cellIconBounds.rect = androidx.compose.ui.geometry.Rect(
                                                                pos.x + offX, pos.y + offY,
                                                                pos.x + offX + w, pos.y + offY + h
                                                            )
                                                        }
                                                        .graphicsLayer { scaleX = cellScale; scaleY = cellScale }
                                                ) {
                                                    MiniFolderBox(
                                                        folder = cellSubFolder,
                                                        allApps = allApps,
                                                        size = iconSize.dp,
                                                        iconClipShape = iconClipShape,
                                                        iconBgColor = iconBgColor,
                                                        globalIconShapeName = globalIconShapeName
                                                    )
                                                    if (cellOverlayAlpha > 0f) {
                                                        Box(
                                                            modifier = Modifier
                                                                .matchParentSize()
                                                                .graphicsLayer { alpha = cellOverlayAlpha }
                                                                .background(Color.Black)
                                                        )
                                                    }
                                                }
                                                if (!com.bearinmind.launcher314.ui.theme.LocalHideIconText.current) { // honor Hide text
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = cellSubFolder.name,
                                                        fontSize = labelFontSize,
                                                        fontFamily = labelFontFamily ?: FontFamily.Default,
                                                        color = cardTextColor,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        textAlign = TextAlign.Center,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .graphicsLayer { alpha = cellLabelAlpha },
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            shadow = com.bearinmind.launcher314.ui.theme.labelShadowFor(cardTextColor)
                                                        )
                                                    )
                                                }
                                            }
                                        }

                                        // Sub-folder context menu
                                        AnimatedPopup(
                                            visible = contextMenuCellIdx == cellIdx &&
                                                cellIconBounds.rect != androidx.compose.ui.geometry.Rect.Zero,
                                            onDismissRequest = { contextMenuCellIdx = null },
                                            iconBoundsInRoot = cellIconBounds.rect
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .padding(horizontal = 16.dp),
                                                contentAlignment = Alignment.CenterStart
                                            ) {
                                                Text(
                                                    text = cellSubFolder.name,
                                                    fontWeight = FontWeight.Bold,
                                                    lineHeight = 22.sp,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Divider()
                                            DropdownMenuItem(
                                                text = { Text("Open") },
                                                leadingIcon = { Icon(Icons.Outlined.Folder, contentDescription = null) },
                                                onClick = {
                                                    contextMenuCellIdx = null
                                                    onOpenSubFolder(cellSubFolder)
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Remove from folder") },
                                                leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
                                                onClick = {
                                                    contextMenuCellIdx = null
                                                    onRemoveSubFolder(cellSubFolder.id)
                                                }
                                            )
                                        }
                                    } else {
                                        // Empty cell — show hover indicator when dragged over
                                        GridCellHoverIndicator(
                                            isHovered = isDraggingInFolder && hoveredCell == cellIdx,
                                            markerHalfSize = markerHalfSize,
                                            cornerRadius = hoverCornerRadius
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Drag overlay — floating above the grid (hidden when escaped to drawer)
                if (draggedPkg != null && !escapedToDrawer) {
                    val draggedApp = allApps.find { it.packageName == draggedPkg }
                    val originalCellPos = dragOriginalCellPos
                    if (draggedApp != null && originalCellPos != null && cellSize.width > 0) {
                        val p = if (isDropAnimating) dropAnimProgress.value else 0f
                        val currentOffset = if (isDropAnimating) {
                            dropStartOffset + (dropTargetOffset - dropStartOffset) * p
                        } else dragOffset
                        val boxScale = 1.265f - 0.265f * p
                        val boxAlpha = 0.8f + 0.2f * p
                        val overlayTextAlpha = if (isDropAnimating) p else 0f

                        val appLeft = originalCellPos.x - folderRootPos.x + currentOffset.x
                        val appTop = originalCellPos.y - folderRootPos.y + currentOffset.y

                        Box(
                            modifier = Modifier
                                .offset { IntOffset(appLeft.toInt(), appTop.toInt()) }
                                .size(
                                    width = with(density) { cellSize.width.toDp() },
                                    height = with(density) { cellSize.height.toDp() }
                                )
                                .zIndex(1000f)
                                .padding(markerHalfSize)
                                .graphicsLayer {
                                    // Fold drop: the held icon absorbs (shrinks + fades) into the target.
                                    val fp = if (com.bearinmind.launcher314.ui.home.FolderReorderPreview.foldingDrop && isDropAnimating) dropAnimProgress.value else 0f
                                    scaleX = boxScale - (boxScale - 0.4f) * fp
                                    scaleY = boxScale - (boxScale - 0.4f) * fp
                                    alpha = boxAlpha * (1f - 0.5f * fp)
                                    clip = false
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                modifier = Modifier
                                    .wrapContentHeight(unbounded = true)
                                    .graphicsLayer { clip = false },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                AsyncImage(
                                    model = File(draggedApp.iconPath),
                                    contentDescription = draggedApp.name,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(iconSize.dp)
                                )
                                if (!com.bearinmind.launcher314.ui.theme.LocalHideIconText.current) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = draggedApp.name,
                                        fontSize = labelFontSize,
                                        fontFamily = labelFontFamily ?: FontFamily.Default,
                                        color = cardTextColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .graphicsLayer { alpha = overlayTextAlpha },
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            shadow = com.bearinmind.launcher314.ui.theme.labelShadowFor(cardTextColor)
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Delete confirmation — shared style with the drawer-tab delete popup.
    if (showDeleteConfirm) {
        ConfirmDeleteDialog(
            title = "Delete Folder?",
            message = "Apps inside this folder (${folder.name}) will be moved back to the drawer.",
            onConfirm = {
                onDeleteFolder()
                showDeleteConfirm = false
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}
