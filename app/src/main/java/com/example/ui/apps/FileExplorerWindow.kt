package com.example.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.FileItemNode
import com.example.model.FileMimeCategory
import com.example.model.RecycleBinEntry
import com.example.model.SystemTelemetry
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoolGray
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassElevated
import com.example.ui.theme.IceWhite
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ShutdownRed
import com.example.ui.theme.WinBlue
import com.example.ui.theme.WinControlFill
import com.example.ui.theme.WinSubtleFill
import com.example.viewmodel.DeskDroidViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class ExplorerSidebarItem(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val tint: Color
)

@Composable
fun FileExplorerWindow(
    currentPath: String,
    files: List<FileItemNode>,
    telemetry: SystemTelemetry,
    hasAllFilesPermission: Boolean,
    clipboardPath: String?,
    statusMessage: String?,
    onNavigateUp: () -> Unit,
    onRefresh: () -> Unit,
    onQuickLocation: (String) -> Unit,
    onOpenRecycleBin: () -> Unit,
    onOpenItem: (FileItemNode) -> Unit,
    onCreateFolder: (String) -> Unit,
    onCreateTextFile: (String) -> Unit,
    onRenameItem: (FileItemNode, String) -> Unit,
    onDeleteItem: (FileItemNode) -> Unit,
    onCopyItem: (FileItemNode) -> Unit,
    onCutItem: (FileItemNode) -> Unit,
    onPasteHere: () -> Unit,
    onRequestStoragePermission: () -> Unit,
    onClearStatus: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var showThisPcHome by remember { mutableStateOf(false) }
    var isGridView by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<FileItemNode?>(null) }
    var selectedItemPath by remember { mutableStateOf<String?>(null) }
    var lastTapPath by remember { mutableStateOf<String?>(null) }
    var lastTapMs by remember { mutableLongStateOf(0L) }

    fun handleItemClick(item: FileItemNode) {
        val now = System.currentTimeMillis()
        if (lastTapPath == item.path && (now - lastTapMs) <= 460L) {
            lastTapMs = 0L
            selectedItemPath = item.path
            onOpenItem(item)
        } else {
            selectedItemPath = item.path
            lastTapPath = item.path
            lastTapMs = now
        }
    }

    val sidebarItems = remember {
        listOf(
            ExplorerSidebarItem("THIS_PC", "This PC", Icons.Rounded.Computer, CyanAccent),
            ExplorerSidebarItem("DESKTOP", "Desktop", Icons.Rounded.DesktopWindows, Color(0xFF60A5FA)),
            ExplorerSidebarItem("DOWNLOADS", "Downloads", Icons.Rounded.Download, EmeraldSuccess),
            ExplorerSidebarItem("DOCUMENTS", "Documents", Icons.Rounded.Description, Color(0xFF38BDF8)),
            ExplorerSidebarItem("PICTURES", "Pictures", Icons.Rounded.Image, Color(0xFFA78BFA)),
            ExplorerSidebarItem("MUSIC", "Music", Icons.Rounded.MusicNote, Color(0xFFF472B6)),
            ExplorerSidebarItem("MOVIES", "Videos", Icons.Rounded.VideoFile, Color(0xFFFB7185)),
            ExplorerSidebarItem("C_DRIVE", "Local Disk (C:)", Icons.Rounded.Storage, AmberWarning),
            ExplorerSidebarItem("D_DRIVE", "Internal (D:)", Icons.Rounded.Storage, CyanAccent),
            ExplorerSidebarItem("RECYCLE", "Recycle Bin", Icons.Rounded.DeleteOutline, CoolGray)
        )
    }

    val filteredFiles = remember(files, searchQuery) {
        if (searchQuery.isBlank()) files
        else files.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }

    val dateFormatter = remember { SimpleDateFormat("dd/MM/yy HH:mm", Locale.getDefault()) }

    Column(modifier = Modifier.fillMaxSize().background(ObsidianSurface)) {
        // Win11 Top Command Ribbon
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(WinSubtleFill)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            RibbonActionChip(
                icon = Icons.Rounded.CreateNewFolder,
                label = "New Folder",
                tint = AmberWarning,
                testTag = "files_new_folder_button",
                onClick = { showNewFolderDialog = true }
            )
            RibbonActionChip(
                icon = Icons.Rounded.NoteAdd,
                label = "New File",
                tint = CyanAccent,
                testTag = "files_new_file_button",
                onClick = { showNewFileDialog = true }
            )
            if (clipboardPath != null) {
                RibbonActionChip(
                    icon = Icons.Rounded.ContentPaste,
                    label = "Paste",
                    tint = EmeraldSuccess,
                    testTag = "files_paste_button",
                    onClick = onPasteHere
                )
            }
            RibbonActionChip(
                icon = if (isGridView) Icons.Rounded.ViewList else Icons.Rounded.GridView,
                label = if (isGridView) "Details" else "Grid",
                tint = IceWhite,
                testTag = "files_view_toggle",
                onClick = { isGridView = !isGridView }
            )
            RibbonActionChip(
                icon = Icons.Rounded.Refresh,
                label = "Refresh",
                tint = CoolGray,
                testTag = "files_refresh_button",
                onClick = onRefresh
            )
        }

        HorizontalDivider(color = GlassBorder)

        // Address Bar + Search Row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF232323))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            IconButton(
                onClick = {
                    if (showThisPcHome) showThisPcHome = false
                    onNavigateUp()
                },
                modifier = Modifier.size(32.dp).testTag("files_up_button")
            ) {
                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Up", tint = IceWhite, modifier = Modifier.size(17.dp))
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(4.dp))
                    .background(WinControlFill)
                    .border(1.dp, GlassBorder, RoundedCornerShape(4.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (showThisPcHome) "This PC" else currentPath,
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                    if (it.isNotBlank()) showThisPcHome = false
                },
                singleLine = true,
                placeholder = { Text("Search", style = MaterialTheme.typography.bodySmall) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.width(165.dp)
            )
        }

        HorizontalDivider(color = GlassBorder)

        if (!hasAllFilesPermission) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AmberWarning.copy(alpha = 0.14f))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Grant All Files Access to browse Internal Storage (D:) completely",
                        style = MaterialTheme.typography.bodySmall,
                        color = IceWhite
                    )
                }
                TextButton(onClick = onRequestStoragePermission) {
                    Text("Grant", color = AmberWarning)
                }
            }
        }

        if (!statusMessage.isNullOrBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CyanAccent.copy(alpha = 0.14f))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(statusMessage, style = MaterialTheme.typography.bodySmall, color = CyanAccent, modifier = Modifier.weight(1f))
                TextButton(onClick = onClearStatus) { Text("OK", style = MaterialTheme.typography.labelSmall) }
            }
        }

        // Body: Win11 Navigation Sidebar + Content Pane
        Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
            // Left Tree Navigation Sidebar
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .width(142.dp)
                    .fillMaxHeight()
                    .background(Color(0xFF1C1C1C))
                    .verticalScroll(rememberScrollState())
                    .padding(6.dp)
            ) {
                sidebarItems.forEach { nav ->
                    val isSelected = nav.key == "THIS_PC" && showThisPcHome
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (isSelected) WinBlue.copy(alpha = 0.35f) else Color.Transparent)
                            .clickable {
                                when (nav.key) {
                                    "THIS_PC" -> showThisPcHome = true
                                    "RECYCLE" -> onOpenRecycleBin()
                                    else -> {
                                        showThisPcHome = false
                                        onQuickLocation(nav.key)
                                    }
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 7.dp)
                    ) {
                        Icon(nav.icon, contentDescription = null, tint = nav.tint, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = nav.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = IceWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(GlassBorder)
            )

            // Right Main Pane
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(10.dp)
            ) {
                if (showThisPcHome) {
                    val ratio = if (telemetry.storageTotalGb > 0f) {
                        (telemetry.storageUsedGb / telemetry.storageTotalGb).coerceIn(0f, 1f)
                    } else 0.35f
                    val freeGb = (telemetry.storageTotalGb - telemetry.storageUsedGb).coerceAtLeast(0f)

                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    ) {
                        Text("Devices and drives (2)", style = MaterialTheme.typography.titleSmall, color = IceWhite)

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            DriveCard(
                                title = "Local Disk (C:)",
                                subtitle = "DeskDroid OS System Workspace",
                                usedText = "Workspace Ready",
                                progress = 0.28f,
                                onClick = {
                                    showThisPcHome = false
                                    onQuickLocation("C_DRIVE")
                                },
                                modifier = Modifier.weight(1f)
                            )
                            DriveCard(
                                title = "Internal Storage (D:)",
                                subtitle = String.format(Locale.US, "%.1f GB free of %.1f GB", freeGb, telemetry.storageTotalGb),
                                usedText = String.format(Locale.US, "%.1f GB used", telemetry.storageUsedGb),
                                progress = ratio,
                                onClick = {
                                    showThisPcHome = false
                                    onQuickLocation("D_DRIVE")
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Text("Folders (6)", style = MaterialTheme.typography.titleSmall, color = IceWhite)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                        ) {
                            sidebarItems.filter { it.key in setOf("DESKTOP", "DOWNLOADS", "DOCUMENTS", "PICTURES", "MUSIC", "MOVIES") }.forEach { f ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(92.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.White.copy(alpha = 0.05f))
                                        .border(1.dp, GlassBorder, RoundedCornerShape(8.dp))
                                        .clickable {
                                            showThisPcHome = false
                                            onQuickLocation(f.key)
                                        }
                                        .padding(10.dp)
                                ) {
                                    Icon(f.icon, contentDescription = f.label, tint = f.tint, modifier = Modifier.size(28.dp))
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(f.label, style = MaterialTheme.typography.bodySmall, color = IceWhite, maxLines = 1)
                                }
                            }
                        }
                    }
                } else if (filteredFiles.isEmpty()) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.Folder, contentDescription = null, tint = CoolGray.copy(alpha = 0.4f), modifier = Modifier.size(44.dp))
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("This folder is empty.", style = MaterialTheme.typography.bodyMedium, color = CoolGray)
                        }
                    }
                } else if (isGridView) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 104.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredFiles, key = { it.path }) { item ->
                            val (icon, tint) = iconAndColorForFile(item)
                            val isSelected = selectedItemPath == item.path
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) WinBlue.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.04f))
                                    .border(
                                        width = if (isSelected) 1.dp else 0.dp,
                                        color = if (isSelected) CyanAccent.copy(alpha = 0.72f) else Color.Transparent,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable { handleItemClick(item) }
                                    .padding(10.dp)
                            ) {
                                Icon(icon, contentDescription = item.name, tint = tint, modifier = Modifier.size(32.dp))
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = IceWhite,
                                    maxLines = 2,
                                    textAlign = TextAlign.Center,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Win11 Details Table Header
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("Name", style = MaterialTheme.typography.labelSmall, color = CoolGray, modifier = Modifier.weight(1f))
                            Text("Date modified", style = MaterialTheme.typography.labelSmall, color = CoolGray, modifier = Modifier.width(96.dp))
                            Text("Size", style = MaterialTheme.typography.labelSmall, color = CoolGray, modifier = Modifier.width(64.dp), textAlign = TextAlign.End)
                            Spacer(modifier = Modifier.width(34.dp))
                        }
                        HorizontalDivider(color = GlassBorder)

                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            contentPadding = PaddingValues(top = 4.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filteredFiles, key = { it.path }) { item ->
                                var menuExpanded by remember { mutableStateOf(false) }
                                val (icon, tint) = iconAndColorForFile(item)
                                val isSelected = selectedItemPath == item.path

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isSelected) WinBlue.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.03f))
                                        .border(
                                            width = if (isSelected) 1.dp else 0.dp,
                                            color = if (isSelected) CyanAccent.copy(alpha = 0.72f) else Color.Transparent,
                                            shape = RoundedCornerShape(6.dp)
                                        )
                                        .clickable { handleItemClick(item) }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = IceWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = if (item.lastModified > 0L) dateFormatter.format(Date(item.lastModified)) else "-",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = CoolGray,
                                        modifier = Modifier.width(96.dp)
                                    )
                                    Text(
                                        text = if (item.isDirectory) "${item.childCount} items" else DeskDroidViewModel.formatBytes(item.sizeBytes),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = CoolGray,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.width(64.dp)
                                    )

                                    Box {
                                        IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(30.dp)) {
                                            Icon(Icons.Rounded.MoreVert, contentDescription = "File options", tint = CoolGray, modifier = Modifier.size(16.dp))
                                        }
                                        DropdownMenu(
                                            expanded = menuExpanded,
                                            onDismissRequest = { menuExpanded = false },
                                            modifier = Modifier.background(GlassElevated)
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Open") },
                                                onClick = {
                                                    menuExpanded = false
                                                    onOpenItem(item)
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Copy") },
                                                leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                                                onClick = {
                                                    menuExpanded = false
                                                    onCopyItem(item)
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Cut") },
                                                leadingIcon = { Icon(Icons.Rounded.ContentCut, contentDescription = null) },
                                                onClick = {
                                                    menuExpanded = false
                                                    onCutItem(item)
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Rename") },
                                                leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = null) },
                                                onClick = {
                                                    menuExpanded = false
                                                    renameTarget = item
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Move to Recycle Bin", color = ShutdownRed) },
                                                leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = ShutdownRed) },
                                                onClick = {
                                                    menuExpanded = false
                                                    onDeleteItem(item)
                                                }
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

    if (showNewFolderDialog) {
        var folderName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text("Create New Folder") },
            text = {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    singleLine = true,
                    label = { Text("Folder Name") }
                )
            },
            confirmButton = {
                Button(onClick = {
                    onCreateFolder(folderName)
                    showNewFolderDialog = false
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showNewFileDialog) {
        var fileName by remember { mutableStateOf("New Document.txt") }
        AlertDialog(
            onDismissRequest = { showNewFileDialog = false },
            title = { Text("Create New Text Document") },
            text = {
                OutlinedTextField(
                    value = fileName,
                    onValueChange = { fileName = it },
                    singleLine = true,
                    label = { Text("File Name") }
                )
            },
            confirmButton = {
                Button(onClick = {
                    onCreateTextFile(fileName)
                    showNewFileDialog = false
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewFileDialog = false }) { Text("Cancel") }
            }
        )
    }

    renameTarget?.let { target ->
        var newName by remember(target) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    label = { Text("New Name") }
                )
            },
            confirmButton = {
                Button(onClick = {
                    onRenameItem(target, newName)
                    renameTarget = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun RecycleBinWindow(
    entries: List<RecycleBinEntry>,
    onRestore: (RecycleBinEntry) -> Unit,
    onDeleteForever: (RecycleBinEntry) -> Unit,
    onEmptyBin: () -> Unit,
    onRefresh: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
            .testTag("recycle_bin_window")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("Recycle Bin", style = MaterialTheme.typography.titleMedium, color = IceWhite)
                    Text("${entries.size} deleted items", style = MaterialTheme.typography.labelSmall, color = CoolGray)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onRefresh) {
                    Text("Refresh")
                }
                Button(
                    onClick = onEmptyBin,
                    enabled = entries.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = ShutdownRed, contentColor = IceWhite),
                    modifier = Modifier.testTag("empty_recycle_bin_button")
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Empty Recycle Bin")
                }
            }
        }

        HorizontalDivider(color = GlassBorder)

        if (entries.isEmpty()) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = CoolGray.copy(alpha = 0.45f), modifier = Modifier.size(52.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Recycle Bin is empty.", style = MaterialTheme.typography.bodyMedium, color = CoolGray)
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(entries, key = { it.id }) { entry ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.04f))
                            .border(1.dp, GlassBorder, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = if (entry.isDirectory) Icons.Rounded.Folder else Icons.Rounded.InsertDriveFile,
                            contentDescription = null,
                            tint = if (entry.isDirectory) AmberWarning else CyanAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.name, style = MaterialTheme.typography.bodyMedium, color = IceWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = "Original: ${entry.originalPath} • ${DeskDroidViewModel.formatBytes(entry.sizeBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CoolGray,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { onRestore(entry) }) {
                            Icon(Icons.Rounded.RestoreFromTrash, contentDescription = "Restore", tint = EmeraldSuccess)
                        }
                        IconButton(onClick = { onDeleteForever(entry) }) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = "Delete Permanently", tint = ShutdownRed)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RibbonActionChip(
    icon: ImageVector,
    label: String,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(WinControlFill)
            .border(1.dp, GlassBorder, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp)
            .testTag(testTag)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = IceWhite)
    }
}

