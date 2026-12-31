package com.subham.pattadoc

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.nio.FloatBuffer

/** Runs the 6 MB distilled MobileNetV3 on the phone's CPU. No internet needed. */
class Classifier(modelBytes: ByteArray, val labels: List<String>) : AutoCloseable {
    private val env = OrtEnvironment.getEnvironment()
    private val session: OrtSession = env.createSession(modelBytes, OrtSession.SessionOptions())

    fun classify(argb: IntArray, w: Int, h: Int): Diagnosis {
        val x = Preprocess.toTensor(argb, w, h)
        OnnxTensor.createTensor(env, FloatBuffer.wrap(x), longArrayOf(1, 3, 224, 224)).use { t ->
            session.run(mapOf("image" to t)).use { r ->
                @Suppress("UNCHECKED_CAST")
                val logits = (r[0].value as Array<FloatArray>)[0]
                return Diagnosis.fromLogits(logits, labels)
            }
        }
    }

    override fun close() = session.close()
}
