package com.example.androidstats.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class LauncherIconTest {
    @Test
    fun foregroundUsesSimpleMonitoringMark() {
        val icon = vector("src/main/res/drawable/ic_launcher_foreground.xml")

        assertTrue("foreground icon should stay visually simple", icon.pathCount <= 4)
        assertTrue("foreground icon should include the teal signal color", icon.colors.contains("#42F5C8"))
    }

    @Test
    fun backgroundUsesSimpleDarkBase() {
        val icon = vector("src/main/res/drawable/ic_launcher_background.xml")

        assertTrue("background icon should not be decorative-heavy", icon.pathCount <= 3)
        assertEquals("#0D1016", icon.colors.first())
    }

    private fun vector(path: String): VectorSummary {
        val file = listOf(File(path), File("app/$path")).first { it.exists() }
        val document = DocumentBuilderFactory.newInstance()
            .newDocumentBuilder()
            .parse(file)
        val nodes = document.getElementsByTagName("path")
        val colors = (0 until nodes.length).mapNotNull { index ->
            (nodes.item(index) as Element).getAttribute("android:fillColor").takeIf { it.isNotBlank() }
        }
        return VectorSummary(pathCount = nodes.length, colors = colors)
    }

    private data class VectorSummary(
        val pathCount: Int,
        val colors: List<String>
    )
}
