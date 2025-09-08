package com.x_xsan.signalcore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MainScreenState(
    val contactNameInput: String = "",
    val contacts: List<ContactSettings> = emptyList(),
    val isEditDialogOpen: Boolean = false,
    val contactToEdit: ContactSettings? = null,
    val editContactInput: String = ""
)

class MainViewModel(private val repository: ContactRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(MainScreenState())
    val uiState: StateFlow<MainScreenState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.allContacts.collect { contactsFromDb ->
                _uiState.update { it.copy(contacts = contactsFromDb) }
            }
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

    fun onEditContactNameChange(newName: String) {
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
}