package com.subham.pattadoc

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Same preprocessing the model was trained with (torchvision Resize(256) + CenterCrop(224)
 * on a PIL image, then ImageNet normalisation), written in plain Kotlin so it runs on the
 * phone and in JVM unit tests. The resize copies PIL's antialiased bilinear filter: a plain
 * bilinear shrink of a 12-megapixel photo would alias and change the model's answer.
 */
object Preprocess {
    const val SIZE = 224
    private const val SHORT = 256
    private val MEAN = floatArrayOf(0.485f, 0.456f, 0.406f)
    private val STD = floatArrayOf(0.229f, 0.224f, 0.225f)

    /** argb: pixels as 0xAARRGGBB, row-major. Returns a 1x3x224x224 CHW float tensor. */
    fun toTensor(argb: IntArray, w: Int, h: Int): FloatArray {
        val (nw, nh) = if (w <= h) SHORT to (SHORT.toLong() * h / w).toInt() else (SHORT.toLong() * w / h).toInt() to SHORT
        val rgb = resize(argb, w, h, nw, nh)
        val left = ((nw - SIZE) / 2.0).roundToInt()
        val top = ((nh - SIZE) / 2.0).roundToInt()
        val out = FloatArray(3 * SIZE * SIZE)
        for (y in 0 until SIZE) for (x in 0 until SIZE) {
            val i = ((top + y) * nw + (left + x)) * 3
            for (c in 0 until 3) {
                out[c * SIZE * SIZE + y * SIZE + x] = (rgb[i + c] / 255f - MEAN[c]) / STD[c]
            }
        }
        return out
    }

    /** PIL-style antialiased bilinear resize; returns interleaved RGB bytes as Ints 0..255. */
    fun resize(argb: IntArray, w: Int, h: Int, nw: Int, nh: Int): IntArray {
        val src = IntArray(w * h * 3)
        for (i in 0 until w * h) {
            val p = argb[i]
            src[i * 3] = (p shr 16) and 0xFF; src[i * 3 + 1] = (p shr 8) and 0xFF; src[i * 3 + 2] = p and 0xFF
        }
        val horiz = pass(src, w, h, nw, horizontal = true)
        return pass(horiz, nw, h, nh, horizontal = false)
    }

    private fun pass(src: IntArray, w: Int, h: Int, n: Int, horizontal: Boolean): IntArray {
        val inLen = if (horizontal) w else h
        val scale = inLen.toDouble() / n
        val fs = max(scale, 1.0)
        val support = fs
        val ow = if (horizontal) n else w
        val oh = if (horizontal) h else n
        val dst = IntArray(ow * oh * 3)
        for (o in 0 until n) {
            val center = (o + 0.5) * scale
            val lo = max((center - support + 0.5).toInt(), 0)
            val hi = min((center + support + 0.5).toInt(), inLen)
            val ws = DoubleArray(hi - lo) { k -> max(0.0, 1.0 - abs((k + lo - center + 0.5) / fs)) }
            val tot = ws.sum().takeIf { it > 0 } ?: 1.0
            for (k in ws.indices) ws[k] /= tot
            val lines = if (horizontal) h else w
            for (l in 0 until lines) for (c in 0 until 3) {
                var acc = 0.0
                for (k in ws.indices) {
                    val s = if (horizontal) (l * w + lo + k) * 3 + c else ((lo + k) * w + l) * 3 + c
                    acc += ws[k] * src[s]
                }
                val d = if (horizontal) (l * ow + o) * 3 + c else (o * ow + l) * 3 + c
                dst[d] = acc.roundToInt().coerceIn(0, 255)
            }
        }
        return dst
    }
}
