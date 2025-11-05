# Smart Motion - Setup Guide

## Overview

Smart Motion is a modern Android traffic management system built with Kotlin, Jetpack Compose, and
Firebase. It allows emergency vehicles to register routes and traffic officials to monitor them in
real-time.

## Tech Stack

- **Language**: Kotlin
- **UI Framework**: Jetpack Compose with Material 3
- **Architecture**: MVVM (Model-View-ViewModel)
- **Dependency Injection**: Hilt
- **Backend**: Firebase (Firestore + Authentication)
- **Maps**: MapLibre (OpenStreetMap)
- **Navigation**: Jetpack Navigation Compose
- **Minimum SDK**: 26 (Android 8.0)
- **Target SDK**: 36

## Project Structure

```
app/src/main/java/com/cc/SmartTraffic/
├── SmartMotionApp.kt                 # Application class with @HiltAndroidApp
├── MainActivity.kt                   # Main activity with @AndroidEntryPoint
├── data/
│   ├── model/
│   │   ├── EmergencyVehicle.kt      # Vehicle data model
│   │   └── UiState.kt               # UI state sealed classes
│   └── repository/
│       ├── VehicleRepository.kt     # Firestore operations
│       └── AuthRepository.kt        # Firebase Auth operations
├── di/
│   └── AppModule.kt                 # Hilt dependency injection module
├── ui/
│   ├── navigation/
│   │   └── NavGraph.kt              # Navigation setup
│   ├── screens/
│   │   ├── SplashScreen.kt          # Splash screen
│   │   ├── RoleSelectionScreen.kt   # Role selection
│   │   ├── RegistrationScreen.kt    # Vehicle registration
│   │   ├── MapScreen.kt             # Map with destination selection
│   │   ├── LoginScreen.kt           # Official login
│   │   └── DashboardScreen.kt       # Dashboard with vehicle list
│   ├── theme/
│   │   ├── Color.kt                 # Material 3 colors
│   │   ├── Theme.kt                 # Theme setup
│   │   └── Type.kt                  # Typography
│   └── viewmodel/
│       ├── VehicleViewModel.kt      # Vehicle management
│       └── AuthViewModel.kt         # Authentication
└── utils/
    └── PermissionHelper.kt          # Location permission helper
```

## Setup Instructions

### 1. Prerequisites

