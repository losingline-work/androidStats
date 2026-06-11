# Android Stats 悬浮窗实现计划

> **面向 AI 代理的工作者：** 必需子技能：使用 superpowers:subagent-driven-development（推荐）或 superpowers:executing-plans 逐任务实现此计划。步骤使用复选框（`- [ ]`）语法来跟踪进度。

**目标：** 构建一个 Android 12+ 的可拖动、可展开、可自定义指标的系统状态悬浮窗应用。

**架构：** 单一 Android app 模块，主界面用 Jetpack Compose，悬浮窗由前台服务通过 `WindowManager` 持有。指标采集、展示模型、设置存储和 overlay 生命周期分离，普通模式稳定可用，高级模式按能力探测增强并安静降级。

**技术栈：** Kotlin、Android Gradle Plugin 9.2.1、Gradle Wrapper 9.5.1、compileSdk 36、minSdk 31、Jetpack Compose BOM 2026.05.00、Material 3、Activity Compose 1.13.0、JUnit 4。

---

## 当前上下文

- 仓库路径：`/Users/chedanchechedan/Documents/codex/androidStats`
- 规格文档：`docs/superpowers/specs/2026-06-11-android-stats-overlay-design.md`
- 当前仓库只有规格文档，没有 Android 工程代码。
- 本机 Android SDK 位于 `/Users/chedanchechedan/Library/Android/sdk`，已安装 `platforms/android-36`。
- 本机没有全局 `gradle`，所以计划从 Gradle Wrapper 开始。

## 工具链依据

- AGP 9.2 支持 API level 37.0，最低 Gradle 9.4.1、最低 JDK 17；计划使用 AGP 9.2.1 和 Gradle 9.5.1。
- AGP 9.0 起内置 Kotlin 支持，不再应用 `org.jetbrains.kotlin.android`。
- Compose 使用 Kotlin 2.0+ 的 Compose Compiler Gradle plugin，计划使用 `org.jetbrains.kotlin.plugin.compose` 2.3.21。
- Compose BOM 使用 Android 官方文档当前推荐的 `2026.05.00`。
- Android 14+ 前台服务必须声明类型；本项目使用 `specialUse` 并声明 subtype，运行时通过 `ServiceCompat.startForeground()` 指定类型。

参考：

- https://developer.android.com/build/releases/agp-9-2-0-release-notes
- https://developer.android.com/build/migrate-to-built-in-kotlin
- https://developer.android.com/develop/ui/compose/setup-compose-dependencies-and-compiler
- https://docs.gradle.org/current/release-notes.html
- https://developer.android.com/about/versions/14/changes/fgs-types-required

## 文件结构

创建或修改以下文件：

- `.gitignore`：忽略 Gradle、Android 构建产物和本地 SDK 配置。
- `settings.gradle.kts`：配置插件仓库、依赖仓库和 `:app` 模块。
- `build.gradle.kts`：根工程插件和 Compose compiler classpath。
- `gradle.properties`：AndroidX、R8、Kotlin 和 AGP 9 built-in Kotlin 配置。
- `gradle/libs.versions.toml`：集中管理 AGP、Compose、AndroidX 和测试依赖版本。
- `gradle/wrapper/gradle-wrapper.properties`：由 wrapper 命令生成。
- `gradlew`、`gradlew.bat`、`gradle/wrapper/gradle-wrapper.jar`：由 wrapper 命令生成。
- `app/build.gradle.kts`：Android app 模块配置。
- `app/src/main/AndroidManifest.xml`：权限、Activity、前台服务和 specialUse FGS subtype。
- `app/src/main/res/values/strings.xml`：应用名、通知文本、权限文案。
- `app/src/main/res/values/themes.xml`：Compose Activity 基础主题。
- `app/src/main/java/com/example/androidstats/MainActivity.kt`：Compose 主入口和服务启动入口。
- `app/src/main/java/com/example/androidstats/model/MetricModels.kt`：指标类型、读数、快照和不可用原因。
- `app/src/main/java/com/example/androidstats/model/MetricFormatter.kt`：指标数值格式化。
- `app/src/main/java/com/example/androidstats/settings/AppSettings.kt`：用户配置模型。
- `app/src/main/java/com/example/androidstats/settings/SettingsCodec.kt`：配置字符串编码和解码。
- `app/src/main/java/com/example/androidstats/settings/SettingsStore.kt`：设置存储接口与 SharedPreferences 实现。
- `app/src/main/java/com/example/androidstats/metrics/MetricsRepository.kt`：读取所有启用指标并输出快照。
- `app/src/main/java/com/example/androidstats/metrics/MetricSources.kt`：采集源接口集合。
- `app/src/main/java/com/example/androidstats/metrics/cpu/ProcStatParser.kt`：`/proc/stat` 解析。
- `app/src/main/java/com/example/androidstats/metrics/cpu/CpuUsageCalculator.kt`：CPU 差值计算。
- `app/src/main/java/com/example/androidstats/metrics/cpu/ProcCpuMetricSource.kt`：普通模式 CPU 读取。
- `app/src/main/java/com/example/androidstats/metrics/platform/AndroidMetricSources.kt`：内存、电池、网络、存储平台读取。
- `app/src/main/java/com/example/androidstats/metrics/network/NetworkRateCalculator.kt`：网络速率差值计算。
- `app/src/main/java/com/example/androidstats/metrics/advanced/CommandRunner.kt`：高级模式命令执行边界。
- `app/src/main/java/com/example/androidstats/metrics/advanced/SysfsGpuProvider.kt`：Root/sysfs GPU 节点读取。
- `app/src/main/java/com/example/androidstats/overlay/StatsOverlayService.kt`：前台服务入口。
- `app/src/main/java/com/example/androidstats/overlay/OverlayWindowController.kt`：WindowManager 添加、更新、移除 overlay。
- `app/src/main/java/com/example/androidstats/overlay/OverlayViewFactory.kt`：程序化创建胶囊和展开面板 View。
- `app/src/main/java/com/example/androidstats/overlay/OverlayGestureController.kt`：点击、拖动、长按状态机。
- `app/src/main/java/com/example/androidstats/overlay/StatsNotificationFactory.kt`：前台服务通知和操作。
- `app/src/main/java/com/example/androidstats/ui/AppRoot.kt`：主控制台。
- `app/src/main/java/com/example/androidstats/ui/PermissionState.kt`：权限状态建模。
- `app/src/main/java/com/example/androidstats/ui/SettingsScreen.kt`：指标、刷新频率、高级模式和外观设置。
- `app/src/test/java/com/example/androidstats/model/MetricFormatterTest.kt`：格式化单元测试。
- `app/src/test/java/com/example/androidstats/settings/SettingsCodecTest.kt`：配置编码测试。
- `app/src/test/java/com/example/androidstats/metrics/cpu/ProcStatParserTest.kt`：CPU 行解析测试。
- `app/src/test/java/com/example/androidstats/metrics/cpu/CpuUsageCalculatorTest.kt`：CPU 使用率测试。
- `app/src/test/java/com/example/androidstats/metrics/network/NetworkRateCalculatorTest.kt`：网络速率测试。
- `app/src/test/java/com/example/androidstats/metrics/MetricsRepositoryTest.kt`：指标快照聚合测试。
- `app/src/test/java/com/example/androidstats/metrics/advanced/SysfsGpuProviderTest.kt`：GPU 节点解析和降级测试。
- `app/src/test/java/com/example/androidstats/overlay/OverlayGestureControllerTest.kt`：点击、拖动、长按状态测试。
- `app/src/androidTest/java/com/example/androidstats/ui/SettingsScreenTest.kt`：Compose 设置界面编译和基础语义测试。

## 任务 1：初始化 Android 工程和 Wrapper

**文件：**
- 创建：`.gitignore`
- 创建：`settings.gradle.kts`
- 创建：`build.gradle.kts`
- 创建：`gradle.properties`
- 创建：`gradle/libs.versions.toml`
- 创建：`app/build.gradle.kts`
- 创建：`app/src/main/AndroidManifest.xml`
- 创建：`app/src/main/res/values/strings.xml`
- 创建：`app/src/main/res/values/themes.xml`
- 创建：`app/src/main/java/com/example/androidstats/MainActivity.kt`
- 生成：`gradlew`
- 生成：`gradlew.bat`
- 生成：`gradle/wrapper/gradle-wrapper.jar`
- 生成：`gradle/wrapper/gradle-wrapper.properties`

- [ ] **步骤 1：确认工程尚未初始化**

运行：

```bash
test ! -f settings.gradle.kts && test ! -d app && echo "scaffold missing"
```

预期输出：

```text
scaffold missing
```

- [ ] **步骤 2：创建 Gradle 和 Android 基础文件**

`.gitignore` 内容：

```gitignore
.gradle/
build/
local.properties
*.iml
.idea/
.DS_Store
app/build/
captures/
```

`settings.gradle.kts` 内容：

