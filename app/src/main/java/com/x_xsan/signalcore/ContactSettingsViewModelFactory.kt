package com.x_xsan.signalcore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

class ContactSettingsViewModelFactory(
    private val repository: ContactRepository,
    private val contactId: Int
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ContactSettingsViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ContactSettingsViewModel(repository, contactId) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}