package com.subham.pattadoc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.DataInputStream
import java.io.File
import java.util.zip.GZIPInputStream

/**
 * Runs the real model on four leaf photos with the app's own Kotlin preprocessing.
 * Expected answers and confidences come from the same photos run in Python with PIL +
 * torchvision-style preprocessing, so this also proves the Kotlin port matches training.
 */
class ModelTest {
    private val labels = File("src/main/assets/labels.txt").readLines().filter { it.isNotBlank() }
    private val clf = Classifier(File("src/main/assets/model.onnx").readBytes(), labels)

    private fun classify(name: String): Diagnosis {
        // Photos stored as decoded RGB (gzip) because javax.imageio is not on Android's test classpath
        DataInputStream(GZIPInputStream(javaClass.getResourceAsStream("/leaf/$name")!!)).use { s ->
            val w = s.readInt(); val h = s.readInt()
            val b = ByteArray(w * h * 3).also { s.readFully(it) }
            val px = IntArray(w * h) { i ->
                (0xFF shl 24) or ((b[3 * i].toInt() and 0xFF) shl 16) or ((b[3 * i + 1].toInt() and 0xFF) shl 8) or (b[3 * i + 2].toInt() and 0xFF)
            }
            return clf.classify(px, w, h)
        }
    }

    @Test fun has38Classes() = assertEquals(38, labels.size)

    @Test fun matchesPythonReference() {
        val expected = mapOf(
            "apple_scab.rgb.gz" to ("Apple___Apple_scab" to 0.975f),
            "corn_common_rust.rgb.gz" to ("Corn_(maize)___Common_rust_" to 0.912f),
            "potato_healthy.rgb.gz" to ("Potato___healthy" to 0.957f),
            "tomato_late_blight.rgb.gz" to ("Tomato___Late_blight" to 0.917f),
        )
        for ((file, exp) in expected) {
            val d = classify(file)
            assertEquals(file, exp.first, d.best.label)
            assertTrue("$file prob ${d.best.prob} vs ${exp.second}", kotlin.math.abs(d.best.prob - exp.second) < 0.03f)
            assertTrue(d.sure)
        }
    }
}
