# แอป Android — ใบเสนอราคา Honda

แอปห่อหน้าเว็บ `../index.html` ด้วย WebView (ข้อมูลเก็บในเครื่อง, ปุ่มพิมพ์ใช้ระบบพิมพ์ของ Android → Save as PDF)

## วิธี build APK
ต้องมี JDK 17+ และ Android SDK (platform 34, build-tools 34.0.0) แล้วรัน:

    gradle wrapper --gradle-version 8.9   # ครั้งแรกครั้งเดียว
    ./gradlew assembleDebug

ไฟล์ที่ได้: `app/build/outputs/apk/debug/app-debug.apk` (ติดตั้งโดยเปิด "ติดตั้งจากแหล่งที่ไม่รู้จัก")
หรือเปิดโฟลเดอร์ `android/` ใน Android Studio แล้วเลือก Build > Build APK(s)
