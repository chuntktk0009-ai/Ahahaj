# Rubik Master 3D – Smart Cube Solver

Ứng dụng Android Native giải Rubik 3x3 viết hoàn toàn bằng **Kotlin** và **Jetpack Compose (Material Design 3)**, hoạt động ngoại tuyến 100%, không sử dụng WebView và không chứa API key hay thông tin bí mật trong mã nguồn.

## 1. Xác nhận nền tảng & Công nghệ
- **Loại dự án:** Android Native (không phải Web App nên không có `package.json`).
- **Ngôn ngữ:** Kotlin (JVM target 11).
- **Giao diện:** Jetpack Compose, Material Design 3, Navigation Compose, Edge-to-Edge, Dark/Light/System Theme, font cục bộ (`Be Vietnam Pro` & `JetBrains Mono`).
- **Mô phỏng 3D:** Compose `Canvas` 3D tương tác trực tiếp (xoay góc nhìn bằng thao tác vuốt, mô phỏng xoay từng tầng theo thời gian thực, làm nổi bật mặt xoay và vẽ mũi tên 3D chỉ hướng).
- **Thuật toán giải:** Bộ giải **Kociemba Hai Pha (Two-Phase Algorithm)** thuần Kotlin (`KociembaSolver.kt`), kiểm chứng lại trạng thái sau khi giải.
- **Kiểm tra hợp lệ:** `CubeValidator.kt` kiểm tra đủ 54 ô, 6 tâm cố định, đúng 9 ô mỗi màu, hợp lệ 8 viên góc & 12 viên cạnh, tổng xoắn góc (`% 3 == 0`), tổng lật cạnh (`% 2 == 0`) và tính chẵn-lẻ hoán vị.
- **Quét Camera:** CameraX (`PreviewView` + `ImageAnalysis` YUV_420_888) có bù cân bằng trắng, thanh chỉnh độ sáng (Exposure Compensation), đèn Flash, cảnh báo độ rõ màu và cho phép sửa thủ công từng ô.
- **Lưu trữ ngoại tuyến:** Room Database (`rubik_master_3d.db`) lưu lịch sử bấm giờ & tiến trình 8 bài học; DataStore Preferences lưu cài đặt giao diện, tốc độ xoay và Easy Mode.

## 2. Cấu trúc thư mục chính
```text
├── build.gradle.kts                  # Cấu hình Gradle gốc
├── settings.gradle.kts               # Tên dự án & repositories
├── gradle.properties                 # Cấu hình JVM & AndroidX
├── gradle/libs.versions.toml         # Version Catalog quản lý toàn bộ thư viện
├── gradle/wrapper/gradle-wrapper.properties
├── .env.example                      # Mẫu biến môi trường (không chứa key thật)
├── README.md
└── app/
    ├── build.gradle.kts              # Dependencies, SDK 36, minSdk 24, signingConfigs
    ├── proguard-rules.pro
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml   # Khai báo quyền CAMERA & Activity chính
        │   ├── java/com/example/
        │   │   ├── MainActivity.kt               # Entry point & Navigation Compose
        │   │   ├── cube/
        │   │   │   ├── CubeModels.kt             # CubeColor, Face, Move, CubeState (54 ô)
        │   │   │   ├── CubeValidator.kt          # Kiểm tra hợp lệ toán học 3x3
        │   │   │   └── KociembaSolver.kt         # Thuật toán Kociemba 2 pha
        │   │   ├── camera/
        │   │   │   └── CameraColorAnalyzer.kt    # Nhận diện 9 ô màu từ YUV_420_888
        │   │   ├── data/local/
        │   │   │   ├── Entities.kt               # Room Entities
        │   │   │   ├── Daos.kt                   # Room DAOs
        │   │   │   ├── RubikDatabase.kt          # Room Database
        │   │   │   ├── AppPreferences.kt         # DataStore Preferences
        │   │   │   └── RubikRepository.kt        # Repository & tính Ao5/Ao12/biểu đồ
        │   │   ├── learn/
        │   │   │   └── LessonsData.kt            # Nội dung & bài tập 8 bài học
        │   │   ├── viewmodel/
        │   │   │   ├── AppViewModel.kt           # State toàn cục (Theme, Timer, Learn)
        │   │   │   └── SolverViewModel.kt        # State nhập màu, quét & giải Rubik
        │   │   └── ui/
        │   │       ├── theme/                    # Color.kt, Type.kt, Theme.kt
        │   │       ├── components/               # RubikCube3D.kt, CubeNet2D.kt,
        │   │       │                             # CubeOrientationGuideCard.kt
        │   │       └── screens/                  # HomeScreen, SolverInputScreen,
        │   │                                     # SolverGuideScreen, CameraScanScreen,
        │   │                                     # LearnScreen, PracticeScreen, TimerScreen
        │   └── res/
        │       ├── drawable/                     # Icon & banner minh họa
        │       ├── font/                         # be_vietnam_pro.ttf, jetbrains_mono.ttf
        │       ├── mipmap-*/                     # Adaptive & legacy launcher icons
        │       ├── values/                       # strings.xml, colors.xml, themes.xml
        │       └── xml/                          # backup_rules.xml, data_extraction_rules.xml
        └── test/java/com/example/
            ├── RubikSolverUnitTest.kt            # Bộ kiểm thử giải Rubik, Validator, Camera, Ao5
            └── ExampleRobolectricTest.kt
```

