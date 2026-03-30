# lab_2_speech_to_text_translator

Du an Android nhan dang giong noi va dich van ban theo ngon ngu muc tieu.

## Tinh nang chinh
- Nhan dien giong noi bang `SpeechRecognizer`.
- Chon ngon ngu nguon (co `auto`) va ngon ngu dich.
- Dich van ban qua Google Translate free endpoint.
- Hien thi trang thai: listening, processing, translating, done, loi.

## Cong nghe
- Kotlin
- Android SDK (minSdk 26, targetSdk 36)
- Retrofit + OkHttp + Gson
- Coroutines
- Material Components

## Quyen va ket noi
- Can quyen `RECORD_AUDIO` de thu am.
- Can `INTERNET` de goi API dich.

## Cau truc nhanh
- `app/src/main/java/com/example/lab_2_speech_to_text_translator/MainActivity.kt`: permission, speech-to-text, translate flow, error handling.

## Chay du an
```powershell
.\gradlew.bat :app:assembleDebug
```

Mo Android Studio, cap quyen microphone khi app hoi, sau do bam nut bat dau nghe.

## Ghi chu
- Endpoint dich free co the bi rate-limit/chan tuy thoi diem.
- Do chinh xac nhan dang giong noi phu thuoc thiet bi, moi truong am thanh va ngon ngu.

