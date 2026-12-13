package com.vk.firstaiapp.presentation.sampler

import androidx.lifecycle.ViewModel
import com.vk.firstaiapp.domain.sampler.probabilities
import com.vk.firstaiapp.domain.sampler.pick
import com.vk.firstaiapp.domain.sampler.shortlist
import com.vk.firstaiapp.domain.sampler.scores
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class WordState(
    val word: String,
    val displayProb: Double,
    val isKept: Boolean,
    val pickCount: Int = 0
)

data class SamplerUiState(
    val temperature: Double = 1.0,
    val topK: Int = 6,
    val topP: Double = 1.0,
    val wordStates: List<WordState> = emptyList()
)

class SamplerViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(SamplerUiState())
    val uiState = _uiState.asStateFlow()

    init {
        recalculate()
    }

    fun updateTemperature(t: Double) {
        _uiState.update { it.copy(temperature = t) }
        recalculate(resetCounts = true)
    }

    fun updateTopK(k: Int) {
        _uiState.update { it.copy(topK = k) }
        recalculate(resetCounts = true)
    }

    fun updateTopP(p: Double) {
        _uiState.update { it.copy(topP = p) }
        recalculate(resetCounts = true)
    }

    private fun recalculate(resetCounts: Boolean = false) {
        val state = _uiState.value
        val allProbs = probabilities(scores, state.temperature)
        val keptWords = shortlist(allProbs, state.topK, state.topP).toMap()

        val wordStates = allProbs.map { (word, rawProb) ->
            WordState(
                word = word,
                // Show rescaled probability if kept, or the original raw probability if greyed out
                displayProb = keptWords[word] ?: rawProb,
                isKept = keptWords.containsKey(word),
                pickCount = if (resetCounts) 0 else state.wordStates.find { it.word == word }?.pickCount ?: 0
            )
        }
        _uiState.update { it.copy(wordStates = wordStates) }
    }

    fun pick20() {
        val state = _uiState.value
        val allProbs = probabilities(scores, state.temperature)
        val keptWords = shortlist(allProbs, state.topK, state.topP)

        // Reset counts and perform 20 random picks
        val counts = mutableMapOf<String, Int>()
        repeat(20) {
            val picked = pick(keptWords)
            counts[picked] = (counts[picked] ?: 0) + 1
        }

        _uiState.update { currentState ->
            currentState.copy(
                wordStates = currentState.wordStates.map {
                    it.copy(pickCount = counts[it.word] ?: 0)
                }
            )
        }
    }
}