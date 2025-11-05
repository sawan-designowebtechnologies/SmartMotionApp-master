# Smart Motion - Quick Start Checklist

## ⚡ Get Running in 15 Minutes

Follow this checklist to build and run your app immediately.

---

## ☑️ Step 1: Open Project (2 min)

- [ ] Open Android Studio Narwhal (2024.1.4+)
- [ ] Click **File → Open**
- [ ] Navigate to project directory: `C:/Users/kamal/AndroidStudioProjects/ST`
- [ ] Click **OK** and wait for project to load

---

## ☑️ Step 2: Sync Gradle (5-10 min)

- [ ] Wait for automatic Gradle sync to start
- [ ] If not automatic, click **File → Sync Project with Gradle Files**
- [ ] Watch progress in bottom status bar
- [ ] Wait for "Sync successful" message

**Expected Downloads:**

- Hilt compiler (~15 MB)
- MapLibre SDK (~20 MB)
- Firebase libraries (~30 MB)
- Kotlin compiler plugins

**⏱️ First sync can take 5-10 minutes with good internet**

---

## ☑️ Step 3: Firebase Setup (5 min)

### Option A: Quick Test (Skip Firebase temporarily)

- [ ] Comment out Firebase calls in code
- [ ] Test UI flow without backend
- [ ] Come back to this later

### Option B: Full Setup (Recommended)

1. **Go to Firebase Console**
    - [ ] Open https://console.firebase.google.com
    - [ ] Sign in with Google account

2. **Create/Select Project**
    - [ ] Click "Add Project" or select existing
    - [ ] Name: "Smart Motion" (or any name)
    - [ ] Disable Google Analytics (optional)
    - [ ] Click "Create Project"

3. **Add Android App**
    - [ ] Click Android icon
    - [ ] Package name: `com.cc.SmartTraffic`
    - [ ] Click "Register app"
    - [ ] Download `google-services.json`
    - [ ] Replace existing file in `app/` directory
    - [ ] Click "Next" until done

4. **Enable Firestore**
    - [ ] In Firebase Console, go to **Firestore Database**
    - [ ] Click "Create database"
    - [ ] Select "Start in production mode"
    - [ ] Choose location (e.g., us-central)
    - [ ] Click "Enable"

5. **Set Firestore Rules**
    - [ ] Click "Rules" tab
    - [ ] Replace with:
   ```javascript
   rules_version = '2';
   service cloud.firestore {
     match /databases/{database}/documents {
       match /emergency_vehicles/{document=**} {
         allow read: if request.auth != null;
         allow write: if true;
       }
     }
   }
   ```
    - [ ] Click "Publish"

6. **Create Firestore Composite Index** ⚠️ **CRITICAL - Prevents Dashboard Crash**
   - [ ] Go to **Firestore Database** → **Indexes** tab
   - [ ] Click "Create Index"
   - [ ] Configure:
     ```
     Collection ID: emergency_vehicles
     
     Field 1:
     - Field path: status
     - Order: Ascending
     
     Field 2:
     - Field path: timestamp
     - Order: Descending
     
     Query scope: Collection
     ```
   - [ ] Click "Create"
   - [ ] Wait for "Index Status: Enabled" (1-3 minutes)
   - [ ] **Why needed?** The dashboard query filters by `status` and sorts by `timestamp`, which
     requires a composite index

7. **Enable Authentication**
    - [ ] Go to **Authentication**
    - [ ] Click "Get started"
    - [ ] Select "Email/Password"
    - [ ] Enable it
    - [ ] Click "Save"

8. **Create Test Official Account**
    - [ ] Click "Users" tab
    - [ ] Click "Add user"
    - [ ] Email: `official@smartmotion.com`
    - [ ] Password: `Test@1234`
    - [ ] Click "Add user"

---

## ☑️ Step 4: Build Project (2 min)

- [ ] Click **Build → Clean Project**
- [ ] Wait for clean to finish
- [ ] Click **Build → Rebuild Project**
- [ ] Watch build progress in bottom pane
- [ ] Verify "BUILD SUCCESSFUL"

---

## ☑️ Step 5: Run App (1 min)

### On Emulator:

- [ ] Click **Tools → Device Manager**
- [ ] Create new device if needed (Pixel 5, API 33+)
- [ ] Start emulator
- [ ] Wait for emulator to boot
- [ ] Click **Run** button (green triangle) or `Shift + F10`
- [ ] Select emulator from list
- [ ] Click "OK"

### On Physical Device:

- [ ] Enable Developer Options on phone
    - Settings → About Phone → Tap "Build Number" 7 times
- [ ] Enable USB Debugging
    - Settings → Developer Options → USB Debugging ON
- [ ] Connect phone via USB
- [ ] Allow USB debugging prompt on phone
- [ ] Click **Run** button
- [ ] Select your device
- [ ] Click "OK"

---

## ☑️ Step 6: Test App Flow (5 min)

### Test 1: Emergency Driver Flow

- [ ] App opens to splash screen
- [ ] Auto-navigates to role selection (2 seconds)
- [ ] Tap "Emergency Driver" card
- [ ] Fill in registration form:
    - Vehicle Number: `AMB-123`
    - Select: Ambulance
    - Driver Name: `John Doe`
    - Contact: `1234567890`
- [ ] Tap "Proceed to Map"
- [ ] Map loads with OSM tiles
- [ ] Tap anywhere on map
- [ ] See coordinates at bottom
- [ ] Tap green "Confirm Route" FAB
- [ ] See "Vehicle registered successfully!" toast
- [ ] Back to role selection

