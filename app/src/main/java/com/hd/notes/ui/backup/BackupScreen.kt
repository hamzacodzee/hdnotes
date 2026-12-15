package com.hd.notes.ui.backup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hd.notes.domain.model.RestoreMode
import com.hd.notes.domain.model.RestorePreview
import com.hd.notes.ui.theme.BackgroundBlack
import com.hd.notes.ui.theme.DangerRed
import com.hd.notes.ui.theme.DividerDark
import com.hd.notes.ui.theme.MutedBlueAccent
import com.hd.notes.ui.theme.PrimaryText
import com.hd.notes.ui.theme.SecondaryText
import com.hd.notes.ui.theme.SurfaceDark
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(
    viewModel: BackupViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackup(uri, context.contentResolver)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.inspectBackupFile(uri, context.contentResolver)
        }
    }

    Scaffold(
        containerColor = BackgroundBlack,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Backup & Restore",
                        style = MaterialTheme.typography.titleLarge,
                        color = PrimaryText
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = PrimaryText
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BackgroundBlack
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (uiState.isBusy) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = MutedBlueAccent,
                    trackColor = DividerDark
                )
            }

            uiState.statusMessage?.let { message ->
                StatusBanner(
                    text = message,
                    isError = false,
                    onDismiss = viewModel::clearMessages
                )
            }

            uiState.errorMessage?.let { error ->
                StatusBanner(
                    text = error,
                    isError = true,
                    onDismiss = viewModel::clearMessages
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = SurfaceDark,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Export Backup",
                        style = MaterialTheme.typography.titleMedium,
                        color = PrimaryText
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Exports all notes, checklists, colors, timestamps, and up to 3 previous versions per note using Android's file picker.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryText
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Note: Exported JSON files are unencrypted. Store them in a safe place.",
                        style = MaterialTheme.typography.labelSmall,
                        color = SecondaryText.copy(alpha = 0.85f)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            val stamp = LocalDateTime.now()
                                .format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmm"))
                            exportLauncher.launch("hdnotes-backup-$stamp.json")
                        },
                        enabled = !uiState.isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MutedBlueAccent,
                            contentColor = BackgroundBlack
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Export Backup")
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = SurfaceDark,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Restore Backup",
                        style = MaterialTheme.typography.titleMedium,
                        color = PrimaryText
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Select an HD Notes JSON backup file. The file is validated before any changes are made, and you will be asked to confirm.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryText
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedButton(
                        onClick = {
                            importLauncher.launch(arrayOf("application/json", "*/*"))
                        },
                        enabled = !uiState.isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        border = BorderStroke(1.dp, MutedBlueAccent),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Choose Backup File", color = MutedBlueAccent)
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = SurfaceDark,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Privacy & Security",
                        style = MaterialTheme.typography.titleMedium,
                        color = PrimaryText
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "All notes and version history are stored offline on this device and encrypted with AES-256-GCM via Android Keystore. HD Notes uses zero network or storage permissions.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryText
                    )
                }
            }
        }
    }

    uiState.pendingRestore?.let { preview ->
        RestoreConfirmationDialog(
            preview = preview,
            onConfirm = viewModel::confirmRestore,
            onDismiss = viewModel::dismissRestorePreview
        )
    }
}

@Composable
private fun StatusBanner(
    text: String,
    isError: Boolean,
    onDismiss: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = SurfaceDark,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (isError) DangerRed else MutedBlueAccent)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isError) DangerRed else PrimaryText,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onDismiss) {
                Text("Dismiss", color = SecondaryText)
            }
        }
    }
}

@Composable
private fun RestoreConfirmationDialog(
    preview: RestorePreview,
    onConfirm: (RestoreMode) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedMode by remember(preview) { mutableStateOf(RestoreMode.SKIP_DUPLICATES) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        titleContentColor = PrimaryText,
        textContentColor = SecondaryText,
        title = { Text("Confirm Restore") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Backup contains ${preview.totalNotesInBackup} notes and ${preview.totalVersionsInBackup} saved versions.",
                    color = PrimaryText
                )

                if (preview.duplicateCount > 0) {
                    Text(
                        text = "${preview.duplicateCount} matching note(s) already exist on this device.",
                        color = MutedBlueAccent
                    )
                }

                if (preview.existingNoteCount > 0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    RestoreModeOption(
                        label = "Skip duplicates and import new notes",
                        selected = selectedMode == RestoreMode.SKIP_DUPLICATES,
                        onClick = { selectedMode = RestoreMode.SKIP_DUPLICATES }
                    )
                    RestoreModeOption(
                        label = "Replace all existing notes",
                        selected = selectedMode == RestoreMode.REPLACE_ALL,
                        onClick = { selectedMode = RestoreMode.REPLACE_ALL }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(selectedMode) }) {
                Text(
                    text = if (selectedMode == RestoreMode.REPLACE_ALL && preview.existingNoteCount > 0) {
                        "Replace & Restore"
                    } else {
                        "Restore"
                    },
                    color = if (selectedMode == RestoreMode.REPLACE_ALL && preview.existingNoteCount > 0) {
                        DangerRed
                    } else {
                        MutedBlueAccent
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = PrimaryText)
            }
        }
    )
}

@Composable
private fun RestoreModeOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.RadioButton
            )
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            colors = RadioButtonDefaults.colors(
                selectedColor = MutedBlueAccent,
                unselectedColor = SecondaryText
            )
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = PrimaryText
        )
    }
}

