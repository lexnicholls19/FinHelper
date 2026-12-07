package com.lexnicholls.finhelper.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lexnicholls.finhelper.*
import com.lexnicholls.finhelper.theme.*
import kotlinx.coroutines.launch

@Composable
fun DriveFolderPickerDialog(
    initialFolderId: String,
    initialFolderName: String,
    onDismiss: () -> Unit,
    onFolderSelected: (String, String) -> Unit,
    onRequestConsent: (DriveConsentRequiredException) -> Unit
) {
    var folderStack by remember {
        mutableStateOf(
            if (initialFolderId.isNotBlank() && initialFolderId != "root") {
                listOf(DriveFolder("root", "Mi unidad (Raíz)"), DriveFolder(initialFolderId, initialFolderName))
            } else {
                listOf(DriveFolder("root", "Mi unidad (Raíz)"))
            }
        )
    }

    val currentFolder = folderStack.last()

    var foldersList by remember { mutableStateOf<List<DriveFolder>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var newFolderNameInput by remember { mutableStateOf("") }
    var isCreatingFolder by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    fun loadFolders() {
        isLoading = true
        errorMessage = null
        scope.launch {
            val result = listDriveFolders(currentFolder.id)
            isLoading = false
            if (result.isSuccess) {
                foldersList = result.getOrDefault(emptyList())
            } else {
                val ex = result.exceptionOrNull()
                if (ex is DriveConsentRequiredException) {
                    errorMessage = "Se requiere autorización de Google Drive"
                    onRequestConsent(ex)
                } else {
                    errorMessage = ex?.message ?: "Error al listar carpetas"
                }
            }
        }
    }

    LaunchedEffect(currentFolder.id) {
        loadFolders()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = OLED_SURFACE,
        shape = RoundedCornerShape(16.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Seleccionar Carpeta en Drive",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = OLED_TEXT_PRIMARY
                )
                // Barra superior de navegación / ubicación actual
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (folderStack.size > 1) {
                        IconButton(
                            onClick = {
                                if (folderStack.size > 1) {
                                    folderStack = folderStack.dropLast(1)
                                }
                            },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = ArrowBackIcon,
                                contentDescription = "Subir un nivel",
                                tint = OLED_GREEN,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Icon(
                        imageVector = FolderIcon,
                        contentDescription = null,
                        tint = OLED_AMBER,
                        modifier = Modifier.size(18.dp)
                    )

                    Text(
                        text = currentFolder.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = OLED_GREEN,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 200.dp, max = 340.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Botón "+ Nueva carpeta"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = {
                            newFolderNameInput = ""
                            showCreateFolderDialog = true
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(PlusIcon, contentDescription = null, tint = OLED_GREEN, modifier = Modifier.size(14.dp))
                            Text("+ Nueva carpeta", fontSize = 11.sp, color = OLED_GREEN, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                HorizontalDivider(color = OLED_BORDER)

                if (isLoading) {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = OLED_GREEN, strokeWidth = 2.dp)
                    }
                } else if (errorMessage != null) {
                    Column(
                        modifier = Modifier.fillMaxWidth().weight(1f).padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(errorMessage!!, color = OLED_RED, style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { loadFolders() },
                            colors = ButtonDefaults.buttonColors(containerColor = OLED_SURFACE, contentColor = OLED_GREEN),
                            border = BorderStroke(1.dp, OLED_GREEN)
                        ) {
                            Text("Reintentar / Conectar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                } else if (foldersList.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Text("No hay subcarpetas en esta ubicación", color = OLED_TEXT_MUTED, style = MaterialTheme.typography.bodySmall)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(foldersList, key = { it.id }) { folder ->
                            Surface(
                                onClick = {
                                    folderStack = folderStack + folder
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = OLED_BG,
                                border = BorderStroke(1.dp, OLED_BORDER),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(FolderIcon, contentDescription = null, tint = OLED_AMBER, modifier = Modifier.size(20.dp))
                                    Text(
                                        text = folder.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = OLED_TEXT_PRIMARY,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(ChevronRightIcon, contentDescription = null, tint = OLED_TEXT_MUTED, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onFolderSelected(currentFolder.id, currentFolder.name)
                },
                colors = ButtonDefaults.buttonColors(containerColor = OLED_GREEN, contentColor = OLED_BG)
            ) {
                Text("Seleccionar esta carpeta", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, softWrap = false)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = OLED_TEXT_MUTED)
            }
        }
    )

    if (showCreateFolderDialog) {
        AlertDialog(
            onDismissRequest = { showCreateFolderDialog = false },
            containerColor = OLED_SURFACE,
            shape = RoundedCornerShape(14.dp),
            title = {
                Text("Nueva Carpeta", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = OLED_TEXT_PRIMARY)
            },
            text = {
                OutlinedTextField(
                    value = newFolderNameInput,
                    onValueChange = { newFolderNameInput = it },
                    label = { Text("Nombre de la carpeta", color = OLED_TEXT_MUTED) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = OLED_INPUT_BG,
                        unfocusedContainerColor = OLED_INPUT_BG,
                        focusedBorderColor = OLED_GREEN,
                        unfocusedBorderColor = OLED_BORDER,
                        focusedTextColor = OLED_TEXT_PRIMARY,
                        unfocusedTextColor = OLED_TEXT_PRIMARY
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = newFolderNameInput.trim()
                        if (trimmed.isNotBlank()) {
                            isCreatingFolder = true
                            scope.launch {
                                val res = createDriveFolder(trimmed, currentFolder.id)
                                isCreatingFolder = false
                                showCreateFolderDialog = false
                                if (res.isSuccess) {
                                    val newFolder = res.getOrNull()
                                    if (newFolder != null) {
                                        folderStack = folderStack + newFolder
                                    } else {
                                        loadFolders()
                                    }
                                } else {
                                    errorMessage = res.exceptionOrNull()?.message ?: "Error al crear carpeta"
                                }
                            }
                        }
                    },
                    enabled = newFolderNameInput.isNotBlank() && !isCreatingFolder,
                    colors = ButtonDefaults.buttonColors(containerColor = OLED_GREEN, contentColor = OLED_BG)
                ) {
                    Text("Crear", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateFolderDialog = false }) {
                    Text("Cancelar", color = OLED_TEXT_MUTED)
                }
            }
        )
    }
}
