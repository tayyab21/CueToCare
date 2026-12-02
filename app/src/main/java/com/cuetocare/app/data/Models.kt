package com.cuetocare.app.data

import kotlinx.serialization.Serializable

/** One multiple-choice question. `answer` is the 0-based index of the correct option. */
@Serializable
data class Question(
    val id: String,
    val category: String,
    val topic: String,
    val difficulty: String,
    val question: String,
    val options: List<String>,
    val answer: Int,
    val rationale: String,
    val status: String = "pending_expert_review",
) {
    val isApproved: Boolean get() = status == "approved"
}

/** The whole question library. `version` increases with every content release. */
@Serializable
data class QuestionBank(
    val version: Int = 1,
    val generated: String = "",
    val count: Int = 0,
    val items: List<Question> = emptyList(),
)

@Serializable
data class SessionRecord(
    val mode: String,
    val timestamp: Long,
    val correct: Int,
    val total: Int,
)

/** Everything the learner has done, stored on the phone only. */
@Serializable
data class Progress(
    val lastCorrect: Map<String, Boolean> = emptyMap(),
    val attempts: Map<String, Int> = emptyMap(),
    val correct: Map<String, Int> = emptyMap(),
    val bookmarks: Set<String> = emptySet(),
    val history: List<SessionRecord> = emptyList(),
)

enum class Mode(val label: String, val instantFeedback: Boolean) {
    PRACTICE("Practice", true),
    TIMED("Timed quiz", false),
    MOCK("Mock exam", false),
    REVIEW("Review mistakes", true),
    BOOKMARKS("Bookmarks", true),
}

/** 2026 NCLEX-RN Test Plan category order and midpoint weights (used for mock exams). */
object Blueprint {
    val weights: LinkedHashMap<String, Double> = linkedMapOf(
        "Management of Care" to 0.18,
        "Safety and Infection Prevention and Control" to 0.13,
        "Health Promotion and Maintenance" to 0.09,
        "Psychosocial Integrity" to 0.09,
        "Basic Care and Comfort" to 0.09,
        "Pharmacological and Parenteral Therapies" to 0.16,
        "Reduction of Risk Potential" to 0.12,
        "Physiological Adaptation" to 0.14,
    )
    val categories: List<String> get() = weights.keys.toList()
}
