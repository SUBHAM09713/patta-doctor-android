package com.subham.pattadoc

import org.junit.Assert.*
import org.junit.Test
import java.io.File

class LogicTest {
    @Test fun softmaxTopK() {
        val d = Diagnosis.fromLogits(floatArrayOf(0f, 3f, 1f), listOf("a", "b", "c"))
        assertEquals(listOf("b", "c", "a"), d.top.map { it.label })
        assertEquals(1f, d.top.sumOf { it.prob.toDouble() }.toFloat(), 1e-5f)
    }

    @Test fun lowConfidenceIsNotSure() {
        val d = Diagnosis.fromLogits(FloatArray(38) { 0f }, List(38) { "x$it" })
        assertFalse(d.sure)
    }

    @Test fun everyClassHasNamesInBothLanguages() {
        val labels = File("src/main/assets/labels.txt").readLines().filter { it.isNotBlank() }
        val infos = Diseases.all(labels)
        assertEquals(12, infos.count { it.healthy })
        for ((l, i) in labels.zip(infos)) {
            assertTrue(l, i.name.isNotBlank() && i.nameHi.isNotBlank() && i.cropHi.isNotBlank())
            assertEquals(l, l.endsWith("healthy"), i.healthy)
            assertNotEquals("Hindi crop name missing for $l", i.crop, i.cropHi)
        }
    }

    @Test fun resizeKeepsFlatColour() {
        val px = IntArray(40 * 30) { 0xFF336699.toInt() }
        val out = Preprocess.resize(px, 40, 30, 20, 15)
        assertTrue(out.indices.all { out[it] == intArrayOf(0x33, 0x66, 0x99)[it % 3] })
    }

    @Test fun tensorShape() {
        val px = IntArray(300 * 400) { 0xFF808080.toInt() }
        assertEquals(3 * 224 * 224, Preprocess.toTensor(px, 300, 400).size)
    }
}
