package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.NexVerseRepository
import com.example.data.model.ContentReport
import com.example.data.model.ModerationLog
import com.example.data.model.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AdminViewModel(
    private val repository: NexVerseRepository
) : ViewModel() {

    val reportsState: StateFlow<UiState<List<ContentReport>>> =
        repository.observeAllReportsForAdmin()
            .toUiStateFlow(viewModelScope, "Failed to load reports (admin permissions required)")

    val moderationLogsState: StateFlow<UiState<List<ModerationLog>>> =
        repository.observeModerationLogs()
            .toUiStateFlow(viewModelScope, "Failed to load moderation logs")

    private val _adminFeedback = MutableStateFlow<String?>(null)
    val adminFeedback: StateFlow<String?> = _adminFeedback.asStateFlow()

    fun clearFeedback() {
        _adminFeedback.value = null
    }

    fun resolveReport(reportId: String, status: String, note: String) {
        viewModelScope.launch {
            val res = repository.resolveReportAsAdmin(reportId, status, note)
            _adminFeedback.value = if (res.isSuccess) "Report marked $status." else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun setAccountStatus(targetUid: String, status: String) {
        viewModelScope.launch {
            val res = repository.updateAccountStatusAsAdmin(targetUid, status)
            _adminFeedback.value = if (res.isSuccess) "Account status set to $status." else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun savePlatformSettings(
        allowRegistrations: Boolean,
        aiStudioEnabled: Boolean,
        maxUploadSizeKb: Long,
        guidelinesSummary: String
    ) {
        viewModelScope.launch {
            val res = repository.savePlatformSettingsAsAdmin(
                allowRegistrations, aiStudioEnabled, maxUploadSizeKb, guidelinesSummary
            )
            _adminFeedback.value = if (res.isSuccess) "Platform settings saved." else res.exceptionOrNull()?.localizedMessage
        }
    }

    companion object {
        fun provideFactory(repository: NexVerseRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { AdminViewModel(repository) }
        }
    }
}
