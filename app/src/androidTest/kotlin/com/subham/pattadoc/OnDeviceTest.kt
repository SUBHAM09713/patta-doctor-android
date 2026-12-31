package com.subham.pattadoc

import android.graphics.BitmapFactory
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Runs on an Android emulator in CI: Android's own JPEG decoder + ONNX Runtime for Android. */
@RunWith(AndroidJUnit4::class)
class OnDeviceTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test fun appStartsAndShowsButtons() {
        rule.onNodeWithText("Take photo").assertExists()
        rule.onNodeWithText("Choose photo").assertExists()
    }

    @Test fun classifiesLeavesOnDevice() {
        val ctx = InstrumentationRegistry.getInstrumentation().context
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val labels = app.assets.open("labels.txt").bufferedReader().readLines().filter { it.isNotBlank() }
        Classifier(app.assets.open("model.onnx").readBytes(), labels).use { clf ->
            for ((file, want) in listOf("tomato_late_blight.jpg" to "Tomato___Late_blight", "apple_scab.jpg" to "Apple___Apple_scab")) {
                val bmp = ctx.assets.open(file).use { BitmapFactory.decodeStream(it) }
                val px = IntArray(bmp.width * bmp.height)
                bmp.getPixels(px, 0, bmp.width, 0, 0, bmp.width, bmp.height)
                val d = clf.classify(px, bmp.width, bmp.height)
                assertEquals(file, want, d.best.label)
                assertTrue(d.sure)
            }
        }
    }
}

/** Opens a photo in the real app and saves a screenshot of the result (pulled by CI into docs). */
@RunWith(AndroidJUnit4::class)
class ScreenshotTest {
    @Test fun resultScreen() {
        val inst = InstrumentationRegistry.getInstrumentation()
        val app = inst.targetContext
        val f = java.io.File(app.cacheDir, "demo.jpg")
        inst.context.assets.open("tomato_late_blight.jpg").use { i -> f.outputStream().use { i.copyTo(it) } }
        val intent = android.content.Intent(app, MainActivity::class.java).putExtra("demo_path", f.absolutePath)
        androidx.test.core.app.ActivityScenario.launch<MainActivity>(intent).use {
            val dev = androidx.test.uiautomator.UiDevice.getInstance(inst)
            val found = dev.wait(androidx.test.uiautomator.Until.hasObject(androidx.test.uiautomator.By.textContains("Late blight")), 20_000)
            assertTrue("result not shown", found)
            Thread.sleep(500)
            val out = java.io.File(app.getExternalFilesDir(null), "screenshot_result.png")
            inst.uiAutomation.takeScreenshot().compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out.outputStream())
        }
    }
}