@Composable
private fun DriveCard(
    title: String,
    subtitle: String,
    usedText: String,
    progress: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(WinControlFill)
            .border(1.dp, GlassBorder, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Storage, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = IceWhite, fontWeight = FontWeight.SemiBold)
                Text(usedText, style = MaterialTheme.typography.labelSmall, color = CoolGray)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { progress },
            color = if (progress > 0.85f) ShutdownRed else WinBlue,
            trackColor = Color.White.copy(alpha = 0.1f),
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = CoolGray, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun iconAndColorForFile(item: FileItemNode): Pair<ImageVector, Color> = when (item.category) {
    FileMimeCategory.FOLDER -> Icons.Rounded.Folder to AmberWarning
    FileMimeCategory.IMAGE -> Icons.Rounded.Image to Color(0xFFA78BFA)
    FileMimeCategory.VIDEO -> Icons.Rounded.VideoFile to Color(0xFFF472B6)
    FileMimeCategory.AUDIO -> Icons.Rounded.AudioFile to EmeraldSuccess
    FileMimeCategory.TEXT -> Icons.Rounded.Description to CyanAccent
    FileMimeCategory.APK -> Icons.Rounded.Android to Color(0xFF34D399)
    FileMimeCategory.ARCHIVE -> Icons.Rounded.Archive to IndigoAccent
    FileMimeCategory.OTHER -> Icons.Rounded.InsertDriveFile to CoolGray
}
