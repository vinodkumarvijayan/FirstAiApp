package com.vk.firstaiapp.presentation.ondevice

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Pairs a local model with how well it fits the current device. */
data class ModelFitItem(
    val model: LocalModel,
    val fit: Fit,
)

/** UI state for the Day 8 "Can my phone run AI?" capability screen. */
data class DeviceCheckUiState(
    val deviceFacts: DeviceFacts? = null,
    val isCheckingNano: Boolean = true,
    val nanoStatus: NanoStatus? = null,
    val modelFits: List<ModelFitItem> = emptyList(),
) {
    /** Largest model in the catalogue classified as [Fit.FITS], or null if none fit. */
    val biggestFittingModel: LocalModel?
        get() = modelFits
            .filter { it.fit == Fit.FITS }
            .maxByOrNull { it.model.fileGb }
            ?.model
}

/** Loads hardware facts and AICore Gemini Nano status once off the main thread. */
class DeviceCheckViewModel(application: Application) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(DeviceCheckUiState())
    val uiState: StateFlow<DeviceCheckUiState> = _uiState.asStateFlow()

    init {
        loadDeviceCapabilities()
    }

    private fun loadDeviceCapabilities() {
        viewModelScope.launch(Dispatchers.IO) {
            val context = getApplication<Application>()
            val facts = readDeviceFacts(context)
            val fits = catalogue.map { model ->
                ModelFitItem(model = model, fit = fitOf(model, facts))
            }
            // Publish hardware facts and fit results immediately while AICore responds
            _uiState.update {
                it.copy(
                    deviceFacts = facts,
                    modelFits = fits,
                )
            }

            val status = checkNano(context)
            _uiState.update {
                it.copy(
                    nanoStatus = status,
                    isCheckingNano = false,
                )
            }
        }
    }
}
