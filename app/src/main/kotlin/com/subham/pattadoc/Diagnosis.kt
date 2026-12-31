package com.subham.pattadoc

import kotlin.math.exp

data class Guess(val label: String, val prob: Float)

data class Diagnosis(val top: List<Guess>) {
    val best get() = top.first()
    /** Below this the app does not name a disease and asks for a better photo. */
    val sure get() = best.prob >= SURE

    companion object {
        const val SURE = 0.60f

        fun fromLogits(logits: FloatArray, labels: List<String>, k: Int = 3): Diagnosis {
            val m = logits.max()
            val e = logits.map { exp((it - m).toDouble()) }
            val s = e.sum()
            val p = e.map { (it / s).toFloat() }
            val idx = p.indices.sortedByDescending { p[it] }.take(k)
            return Diagnosis(idx.map { Guess(labels[it], p[it]) })
        }
    }
}
