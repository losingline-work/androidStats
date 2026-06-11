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