## 3. Tự động build APK trên GitHub (không cần máy tính)
Dự án đã có sẵn GitHub Actions workflow tại `.github/workflows/build-apk.yml`:
1. Đưa toàn bộ mã nguồn (bao gồm `.github/workflows/build-apk.yml`) lên nhánh `main` hoặc `master` trên GitHub.
2. Mở repo trên GitHub → chọn tab **Actions**.
3. Workflow **Build Rubik Master 3D APK** sẽ tự chạy (hoặc bấm **Build Rubik Master 3D APK** → **Run workflow**).
4. Khi chạy xong (dấu tích xanh), kéo xuống mục **Artifacts** và tải **RubikMaster3D-APK**, giải nén để lấy file `app-debug.apk` cài lên điện thoại Android.

## 4. Yêu cầu môi trường phát triển trên máy tính
- **Android Studio** phiên bản mới nhất (Ladybug / Meerkat trở lên, hỗ trợ AGP `9.1.1` & Gradle `9.3.1`).
- **JDK 17** hoặc **JDK 21**.
- **Android SDK:** Compile SDK `36` (`minSdk = 24`, `targetSdk = 36`).

## 5. Hướng dẫn mở dự án, cài thư viện & build APK trên máy tính

### Bước 1: Mở dự án và đồng bộ thư viện (Dependencies)
1. Giải nén gói ZIP dự án vào thư mục trên máy tính.
2. Mở **Android Studio** → chọn **Open** → trỏ tới thư mục gốc chứa `settings.gradle.kts`.
3. Toàn bộ thư viện (Jetpack Compose, CameraX, Room, Navigation, DataStore, Coroutines) được khai báo sẵn trong `gradle/libs.versions.toml` và `app/build.gradle.kts`. Android Studio sẽ **tự động tải và đồng bộ toàn bộ thư viện** khi mở dự án (hoặc nhấn nút **Sync Project with Gradle Files**).

### Bước 2: Khởi tạo `debug.keystore` (nếu thiếu khi export từ Git/ZIP)
Trong `app/build.gradle.kts`, cấu hình `debugConfig` sử dụng tệp `debug.keystore` ở thư mục gốc (được `.gitignore` bỏ qua). Nếu thư mục giải nén chưa có sẵn `debug.keystore`, chạy lệnh sau ở thư mục gốc dự án trước khi build:
- **macOS / Linux / Git Bash:**
  ```bash
  base64 -d debug.keystore.base64 > debug.keystore
  ```
- **Windows (PowerShell):**
  ```powershell
  [IO.File]::WriteAllBytes("debug.keystore", [Convert]::FromBase64String((Get-Content debug.keystore.base64 -Raw)))
  ```

### Bước 3: Build file APK cài đặt lên điện thoại
- **Trong Android Studio:**
  Chọn menu **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
  Sau khi hoàn tất, file APK nằm tại:
  `app/build/outputs/apk/debug/app-debug.apk`
- **Bằng dòng lệnh (nếu đã cài Gradle 9.3.1 hoặc tạo Gradle Wrapper bằng `gradle wrapper`):**
  ```bash
  gradle :app:assembleDebug
  ```
- **Chạy kiểm thử đơn vị:**
  ```bash
  gradle :app:testDebugUnitTest --tests "com.example.RubikSolverUnitTest"
  ```

### Bước 4: Build bản Release (tùy chọn phát hành Google Play)
Để ký bản Release (`assembleRelease`), không đưa mật khẩu vào mã nguồn; thiết lập biến môi trường trước khi build hoặc dùng **Build > Generate Signed App Bundle / APK** trong Android Studio:
- `KEYSTORE_PATH`: đường dẫn tới file `.jks` của bạn
- `STORE_PASSWORD`: mật khẩu keystore
- `KEY_PASSWORD`: mật khẩu key alias `upload`

### Bước 5: Cài đặt APK lên điện thoại qua ADB
1. Bật **Tùy chọn nhà phát triển** và **Gỡ lỗi USB (USB Debugging)** trên điện thoại Android.
2. Kết nối USB và chạy:
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

## 6. Bảo mật & Quyền riêng tư
- Không chứa API key, token hay mật khẩu nào trong mã nguồn.
- Quyền `CAMERA` chỉ dùng để phân tích màu cục bộ theo thời gian thực trên thiết bị; không lưu trữ hay truyền tải hình ảnh ra ngoài.
