# lab_2_sentiment_analysis_for_vietnamese

Du an Android phan tich cam xuc van ban (happy/sad/neutral) bang Groq API.

## Tinh nang chinh
- Nhan input text tu nguoi dung.
- Goi Groq chat completion API de phan tich cam xuc.
- Parse JSON ket qua gom `sentiment` va `score` (0..1).
- Cap nhat UI: mau nen, icon va ket qua hien thi theo cam xuc.

## Cong nghe
- Kotlin
- Android SDK (minSdk 24, targetSdk 36)
- View Binding
- OkHttp
- Material Components

## Cau hinh API key
App doc key theo thu tu uu tien:
1. `local.properties`: `API_GROQ` hoac `GROQ_API_KEY`
2. `.env`: `API_GROQ` hoac `GROQ_API_KEY`
3. Environment variables: `API_GROQ` hoac `GROQ_API_KEY`

Vi du trong `local.properties`:

```properties
API_GROQ=YOUR_REAL_GROQ_API_KEY
```

## Cau truc nhanh
- `app/src/main/java/com/example/lab_01_ex2/MainActivity.kt`: xu ly submit text, goi API, parse response, update UI.

## Chay du an
```powershell
.\gradlew.bat :app:assembleDebug
```

Mo Android Studio, sync Gradle, sau do Run module `app`.

## Ghi chu
- App can internet de goi Groq API.
- Neu key thieu hoac sai, app se hien thong bao loi tren UI.
