package com.mitaoe.civicpulse.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mitaoe.civicpulse.data.model.ReportDto
import com.mitaoe.civicpulse.data.model.ReportSummaryDto
import com.mitaoe.civicpulse.data.repository.ApiResult
import com.mitaoe.civicpulse.data.repository.CivicPulseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AdminUiState(
    val isLoading: Boolean = false,
    val isUpdating: Boolean = false,
    val reports: List<ReportDto> = emptyList(),
    val summary: ReportSummaryDto = ReportSummaryDto(),
    val selectedReport: ReportDto? = null,
    val searchQuery: String = "",
    val statusFilter: String = "all",
    val categoryFilter: String = "all",
    val error: String? = null,
    val statusMessage: String? = null
)

class AdminViewModel(
    private val repository: CivicPulseRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminUiState())
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    fun loadAdminReports(
        search: String = _uiState.value.searchQuery,
        status: String = _uiState.value.statusFilter,
        category: String = _uiState.value.categoryFilter
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                searchQuery = search,
                statusFilter = status,
                categoryFilter = category,
                error = null
            )
            when (val result = repository.getReports(
                status = if (status == "all") null else status,
                category = if (category == "all") null else category,
                search = search.ifBlank { null }
            )) {
                is ApiResult.Success -> {
                    val items = result.data.reports
                    val summary = result.data.summary ?: ReportSummaryDto(
                        total = items.size,
                        pending = items.count { it.status == "pending" },
                        inProgress = items.count { it.status == "in_progress" },
                        resolved = items.count { it.status == "resolved" }
                    )
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        reports = items,
                        summary = summary
                    )
                }
                is ApiResult.Error -> _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = result.message
                )
            }
        }
    }

    fun selectReport(reportId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            when (val result = repository.getReportDetail(reportId)) {
                is ApiResult.Success -> _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    selectedReport = result.data
                )
                is ApiResult.Error -> _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = result.message
                )
            }
        }
    }

    fun updateStatus(reportId: String, newStatus: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isUpdating = true, error = null, statusMessage = null)
            when (val result = repository.updateReportStatus(reportId, newStatus)) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isUpdating = false,
                        selectedReport = result.data,
                        statusMessage = "Status updated to ${newStatus.replace('_', ' ').uppercase()}"
                    )
                    loadAdminReports()
                }
                is ApiResult.Error -> _uiState.value = _uiState.value.copy(
                    isUpdating = false,
                    error = result.message
                )
            }
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(error = null, statusMessage = null)
    }
}