```kotlin
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "AndroidStats"
include(":app")
```

`build.gradle.kts` 内容：

```kotlin
buildscript {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    dependencies {
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.3.21")
        classpath("org.jetbrains.kotlin.plugin.compose:org.jetbrains.kotlin.plugin.compose.gradle.plugin:2.3.21")
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.compose.compiler) apply false
}
```

`gradle.properties` 内容：

```properties
android.useAndroidX=true
android.nonTransitiveRClass=true
android.enableR8.fullMode=true
android.builtInKotlin=true
org.gradle.jvmargs=-Xmx4096m -Dfile.encoding=UTF-8
org.gradle.configuration-cache=true
```

`gradle/libs.versions.toml` 内容：

```toml
[versions]
agp = "9.2.1"
compose-bom = "2026.05.00"
compose-compiler = "2.3.21"
activity-compose = "1.13.0"
androidx-core = "1.17.0"
androidx-lifecycle = "2.10.0"
junit = "4.13.2"
androidx-test-ext = "1.3.0"
espresso = "3.7.0"

[libraries]
androidx-core-ktx = { group = "androidx.core", name = "core-ktx", version.ref = "androidx-core" }
androidx-activity-compose = { group = "androidx.activity", name = "activity-compose", version.ref = "activity-compose" }
androidx-lifecycle-runtime-ktx = { group = "androidx.lifecycle", name = "lifecycle-runtime-ktx", version.ref = "androidx-lifecycle" }
androidx-compose-bom = { group = "androidx.compose", name = "compose-bom", version.ref = "compose-bom" }
androidx-compose-ui = { group = "androidx.compose.ui", name = "ui" }
androidx-compose-ui-tooling = { group = "androidx.compose.ui", name = "ui-tooling" }
androidx-compose-ui-tooling-preview = { group = "androidx.compose.ui", name = "ui-tooling-preview" }
androidx-compose-ui-test-junit4 = { group = "androidx.compose.ui", name = "ui-test-junit4" }
androidx-compose-ui-test-manifest = { group = "androidx.compose.ui", name = "ui-test-manifest" }
androidx-compose-material3 = { group = "androidx.compose.material3", name = "material3" }
junit = { group = "junit", name = "junit", version.ref = "junit" }
androidx-test-ext-junit = { group = "androidx.test.ext", name = "junit", version.ref = "androidx-test-ext" }
androidx-test-espresso-core = { group = "androidx.test.espresso", name = "espresso-core", version.ref = "espresso" }

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
compose-compiler = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "compose-compiler" }
```

`app/build.gradle.kts` 内容：

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "com.example.androidstats"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.androidstats"
        minSdk = 31
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.espresso.core)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
}
```

`app/src/main/AndroidManifest.xml` 内容：

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <uses-permission android:name="android.permission.SYSTEM_ALERT_WINDOW" />
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_SPECIAL_USE" />

    <application
        android:allowBackup="true"
        android:label="@string/app_name"
        android:theme="@style/Theme.AndroidStats">

        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

`app/src/main/res/values/strings.xml` 内容：

```xml
<resources>
    <string name="app_name">Android Stats</string>
    <string name="overlay_service_name">Stats overlay</string>
</resources>
```

`app/src/main/res/values/themes.xml` 内容：

```xml
<resources>
    <style name="Theme.AndroidStats" parent="android:style/Theme.Material.Light.NoActionBar">
        <item name="android:windowNoTitle">true</item>
        <item name="android:windowActionBar">false</item>
        <item name="android:windowLightStatusBar">true</item>
    </style>
</resources>
```

`app/src/main/java/com/example/androidstats/MainActivity.kt` 内容：

```kotlin
package com.example.androidstats

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AndroidStatsApp()
        }
    }
}

@Composable
private fun AndroidStatsApp() {
    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "Android Stats",
                    modifier = Modifier.padding(24.dp)
                )
            }
        }
    }
}
```

- [ ] **步骤 3：生成 Gradle Wrapper 并写入本地 SDK 路径**

运行：

```bash
tmpdir="$(mktemp -d)"
curl -fL https://services.gradle.org/distributions/gradle-9.5.1-bin.zip -o "$tmpdir/gradle-9.5.1-bin.zip"
unzip -q "$tmpdir/gradle-9.5.1-bin.zip" -d "$tmpdir"
"$tmpdir/gradle-9.5.1/bin/gradle" wrapper --gradle-version=9.5.1 --distribution-type=bin
printf 'sdk.dir=/Users/chedanchechedan/Library/Android/sdk\n' > local.properties
rm -rf "$tmpdir"
```

预期：

```text
BUILD SUCCESSFUL
```

- [ ] **步骤 4：运行 debug 构建**

运行：

```bash
./gradlew :app:assembleDebug
```

预期：

```text
BUILD SUCCESSFUL
```

- [ ] **步骤 5：Commit**

```bash
git add .gitignore settings.gradle.kts build.gradle.kts gradle.properties gradle app
git commit -m "chore: scaffold android app"
```

## 任务 2：建立指标模型和格式化器

**文件：**
- 创建：`app/src/test/java/com/example/androidstats/model/MetricFormatterTest.kt`
- 创建：`app/src/main/java/com/example/androidstats/model/MetricModels.kt`
- 创建：`app/src/main/java/com/example/androidstats/model/MetricFormatter.kt`

- [ ] **步骤 1：编写失败的格式化测试**

`app/src/test/java/com/example/androidstats/model/MetricFormatterTest.kt` 内容：

```kotlin
package com.example.androidstats.model

import org.junit.Assert.assertEquals
import org.junit.Test

class MetricFormatterTest {
    @Test
    fun formatsPercentBytesTemperatureAndSpeed() {
        assertEquals("42%", MetricFormatter.format(MetricType.CPU, MetricReading.Available(42.4, "%")))
        assertEquals("1.5 GB", MetricFormatter.format(MetricType.MEMORY, MetricReading.Available(1_610_612_736.0, "bytes")))
        assertEquals("36.5 C", MetricFormatter.format(MetricType.BATTERY_TEMP, MetricReading.Available(36.5, "celsius")))
        assertEquals("128 KB/s", MetricFormatter.format(MetricType.NETWORK_DOWN, MetricReading.Available(131_072.0, "bytes_per_second")))
    }

    @Test
    fun formatsUnavailableReason() {
        val reading = MetricReading.Unavailable(UnavailableReason.PermissionMissing)

        assertEquals("Unavailable: permission missing", MetricFormatter.format(MetricType.GPU, reading))
    }
}
```

- [ ] **步骤 2：运行测试验证失败**

运行：

```bash
./gradlew :app:testDebugUnitTest --tests "com.example.androidstats.model.MetricFormatterTest"
```

预期：FAIL，报错包含 `Unresolved reference 'MetricFormatter'`。

- [ ] **步骤 3：实现模型和格式化器**

`app/src/main/java/com/example/androidstats/model/MetricModels.kt` 内容：

```kotlin
package com.example.androidstats.model

enum class MetricType(val label: String) {
    CPU("CPU"),
    MEMORY("Memory"),
    BATTERY_TEMP("Battery"),
    NETWORK_DOWN("Down"),
    NETWORK_UP("Up"),
    STORAGE("Storage"),
    GPU("GPU")
}

enum class MetricSourceKind {
    Normal,
    Root,
    ShellBridge,
    DeviceNode
}

sealed interface UnavailableReason {
    data object PermissionMissing : UnavailableReason
    data object NotSupported : UnavailableReason
    data object SourceMissing : UnavailableReason
    data class ReadFailed(val message: String) : UnavailableReason
}

sealed interface MetricReading {
    data class Available(
        val value: Double,
        val unit: String,
        val source: MetricSourceKind = MetricSourceKind.Normal
    ) : MetricReading

    data class Unavailable(
        val reason: UnavailableReason
    ) : MetricReading
}

data class MetricSnapshot(
    val readings: Map<MetricType, MetricReading>,
    val sampledAtMillis: Long
)
```

`app/src/main/java/com/example/androidstats/model/MetricFormatter.kt` 内容：

```kotlin
package com.example.androidstats.model

import java.util.Locale
import kotlin.math.roundToLong

object MetricFormatter {
    fun format(type: MetricType, reading: MetricReading): String {
        return when (reading) {
            is MetricReading.Available -> formatAvailable(type, reading)
            is MetricReading.Unavailable -> "Unavailable: ${formatReason(reading.reason)}"
        }
    }

    private fun formatAvailable(type: MetricType, reading: MetricReading.Available): String {
        return when (reading.unit) {
            "%" -> "${reading.value.roundToLong()}%"
            "bytes" -> formatBytes(reading.value)
            "celsius" -> String.format(Locale.US, "%.1f C", reading.value)
            "bytes_per_second" -> "${formatBytes(reading.value)}/s"
            else -> "${reading.value} ${reading.unit}"
        }
    }