- Android Studio Narwhal (2024.1.4+) or later
- JDK 11 or higher
- Firebase project (create at https://console.firebase.google.com)

### 2. Firebase Setup

#### Create Firebase Project

1. Go to [Firebase Console](https://console.firebase.google.com)
2. Create a new project or use existing one
3. Add Android app with package name: `com.cc.SmartTraffic`

#### Enable Firebase Services

**Firestore:**

1. Go to Firestore Database
2. Create database in production mode
3. Set security rules:

```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /emergency_vehicles/{document=**} {
      allow read: if request.auth != null;
      allow write: if true; // Allow emergency drivers to register
    }
  }
}
```

**Authentication:**

1. Go to Authentication
2. Enable Email/Password sign-in method
3. Create test official account:
    - Email: `official@smartmotion.com`
    - Password: `Test@1234`

#### Download google-services.json

1. In Firebase Console, go to Project Settings
2. Download `google-services.json`
3. Place it in `app/` directory (already done: `app/google-services.json`)

### 3. Build and Run

#### Sync Project

1. Open project in Android Studio
2. Click **File → Sync Project with Gradle Files**
3. Wait for dependencies to download (especially MapLibre and Hilt)

#### Run on Device/Emulator

1. Connect Android device or start emulator (API 26+)
2. Click **Run** button or press `Shift + F10`
3. Select target device

### 4. Testing Location Permissions

For location features to work:

**On Emulator:**

- Use Extended Controls (3 dots) → Location
- Set custom location or use pre-defined locations

**On Real Device:**

- Grant location permissions when prompted
- Ensure GPS is enabled

## App Flow

### 1. Splash Screen

- Shows app logo and name
- Auto-navigates to Role Selection after 2 seconds

### 2. Role Selection

Choose between:

- **Emergency Driver** → Register vehicle and route
- **Traffic Official** → View dashboard

### 3. Emergency Driver Flow

#### Step 1: Registration

Fill in vehicle details:

- Vehicle Number (e.g., "AMB-123")
- Vehicle Type (Ambulance, Fire Truck, Police, Other)
- Driver Name
- Contact Number

Click **Proceed to Map**

#### Step 2: Map Selection

- Tap anywhere on map to select destination
- Coordinates display at bottom
- Click **Confirm Route** floating button
- Vehicle is saved to Firestore
- Returns to Role Selection

### 4. Traffic Official Flow

#### Step 1: Login

- Email: `official@smartmotion.com`
- Password: `Test@1234`
- Click **Login**

#### Step 2: Dashboard

- Real-time list of active emergency vehicles
- Each card shows:
    - Vehicle number
    - Vehicle type (badge)
    - Driver name
    - Contact number
    - Destination coordinates
    - Registration timestamp
- Pull to refresh or click refresh icon
- Click logout to sign out

## Firebase Data Structure

### Collection: `emergency_vehicles`

Document structure:

```json
{
  "id": "auto-generated-id",
  "vehicleNumber": "AMB-123",
  "vehicleType": "AMBULANCE",
  "driverName": "John Doe",
  "contactNumber": "+1234567890",
  "destination": {
    "latitude": 40.7128,
    "longitude": -74.0060
  },
  "destinationAddress": "40.712800, -74.006000",
  "timestamp": 1234567890000,
  "status": "ACTIVE"
}
```

## Features

### Material 3 Design

- Modern color scheme (Primary Blue #1565C0, Secondary Red #EF5350)
- Dynamic colors (Material You) on Android 12+
- Dark mode support
- Rounded corners and elevation
- Smooth animations

### Real-time Updates

- Dashboard auto-updates when new vehicles are registered
- Uses Firestore real-time listeners (Flow)

### Clean Architecture

- **Repository Layer**: Data operations isolated
- **ViewModel Layer**: Business logic and state management
- **UI Layer**: Compose screens (stateless)
- **Dependency Injection**: Hilt provides all dependencies

### MapLibre Integration

- OpenStreetMap tiles (no API key needed)
- Tap-to-select destination
- Shows coordinates in real-time
- Lifecycle-aware (proper cleanup)

### Permission Handling

- Runtime location permission requests
- Permission helper utility
- Graceful handling when denied

## Key Dependencies

```kotlin
// Compose & Material 3
androidx.compose.material3
androidx.compose.material:material-icons-extended

// Navigation
androidx.navigation:navigation-compose:2.8.4

// Hilt DI
com.google.dagger:hilt-android:2.51.1
androidx.hilt:hilt-navigation-compose:1.2.0

// Firebase
com.google.firebase:firebase-auth
com.google.firebase:firebase-firestore
com.google.firebase:firebase-analytics

// MapLibre
org.maplibre.gl:android-sdk:11.2.0

// Location
com.google.android.gms:play-services-location:21.3.0

// Coroutines
org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0
```

## Troubleshooting

### Build Errors

**Issue**: Hilt annotations not recognized

- **Solution**: Sync project and rebuild. Ensure kapt plugin is applied.

**Issue**: MapLibre classes not found

- **Solution**: Sync Gradle. MapLibre is ~20MB, may take time to download.

**Issue**: Firebase initialization fails

- **Solution**: Verify `google-services.json` is in `app/` directory

### Runtime Errors

**Issue**: Map not displaying

- **Solution**: Check internet connection (MapLibre needs to download tiles)

**Issue**: Login fails

- **Solution**:
    1. Verify official account exists in Firebase Console
    2. Check Firebase Authentication is enabled
    3. Ensure Firestore rules allow reads

**Issue**: Location permission denied

- **Solution**: Grant manually in Settings → Apps → Smart Motion → Permissions

**Issue**: Vehicles not appearing in dashboard

- **Solution**:
    1. Check Firestore security rules
    2. Verify official is logged in
    3. Register a test vehicle as Emergency Driver

## Testing Checklist

- [ ] Splash screen displays and auto-navigates
- [ ] Role selection buttons work
- [ ] Registration form validates inputs
- [ ] Vehicle type selection works
- [ ] Map displays and responds to taps
- [ ] Destination coordinates update correctly
- [ ] Vehicle saves to Firestore successfully
- [ ] Login with valid credentials works
- [ ] Dashboard displays registered vehicles
- [ ] Dashboard auto-updates with new vehicles
- [ ] Logout returns to role selection
- [ ] Dark mode theme applies correctly
- [ ] App works on Android 8.0+ devices

## Future Enhancements

Potential features to add:

1. **Route polylines** on map showing vehicle path
2. **Real-time vehicle tracking** with GPS updates
3. **Push notifications** to officials when new vehicle registers
4. **Traffic signal integration** to prioritize emergency vehicles
5. **Historical data** and analytics
6. **Vehicle status updates** (en route, arrived, completed)
7. **Multi-language support**
8. **Offline mode** with local caching
9. **Vehicle photos/documents** upload
10. **Map clustering** for multiple nearby vehicles

## Support

For issues or questions:

- Check Firebase Console logs
- Review Logcat in Android Studio
- Verify all setup steps completed
- Ensure minimum SDK version met

---

**Version**: 1.0
**Last Updated**: 2025
**Target IDE**: Android Studio Narwhal (2024.1.4+)
