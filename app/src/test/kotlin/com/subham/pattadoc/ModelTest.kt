package com.subham.pattadoc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.imageio.ImageIO

/**
 * Runs the real model on four leaf photos with the app's own Kotlin preprocessing.
 * Expected answers and confidences come from the same photos run in Python with PIL +
 * torchvision-style preprocessing, so this also proves the Kotlin port matches training.
 */
class ModelTest {
    private val labels = File("src/main/assets/labels.txt").readLines().filter { it.isNotBlank() }
    private val clf = Classifier(File("src/main/assets/model.onnx").readBytes(), labels)

    private fun classify(name: String): Diagnosis {
        val img = ImageIO.read(javaClass.getResource("/leaf/$name")!!)
        val px = img.getRGB(0, 0, img.width, img.height, null, 0, img.width)
        return clf.classify(px, img.width, img.height)
    }

    @Test fun has38Classes() = assertEquals(38, labels.size)

    @Test fun matchesPythonReference() {
        val expected = mapOf(
            "apple_scab.jpg" to ("Apple___Apple_scab" to 0.975f),
            "corn_common_rust.jpg" to ("Corn_(maize)___Common_rust_" to 0.912f),
            "potato_healthy.jpg" to ("Potato___healthy" to 0.957f),
            "tomato_late_blight.jpg" to ("Tomato___Late_blight" to 0.917f),
        )
        for ((file, exp) in expected) {
            val d = classify(file)
            assertEquals(file, exp.first, d.best.label)
            assertTrue("$file prob ${d.best.prob} vs ${exp.second}", kotlin.math.abs(d.best.prob - exp.second) < 0.03f)
            assertTrue(d.sure)
        }
    }
}
