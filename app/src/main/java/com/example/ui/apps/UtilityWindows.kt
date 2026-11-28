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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.TerminalLine
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoolGray
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IceWhite
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ShutdownRed

@Composable
fun NotepadWindow(
    text: String,
    currentFilePath: String,
    onTextChange: (String) -> Unit,
    onNewNote: () -> Unit,
    onSave: (String?) -> Unit
) {
    var showSaveAsDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(10.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (currentFilePath.isBlank()) "Untitled Note" else currentFilePath.substringAfterLast('/'),
                style = MaterialTheme.typography.labelMedium,
                color = CyanAccent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = onNewNote, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.Add, contentDescription = "New Note", tint = IceWhite, modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = {
                        if (currentFilePath.isBlank()) showSaveAsDialog = true else onSave(null)
                    },
                    modifier = Modifier.size(34.dp).testTag("notepad_save_button")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = "Save Note", tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(ObsidianDeep)
                .border(1.dp, GlassBorder, RoundedCornerShape(10.dp))
                .padding(12.dp)
        ) {
            BasicTextField(
                value = text,
                onValueChange = onTextChange,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    color = IceWhite,
                    lineHeight = 20.sp
                ),
                cursorBrush = SolidColor(CyanAccent),
                modifier = Modifier.fillMaxSize().testTag("notepad_editor")
            )
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Lines: ${text.lines().size}  |  Chars: ${text.length}",
            style = MaterialTheme.typography.labelSmall,
            color = CoolGray
        )
    }

    if (showSaveAsDialog) {
        var fileName by remember { mutableStateOf("my_note.txt") }
        AlertDialog(
            onDismissRequest = { showSaveAsDialog = false },
            title = { Text("Save Note As") },
            text = {
                OutlinedTextField(
                    value = fileName,
                    onValueChange = { fileName = it },
                    singleLine = true,
                    label = { Text("Filename") }
                )
            },
            confirmButton = {
                Button(onClick = {
                    onSave(fileName)
                    showSaveAsDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveAsDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun CalculatorWindow() {
    var display by remember { mutableStateOf("0") }
    var pendingOp by remember { mutableStateOf<String?>(null) }
    var storedValue by remember { mutableDoubleStateOf(0.0) }
    var resetOnNextDigit by remember { mutableStateOf(false) }

    fun formatResult(v: Double): String {
        return if (v % 1.0 == 0.0 && v in -1e12..1e12) v.toLong().toString() else v.toString()
    }

    fun onKey(key: String) {
        when (key) {
            "C" -> {
                display = "0"
                pendingOp = null
                storedValue = 0.0
                resetOnNextDigit = false
            }
            "⌫" -> {
                display = if (display.length <= 1) "0" else display.dropLast(1)
            }
            "+", "-", "×", "÷" -> {
                storedValue = display.toDoubleOrNull() ?: 0.0
                pendingOp = key
                resetOnNextDigit = true
            }
            "=" -> {
                val rhs = display.toDoubleOrNull() ?: 0.0
                val res = when (pendingOp) {
                    "+" -> storedValue + rhs
                    "-" -> storedValue - rhs
                    "×" -> storedValue * rhs
                    "÷" -> if (rhs == 0.0) Double.NaN else storedValue / rhs
                    else -> rhs
                }
                display = if (res.isNaN()) "Error" else formatResult(res)
                pendingOp = null
                resetOnNextDigit = true
            }
            "." -> {
                if (resetOnNextDigit) {
                    display = "0."
                    resetOnNextDigit = false
                } else if (!display.contains(".")) {
                    display += "."
                }
            }
            "±" -> {
                if (display != "0" && display != "Error") {
                    display = if (display.startsWith("-")) display.drop(1) else "-$display"
                }
            }
            else -> {
                if (resetOnNextDigit || display == "0" || display == "Error") {
                    display = key
                    resetOnNextDigit = false
                } else {
                    display += key
                }
            }
        }
    }

    val rows = listOf(
        listOf("C", "⌫", "±", "÷"),
        listOf("7", "8", "9", "×"),
        listOf("4", "5", "6", "-"),
        listOf("1", "2", "3", "+"),
        listOf("0", ".", "=")
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize().padding(12.dp)
    ) {
        Box(
            contentAlignment = Alignment.BottomEnd,
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(ObsidianDeep)
                .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                .padding(14.dp)
        ) {
            Column(horizontalAlignment = Alignment.End) {
                if (pendingOp != null) {
                    Text(
                        text = "${formatResult(storedValue)} $pendingOp",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanAccent
                    )
                }
                Text(
                    text = display,
                    style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = IceWhite,
                    maxLines = 1
                )
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth().weight(1f)
        ) {
            rows.forEach { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth().weight(1f)
                ) {
                    row.forEach { label ->
                        val isOp = label in setOf("÷", "×", "-", "+", "=")
                        val isClear = label == "C"
                        val weightVal = if (label == "0") 2f else 1f
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(weightVal)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    when {
                                        label == "=" -> CyanAccent
                                        isOp -> CyanAccent.copy(alpha = 0.18f)
                                        isClear -> ShutdownRed.copy(alpha = 0.2f)
                                        else -> Color.White.copy(alpha = 0.07f)
                                    }
                                )
                                .clickable { onKey(label) }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleMedium,
                                color = when {
                                    label == "=" -> ObsidianDeep
                                    isOp -> CyanAccent
                                    isClear -> ShutdownRed
                                    else -> IceWhite
                                },
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TerminalWindow(
    lines: List<TerminalLine>,
    onExecuteCommand: (String) -> Unit
) {
    var input by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianDeep)
            .padding(10.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            listOf("help", "ls", "free", "df", "battery", "ip", "apps", "shutdown").forEach { quick ->
                FilterChip(
                    selected = false,
                    onClick = { onExecuteCommand(quick) },
                    label = { Text(quick, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.fillMaxWidth().weight(1f)
        ) {
            items(lines) { line ->
                Text(
                    text = line.text,
                    style = MaterialTheme.typography.labelMedium,
                    color = when {
                        line.isError -> ShutdownRed
                        line.isCommand -> CyanAccent
                        else -> EmeraldSuccess.copy(alpha = 0.9f)
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White.copy(alpha = 0.06f))
                .border(1.dp, GlassBorder, RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text("$ ", style = MaterialTheme.typography.labelMedium, color = AmberWarning)
            BasicTextField(
                value = input,
                onValueChange = { input = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.labelMedium.copy(color = IceWhite),
                cursorBrush = SolidColor(CyanAccent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        onExecuteCommand(input)
                        input = ""
                    }
                ),
                modifier = Modifier.weight(1f).testTag("terminal_input")
            )
            IconButton(
                onClick = {
                    onExecuteCommand(input)
                    input = ""
                },
                modifier = Modifier.size(30.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Run", tint = CyanAccent, modifier = Modifier.size(18.dp))
            }
        }
    }
}
