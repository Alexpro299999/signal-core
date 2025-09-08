package com.x_xsan.signalcore

import androidx.lifecycle.*
import kotlinx.coroutines.launch

class ContactSettingsViewModel(
    private val repository: ContactRepository,
    private val contactId: Int
) : ViewModel() {

    val contactSettings: LiveData<ContactSettings?> = repository.contactSettingsDao.getById(contactId).asLiveData()
    fun updateSettings(updatedSettings: ContactSettings) {
        viewModelScope.launch {
            repository.update(updatedSettings)
        }
    }
}