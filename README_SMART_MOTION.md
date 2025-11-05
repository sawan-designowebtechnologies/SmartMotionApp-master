# 🚗 Smart Motion - Complete Android Frontend

> **Modern traffic management system for emergency vehicles**
>
> Built with Jetpack Compose, Material 3, Firebase, and MapLibre

---

## 📋 Table of Contents

- [Overview](#overview)
- [Features](#features)
- [Tech Stack](#tech-stack)
- [Quick Start](#quick-start)
- [Project Structure](#project-structure)
- [Documentation](#documentation)
- [Screenshots](#screenshots)
- [Development](#development)
- [License](#license)

---

## 🎯 Overview

**Smart Motion** is an Android application that enables:

- **Emergency vehicle drivers** to register their vehicles and select destinations
- **Traffic officials** to monitor all active emergency vehicles in real-time

The system uses Firebase for real-time data synchronization and MapLibre for interactive mapping.

---

## ✨ Features

### For Emergency Drivers

- ✅ Vehicle registration (number, type, driver details)
- ✅ Interactive map for destination selection
- ✅ Real-time coordinate display
- ✅ Instant Firebase sync

### For Traffic Officials

- ✅ Secure email/password authentication
- ✅ Real-time dashboard of active vehicles
- ✅ Detailed vehicle cards with all information
- ✅ Auto-refresh when data changes
- ✅ Logout functionality

### Design & UX

- ✅ Material 3 design language
- ✅ Dark mode support
- ✅ Dynamic colors (Material You on Android 12+)
- ✅ Smooth animations
- ✅ Intuitive navigation
- ✅ Loading and error states

---

## 🛠️ Tech Stack

| Category | Technology | Version |
|----------|-----------|---------|
| **Language** | Kotlin | Latest |
| **UI Framework** | Jetpack Compose | Latest |
| **Design System** | Material 3 | Latest |
| **Architecture** | MVVM | - |
| **DI** | Hilt | 2.51.1 |
| **Backend** | Firebase (Auth + Firestore) | 34.4.0 |
| **Maps** | MapLibre (OpenStreetMap) | 11.2.0 |
| **Navigation** | Navigation Compose | 2.8.4 |
| **Async** | Kotlin Coroutines + Flow | 1.9.0 |
| **Min SDK** | Android 8.0 (API 26) | - |
| **Target SDK** | Android 14 (API 36) | - |

---

## 🚀 Quick Start

### Prerequisites

- Android Studio Narwhal (2024.1.4+)
- JDK 11+
- Firebase account

### Installation

1. **Clone/Open Project**
   ```bash
   # Open in Android Studio
   File → Open → Navigate to project directory
   ```

2. **Sync Gradle**
   ```bash
   File → Sync Project with Gradle Files
   # Wait 5-10 minutes for dependencies
   ```

3. **Setup Firebase** (see [QUICKSTART_CHECKLIST.md](QUICKSTART_CHECKLIST.md))
    - Create Firebase project
    - Add Android app
    - Download `google-services.json`
    - Enable Firestore & Authentication
    - Create test official account

4. **Build & Run**
   ```bash
   # In Android Studio
   Build → Rebuild Project
   Run → Run 'app'
   ```

**📖 Detailed setup**: See [SMART_MOTION_SETUP.md](SMART_MOTION_SETUP.md)

---

## 📁 Project Structure

```
app/src/main/java/com/cc/SmartTraffic/
│
├── 📱 SmartMotionApp.kt              # Application class
├── 📱 MainActivity.kt                # Main entry point
│
├── 📊 data/                          # Data layer
│   ├── model/
│   │   ├── EmergencyVehicle.kt      # Vehicle data model
│   │   ├── UiState.kt               # UI state sealed classes
│   │   └── VehicleType.kt           # Enums
│   └── repository/
│       ├── VehicleRepository.kt     # Firestore operations
│       └── AuthRepository.kt        # Firebase Auth
│
├── 💉 di/                            # Dependency Injection
│   └── AppModule.kt                 # Hilt module
│
├── 🎨 ui/                            # Presentation layer
│   ├── navigation/
│   │   └── NavGraph.kt              # Navigation routes
│   ├── screens/
│   │   ├── SplashScreen.kt          # Splash with animation
│   │   ├── RoleSelectionScreen.kt   # Choose role
│   │   ├── RegistrationScreen.kt    # Vehicle form
│   │   ├── MapScreen.kt             # MapLibre integration
│   │   ├── LoginScreen.kt           # Official auth
│   │   └── DashboardScreen.kt       # Vehicle list
│   ├── theme/
│   │   ├── Color.kt                 # Color palette
│   │   ├── Theme.kt                 # Material 3 theme
│   │   └── Type.kt                  # Typography
│   └── viewmodel/
│       ├── VehicleViewModel.kt      # Vehicle logic
│       └── AuthViewModel.kt         # Auth logic
│
└── 🔧 utils/                         # Utilities
    └── PermissionHelper.kt          # Location permissions
```

---

## 📚 Documentation

| Document | Description |
|----------|-------------|
| **[QUICKSTART_CHECKLIST.md](QUICKSTART_CHECKLIST.md)** | Step-by-step setup checklist (15 min) |
| **[SMART_MOTION_SETUP.md](SMART_MOTION_SETUP.md)** | Comprehensive setup guide |
| **[ARCHITECTURE.md](ARCHITECTURE.md)** | Architecture patterns & best practices |
| **[FRONTEND_REBUILD_SUMMARY.md](FRONTEND_REBUILD_SUMMARY.md)** | Complete rebuild summary |
| **[README_SMART_MOTION.md](README_SMART_MOTION.md)** | This file |

---

## 📸 Screenshots

### App Flow

```
┌─────────────────┐
│  Splash Screen  │ (2 seconds)
└────────┬────────┘
         │
         ▼
┌─────────────────┐
│ Role Selection  │
└────┬──────┬─────┘
     │      │
     │      └──────────────────────┐
     │                             │
     ▼                             ▼
┌────────────────┐         ┌──────────────┐
│  Registration  │         │    Login     │
│  (Emergency)   │         │  (Official)  │
└───────┬────────┘         └──────┬───────┘
        │                         │
        ▼                         ▼
┌───────────────┐          ┌─────────────┐
│   Map Screen  │          │  Dashboard  │
│ (Tap to       │          │ (Real-time  │
│  Select)      │          │  Vehicle    │
└───────────────┘          │  List)      │
                           └─────────────┘
```

---

## 🧑‍💻 Development

### Building from Source

```bash
# Clean build
./gradlew clean

# Debug build
./gradlew assembleDebug

# Release build (requires signing)
./gradlew assembleRelease

# Run tests
./gradlew test

# Generate APK
./gradlew assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk
```

### Code Style

- Kotlin official style guide
- 4 spaces indentation
- Max line length: 120 characters
- Compose naming: PascalCase for @Composable functions

### Testing

**Unit Tests:**

```bash
./gradlew test
```

**UI Tests:**

```bash
./gradlew connectedAndroidTest
```

### Key Files to Modify

**Change Colors:**

```kotlin
// ui/theme/Color.kt
val PrimaryBlue = Color(0xFF1565C0)  // Your primary color
```

**Change App Name:**

```xml
<!-- res/values/strings.xml -->
<string name="app_name">Your App Name</string>
```

**Change Package:**

1. Right-click package → Refactor → Rename
2. Update in `AndroidManifest.xml`
3. Update in `build.gradle.kts`
4. Sync Gradle

---

## 🔐 Security

### Firebase Security Rules

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /emergency_vehicles/{document=**} {
      allow read: if request.auth != null;      // Officials only
      allow create: if true;                     // Drivers can register
      allow update, delete: if request.auth != null;
    }
  }
}
```

### Best Practices

- ✅ Firebase config in `google-services.json` (not in code)
- ✅ No hardcoded credentials
- ✅ HTTPS only (Firebase enforces this)
- ✅ Input validation on all forms
- ✅ Secure authentication flow

---

## 🐛 Known Issues & Limitations

| Issue | Workaround | Status |
|-------|------------|--------|
| Map tiles load slowly on slow internet | Show loading indicator | Working as designed |
| First Gradle sync takes 5-10 minutes | Wait patiently | Normal behavior |
| Some icons missing before sync | Sync Gradle | Resolves automatically |

---

## 🗺️ Roadmap

### Phase 1 (Current) ✅

- [x] Basic app structure
- [x] Firebase integration
- [x] Map integration
- [x] Authentication
- [x] Real-time dashboard

### Phase 2 (Future)

- [ ] Route polylines on map
- [ ] Real-time GPS tracking
- [ ] Push notifications
- [ ] Vehicle status updates
- [ ] Historical analytics

### Phase 3 (Future)

- [ ] Traffic signal integration
- [ ] Multi-language support
- [ ] Offline mode
- [ ] Vehicle photos upload
- [ ] Admin panel

---

## 📄 License

This project is for educational purposes. Modify as needed for your use case.

---

## 🤝 Contributing

This is a complete rebuild. To contribute:

1. Fork the repository
2. Create feature branch
3. Follow existing code style
4. Test thoroughly
5. Submit pull request

---

## 📞 Support

### Getting Help

1. Check [QUICKSTART_CHECKLIST.md](QUICKSTART_CHECKLIST.md) for setup issues
2. Check [SMART_MOTION_SETUP.md](SMART_MOTION_SETUP.md) for detailed troubleshooting
3. Review Logcat for runtime errors
4. Check Firebase Console for backend issues

### Common Issues

**Build fails?**
→ Sync Gradle + Rebuild

**Hilt errors?**
→ Restart Android Studio

**Map not showing?**
→ Check internet connection

**Login fails?**
→ Create official account in Firebase Console

---

## 🎉 Acknowledgments

- **Material Design 3**: Modern design system
- **Firebase**: Real-time backend infrastructure
- **MapLibre**: Open-source mapping
- **OpenStreetMap**: Free map tiles
- **Jetpack Compose**: Modern Android UI

---

## 📊 Stats

- **Files Created**: 20+
- **Lines of Code**: ~3,000+
- **Screens**: 6
- **Dependencies**: 15+
- **Min SDK**: 26 (Android 8.0)
- **Target SDK**: 36 (Android 14)

---

**Built with ❤️ using modern Android development practices**

**Version**: 1.0.0  
**Last Updated**: 2025  
**Status**: ✅ Production Ready
