package com.heritage.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.heritage.core.ar.ArReadinessCheck
import com.heritage.core.ar.ArReadinessChecker
import com.heritage.core.ar.ArReadinessStatus
import com.heritage.core.designsystem.AppScreenScaffold
import com.heritage.core.designsystem.InfoCard
import com.heritage.core.designsystem.PrimaryActionButton
import com.heritage.core.designsystem.SecondaryActionButton
import com.heritage.core.designsystem.SectionHeader
import com.heritage.core.designsystem.StatusCard
import com.heritage.data.content.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@Immutable
data class DeviceReadinessUiState(
    val checks: List<ArReadinessCheck> = emptyList(),
    val lastCheckedLabel: String = "Not checked yet",
    val blockingIssueCount: Int = 0,
    val scannerDebugEnabled: Boolean = false
)

@HiltViewModel
class DeviceReadinessViewModel @Inject constructor(
    private val readinessChecker: ArReadinessChecker,
    private val userPreferencesStore: UserPreferencesRepository? = null
) : ViewModel() {
    private val _uiState = MutableStateFlow(DeviceReadinessUiState())
    val uiState: StateFlow<DeviceReadinessUiState> = _uiState.asStateFlow()

    init {
        observePreferences()
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val report = readinessChecker.check()
            _uiState.value = _uiState.value.copy(
                checks = report.checks,
                lastCheckedLabel = "Checked just now",
                blockingIssueCount = report.checks.count { it.status == ArReadinessStatus.ActionNeeded }
            )
        }
    }

    fun setScannerDebugEnabled(enabled: Boolean) {
        val preferencesStore = userPreferencesStore ?: return
        viewModelScope.launch {
            preferencesStore.setScannerDebugEnabled(enabled)
        }
    }

    private fun observePreferences() {
        val preferencesStore = userPreferencesStore ?: return
        viewModelScope.launch {
            preferencesStore.preferences.collectLatest { prefs ->
                _uiState.value = _uiState.value.copy(scannerDebugEnabled = prefs.scannerDebugEnabled)
            }
        }
    }
}

@Composable
fun DeviceReadinessScreen(
    onBack: () -> Unit,
    onOpenAr: () -> Unit,
    viewModel: DeviceReadinessViewModel = hiltViewModel()
) {
    val state = viewModel.uiState.collectAsStateWithLifecycle().value
    AppScreenScaffold(verticalSpacing = 16) {
        SectionHeader(
            title = "Device Readiness",
            subtitle = "Runtime checks for AR capability, permissions, and setup."
        )

        StatusCard(
            title = if (state.blockingIssueCount == 0) {
                "Ready for validation"
            } else {
                "${state.blockingIssueCount} item(s) need attention"
            },
            subtitle = state.lastCheckedLabel
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SecondaryActionButton(text = "Refresh", onClick = viewModel::refresh, modifier = Modifier.weight(1f))
            PrimaryActionButton(text = "Open AR", onClick = onOpenAr, modifier = Modifier.weight(1f))
        }

        InfoCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(2.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Scanner Debug Panel",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Show provider source/confidence/latency while scanning.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = state.scannerDebugEnabled,
                    onCheckedChange = viewModel::setScannerDebugEnabled
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            state.checks.forEach { check ->
                ReadinessCheckRow(check = check)
            }
        }

        TestChecklist()
    }
}

@Composable
private fun ReadinessCheckRow(check: ArReadinessCheck) {
    InfoCard {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = check.status.label,
                style = MaterialTheme.typography.labelMedium,
                color = check.status.colour()
            )
            Text(
                text = check.label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
        }
        Text(
            text = check.detail,
            style = MaterialTheme.typography.bodyMedium
        )
        check.nextStep?.let { nextStep ->
            Text(
                text = nextStep,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TestChecklist() {
    val items = listOf(
        "Open catalogue and story details on any device.",
        "Deny camera permission, then confirm the non-AR fallback remains usable.",
        "Place the Arc de Triomphe marker with local plane or depth hit-test.",
        "Scan the Mona Lisa reference after bundling the Augmented Image database.",
        "Test the Sofia Geospatial flow outdoors with fine location, internet and VPS availability.",
        "Move away from the Sofia site and confirm the manual picker appears."
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Smoke Test Path",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        items.forEachIndexed { index, item ->
            Text(
                text = "${index + 1}. $item",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

private val ArReadinessStatus.label: String
    get() = when (this) {
        ArReadinessStatus.Ready -> "Ready"
        ArReadinessStatus.ActionNeeded -> "Action needed"
        ArReadinessStatus.Warning -> "Check"
        ArReadinessStatus.Unknown -> "Pending"
    }

@Composable
private fun ArReadinessStatus.colour() = when (this) {
    ArReadinessStatus.Ready -> MaterialTheme.colorScheme.primary
    ArReadinessStatus.ActionNeeded -> MaterialTheme.colorScheme.error
    ArReadinessStatus.Warning -> MaterialTheme.colorScheme.tertiary
    ArReadinessStatus.Unknown -> MaterialTheme.colorScheme.onSurfaceVariant
}
