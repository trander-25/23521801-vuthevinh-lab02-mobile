# Lab_2 Workspace

Workspace nay gom 3 du an Android rieng biet, moi du an tap trung vao 1 bai toan khac nhau.

## Danh sach du an

| Du an | Mo ta ngan | Cong nghe chinh |
|---|---|---|
| `lab_2_flappy_vinh` | Game Flappy Bird co che do choi thu cong va AI | Kotlin, custom View, game loop |
| `lab_2_sentiment_analysis_for_vietnamese` | Phan tich cam xuc van ban bang Groq API | Kotlin, OkHttp, View Binding |
| `lab_2_speech_to_text_translator` | Speech-to-text va dich van ban theo ngon ngu chon | Kotlin, SpeechRecognizer, Retrofit |

## Cach mo va chay
Moi folder la 1 Android project doc lap (co `settings.gradle.kts` rieng). Ban co the:

1. Mo truc tiep folder project can lam viec trong Android Studio.
2. Sync Gradle.
3. Run module `app` tren emulator/thiet bi.

Build nhanh tai tung project:

```powershell
.\gradlew.bat :app:assembleDebug
```

## Luu y cau hinh
- `lab_2_sentiment_analysis_for_vietnamese`: can key `API_GROQ` trong `local.properties` hoac bien moi truong.
- `lab_2_speech_to_text_translator`: can cap quyen microphone va internet.
- `lab_2_flappy_vinh`: khong can API key.