    private fun formatBytes(bytes: Double): String {
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format(Locale.US, "%.1f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
            bytes >= kb -> "${(bytes / kb).roundToLong()} KB"
            else -> "${bytes.roundToLong()} B"
        }
    }

    private fun formatReason(reason: UnavailableReason): String {
        return when (reason) {
            UnavailableReason.PermissionMissing -> "permission missing"
            UnavailableReason.NotSupported -> "not supported"
            UnavailableReason.SourceMissing -> "source missing"
            is UnavailableReason.ReadFailed -> "read failed: ${reason.message}"
        }
    }
}
```

- [ ] **步骤 4：运行测试验证通过**

运行：

```bash
./gradlew :app:testDebugUnitTest --tests "com.example.androidstats.model.MetricFormatterTest"
```

预期：

```text
BUILD SUCCESSFUL
```

- [ ] **步骤 5：Commit**

```bash
git add app/src/main/java/com/example/androidstats/model app/src/test/java/com/example/androidstats/model
git commit -m "feat: add metric models and formatter"
```

## 任务 3：实现 CPU 普通模式采集

**文件：**
- 创建：`app/src/test/java/com/example/androidstats/metrics/cpu/ProcStatParserTest.kt`
- 创建：`app/src/test/java/com/example/androidstats/metrics/cpu/CpuUsageCalculatorTest.kt`
- 创建：`app/src/main/java/com/example/androidstats/metrics/cpu/ProcStatParser.kt`
- 创建：`app/src/main/java/com/example/androidstats/metrics/cpu/CpuUsageCalculator.kt`
- 创建：`app/src/main/java/com/example/androidstats/metrics/cpu/ProcCpuMetricSource.kt`

- [ ] **步骤 1：编写失败的 CPU 解析和计算测试**

`app/src/test/java/com/example/androidstats/metrics/cpu/ProcStatParserTest.kt` 内容：

```kotlin
package com.example.androidstats.metrics.cpu

import org.junit.Assert.assertEquals
import org.junit.Test

class ProcStatParserTest {
    @Test
    fun parsesAggregateCpuLine() {
        val sample = "cpu  100 20 30 850 5 0 10 0 0 0"

        val stat = ProcStatParser.parseAggregate(sample)

        assertEquals(100L, stat.user)
        assertEquals(20L, stat.nice)
        assertEquals(30L, stat.system)
        assertEquals(850L, stat.idle)
        assertEquals(5L, stat.iowait)
        assertEquals(10L, stat.softIrq)
    }
}
```

`app/src/test/java/com/example/androidstats/metrics/cpu/CpuUsageCalculatorTest.kt` 内容：

```kotlin
package com.example.androidstats.metrics.cpu

import org.junit.Assert.assertEquals
import org.junit.Test

class CpuUsageCalculatorTest {
    @Test
    fun calculatesBusyPercentFromTwoSamples() {
        val previous = CpuStat(user = 100, nice = 0, system = 50, idle = 850, iowait = 0, irq = 0, softIrq = 0, steal = 0)
        val current = CpuStat(user = 150, nice = 0, system = 70, idle = 930, iowait = 0, irq = 0, softIrq = 0, steal = 0)

        val usage = CpuUsageCalculator.calculatePercent(previous, current)

        assertEquals(46.15, usage, 0.01)
    }
}
```

- [ ] **步骤 2：运行测试验证失败**

运行：

```bash
./gradlew :app:testDebugUnitTest --tests "com.example.androidstats.metrics.cpu.*"
```

预期：FAIL，报错包含 `Unresolved reference 'ProcStatParser'`。

- [ ] **步骤 3：实现 CPU 解析、计算和读取源**

`app/src/main/java/com/example/androidstats/metrics/cpu/ProcStatParser.kt` 内容：

```kotlin
package com.example.androidstats.metrics.cpu

data class CpuStat(
    val user: Long,
    val nice: Long,
    val system: Long,
    val idle: Long,
    val iowait: Long,
    val irq: Long,
    val softIrq: Long,
    val steal: Long
) {
    val idleTotal: Long = idle + iowait
    val total: Long = user + nice + system + idle + iowait + irq + softIrq + steal
}

object ProcStatParser {
    fun parseAggregate(line: String): CpuStat {
        val parts = line.trim().split(Regex("\\s+"))
        require(parts.size >= 8) { "Invalid /proc/stat cpu line: $line" }
        require(parts[0] == "cpu") { "Expected aggregate cpu line: $line" }
        return CpuStat(
            user = parts[1].toLong(),
            nice = parts[2].toLong(),
            system = parts[3].toLong(),
            idle = parts[4].toLong(),
            iowait = parts.getOrNull(5)?.toLong() ?: 0L,
            irq = parts.getOrNull(6)?.toLong() ?: 0L,
            softIrq = parts.getOrNull(7)?.toLong() ?: 0L,
            steal = parts.getOrNull(8)?.toLong() ?: 0L
        )
    }
}
```

`app/src/main/java/com/example/androidstats/metrics/cpu/CpuUsageCalculator.kt` 内容：

```kotlin
package com.example.androidstats.metrics.cpu

object CpuUsageCalculator {
    fun calculatePercent(previous: CpuStat, current: CpuStat): Double {
        val totalDelta = current.total - previous.total
        val idleDelta = current.idleTotal - previous.idleTotal
        if (totalDelta <= 0L) return 0.0
        val busyDelta = totalDelta - idleDelta
        return busyDelta.toDouble() * 100.0 / totalDelta.toDouble()
    }
}
```

`app/src/main/java/com/example/androidstats/metrics/cpu/ProcCpuMetricSource.kt` 内容：

```kotlin
package com.example.androidstats.metrics.cpu

import com.example.androidstats.model.MetricReading
import com.example.androidstats.model.UnavailableReason
import java.io.File

class ProcCpuMetricSource(
    private val procStat: File = File("/proc/stat")
) {
    private var previous: CpuStat? = null

    fun readCpuPercent(): MetricReading {
        return runCatching {
            val line = procStat.useLines { lines ->
                lines.first { it.startsWith("cpu ") }
            }
            val current = ProcStatParser.parseAggregate(line)
            val old = previous
            previous = current
            if (old == null) {
                MetricReading.Unavailable(UnavailableReason.SourceMissing)
            } else {
                MetricReading.Available(CpuUsageCalculator.calculatePercent(old, current), "%")
            }
        }.getOrElse { error ->
            MetricReading.Unavailable(UnavailableReason.ReadFailed(error.message ?: "cpu read failed"))
        }
    }
}
```

- [ ] **步骤 4：运行 CPU 测试验证通过**

运行：

```bash
./gradlew :app:testDebugUnitTest --tests "com.example.androidstats.metrics.cpu.*"
```

预期：

```text
BUILD SUCCESSFUL
```

- [ ] **步骤 5：Commit**

```bash
git add app/src/main/java/com/example/androidstats/metrics/cpu app/src/test/java/com/example/androidstats/metrics/cpu
git commit -m "feat: add cpu metric source"
```

## 任务 4：实现网络速率和 Android 平台普通指标源

**文件：**
- 创建：`app/src/test/java/com/example/androidstats/metrics/network/NetworkRateCalculatorTest.kt`
- 创建：`app/src/main/java/com/example/androidstats/metrics/network/NetworkRateCalculator.kt`
- 创建：`app/src/main/java/com/example/androidstats/metrics/MetricSources.kt`
- 创建：`app/src/main/java/com/example/androidstats/metrics/platform/AndroidMetricSources.kt`

- [ ] **步骤 1：编写失败的网络速率测试**

`app/src/test/java/com/example/androidstats/metrics/network/NetworkRateCalculatorTest.kt` 内容：

```kotlin
package com.example.androidstats.metrics.network

import org.junit.Assert.assertEquals
import org.junit.Test

class NetworkRateCalculatorTest {
    @Test
    fun calculatesBytesPerSecond() {
        val previous = NetworkSample(rxBytes = 1_000, txBytes = 2_000, sampledAtMillis = 1_000)
        val current = NetworkSample(rxBytes = 3_048, txBytes = 3_024, sampledAtMillis = 2_000)

        val rate = NetworkRateCalculator.calculate(previous, current)

        assertEquals(2048.0, rate.rxBytesPerSecond, 0.01)
        assertEquals(1024.0, rate.txBytesPerSecond, 0.01)
    }
}
```

- [ ] **步骤 2：运行测试验证失败**

运行：

```bash
./gradlew :app:testDebugUnitTest --tests "com.example.androidstats.metrics.network.NetworkRateCalculatorTest"
```

预期：FAIL，报错包含 `Unresolved reference 'NetworkRateCalculator'`。

- [ ] **步骤 3：实现网络计算和平台指标接口**

`app/src/main/java/com/example/androidstats/metrics/network/NetworkRateCalculator.kt` 内容：

```kotlin
package com.example.androidstats.metrics.network

data class NetworkSample(
    val rxBytes: Long,
    val txBytes: Long,
    val sampledAtMillis: Long
)