### Test 2: Traffic Official Flow

- [ ] Tap "Traffic Official" card
- [ ] Enter credentials:
    - Email: `official@smartmotion.com`
    - Password: `Test@1234`
- [ ] Tap "Login"
- [ ] Dashboard loads
- [ ] See registered vehicle card
- [ ] Verify vehicle details display
- [ ] Tap refresh icon (should update)
- [ ] Tap logout icon
- [ ] Back to role selection

---

## ☑️ Troubleshooting

### Build Fails

**Error: "Hilt not found"**

- [ ] Sync Gradle again
- [ ] Clean and rebuild
- [ ] Restart Android Studio

**Error: "MapLibre classes not found"**

- [ ] Check internet connection
- [ ] Sync Gradle (MapLibre is 20MB)
- [ ] Wait for download to complete

**Error: "google-services.json not found"**

- [ ] Verify file is in `app/` directory (not in `app/src`)
- [ ] Check filename is exactly `google-services.json`
- [ ] Sync Gradle

### Runtime Errors

**App crashes on launch**

- [ ] Check Logcat for errors
- [ ] Verify minSdk is 26+
- [ ] Check device API level is 26+

**App crashes when clicking "Proceed to Map"**

**Most Likely Causes:**

1. **MapLibre SDK not downloaded**
   - [ ] Check Gradle sync completed successfully
   - [ ] Look for "MapLibre" in Gradle console during sync
   - [ ] Verify internet connection during sync

2. **Missing location permissions**
   - [ ] Grant location permissions when prompted
   - [ ] Check device Settings → Apps → Smart Motion → Permissions
   - [ ] Enable "Location" permission

3. **Internet connection required**
   - [ ] Map tiles download from OpenStreetMap
   - [ ] Ensure device has active internet connection
   - [ ] Try disabling VPN if using one

4. **MapLibre initialization error**
   - [ ] Check Logcat for "MapScreen" errors
   - [ ] Look for "Error creating MapView" message
   - [ ] If "style.json" error, check internet connection

**Debug Steps:**

1. Open Logcat: `View → Tool Windows → Logcat`
2. Filter by: `MapScreen`
3. Look for errors starting with "Error creating MapView" or "Error loading map style"
4. Common errors:
   - "Failed to load map style" → Internet issue
   - "Permission denied" → Grant location permissions
   - "MapLibre not found" → Gradle sync incomplete

**Quick Fix:**

- Clean and rebuild project
- Grant all permissions
- Ensure stable internet
- Check that MapLibre downloaded (look in `External Libraries` in Android Studio)

**App crashes when registering vehicle**

- [ ] Check Logcat for "FAILED_PRECONDITION" error
- [ ] **Most likely cause**: Missing Firestore composite index
- [ ] **Fix**: Create the composite index in Step 3.6 above
- [ ] If error shows a Firebase Console link, click it to auto-create index
- [ ] Wait 1-3 minutes for index to build
- [ ] Retry registering vehicle

**Map doesn't display**

- [ ] Check internet connection (map tiles download from OSM)
- [ ] Grant location permissions if prompted
- [ ] Check Logcat for MapLibre errors

**Login fails**

- [ ] Verify official account exists in Firebase Console
- [ ] Check email/password exactly match
- [ ] Ensure Authentication is enabled in Firebase

**Dashboard empty or crashes**

- [ ] **Critical**: Ensure composite index is created (Step 3.6)
- [ ] Register a vehicle first as Emergency Driver
- [ ] Check Firestore rules allow reads
- [ ] Check internet connection
- [ ] Look for Firestore errors in Logcat
- [ ] Check Logcat for "requires an index" error

**Location permission denied**

- [ ] Go to device Settings → Apps → Smart Motion → Permissions
- [ ] Enable Location permissions
- [ ] Restart app

---

## ✅ Success Criteria

You've successfully set up the app if you can:

- ✅ Build project without errors
- ✅ Run app on device/emulator
- ✅ Navigate through splash → role selection
- ✅ Register a vehicle with map destination
- ✅ Login as official
- ✅ View registered vehicle in dashboard

---

## 📞 Need Help?

### Check These First:

1. **Logcat**: View → Tool Windows → Logcat (for runtime errors)
2. **Build Output**: View → Tool Windows → Build (for build errors)
3. **Firebase Console**: Check Firestore data and Auth users

### Common Quick Fixes:

- **90% of issues**: Sync Gradle + Rebuild
- **Hilt errors**: Restart Android Studio
- **Firebase errors**: Verify `google-services.json` placement
- **Map errors**: Check internet connection
- **Crash on register**: Create Firestore composite index (Step 3.6)

### Documentation:

- `SMART_MOTION_SETUP.md` - Detailed setup guide
- `ARCHITECTURE.md` - Code structure explained
- `FRONTEND_REBUILD_SUMMARY.md` - Complete overview

---

## 🎯 Next Steps After Setup

Once everything works:

1. **Customize Colors**
    - Edit `ui/theme/Color.kt`
    - Change primary/secondary colors

2. **Add Features**
    - Implement vehicle detail screen
    - Add route visualization on map
    - Implement real-time tracking

3. **Deploy**
    - Generate signed APK
    - Test on multiple devices
    - Submit to Play Store

---

**Estimated Total Time: 15-30 minutes**

- Sync: 5-10 min
- Firebase: 5 min
- Build: 2 min
- Test: 5 min
- Troubleshooting: 0-10 min

**Good luck! 🚀**
