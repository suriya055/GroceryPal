package com.grocerypal.ui.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.grocerypal.data.backup.BackupManager
import com.grocerypal.data.backup.BackupPayload
import com.grocerypal.data.backup.BackupPreview
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BackupViewModel @Inject constructor(
    private val backupManager: BackupManager
) : ViewModel() {

    private val _pendingPreview = MutableStateFlow<BackupPreview?>(null)
    val pendingPreview: StateFlow<BackupPreview?> = _pendingPreview.asStateFlow()

    private var pendingPayload: BackupPayload? = null

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    suspend fun getExportJsonContent(): String {
        return backupManager.exportToJson()
    }

    suspend fun getExportCsvContent(): String {
        return backupManager.exportToCsv()
    }

    fun inspectImportFile(jsonString: String) {
        try {
            val (preview, payload) = backupManager.parseAndValidateBackup(jsonString)
            _pendingPreview.value = preview
            pendingPayload = payload
            _errorMessage.value = null
        } catch (e: Exception) {
            _errorMessage.value = e.message ?: "Failed to read backup file."
            _pendingPreview.value = null
            pendingPayload = null
        }
    }

    fun dismissPreview() {
        _pendingPreview.value = null
        pendingPayload = null
    }

    fun confirmRestore(onComplete: () -> Unit) {
        val payload = pendingPayload ?: return
        viewModelScope.launch {
            try {
                when (val result = backupManager.restoreBackup(payload)) {
                    is com.grocerypal.data.backup.RestoreResult.Success -> {
                        _statusMessage.value = "Backup restored successfully!"
                    }
                    is com.grocerypal.data.backup.RestoreResult.PartialSuccess -> {
                        _statusMessage.value = result.message
                    }
                }
                dismissPreview()
                onComplete()
            } catch (e: Exception) {
                _errorMessage.value = "Restore failed: ${e.message}"
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun clearErrorMessage() {
        _errorMessage.value = null
    }
}
