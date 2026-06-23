# WiFi 自动化测试工程

基于 **Java + JUnit4 + UIAutomator** 的 Android Instrumented 测试工程,面向**当前 ADB 连接的 Android 设备**做产线 / QA WiFi 自动化验证。设备机型 / Android 版本不写死——报告会在运行时从被测设备读取(`Build.MANUFACTURER` / `Build.MODEL` / `Build.VERSION`)并据此判定。

- 用普通第三方 App 权限 + UIAutomator **驱动系统设置界面**完成连网 / 切换 / 忘记 / 飞行模式 / 息屏唤醒。
- 用 `WifiManager` / `ConnectivityManager` **读取状态做 PASS/FAIL 判定**(UI 文本仅作佐证)。
- 测试网络参数通过 **Instrumentation 参数**(`adb -e`)注入。
- 产出 **标准 JUnit 结果** + 设备上的 **JSON / HTML 报告**(可 `adb pull`)。

## 覆盖范围

| 类别 | 测试类 | 用例 |
|---|---|---|
| 基础连接 | `BasicConnectivityTest` | 扫描、连 Open/WPA2/WPA3、隐藏 SSID、DHCP、断开、重连、切换、错误密码 |
| 状态/信息 | `StatusInfoTest` | RSSI、频段↔频率、链接速率、IP/网关、ping、MAC 随机化 |
| 异常/重连 | `ExceptionReconnectTest` | 飞行模式、息屏唤醒重连、重启自动连接(两阶段) |

不含:热点、WiFi Direct、吞吐/iperf、企业 802.1X、漫游。

## 工程结构

```
app/src/androidTest/java/com/elo/wifitest/
  config/   WifiTestConfig         # Instrumentation 参数 -> 配置
  read/     WifiInfoReader 等       # 只读判定来源
  ui/       WifiUiDriver 等         # 唯一改网络状态者(UIAutomator)
  report/   TestReporter 等         # JUnit TestWatcher -> JSON + HTML
  core/     BaseWifiTest 等         # 公共 Rule / setup / 截图 / ping
  tests/    *Test                  # 三个测试类
```

## 构建

```powershell
.\gradlew.bat assembleDebug assembleDebugAndroidTest
```

> 首次需要 Gradle wrapper jar。若仓库未带 `gradle-wrapper.jar`,在装有 Gradle 的环境执行 `gradle wrapper --gradle-version 8.9` 生成,或用 Android Studio 打开自动补全。

## 安装与运行

```powershell
# 安装两个 APK(被测 host + 测试)
adb install -r app\build\outputs\apk\debug\app-debug.apk
adb install -r app\build\outputs\apk\androidTest\debug\app-debug-androidTest.apk

# 预授权 + 打开定位总开关(读扫描/SSID 必需)
adb shell pm grant com.elo.wifitest android.permission.ACCESS_FINE_LOCATION
adb shell pm grant com.elo.wifitest android.permission.NEARBY_WIFI_DEVICES
adb shell settings put secure location_mode 3

# 运行全部(PowerShell 用反引号换行)
adb shell am instrument -w -r `
  -e open_ssid "QA-Open" `
  -e wpa2_ssid "QA-WPA2" -e pwd "Secret123" `
  -e wpa3_ssid "QA-WPA3" -e wpa3_pwd "Secret123" `
  -e hidden_ssid "QA-Hidden" -e hidden_pwd "Secret123" -e hidden_security "WPA2" `
  -e second_ssid "QA-WPA2-B" -e second_pwd "Secret123" `
  -e wrong_pwd "definitely-wrong" -e ping_host "8.8.8.8" -e connect_timeout_ms 30000 `
  com.elo.wifitest.test/androidx.test.runner.AndroidJUnitRunner
```

### 只跑一个类 / 重启两阶段

```powershell
adb shell am instrument -w -e class com.elo.wifitest.tests.ExceptionReconnectTest#step1_prepareSavedNetwork `
  -e wpa2_ssid "QA-WPA2" -e pwd "Secret123" com.elo.wifitest.test/androidx.test.runner.AndroidJUnitRunner
adb reboot; adb wait-for-device
adb shell am instrument -w -e class com.elo.wifitest.tests.ExceptionReconnectTest#step2_verifyAutoConnectAfterReboot `
  -e wpa2_ssid "QA-WPA2" -e pwd "Secret123" com.elo.wifitest.test/androidx.test.runner.AndroidJUnitRunner
```

## 拉取报告

```powershell
adb pull /sdcard/Android/data/com.elo.wifitest/files/ .\wifi-reports\
```

每次运行生成 `wifi_report_<时间戳>.json` / `.html`,失败时附 `screenshots/`(截图 + 窗口层级 XML)。

## Instrumentation 参数一览

| key | 含义 | 默认 |
|---|---|---|
| `open_ssid` | 开放网络 SSID | — |
| `wpa2_ssid` / `pwd` | WPA2 网络与共享密码 | — |
| `wpa3_ssid` / `wpa3_pwd` | WPA3 网络 | — |
| `hidden_ssid` / `hidden_pwd` / `hidden_security` | 隐藏网络 | security=WPA2 |
| `second_ssid` / `second_pwd` | 切换测试用第二网络 | — |
| `static_ip` / `static_gateway` / `static_dns` / `static_prefix` | 静态 IP | — |
| `wrong_pwd` | 错误密码 | `definitely-wrong-0000` |
| `ping_host` | ping 目标 | `8.8.8.8` |
| `connect_timeout_ms` / `reconnect_timeout_ms` | 超时 | 30000 |
| `report_dir` | 报告目录覆盖 | app external files |

缺失某网络参数时,相关测试会 **跳过(skipped)** 而非失败。

## Bring-up 注意

UIAutomator 依赖系统设置 UI 布局,不同机型 / ROM / Android 版本的设置界面布局可能不同。`ui/SettingsSelectors.java` 集中了所有选择器(带中英文 + res-id 回退链)。**在每台新设备 / 新 ROM 上首次跑前**,用 `adb shell uiautomator dump` 抓取该设备真实的 res-id / 文案,补到对应回退链最前面:
1. WiFi 列表行、密码框、连接/忘记按钮的 res-id
2. 错误密码子文案(API 负向判定可靠,UI 文案需确认)
3. 飞行模式经 `cmd connectivity airplane-mode` shell 实现,无需 root