data class NetworkRate(
    val rxBytesPerSecond: Double,
    val txBytesPerSecond: Double
)

object NetworkRateCalculator {
    fun calculate(previous: NetworkSample, current: NetworkSample): NetworkRate {
        val elapsedMillis = current.sampledAtMillis - previous.sampledAtMillis
        if (elapsedMillis <= 0L) return NetworkRate(0.0, 0.0)
        val elapsedSeconds = elapsedMillis / 1000.0
        val rxDelta = (current.rxBytes - previous.rxBytes).coerceAtLeast(0L)
        val txDelta = (current.txBytes - previous.txBytes).coerceAtLeast(0L)
        return NetworkRate(
            rxBytesPerSecond = rxDelta / elapsedSeconds,
            txBytesPerSecond = txDelta / elapsedSeconds
        )
    }
}
```

`app/src/main/java/com/example/androidstats/metrics/MetricSources.kt` 内容：

```kotlin
package com.example.androidstats.metrics

import com.example.androidstats.model.MetricReading

interface CpuMetricSource {
    fun readCpuPercent(): MetricReading
}

interface MemoryMetricSource {
    fun readUsedMemoryBytes(): MetricReading
}

interface BatteryMetricSource {
    fun readBatteryTemperatureCelsius(): MetricReading
}

interface NetworkMetricSource {
    fun readDownBytesPerSecond(): MetricReading
    fun readUpBytesPerSecond(): MetricReading
}

interface StorageMetricSource {
    fun readUsedStorageBytes(): MetricReading
}

interface GpuMetricSource {
    fun readGpuUsagePercent(): MetricReading
}

data class MetricSources(
    val cpu: CpuMetricSource,
    val memory: MemoryMetricSource,
    val battery: BatteryMetricSource,
    val network: NetworkMetricSource,
    val storage: StorageMetricSource,
    val gpu: GpuMetricSource
)
```

`app/src/main/java/com/example/androidstats/metrics/platform/AndroidMetricSources.kt` 内容：

```kotlin
package com.example.androidstats.metrics.platform

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.TrafficStats
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import com.example.androidstats.metrics.BatteryMetricSource
import com.example.androidstats.metrics.MemoryMetricSource
import com.example.androidstats.metrics.NetworkMetricSource
import com.example.androidstats.metrics.StorageMetricSource
import com.example.androidstats.metrics.network.NetworkRateCalculator
import com.example.androidstats.metrics.network.NetworkSample
import com.example.androidstats.model.MetricReading
import com.example.androidstats.model.UnavailableReason

class AndroidMemoryMetricSource(
    private val context: Context
) : MemoryMetricSource {
    override fun readUsedMemoryBytes(): MetricReading {
        val manager = context.getSystemService(ActivityManager::class.java)
            ?: return MetricReading.Unavailable(UnavailableReason.SourceMissing)
        val info = ActivityManager.MemoryInfo()
        manager.getMemoryInfo(info)
        return MetricReading.Available((info.totalMem - info.availMem).toDouble(), "bytes")
    }
}

class AndroidBatteryMetricSource(
    private val context: Context
) : BatteryMetricSource {
    override fun readBatteryTemperatureCelsius(): MetricReading {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            ?: return MetricReading.Unavailable(UnavailableReason.SourceMissing)
        val tenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
        if (tenths == Int.MIN_VALUE) {
            return MetricReading.Unavailable(UnavailableReason.SourceMissing)
        }
        return MetricReading.Available(tenths / 10.0, "celsius")
    }
}

class AndroidNetworkMetricSource(
    private val clockMillis: () -> Long = { System.currentTimeMillis() }
) : NetworkMetricSource {
    private var previous: NetworkSample? = null
    private var lastRate = com.example.androidstats.metrics.network.NetworkRate(0.0, 0.0)

    override fun readDownBytesPerSecond(): MetricReading {
        update()
        return MetricReading.Available(lastRate.rxBytesPerSecond, "bytes_per_second")
    }

    override fun readUpBytesPerSecond(): MetricReading {
        update()
        return MetricReading.Available(lastRate.txBytesPerSecond, "bytes_per_second")
    }

    private fun update() {
        val current = NetworkSample(
            rxBytes = TrafficStats.getTotalRxBytes().coerceAtLeast(0L),
            txBytes = TrafficStats.getTotalTxBytes().coerceAtLeast(0L),
            sampledAtMillis = clockMillis()
        )
        val old = previous
        previous = current
        if (old != null) {
            lastRate = NetworkRateCalculator.calculate(old, current)
        }
    }
}

class AndroidStorageMetricSource : StorageMetricSource {
    override fun readUsedStorageBytes(): MetricReading {
        val stat = StatFs(Environment.getDataDirectory().absolutePath)
        val total = stat.blockCountLong * stat.blockSizeLong
        val available = stat.availableBlocksLong * stat.blockSizeLong
        return MetricReading.Available((total - available).toDouble(), "bytes")
    }
}
```

- [ ] **步骤 4：运行测试和编译**

运行：

```bash
./gradlew :app:testDebugUnitTest --tests "com.example.androidstats.metrics.network.NetworkRateCalculatorTest" :app:assembleDebug
```

预期：

```text
BUILD SUCCESSFUL
```

- [ ] **步骤 5：Commit**

```bash
git add app/src/main/java/com/example/androidstats/metrics app/src/test/java/com/example/androidstats/metrics
git commit -m "feat: add normal platform metric sources"
```

## 任务 5：实现用户设置模型和持久化

**文件：**
- 创建：`app/src/test/java/com/example/androidstats/settings/SettingsCodecTest.kt`
- 创建：`app/src/main/java/com/example/androidstats/settings/AppSettings.kt`
- 创建：`app/src/main/java/com/example/androidstats/settings/SettingsCodec.kt`
- 创建：`app/src/main/java/com/example/androidstats/settings/SettingsStore.kt`

- [ ] **步骤 1：编写失败的设置编码测试**

`app/src/test/java/com/example/androidstats/settings/SettingsCodecTest.kt` 内容：

```kotlin
package com.example.androidstats.settings

import com.example.androidstats.model.MetricType
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsCodecTest {
    @Test
    fun roundTripsSettings() {
        val settings = AppSettings(
            enabledMetrics = listOf(MetricType.CPU, MetricType.MEMORY, MetricType.NETWORK_DOWN),
            capsuleMetrics = listOf(MetricType.CPU, MetricType.MEMORY),
            refreshMillis = 2_000L,
            overlayX = 24,
            overlayY = 48,
            advancedModeEnabled = true,
            opacityPercent = 82
        )

        val encoded = SettingsCodec.encode(settings)
        val decoded = SettingsCodec.decode(encoded)

        assertEquals(settings, decoded)
    }
}
```

- [ ] **步骤 2：运行测试验证失败**

运行：

```bash
./gradlew :app:testDebugUnitTest --tests "com.example.androidstats.settings.SettingsCodecTest"
```

预期：FAIL，报错包含 `Unresolved reference 'AppSettings'`。

- [ ] **步骤 3：实现设置模型、编码和存储**

`app/src/main/java/com/example/androidstats/settings/AppSettings.kt` 内容：

```kotlin
package com.example.androidstats.settings

import com.example.androidstats.model.MetricType

data class AppSettings(
    val enabledMetrics: List<MetricType> = listOf(
        MetricType.CPU,
        MetricType.MEMORY,
        MetricType.BATTERY_TEMP,
        MetricType.NETWORK_DOWN,
        MetricType.NETWORK_UP
    ),
    val capsuleMetrics: List<MetricType> = listOf(
        MetricType.CPU,
        MetricType.MEMORY,
        MetricType.BATTERY_TEMP
    ),
    val refreshMillis: Long = 1_000L,
    val overlayX: Int = 32,
    val overlayY: Int = 160,
    val advancedModeEnabled: Boolean = false,
    val opacityPercent: Int = 92
)
```

`app/src/main/java/com/example/androidstats/settings/SettingsCodec.kt` 内容：

```kotlin
package com.example.androidstats.settings

import com.example.androidstats.model.MetricType

object SettingsCodec {
    fun encode(settings: AppSettings): String {
        return listOf(
            settings.enabledMetrics.joinToString(",") { it.name },
            settings.capsuleMetrics.joinToString(",") { it.name },
            settings.refreshMillis.toString(),
            settings.overlayX.toString(),
            settings.overlayY.toString(),
            settings.advancedModeEnabled.toString(),
            settings.opacityPercent.toString()
        ).joinToString("|")
    }

    fun decode(raw: String): AppSettings {
        val parts = raw.split("|")
        require(parts.size == 7) { "Invalid settings payload" }
        return AppSettings(
            enabledMetrics = decodeMetrics(parts[0]),
            capsuleMetrics = decodeMetrics(parts[1]),
            refreshMillis = parts[2].toLong(),
            overlayX = parts[3].toInt(),
            overlayY = parts[4].toInt(),
            advancedModeEnabled = parts[5].toBooleanStrict(),
            opacityPercent = parts[6].toInt()
        )
    }

