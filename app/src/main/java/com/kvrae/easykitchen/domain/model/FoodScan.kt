package com.kvrae.easykitchen.domain.model

/** What kind of photo is being scanned; each gets its own prompt. */
enum class ScanSource {
    /** Fridge, cupboard or counter: identify visible foods. */
    FRIDGE,
}

enum class ScanConfidence { HIGH, MEDIUM, LOW }

/** One food the model reported seeing. */
data class DetectedFood(val name: String, val confidence: ScanConfidence)

/** A detected food prepared for the review list. */
data class ScanCandidate(
    /** Name to store; the app's own ingredient name when one matches, so images and recipe matching work. */
    val name: String,
    /** What the model said, shown when it differs from [name]. */
    val detectedAs: String,
    val confidence: ScanConfidence,
    val alreadyInPantry: Boolean,
    /** Pre-selected unless it's already in the pantry or the model wasn't sure. */
    val selected: Boolean,
)
