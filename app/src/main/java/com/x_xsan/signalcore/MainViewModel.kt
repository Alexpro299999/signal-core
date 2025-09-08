package com.x_xsan.signalcore

import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay

data class MainScreenState(
    val contactNameInput: String = "",
    val contacts: List<ContactSettings> = emptyList(),
    val isEditDialogOpen: Boolean = false,
    val contactToEdit: ContactSettings? = null,
    val editContactInput: String = "",
    val isLoading: Boolean = true,
    val hasNotificationListenerPermission: Boolean = false,
    val hasDndPermission: Boolean = false,
    val hasPostNotificationPermission: Boolean = false
)

class MainViewModel(application: Application, private val repository: ContactRepository) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(MainScreenState())
    val uiState: StateFlow<MainScreenState> = _uiState.asStateFlow()

    private val notificationManager = application.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    init {
        viewModelScope.launch {
            repository.allContacts.collect { contactsFromDb ->
                _uiState.update { it.copy(contacts = contactsFromDb) }
            }
        }
    }

    fun updatePermissionsState() {
        val packageName = getApplication<Application>().packageName
        val notification = NotificationManagerCompat.getEnabledListenerPackages(getApplication()).contains(packageName)
        val dnd = notificationManager.isNotificationPolicyAccessGranted

        val postNotification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                getApplication(),
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        Log.d("MainViewModel", "Updating permissions. Listener: $notification, DND: $dnd, Post: $postNotification")

        _uiState.update {
            it.copy(
                hasNotificationListenerPermission = notification,
                hasDndPermission = dnd,
                hasPostNotificationPermission = postNotification,
                isLoading = false
            )
        }
    }

    fun onAddContactClick() {
        val newName = _uiState.value.contactNameInput.trim()
        if (newName.isBlank()) { return }

        viewModelScope.launch {
            val newContact = ContactSettings(
                name = newName,
                soundResourceName = "notification_sound",
                volume = 1.0f,
                durationSec = 2,
                flashlightSpeedMs = 500
            )
            repository.insert(newContact)
            _uiState.update { it.copy(contactNameInput = "") }
        }
    }

    fun onRemoveContactClick(contact: ContactSettings) {
        viewModelScope.launch {
            repository.delete(contact)
        }
    }

    fun onEditDialogConfirm() {
        val contactToEdit = _uiState.value.contactToEdit ?: return
        val newName = _uiState.value.editContactInput.trim()

        if (newName.isBlank() || newName == contactToEdit.name) {
            onEditDialogDismiss()
            return
        }

        viewModelScope.launch {
            val updatedContact = contactToEdit.copy(name = newName)
            repository.update(updatedContact)
            onEditDialogDismiss()
        }
    }

    fun onEditContactClick(contact: ContactSettings) {
        _uiState.update {
            it.copy(
                isEditDialogOpen = true,
                contactToEdit = contact,
                editContactInput = contact.name
            )
        }
    }

    fun onContactNameChange(newName: String) {
        _uiState.update { it.copy(editContactInput = newName) }
    }

    fun onEditDialogDismiss() {
        _uiState.update {
            it.copy(
                isEditDialogOpen = false,
                contactToEdit = null,
                editContactInput = ""
            )
        }
    }

    private var mainInputUpdateJob: Job? = null

    fun onMainInputChange(newName: String) {
        _uiState.update { it.copy(contactNameInput = newName) }
        mainInputUpdateJob?.cancel()
        mainInputUpdateJob = viewModelScope.launch {
            delay(100L)
            Log.d("MainViewModel", "Debounced update with: $newName")

        }
            // _uiState.update { it.copy(contactNameInput = newName }
    }

    fun onDialogInputChange(newName: String) {
        _uiState.update { it.copy(editContactInput = newName) }
    }
}