    private fun decodeMetrics(raw: String): List<MetricType> {
        if (raw.isBlank()) return emptyList()
        return raw.split(",").map { MetricType.valueOf(it) }
    }
}
```

`app/src/main/java/com/example/androidstats/settings/SettingsStore.kt` 内容：

```kotlin
package com.example.androidstats.settings

import android.content.Context

interface SettingsStore {
    fun load(): AppSettings
    fun save(settings: AppSettings)
}

class SharedPreferencesSettingsStore(
    context: Context
) : SettingsStore {
    private val preferences = context.getSharedPreferences("android_stats_settings", Context.MODE_PRIVATE)

    override fun load(): AppSettings {
        val raw = preferences.getString(KEY_SETTINGS, null) ?: return AppSettings()
        return runCatching { SettingsCodec.decode(raw) }.getOrDefault(AppSettings())
    }

    override fun save(settings: AppSettings) {
        preferences.edit().putString(KEY_SETTINGS, SettingsCodec.encode(settings)).apply()
    }

    private companion object {
        const val KEY_SETTINGS = "settings"
    }
}
```

- [ ] **步骤 4：运行测试验证通过**

运行：

```bash
./gradlew :app:testDebugUnitTest --tests "com.example.androidstats.settings.SettingsCodecTest"
```

预期：

```text
BUILD SUCCESSFUL
```

- [ ] **步骤 5：Commit**

```bash
git add app/src/main/java/com/example/androidstats/settings app/src/test/java/com/example/androidstats/settings
git commit -m "feat: persist overlay settings"
```

## 任务 6：实现 MetricsRepository 聚合层

**文件：**
- 创建：`app/src/test/java/com/example/androidstats/metrics/MetricsRepositoryTest.kt`
- 创建：`app/src/main/java/com/example/androidstats/metrics/MetricsRepository.kt`

- [ ] **步骤 1：编写失败的聚合测试**

`app/src/test/java/com/example/androidstats/metrics/MetricsRepositoryTest.kt` 内容：

```kotlin
package com.example.androidstats.metrics

import com.example.androidstats.model.MetricReading
import com.example.androidstats.model.MetricType
import com.example.androidstats.settings.AppSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class MetricsRepositoryTest {
    @Test
    fun onlyReadsEnabledMetrics() {
        val repository = MetricsRepository(
            sources = fakeSources(),
            clockMillis = { 1234L }
        )

        val snapshot = repository.snapshot(
            AppSettings(enabledMetrics = listOf(MetricType.CPU, MetricType.MEMORY))
        )

        assertEquals(1234L, snapshot.sampledAtMillis)
        assertEquals(MetricReading.Available(25.0, "%"), snapshot.readings[MetricType.CPU])
        assertEquals(MetricReading.Available(512.0, "bytes"), snapshot.readings[MetricType.MEMORY])
        assertFalse(snapshot.readings.containsKey(MetricType.GPU))
    }

    private fun fakeSources(): MetricSources {
        return MetricSources(
            cpu = object : CpuMetricSource {
                override fun readCpuPercent() = MetricReading.Available(25.0, "%")
            },
            memory = object : MemoryMetricSource {
                override fun readUsedMemoryBytes() = MetricReading.Available(512.0, "bytes")
            },
            battery = object : BatteryMetricSource {
                override fun readBatteryTemperatureCelsius() = MetricReading.Available(36.0, "celsius")
            },
            network = object : NetworkMetricSource {
                override fun readDownBytesPerSecond() = MetricReading.Available(1.0, "bytes_per_second")
                override fun readUpBytesPerSecond() = MetricReading.Available(2.0, "bytes_per_second")
            },
            storage = object : StorageMetricSource {
                override fun readUsedStorageBytes() = MetricReading.Available(3.0, "bytes")
            },
            gpu = object : GpuMetricSource {
                override fun readGpuUsagePercent() = MetricReading.Available(4.0, "%")
            }
        )
    }
}
```

- [ ] **步骤 2：运行测试验证失败**

运行：

```bash
./gradlew :app:testDebugUnitTest --tests "com.example.androidstats.metrics.MetricsRepositoryTest"
```

预期：FAIL，报错包含 `Unresolved reference 'MetricsRepository'`。

- [ ] **步骤 3：实现 Repository**

`app/src/main/java/com/example/androidstats/metrics/MetricsRepository.kt` 内容：

```kotlin
package com.example.androidstats.metrics

import com.example.androidstats.model.MetricReading
import com.example.androidstats.model.MetricSnapshot
import com.example.androidstats.model.MetricType
import com.example.androidstats.settings.AppSettings

class MetricsRepository(
    private val sources: MetricSources,
    private val clockMillis: () -> Long = { System.currentTimeMillis() }
) {
    fun snapshot(settings: AppSettings): MetricSnapshot {
        val readings = linkedMapOf<MetricType, MetricReading>()
        settings.enabledMetrics.forEach { type ->
            readings[type] = read(type)
        }
        return MetricSnapshot(
            readings = readings,
            sampledAtMillis = clockMillis()
        )
    }

    private fun read(type: MetricType): MetricReading {
        return when (type) {
            MetricType.CPU -> sources.cpu.readCpuPercent()
            MetricType.MEMORY -> sources.memory.readUsedMemoryBytes()
            MetricType.BATTERY_TEMP -> sources.battery.readBatteryTemperatureCelsius()
            MetricType.NETWORK_DOWN -> sources.network.readDownBytesPerSecond()
            MetricType.NETWORK_UP -> sources.network.readUpBytesPerSecond()
            MetricType.STORAGE -> sources.storage.readUsedStorageBytes()
            MetricType.GPU -> sources.gpu.readGpuUsagePercent()
        }
    }
}
```

- [ ] **步骤 4：运行聚合测试**

运行：

```bash
./gradlew :app:testDebugUnitTest --tests "com.example.androidstats.metrics.MetricsRepositoryTest"
```

预期：

```text
BUILD SUCCESSFUL
```

- [ ] **步骤 5：Commit**

```bash
git add app/src/main/java/com/example/androidstats/metrics/MetricsRepository.kt app/src/test/java/com/example/androidstats/metrics/MetricsRepositoryTest.kt
git commit -m "feat: aggregate metric snapshots"
```

## 任务 7：实现主界面、权限状态和设置界面

**文件：**
- 创建：`app/src/main/java/com/example/androidstats/ui/PermissionState.kt`
- 创建：`app/src/main/java/com/example/androidstats/ui/AppRoot.kt`
- 创建：`app/src/main/java/com/example/androidstats/ui/SettingsScreen.kt`
- 创建：`app/src/androidTest/java/com/example/androidstats/ui/SettingsScreenTest.kt`
- 修改：`app/src/main/java/com/example/androidstats/MainActivity.kt`

- [ ] **步骤 1：编写 Compose 设置界面测试**

`app/src/androidTest/java/com/example/androidstats/ui/SettingsScreenTest.kt` 内容：

```kotlin
package com.example.androidstats.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.example.androidstats.settings.AppSettings
import org.junit.Rule
import org.junit.Test

class SettingsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun showsSettingsSections() {
        composeRule.setContent {
            SettingsScreen(
                settings = AppSettings(),
                onSettingsChanged = {},
                onStartOverlay = {},
                onStopOverlay = {},
                permissionState = PermissionState(
                    canDrawOverlays = false,
                    canPostNotifications = false,
                    ignoringBatteryOptimizations = false
                ),
                onOpenOverlayPermission = {},
                onRequestNotificationPermission = {},
                onOpenBatterySettings = {}
            )
        }

        composeRule.onNodeWithText("Android Stats").assertIsDisplayed()
        composeRule.onNodeWithText("Overlay").assertIsDisplayed()
        composeRule.onNodeWithText("Metrics").assertIsDisplayed()
        composeRule.onNodeWithText("Refresh").assertIsDisplayed()
    }
}
```

- [ ] **步骤 2：运行 Android 测试编译验证失败**

运行：

```bash
./gradlew :app:compileDebugAndroidTestKotlin
```

预期：FAIL，报错包含 `Unresolved reference 'SettingsScreen'`。

- [ ] **步骤 3：实现 UI 文件**

`app/src/main/java/com/example/androidstats/ui/PermissionState.kt` 内容：

```kotlin
package com.example.androidstats.ui

data class PermissionState(
    val canDrawOverlays: Boolean,
    val canPostNotifications: Boolean,
    val ignoringBatteryOptimizations: Boolean
)
```

`app/src/main/java/com/example/androidstats/ui/AppRoot.kt` 内容：

```kotlin
package com.example.androidstats.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import com.example.androidstats.settings.AppSettings

