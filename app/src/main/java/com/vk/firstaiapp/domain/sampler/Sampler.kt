package com.vk.firstaiapp.domain.sampler

import kotlin.math.exp
import kotlin.random.Random

/**
 * A mock map of raw model scores (also known as logits) for a given prompt.
 * In a real Large Language Model (LLM), every token in its vocabulary
 * receives a raw score predicting how likely it is to be the next word.
 */
val scores = mapOf(
    "flexible" to 3.0, "open" to 2.6, "fun" to 2.0,
    "everywhere" to 1.4, "chaotic" to 0.6, "purple" to -1.0,
)

/**
 * Converts raw logits/scores into a probability distribution using the
 * Softmax function with a temperature parameter.
 *
 * @param scores The raw scores mapped by their corresponding string token.
 * @param temperature A value > 0 that controls the randomness of the predictions.
 *                    - T = 1.0 : Standard softmax (normal distribution).
 *                    - T < 1.0 : Makes the model more confident/deterministic (peaks are sharper).
 *                    - T > 1.0 : Makes the model more random/creative (distribution is flattened).
 * @return A list of tokens paired with their probability (0.0 to 1.0), sorted descending.
 */
fun probabilities(
    scores: Map<String, Double>,
    temperature: Double,
): List<Pair<String, Double>> {
    // 1. Scale the scores by the temperature and apply exponential function
    //    so all resulting weights are positive.
    val weights = scores.mapValues { exp(it.value / temperature) }

    // 2. Calculate the total sum of all weights
    val total = weights.values.sum()

    // 3. Divide each weight by the total to normalize them (ensuring they sum to 1.0)
    //    and sort them from most likely to least likely.
    return weights.map { (word, w) -> word to w / total }
        .sortedByDescending { it.second }
}

/**
 * Filters a list of probabilities using Top-K and Top-P (Nucleus) sampling algorithms,
 * then rescales the remaining probabilities so they sum up to 1.0 again.
 *
 * @param words A list of word-probability pairs, assumed to be sorted descending by probability.
 * @param topK The maximum number of tokens to keep (e.g., keep only the top 40 tokens).
 * @param topP The cumulative probability threshold (e.g., 0.90 keeps tokens until their sum hits 90%).
 * @return A shortened, renormalized list of word-probability pairs.
 */
fun shortlist(
    words: List<Pair<String, Double>>,
    topK: Int,
    topP: Double,
): List<Pair<String, Double>> {
    var sum = 0.0

    // First, strictly limit the list to 'topK' items.
    // Next, iterate through those items and keep them only as long as our cumulative
    // probability 'sum' is strictly less than 'topP'.
    val kept = words.take(topK).takeWhile { (_, p) ->
        (sum < topP).also { sum += p }
    }

    // Since we discarded some tokens, the sum of the remaining probabilities is < 1.0.
    // Calculate the new total and divide each remaining probability by it to
    // re-normalize the distribution back to 1.0.
    val total = kept.sumOf { it.second }
    return kept.map { (word, p) -> word to p / total }
}

/**
 * Randomly samples a single word from a normalized probability distribution.
 *
 * Works by generating a random float between 0.0 and 1.0, and walking down the list
 * of probabilities. Because higher probability words subtract more from the random number,
 * they "cover more space" and are statistically more likely to be picked.
 *
 * @param words A normalized list of word-probability pairs (probabilities must sum to 1.0).
 * @return The randomly selected word.
 */
fun pick(words: List<Pair<String, Double>>): String {
    // Generate a random number between 0.0 (inclusive) and 1.0 (exclusive)
    var r = Random.nextDouble()

    // Walk down the list, subtracting each word's probability from the random number
    for ((word, p) in words) {
        r -= p

        // Once 'r' drops below 0, we've landed in the "bucket" for this word.
        if (r < 0) return word
    }

    // Fallback: If floating point math inaccuracies cause 'r' to remain > 0
    // at the end of the list, just return the last word.
    return words.last().first
}