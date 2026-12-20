package com.mitaoe.civicpulse.ui.viewmodel

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mitaoe.civicpulse.data.model.AnalyzeReportResponse
import com.mitaoe.civicpulse.data.model.ReportDto
import com.mitaoe.civicpulse.data.model.ReportSummaryDto
import com.mitaoe.civicpulse.data.repository.ApiResult
import com.mitaoe.civicpulse.data.repository.CivicPulseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ReportUiState(
    val isLoadingReports: Boolean = false,
    val reports: List<ReportDto> = emptyList(),
    val summary: ReportSummaryDto = ReportSummaryDto(),
    val selectedStatusFilter: String = "all",
    val selectedReport: ReportDto? = null,
    val isAnalyzing: Boolean = false,
    val analysisResult: AnalyzeReportResponse? = null,
    val isSubmitting: Boolean = false,
    val submittedReport: ReportDto? = null,
    val error: String? = null
)

class ReportViewModel(
    private val repository: CivicPulseRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReportUiState())
    val uiState: StateFlow<ReportUiState> = _uiState.asStateFlow()

    fun loadMyReports(statusFilter: String = _uiState.value.selectedStatusFilter) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoadingReports = true,
                selectedStatusFilter = statusFilter,
                error = null
            )
            val statusParam = if (statusFilter == "all") null else statusFilter
            when (val result = repository.getReports(status = statusParam)) {
                is ApiResult.Success -> {
                    val list = result.data.reports
                    val computedSummary = result.data.summary ?: ReportSummaryDto(
                        total = list.size,
                        pending = list.count { it.status == "pending" },
                        inProgress = list.count { it.status == "in_progress" },
                        resolved = list.count { it.status == "resolved" }
                    )
                    _uiState.value = _uiState.value.copy(
                        isLoadingReports = false,
                        reports = list,
                        summary = computedSummary
                    )
                }
                is ApiResult.Error -> _uiState.value = _uiState.value.copy(
                    isLoadingReports = false,
                    error = result.message
                )
            }
        }
    }

    fun loadReportDetail(reportId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingReports = true, error = null)
            when (val result = repository.getReportDetail(reportId)) {
                is ApiResult.Success -> _uiState.value = _uiState.value.copy(
                    isLoadingReports = false,
                    selectedReport = result.data
                )
                is ApiResult.Error -> _uiState.value = _uiState.value.copy(
                    isLoadingReports = false,
                    error = result.message
                )
            }
        }
    }

    fun analyzeImage(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isAnalyzing = true,
                analysisResult = null,
                error = null
            )
            when (val result = repository.analyzeImage(contentResolver, uri)) {
                is ApiResult.Success -> _uiState.value = _uiState.value.copy(
                    isAnalyzing = false,
                    analysisResult = result.data
                )
                is ApiResult.Error -> _uiState.value = _uiState.value.copy(
                    isAnalyzing = false,
                    error = result.message
                )
            }
        }
    }

    fun submitReport(
        contentResolver: ContentResolver,
        uri: Uri,
        category: String,
        aiSuggestedCategory: String?,
        description: String,
        location: String,
        latitude: Double?,
        longitude: Double?,
        onSuccess: (ReportDto) -> Unit
    ) {
        if (description.isBlank() || location.isBlank()) {
            _uiState.value = _uiState.value.copy(error = "Please enter a description and location.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSubmitting = true, error = null)
            when (val result = repository.submitReport(
                contentResolver = contentResolver,
                uri = uri,
                category = category,
                aiSuggestedCategory = aiSuggestedCategory,
                description = description,
                location = location,
                latitude = latitude,
                longitude = longitude
            )) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isSubmitting = false,
                        submittedReport = result.data,
                        analysisResult = null
                    )
                    onSuccess(result.data)
                }
                is ApiResult.Error -> _uiState.value = _uiState.value.copy(
                    isSubmitting = false,
                    error = result.message
                )
            }
        }
    }

    fun clearAnalysis() {
        _uiState.value = _uiState.value.copy(analysisResult = null)
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
}