@Composable
fun AppRoot(
    settings: AppSettings,
    permissionState: PermissionState,
    onSettingsChanged: (AppSettings) -> Unit,
    onStartOverlay: () -> Unit,
    onStopOverlay: () -> Unit,
    onOpenOverlayPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenBatterySettings: () -> Unit
) {
    MaterialTheme {
        Surface {
            SettingsScreen(
                settings = settings,
                permissionState = permissionState,
                onSettingsChanged = onSettingsChanged,
                onStartOverlay = onStartOverlay,
                onStopOverlay = onStopOverlay,
                onOpenOverlayPermission = onOpenOverlayPermission,
                onRequestNotificationPermission = onRequestNotificationPermission,
                onOpenBatterySettings = onOpenBatterySettings
            )
        }
    }
}
```

`app/src/main/java/com/example/androidstats/ui/SettingsScreen.kt` 内容：

```kotlin
package com.example.androidstats.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.androidstats.model.MetricType
import com.example.androidstats.settings.AppSettings

@Composable
fun SettingsScreen(
    settings: AppSettings,
    permissionState: PermissionState,
    onSettingsChanged: (AppSettings) -> Unit,
    onStartOverlay: () -> Unit,
    onStopOverlay: () -> Unit,
    onOpenOverlayPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenBatterySettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text("Android Stats", style = MaterialTheme.typography.headlineMedium)

        SectionTitle("Overlay")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onStartOverlay, enabled = permissionState.canDrawOverlays) {
                Text("Start")
            }
            OutlinedButton(onClick = onStopOverlay) {
                Text("Stop")
            }
        }
        PermissionRow("Draw over apps", permissionState.canDrawOverlays, onOpenOverlayPermission)
        PermissionRow("Notifications", permissionState.canPostNotifications, onRequestNotificationPermission)
        PermissionRow("Battery unrestricted", permissionState.ignoringBatteryOptimizations, onOpenBatterySettings)

        SectionTitle("Metrics")
        MetricType.entries.forEach { type ->
            val checked = type in settings.enabledMetrics
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = { enabled ->
                        val next = if (enabled) {
                            settings.enabledMetrics + type
                        } else {
                            settings.enabledMetrics - type
                        }
                        onSettingsChanged(settings.copy(enabledMetrics = next.distinct()))
                    }
                )
                Text(type.label)
            }
        }

        SectionTitle("Refresh")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(500L, 1_000L, 2_000L, 5_000L).forEach { millis ->
                FilterChip(
                    selected = settings.refreshMillis == millis,
                    onClick = { onSettingsChanged(settings.copy(refreshMillis = millis)) },
                    label = { Text("${millis / 1000.0}s") }
                )
            }
        }

        SectionTitle("Advanced")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Advanced mode", modifier = Modifier.weight(1f))
            Switch(
                checked = settings.advancedModeEnabled,
                onCheckedChange = { onSettingsChanged(settings.copy(advancedModeEnabled = it)) }
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun PermissionRow(label: String, granted: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("$label: ${if (granted) "OK" else "Missing"}")
        OutlinedButton(onClick = onClick, enabled = !granted) {
            Text("Open")
        }
    }
}
```

`app/src/main/java/com/example/androidstats/MainActivity.kt` 内容：

```kotlin
package com.example.androidstats

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.example.androidstats.settings.AppSettings
import com.example.androidstats.settings.SharedPreferencesSettingsStore
import com.example.androidstats.ui.AppRoot
import com.example.androidstats.ui.PermissionState

class MainActivity : ComponentActivity() {
    private lateinit var store: SharedPreferencesSettingsStore
    private var currentSettings = AppSettings()

    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { recreate() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = SharedPreferencesSettingsStore(this)
        currentSettings = store.load()
        render()
    }

    private fun render() {
        setContent {
            AppRoot(
                settings = currentSettings,
                permissionState = readPermissionState(),
                onSettingsChanged = { settings ->
                    currentSettings = settings
                    store.save(settings)
                    render()
                },
                onStartOverlay = { startOverlayService() },
                onStopOverlay = { stopOverlayService() },
                onOpenOverlayPermission = { openOverlayPermission() },
                onRequestNotificationPermission = { requestNotificationPermission() },
                onOpenBatterySettings = { openBatterySettings() }
            )
        }
    }

    private fun readPermissionState(): PermissionState {
        val power = getSystemService(PowerManager::class.java)
        val canPostNotifications = Build.VERSION.SDK_INT < 33 ||
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED
        return PermissionState(
            canDrawOverlays = Settings.canDrawOverlays(this),
            canPostNotifications = canPostNotifications,
            ignoringBatteryOptimizations = power?.isIgnoringBatteryOptimizations(packageName) == true
        )
    }

    private fun startOverlayService() {
        val intent = Intent(this, Class.forName("com.example.androidstats.overlay.StatsOverlayService"))
        ContextCompat.startForegroundService(this, intent)
    }

    private fun stopOverlayService() {
        val intent = Intent(this, Class.forName("com.example.androidstats.overlay.StatsOverlayService"))
        stopService(intent)
    }

    private fun openOverlayPermission() {
        startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun openBatterySettings() {
        startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
    }
}
```

- [ ] **步骤 4：运行测试编译和 debug 构建**

运行：

```bash
./gradlew :app:compileDebugAndroidTestKotlin :app:assembleDebug
```

预期：

```text
BUILD SUCCESSFUL
```

- [ ] **步骤 5：Commit**

```bash
git add app/src/main/java/com/example/androidstats/MainActivity.kt app/src/main/java/com/example/androidstats/ui app/src/androidTest/java/com/example/androidstats/ui
git commit -m "feat: add settings control screen"
```

## 任务 8：实现 overlay 手势状态和 WindowManager 控制

**文件：**
- 创建：`app/src/test/java/com/example/androidstats/overlay/OverlayGestureControllerTest.kt`
- 创建：`app/src/main/java/com/example/androidstats/overlay/OverlayGestureController.kt`
- 创建：`app/src/main/java/com/example/androidstats/overlay/OverlayViewFactory.kt`
- 创建：`app/src/main/java/com/example/androidstats/overlay/OverlayWindowController.kt`

- [ ] **步骤 1：编写失败的手势状态测试**

`app/src/test/java/com/example/androidstats/overlay/OverlayGestureControllerTest.kt` 内容：

```kotlin
package com.example.androidstats.overlay

import org.junit.Assert.assertEquals
import org.junit.Test

class OverlayGestureControllerTest {
    @Test
    fun togglesExpandedOnTapAndMovesOnDrag() {
        val controller = OverlayGestureController(initialX = 10, initialY = 20)

        controller.onTap()
        controller.onDrag(deltaX = 5, deltaY = -3)

        assertEquals(true, controller.state.expanded)
        assertEquals(15, controller.state.x)
        assertEquals(17, controller.state.y)
    }
}
```

- [ ] **步骤 2：运行测试验证失败**

运行：

```bash
./gradlew :app:testDebugUnitTest --tests "com.example.androidstats.overlay.OverlayGestureControllerTest"
```

预期：FAIL，报错包含 `Unresolved reference 'OverlayGestureController'`。

- [ ] **步骤 3：实现手势控制、View 工厂和 WindowManager 控制器**

`app/src/main/java/com/example/androidstats/overlay/OverlayGestureController.kt` 内容：

```kotlin
package com.example.androidstats.overlay

data class OverlayState(
    val x: Int,
    val y: Int,
    val expanded: Boolean
)

class OverlayGestureController(initialX: Int, initialY: Int) {
    var state: OverlayState = OverlayState(initialX, initialY, expanded = false)
        private set

    fun onTap() {
        state = state.copy(expanded = !state.expanded)
    }

    fun onDrag(deltaX: Int, deltaY: Int) {
        state = state.copy(x = state.x + deltaX, y = state.y + deltaY)
    }

    fun onLongPress(): OverlayAction {
        return OverlayAction.OpenSettings
    }
}

enum class OverlayAction {
    OpenSettings
}
```

`app/src/main/java/com/example/androidstats/overlay/OverlayViewFactory.kt` 内容：

```kotlin
package com.example.androidstats.overlay

import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.example.androidstats.model.MetricFormatter
import com.example.androidstats.model.MetricSnapshot
import com.example.androidstats.settings.AppSettings

class OverlayViewFactory(
    private val context: Context
) {
    fun create(snapshot: MetricSnapshot, settings: AppSettings, expanded: Boolean): View {
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(20, 12, 20, 12)
            setBackgroundColor(Color.argb(settings.opacityPercent * 255 / 100, 20, 22, 26))
        }
        val types = if (expanded) settings.enabledMetrics else settings.capsuleMetrics
        types.forEach { type ->
            val reading = snapshot.readings[type]
            val text = TextView(context).apply {
                setTextColor(Color.WHITE)
                textSize = 12f
                text = if (reading == null) {
                    "${type.label}: --"
                } else {
                    "${type.label}: ${MetricFormatter.format(type, reading)}"
                }
            }
            root.addView(text)
        }
        return root
    }
}
```

`app/src/main/java/com/example/androidstats/overlay/OverlayWindowController.kt` 内容：

```kotlin
package com.example.androidstats.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import com.example.androidstats.model.MetricSnapshot
import com.example.androidstats.settings.AppSettings

