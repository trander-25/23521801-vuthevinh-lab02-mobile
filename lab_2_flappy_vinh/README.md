# lab_2_flappy_vinh

Du an game Flappy Bird viet bang Android (Kotlin). Nguoi choi co the choi thu cong hoac bat AI de chim tu dong flap.

## Tinh nang chinh
- Gameplay Flappy Bird co diem so theo so ong vuot qua.
- Co cac trang thai: menu, ready, playing, paused, game over.
- Co nut settings, pause/resume va quay lai menu.
- Co che do `Manual` va `AI` qua switch tren man hinh.

## Cong nghe
- Kotlin
- Android SDK (minSdk 24, targetSdk 36)
- Custom `View` (`GameView`) de ve game loop va va cham

## Cau truc nhanh
- `app/src/main/java/com/example/lab_2_flappy_vinh/MainActivity.kt`: dieu khien UI overlay va mode game.
- `app/src/main/java/com/example/lab_2_flappy_vinh/GameView.kt`: game loop, vat ly, spawn pipe, collision, AI hook.

## Chay du an
```powershell
.\gradlew.bat :app:assembleDebug
```

Mo Android Studio, chon emulator/thiet bi, sau do Run module `app`.

## Ghi chu
- App hien tai khong can API key.
- Neu chay tren may yeu, FPS co the giam do game loop ve frame lien tuc.

