package com.example.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.FileItemNode
import com.example.model.FileMimeCategory
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoolGray
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassElevated
import com.example.ui.theme.IceWhite
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.ShutdownRed
import com.example.viewmodel.DeskDroidViewModel

@Composable
fun FileExplorerWindow(
    currentPath: String,
    files: List<FileItemNode>,
    hasAllFilesPermission: Boolean,
    clipboardPath: String?,
    statusMessage: String?,
    onNavigateUp: () -> Unit,
    onRefresh: () -> Unit,
    onQuickLocation: (String) -> Unit,
    onOpenItem: (FileItemNode) -> Unit,
    onCreateFolder: (String) -> Unit,
    onRenameItem: (FileItemNode, String) -> Unit,
    onDeleteItem: (FileItemNode) -> Unit,
    onCopyItem: (FileItemNode) -> Unit,
    onPasteHere: () -> Unit,
    onRequestStoragePermission: () -> Unit,
    onClearStatus: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<FileItemNode?>(null) }

    val filteredFiles = remember(files, searchQuery) {
        if (searchQuery.isBlank()) files
        else files.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp)
    ) {
        // Storage Permission Banner if not granted
        if (!hasAllFilesPermission) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(AmberWarning.copy(alpha = 0.16f))
                    .border(1.dp, AmberWarning.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Grant All Files Access to browse full phone memory",
                        style = MaterialTheme.typography.bodySmall,
                        color = IceWhite
                    )
                }
                TextButton(onClick = onRequestStoragePermission) {
                    Text("Grant", color = AmberWarning)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Toolbar: Up, Path, Refresh, New Folder, Paste
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(
                onClick = onNavigateUp,
                modifier = Modifier.size(36.dp).testTag("files_up_button")
            ) {
                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Up", tint = IceWhite, modifier = Modifier.size(18.dp))
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(1.dp, GlassBorder, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Text(
                    text = currentPath,
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onRefresh,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = CoolGray, modifier = Modifier.size(18.dp))
            }

            IconButton(
                onClick = { showNewFolderDialog = true },
                modifier = Modifier.size(36.dp).testTag("files_new_folder_button")
            ) {
                Icon(Icons.Rounded.CreateNewFolder, contentDescription = "New Folder", tint = AmberWarning, modifier = Modifier.size(18.dp))
            }

            if (clipboardPath != null) {
                IconButton(
                    onClick = onPasteHere,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Rounded.ContentPaste, contentDescription = "Paste", tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Quick Access Locations
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            listOf(
                "HOME" to "Internal",
                "DOWNLOADS" to "Downloads",
                "DOCUMENTS" to "Documents",
                "PICTURES" to "Pictures",
                "DCIM" to "Camera",
                "MUSIC" to "Music",
                "MOVIES" to "Videos",
                "WORKSPACE" to "DeskDroid"
            ).forEach { (key, label) ->
                FilterChip(
                    selected = false,
                    onClick = { onQuickLocation(key) },
                    label = { Text(label, style = MaterialTheme.typography.bodySmall) }
                )
            }
        }

        // Search
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            singleLine = true,
            placeholder = { Text("Filter files in folder...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        )

        if (!statusMessage.isNullOrBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(CyanAccent.copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(statusMessage, style = MaterialTheme.typography.bodySmall, color = CyanAccent, modifier = Modifier.weight(1f))
                TextButton(onClick = onClearStatus) { Text("OK", style = MaterialTheme.typography.labelSmall) }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }

        // Files List
        if (filteredFiles.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.Folder, contentDescription = null, tint = CoolGray.copy(alpha = 0.4f), modifier = Modifier.size(44.dp))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Folder is empty", style = MaterialTheme.typography.bodyMedium, color = CoolGray)
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredFiles, key = { it.path }) { item ->
                    var menuExpanded by remember { mutableStateOf(false) }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.04f))
                            .clickable { onOpenItem(item) }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        val (icon, tint) = when (item.category) {
                            FileMimeCategory.FOLDER -> Icons.Rounded.Folder to AmberWarning
                            FileMimeCategory.IMAGE -> Icons.Rounded.Image to Color(0xFFA78BFA)
                            FileMimeCategory.VIDEO -> Icons.Rounded.VideoFile to Color(0xFFF472B6)
                            FileMimeCategory.AUDIO -> Icons.Rounded.AudioFile to EmeraldSuccess
                            FileMimeCategory.TEXT -> Icons.Rounded.Description to CyanAccent
                            FileMimeCategory.APK -> Icons.Rounded.Android to Color(0xFF34D399)
                            FileMimeCategory.ARCHIVE -> Icons.Rounded.Archive to IndigoAccent
                            FileMimeCategory.OTHER -> Icons.Rounded.InsertDriveFile to CoolGray
                        }

                        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = IceWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (item.isDirectory) "${item.childCount} items" else DeskDroidViewModel.formatBytes(item.sizeBytes),
                                style = MaterialTheme.typography.labelSmall,
                                color = CoolGray
                            )
                        }

                        Box {
                            IconButton(
                                onClick = { menuExpanded = true },
                                modifier = Modifier.size(32.dp)
                            ) {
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
                                    text = { Text("Rename") },
                                    leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        renameTarget = item
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete", color = ShutdownRed) },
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