class OverlayWindowController(
    private val context: Context,
    private val windowManager: WindowManager = context.getSystemService(WindowManager::class.java),
    private val viewFactory: OverlayViewFactory = OverlayViewFactory(context),
    private val onStateChanged: (OverlayState) -> Unit,
    private val onOpenSettings: () -> Unit
) {
    private var view: View? = null
    private var gesture = OverlayGestureController(32, 160)
    private var lastRawX = 0f
    private var lastRawY = 0f

    fun show(snapshot: MetricSnapshot, settings: AppSettings) {
        if (!Settings.canDrawOverlays(context)) return
        gesture = OverlayGestureController(settings.overlayX, settings.overlayY)
        val nextView = viewFactory.create(snapshot, settings, gesture.state.expanded)
        nextView.setOnTouchListener(touchListener(settings))
        view = nextView
        windowManager.addView(nextView, layoutParams())
    }

    fun update(snapshot: MetricSnapshot, settings: AppSettings) {
        val old = view ?: return
        val next = viewFactory.create(snapshot, settings, gesture.state.expanded)
        next.setOnTouchListener(touchListener(settings))
        val parent = old.parent
        if (parent != null) {
            windowManager.removeView(old)
            view = next
            windowManager.addView(next, layoutParams())
        }
    }

    fun hide() {
        view?.let { windowManager.removeView(it) }
        view = null
    }

    private fun layoutParams(): WindowManager.LayoutParams {
        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = gesture.state.x
            y = gesture.state.y
        }
    }

    private fun touchListener(settings: AppSettings): View.OnTouchListener {
        return View.OnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    lastRawX = event.rawX
                    lastRawY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - lastRawX).toInt()
                    val dy = (event.rawY - lastRawY).toInt()
                    lastRawX = event.rawX
                    lastRawY = event.rawY
                    gesture.onDrag(dx, dy)
                    windowManager.updateViewLayout(view, layoutParams())
                    onStateChanged(gesture.state)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (event.eventTime - event.downTime < 180L) {
                        gesture.onTap()
                    }
                    onStateChanged(gesture.state.copy(x = gesture.state.x, y = gesture.state.y))
                    true
                }
                else -> false
            }
        }
    }
}
```

- [ ] **步骤 4：运行测试和编译**

运行：

```bash
./gradlew :app:testDebugUnitTest --tests "com.example.androidstats.overlay.OverlayGestureControllerTest" :app:assembleDebug
```

预期：

```text
BUILD SUCCESSFUL
```

- [ ] **步骤 5：Commit**

```bash
git add app/src/main/java/com/example/androidstats/overlay app/src/test/java/com/example/androidstats/overlay
git commit -m "feat: add overlay window controller"
```

## 任务 9：实现前台服务、通知和主界面服务控制

**文件：**
- 创建：`app/src/main/java/com/example/androidstats/overlay/StatsNotificationFactory.kt`
- 创建：`app/src/main/java/com/example/androidstats/overlay/StatsOverlayService.kt`
- 修改：`app/src/main/AndroidManifest.xml`
- 修改：`app/src/main/res/values/strings.xml`
- 修改：`app/src/main/java/com/example/androidstats/MainActivity.kt`

- [ ] **步骤 1：修改 Manifest 和 strings**

`app/src/main/AndroidManifest.xml` 的 `<application>` 内加入 service：

```xml
        <service
            android:name=".overlay.StatsOverlayService"
            android:exported="false"
            android:foregroundServiceType="specialUse">
            <property
                android:name="android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE"
                android:value="continuous_visible_system_stats_overlay" />
        </service>
```

`app/src/main/res/values/strings.xml` 内容更新为：

```xml
<resources>
    <string name="app_name">Android Stats</string>
    <string name="overlay_service_name">Stats overlay</string>
    <string name="overlay_notification_title">Android Stats is running</string>
    <string name="overlay_notification_text">System stats overlay is visible.</string>
    <string name="overlay_notification_stop">Stop</string>
</resources>
```

- [ ] **步骤 2：创建通知工厂**

`app/src/main/java/com/example/androidstats/overlay/StatsNotificationFactory.kt` 内容：

```kotlin
package com.example.androidstats.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.androidstats.MainActivity
import com.example.androidstats.R

class StatsNotificationFactory(
    private val context: Context
) {
    fun create(): Notification {
        ensureChannel()
        val openIntent = PendingIntent.getActivity(
            context,
            1,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            context,
            2,
            Intent(context, StatsOverlayService::class.java).setAction(StatsOverlayService.ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle(context.getString(R.string.overlay_notification_title))
            .setContentText(context.getString(R.string.overlay_notification_text))
            .setContentIntent(openIntent)
            .setOngoing(true)
            .addAction(0, context.getString(R.string.overlay_notification_stop), stopIntent)
            .build()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < 26) return
        val manager = context.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.overlay_service_name),
            NotificationManager.IMPORTANCE_LOW
        )
        manager.createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID = "stats_overlay"
        const val NOTIFICATION_ID = 1001
    }
}
```

- [ ] **步骤 3：创建前台服务**

`app/src/main/java/com/example/androidstats/overlay/StatsOverlayService.kt` 内容：

```kotlin
package com.example.androidstats.overlay

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.ServiceCompat
import com.example.androidstats.metrics.MetricSources
import com.example.androidstats.metrics.MetricsRepository
import com.example.androidstats.metrics.cpu.ProcCpuMetricSource
import com.example.androidstats.metrics.platform.AndroidBatteryMetricSource
import com.example.androidstats.metrics.platform.AndroidMemoryMetricSource
import com.example.androidstats.metrics.platform.AndroidNetworkMetricSource
import com.example.androidstats.metrics.platform.AndroidStorageMetricSource
import com.example.androidstats.model.MetricReading
import com.example.androidstats.model.UnavailableReason
import com.example.androidstats.settings.AppSettings
import com.example.androidstats.settings.SharedPreferencesSettingsStore

