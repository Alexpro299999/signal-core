package com.x_xsan.signalcore

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.x_xsan.signalcore.ui.theme.SignalCoreTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        ViewModelFactory(application)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SignalCoreTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    MainScreen(
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun MainScreen(viewModel: MainViewModel, modifier: Modifier = Modifier) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        MainAppUI(viewModel = viewModel)
    }

    if (uiState.isEditDialogOpen) {
        EditContactDialog(
            value = uiState.editContactInput,
            onValueChange = { viewModel.onEditContactNameChange(it) },
            onConfirm = { viewModel.onEditDialogConfirm() },
            onDismiss = { viewModel.onEditDialogDismiss() }
        )
    }
}

@Composable
fun MainAppUI(viewModel: MainViewModel) {
    val uiState by viewModel.uiState.collectAsState()

    OutlinedTextField(
        value = uiState.contactNameInput,
        onValueChange = { viewModel.onEditContactNameChange(it) },
        label = { Text("Имя контакта в Telegram") }
    )
    Spacer(modifier = Modifier.height(8.dp))
    Button(onClick = { viewModel.onAddContactClick() }) {
        Text("Добавить")
    }
    Spacer(modifier = Modifier.height(16.dp))

    LazyColumn(modifier = Modifier.fillMaxWidth()) {
        items(uiState.contacts, key = { it.id }) { contact ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = contact.name,
                    fontSize = 20.sp,
                    modifier = Modifier.padding(start = 8.dp)
                )

                Row {
                    IconButton(onClick = { /* TODO: Open Settings XML Activity */ }) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Настройки контакта"
                        )
                    }
                    IconButton(onClick = { viewModel.onEditContactClick(contact) }) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Изменить контакт"
                        )
                    }
                    IconButton(onClick = { viewModel.onRemoveContactClick(contact) }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Удалить контакт"
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EditContactDialog(
    value: String,
    onValueChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Изменить имя контакта") },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                label = { Text("Новое имя") }
            )
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            Button(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
fun PreviewMainApp() {
    SignalCoreTheme {
        Text("Preview of SignalCore App")
    }
}