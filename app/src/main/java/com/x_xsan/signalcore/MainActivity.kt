package com.x_xsan.signalcore

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.x_xsan.signalcore.ui.theme.SignalCoreTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels {
        ViewModelFactory(application)
    }

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted: Boolean ->
            if (isGranted) {
                viewModel.updatePermissionsState()
            } else {
                Toast.makeText(this,"Отменено", Toast.LENGTH_SHORT).show()
            }
        }

    fun askForPostNotificationPermission() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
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

    override fun onResume() {
        super.onResume()
        Log.d("MainActivity", "onResume CALLED!")
        viewModel.updatePermissionsState()
    }
}

@Composable
fun MainScreen(viewModel: MainViewModel, modifier: Modifier = Modifier) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        if (uiState.isLoading) {
            CircularProgressIndicator()
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (!uiState.hasNotificationListenerPermission) {
                    PermissionRequestUI(
                        text = "Приложению нужен доступ к уведомлениям для работы.",
                        buttonText = "Выдать доступ к уведомлениям",
                        onClick = {
                            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        }
                    )
                } else if (!uiState.hasDndPermission) {
                    PermissionRequestUI(
                        text = "Для работы звука в тихом режиме нужно выдать разрешение.",
                        buttonText = "Выдать разрешение на звук",
                        onClick = {
                            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                        }
                    )
                } else if (!uiState.hasPostNotificationPermission) {
                    PermissionRequestUI(
                        text = "Для стабильной работы сервису нужно разрешение на показ уведомлений (требование Android 13+).",
                        buttonText = "Выдать разрешение",
                        onClick = {
                            (context as? MainActivity)?.askForPostNotificationPermission()
                        }
                    )
                } else {
                    MainAppUI(viewModel = viewModel)
                }
            }
        }
    }

    if (uiState.isEditDialogOpen) {
        EditContactDialog(
            value = uiState.editContactInput,
            onValueChange = { viewModel.onDialogInputChange(it) },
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
        onValueChange = { newText ->
            Log.d("MainAppUI", "onValueChange called with: $newText")
            viewModel.onMainInputChange(newText)
        },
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

                val context = LocalContext.current

                Row {
                    IconButton(onClick = {
                        val intent = Intent(context, ContactSettingsActivity::class.java)
                        intent.putExtra("CONTACT_ID", contact.id)
                        context.startActivity(intent)
                    }) {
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
fun PermissionRequestUI(text: String, buttonText: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = text,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onClick) {
            Text(buttonText)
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
fun PreviewPermissionRequest() {
    SignalCoreTheme {
        PermissionRequestUI(
            text = "Для работы приложению нужно специальное разрешение.",
            buttonText = "Выдать разрешение",
            onClick = {}
        )
    }
}