package com.example.androidstats.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class SettingsScreenStringsTest {
    @Test
    fun productTitleOmitsAndroidPlatformName() {
        val english = strings("src/main/res/values/strings.xml")
        val chinese = strings("src/main/res/values-zh/strings.xml")

        assertEquals("Stats", english["app_name"])
        assertEquals("Stats is running", english["overlay_notification_title"])
        assertEquals("状态监控", chinese["app_name"])
        assertEquals("状态监控正在运行", chinese["overlay_notification_title"])
    }

    @Test
    fun labelsUseConcreteGpuDeviceNodeLanguage() {
        val english = strings("src/main/res/values/strings.xml")
        val chinese = strings("src/main/res/values-zh/strings.xml")

        assertEquals("GPU device nodes", english["advanced_mode"])
        assertEquals("GPU 设备节点", chinese["advanced_mode"])
    }

    @Test
    fun redesignedSettingsScreenStringsArePresent() {
        val english = strings("src/main/res/values/strings.xml")
        val chinese = strings("src/main/res/values-zh/strings.xml")

        listOf(
            "section_status",
            "capsule_preview",
            "metrics_enabled_count",
            "gpu_device_nodes_note"
        ).forEach { key ->
            assertTrue("English resource missing $key", english.containsKey(key))
            assertTrue("Chinese resource missing $key", chinese.containsKey(key))
        }
    }

    private fun strings(path: String): Map<String, String> {
        val file = listOf(File(path), File("app/$path")).first { it.exists() }
        val document = DocumentBuilderFactory.newInstance()
            .newDocumentBuilder()
            .parse(file)
        val nodes = document.getElementsByTagName("string")
        return (0 until nodes.length).associate { index ->
            val element = nodes.item(index) as Element
            element.getAttribute("name") to element.textContent
        }
    }
}