class StatsOverlayService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var store: SharedPreferencesSettingsStore
    private lateinit var repository: MetricsRepository
    private lateinit var overlay: OverlayWindowController

    private val tick = object : Runnable {
        override fun run() {
            val settings = store.load()
            val snapshot = repository.snapshot(settings)
            overlay.update(snapshot, settings)
            handler.postDelayed(this, settings.refreshMillis)
        }
    }

    override fun onCreate() {
        super.onCreate()
        store = SharedPreferencesSettingsStore(this)
        repository = MetricsRepository(defaultSources())
        overlay = OverlayWindowController(
            context = this,
            onStateChanged = { state ->
                val current = store.load()
                store.save(current.copy(overlayX = state.x, overlayY = state.y))
            },
            onOpenSettings = {
                startActivity(Intent(this, com.example.androidstats.MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        )
        startInForeground()
        val settings = store.load()
        overlay.show(repository.snapshot(settings), settings)
        handler.post(tick)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        overlay.hide()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startInForeground() {
        val notification = StatsNotificationFactory(this).create()
        if (Build.VERSION.SDK_INT >= 34) {
            ServiceCompat.startForeground(
                this,
                StatsNotificationFactory.NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(StatsNotificationFactory.NOTIFICATION_ID, notification)
        }
    }

    private fun defaultSources(): MetricSources {
        val unavailableGpu = object : com.example.androidstats.metrics.GpuMetricSource {
            override fun readGpuUsagePercent(): MetricReading {
                return MetricReading.Unavailable(UnavailableReason.NotSupported)
            }
        }
        return MetricSources(
            cpu = object : com.example.androidstats.metrics.CpuMetricSource {
                private val source = ProcCpuMetricSource()
                override fun readCpuPercent() = source.readCpuPercent()
            },
            memory = AndroidMemoryMetricSource(this),
            battery = AndroidBatteryMetricSource(this),
            network = AndroidNetworkMetricSource(),
            storage = AndroidStorageMetricSource(),
            gpu = unavailableGpu
        )
    }

    companion object {
        const val ACTION_STOP = "com.example.androidstats.action.STOP_OVERLAY"
    }
}
```

- [ ] **步骤 4：简化 MainActivity 的服务 class 引用**

将 `MainActivity.startOverlayService()` 和 `MainActivity.stopOverlayService()` 改为直接引用：

```kotlin
    private fun startOverlayService() {
        val intent = Intent(this, com.example.androidstats.overlay.StatsOverlayService::class.java)
        ContextCompat.startForegroundService(this, intent)
    }

    private fun stopOverlayService() {
        val intent = Intent(this, com.example.androidstats.overlay.StatsOverlayService::class.java)
        stopService(intent)
    }
```

- [ ] **步骤 5：运行构建**

运行：

```bash
./gradlew :app:assembleDebug
```

预期：

```text
BUILD SUCCESSFUL
```

- [ ] **步骤 6：Commit**

```bash
git add app/src/main/AndroidManifest.xml app/src/main/res/values/strings.xml app/src/main/java/com/example/androidstats
git commit -m "feat: run overlay as foreground service"
```

## 任务 10：实现高级模式 Root/sysfs GPU provider

**文件：**
- 创建：`app/src/test/java/com/example/androidstats/metrics/advanced/SysfsGpuProviderTest.kt`
- 创建：`app/src/main/java/com/example/androidstats/metrics/advanced/CommandRunner.kt`
- 创建：`app/src/main/java/com/example/androidstats/metrics/advanced/SysfsGpuProvider.kt`
- 修改：`app/src/main/java/com/example/androidstats/overlay/StatsOverlayService.kt`

- [ ] **步骤 1：编写失败的 sysfs GPU 测试**

`app/src/test/java/com/example/androidstats/metrics/advanced/SysfsGpuProviderTest.kt` 内容：

```kotlin
package com.example.androidstats.metrics.advanced

import com.example.androidstats.model.MetricReading
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class SysfsGpuProviderTest {
    @Test
    fun readsGpuBusyPercentWhenNodesExist() {
        val root = Files.createTempDirectory("gpu")
        Files.writeString(root.resolve("gpu_busy_percentage"), "37\n")

        val provider = SysfsGpuProvider(listOf(root))

        assertEquals(MetricReading.Available(37.0, "%"), provider.readGpuUsagePercent())
    }

    @Test
    fun returnsUnavailableWhenNodesAreMissing() {
        val provider = SysfsGpuProvider(emptyList())

        assertTrue(provider.readGpuUsagePercent() is MetricReading.Unavailable)
    }
}
```

- [ ] **步骤 2：运行测试验证失败**

运行：

```bash
./gradlew :app:testDebugUnitTest --tests "com.example.androidstats.metrics.advanced.SysfsGpuProviderTest"
```

预期：FAIL，报错包含 `Unresolved reference 'SysfsGpuProvider'`。

- [ ] **步骤 3：实现命令边界和 sysfs provider**

`app/src/main/java/com/example/androidstats/metrics/advanced/CommandRunner.kt` 内容：

```kotlin
package com.example.androidstats.metrics.advanced

interface CommandRunner {
    fun run(command: List<String>): Result<String>
}

class RootCommandRunner : CommandRunner {
    override fun run(command: List<String>): Result<String> {
        return runCatching {
            val process = ProcessBuilder(listOf("su", "-c", command.joinToString(" ")))
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader().readText()
            val exitCode = process.waitFor()
            if (exitCode != 0) error(output.ifBlank { "command failed with $exitCode" })
            output
        }
    }
}
```

`app/src/main/java/com/example/androidstats/metrics/advanced/SysfsGpuProvider.kt` 内容：

```kotlin
package com.example.androidstats.metrics.advanced

import com.example.androidstats.metrics.GpuMetricSource
import com.example.androidstats.model.MetricReading
import com.example.androidstats.model.MetricSourceKind
import com.example.androidstats.model.UnavailableReason
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.io.path.readText

class SysfsGpuProvider(
    private val candidateDirectories: List<Path> = DEFAULT_GPU_DIRS
) : GpuMetricSource {
    override fun readGpuUsagePercent(): MetricReading {
        val node = candidateDirectories
            .map { it.resolve("gpu_busy_percentage") }
            .firstOrNull { it.exists() }
            ?: return MetricReading.Unavailable(UnavailableReason.SourceMissing)

        return runCatching {
            val raw = node.readText().trim().removeSuffix("%")
            MetricReading.Available(raw.toDouble(), "%", MetricSourceKind.DeviceNode)
        }.getOrElse { error ->
            MetricReading.Unavailable(UnavailableReason.ReadFailed(error.message ?: "gpu read failed"))
        }
    }

    companion object {
        private val DEFAULT_GPU_DIRS = listOf(
            Path.of("/sys/class/kgsl/kgsl-3d0"),
            Path.of("/sys/class/devfreq/gpu"),
            Path.of("/sys/class/devfreq/13000000.mali")
        )
    }
}
```

- [ ] **步骤 4：接入高级模式开关**

在 `StatsOverlayService.defaultSources()` 中把 `unavailableGpu` 替换为：

```kotlin
        val gpuSource = if (store.load().advancedModeEnabled) {
            com.example.androidstats.metrics.advanced.SysfsGpuProvider()
        } else {
            object : com.example.androidstats.metrics.GpuMetricSource {
                override fun readGpuUsagePercent(): MetricReading {
                    return MetricReading.Unavailable(UnavailableReason.NotSupported)
                }
            }
        }
```

并将 `gpu = unavailableGpu` 改为：

```kotlin
            gpu = gpuSource
```

- [ ] **步骤 5：运行高级模式测试和构建**

运行：

```bash
./gradlew :app:testDebugUnitTest --tests "com.example.androidstats.metrics.advanced.SysfsGpuProviderTest" :app:assembleDebug
```

预期：

```text
BUILD SUCCESSFUL
```

- [ ] **步骤 6：Commit**

```bash
git add app/src/main/java/com/example/androidstats/metrics/advanced app/src/test/java/com/example/androidstats/metrics/advanced app/src/main/java/com/example/androidstats/overlay/StatsOverlayService.kt
git commit -m "feat: add advanced gpu provider"
```

## 任务 11：全量验证和手工验收说明

**文件：**
- 创建：`docs/manual-test.md`

- [ ] **步骤 1：创建手工验收文档**

`docs/manual-test.md` 内容：

```markdown
# Android Stats 手工验收

## 前置条件

- Android 12+ 真机或模拟器。
- 已安装 debug APK。

## 安装

```bash
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## 验收步骤

1. 打开 Android Stats。
2. 点击 Draw over apps 的 Open，授予悬浮窗权限。
3. Android 13+ 设备点击 Notifications 的 Open，授予通知权限。
4. 返回应用，点击 Start。
5. 确认屏幕出现小胶囊。
6. 拖动小胶囊，确认位置改变。
7. 点击小胶囊，确认展开为多行面板。
8. 回到应用，关闭一个指标，确认 overlay 下次刷新后不显示该指标。
9. 修改刷新频率为 2.0s，确认应用不崩溃。
10. 开启高级模式。没有 GPU 节点时，GPU 显示不可用，不影响 CPU、内存、电池、网络。
11. 从通知栏点击 Stop，确认 overlay 消失。

## 通过标准

- 应用不崩溃。
- CPU、内存、电池、网络至少四类普通指标能刷新。
- 悬浮窗可以拖动、展开、停止。
- 权限缺失和 GPU 不可用时有清晰降级。
```

- [ ] **步骤 2：运行全量单元测试和构建**

运行：

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

预期：

```text
BUILD SUCCESSFUL
```

- [ ] **步骤 3：运行 Android 测试编译**

运行：

```bash
./gradlew :app:compileDebugAndroidTestKotlin
```

预期：

```text
BUILD SUCCESSFUL
```

- [ ] **步骤 4：检查 git 状态**

运行：

```bash
git status --short
```

预期：只显示未跟踪的 `docs/manual-test.md`，或者在前面任务遗漏提交时显示本任务相关文件。

- [ ] **步骤 5：Commit**

```bash
git add docs/manual-test.md
git commit -m "docs: add manual test checklist"
```

## 规格覆盖自检

- 悬浮窗：任务 8 和任务 9 覆盖可拖动胶囊、展开面板、前台服务。
- 自定义指标：任务 5 和任务 7 覆盖启用指标、刷新频率和高级模式设置。
- 普通指标：任务 3、任务 4、任务 6 覆盖 CPU、内存、电池、网络、存储。
- 高级模式：任务 10 覆盖 sysfs GPU provider 和不可用降级。
- 权限和通知：任务 7、任务 9 覆盖悬浮窗权限、通知权限、前台服务类型。
- 错误降级：任务 2、任务 4、任务 6、任务 10 覆盖 `MetricReading.Unavailable` 和原因展示。
- 测试：任务 2 到任务 11 覆盖单元测试、Android 测试编译和手工验收。

## 执行注意

- 计划使用 AGP 9 built-in Kotlin，不要添加 `org.jetbrains.kotlin.android` 插件。
- `local.properties` 必须存在但不提交，内容为 `sdk.dir=/Users/chedanchechedan/Library/Android/sdk`。
- 如果 `./gradlew :app:assembleDebug` 报缺少 Build Tools 36.0.0，使用 `/Users/chedanchechedan/Library/Android/sdk/tools/bin/sdkmanager "build-tools;36.0.0"` 安装后重跑。
- 如果目标设备拒绝后台启动前台服务，必须从 `MainActivity` 的用户点击启动，不从后台 receiver 自动启动。
- Android 模拟器通常不提供真实电池温度或 GPU 节点；这类指标显示不可用时仍符合第一版验收。
