# LegacyGpsSender (Android)

這是一個不依賴 Google Play Services 的 GPS UDP Sender。使用 `LocationManager` 取得 GPS 定位後產生 `$GPRMC` 並以 UDP 送到 Pubook 的 IP/Port（預設 2947）。App 以 Foreground Service (location type) 在 Android 14 也能穩定背景傳送。

## 為何 Android 14 需要 Foreground Service
Android 14 對於背景存取位置更嚴格，必須用 `Foreground Service` 並宣告 `foregroundServiceType="location"`，同時在通知列顯示常駐通知，才能在背景穩定取得定位並持續送出 UDP 封包。

## 權限授予（精確位置）
啟動 App 後會要求定位權限（Fine/Coarse）。若拒絕，UI 會顯示「沒權限無法送 GPS」。

## 如何取得 Pubook IP
- **同一個 Wi‑Fi**：在 Pubook 裝置的 Wi‑Fi 詳細資訊中查看 IP。
- **舊手機開熱點**：在開熱點手機的網路資訊中查看目前配發給 Pubook 的 IP。

## 端到端驗證流程（搭配 Pubook injector）
1. 開啟 App → 授予定位權限。
2. 填入 Pubook IP、Port `2947`、Rate `1Hz`。
3. 點 **Start** → 檢查通知是否常駐、UI 顯示 `providerUsed=GPS` 或 `GPS off → NETWORK`。
4. 點 **Send Test** → 用固定座標送一筆 `$GPRMC`，確認 logcat 顯示傳送成功。
5. 在 Pubook 端確認 injector 收到封包後，OsmAnd 藍點是否開始移動。

## Build & Install
```bash
./gradlew clean assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Debug 指令
```bash
adb logcat | grep -i "LEGACY_GPS_SENDER\|GPRMC\|DatagramSocket\|LocationManager"
```

## Service 狀態欄位
- **last fix**：最近一次定位資訊（lat/lon/speed/bearing/accuracy/time）。
- **last send**：最近一次 UDP 發送時間、目的地與 payload 預覽。
- **last error**：權限/GPS 關閉/網路錯誤。

