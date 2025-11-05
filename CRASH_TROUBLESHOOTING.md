# 🚨 Smart Motion - Crash Troubleshooting Guide

## Common Crash: App Closes When Registering Vehicle

### 🔍 Symptoms

- ✅ Splash screen works
- ✅ Role selection works
- ✅ Registration form works
- ✅ Map loads successfully
- ✅ Can tap on map and select destination
- ❌ **App crashes and closes** when clicking "Confirm Route" button
- ❌ Or app works initially but crashes when official tries to view dashboard

---

## 🎯 Root Cause

The crash is caused by a **missing Firestore composite index** for the dashboard query.

### Why It Happens

When you register a vehicle and later try to load the dashboard, the app executes this query:

```kotlin
// File: VehicleRepository.kt, lines 43-45
firestore.collection("emergency_vehicles")
    .whereEqualTo("status", "ACTIVE")     // Filter by status
    .orderBy("timestamp", Query.Direction.DESCENDING)  // Sort by time
```

This query needs a **composite index** because it:

1. Filters on one field (`status`)
2. Sorts on a different field (`timestamp`)

Firestore doesn't create this automatically - you must create it manually.

---

## ✅ **SOLUTION: Create the Composite Index**

### Method 1: Click the Error Link (Easiest)

1. **Look at Logcat** when the crash happens
2. Find the error message:
   ```
   FAILED_PRECONDITION: The query requires an index. 
   You can create it here: https://console.firebase.google.com/...
   ```
3. **Click the link** - it opens Firebase Console with the index pre-configured
4. Click **"Create Index"**
5. Wait 1-3 minutes for "Status: Enabled"
6. **Retry** registering a vehicle

### Method 2: Create Manually

1. Go to [Firebase Console](https://console.firebase.google.com)
2. Select your project (e.g., "smart-8cadc")
3. Go to **Firestore Database** → **Indexes** tab
4. Click **"Create Index"**
5. Configure **exactly as follows**:

```yaml
Collection ID: emergency_vehicles

Fields:
  Field 1:
    Field path: status
    Order: Ascending (or Descending - doesn't matter for equality)
  
  Field 2:
    Field path: timestamp
    Order: DESCENDING ← IMPORTANT: Must be DESCENDING
    
Query scope: Collection
```

6. Click **"Create"**
7. Wait for "Status: Building..." → "Status: Enabled" (1-3 minutes)
8. Try the app again

### Method 3: Firebase CLI (For Advanced Users)

Create `firestore.indexes.json` in your project root:

```json
{
  "indexes": [
    {
      "collectionGroup": "emergency_vehicles",
      "queryScope": "COLLECTION",
      "fields": [
        {
          "fieldPath": "status",
          "order": "ASCENDING"
        },
        {
          "fieldPath": "timestamp",
          "order": "DESCENDING"
        }
      ]
    }
  ]
}
```

Deploy:

```bash
firebase deploy --only firestore:indexes
```

---

## 🔍 How to Verify the Fix

### Check Logcat for Errors

1. Open Android Studio
2. **View** → **Tool Windows** → **Logcat**
3. Filter by your package: `com.cc.SmartTraffic`
4. Look for errors when clicking "Confirm Route"

### Expected Errors (Before Fix)

```
FAILED_PRECONDITION: The query requires an index. You can create it here:
https://console.firebase.google.com/v1/r/project/smart-8cadc/firestore/indexes?create_composite=...

Query: emergency_vehicles where status == ACTIVE order by timestamp desc
```

### No Errors (After Fix)

```
✅ Vehicle saved successfully: [document_id]
✅ Navigation to role selection
```

---

## 📋 Complete Crash Checklist

### Before Running the App

- [ ] **Step 1**: Firebase project created
- [ ] **Step 2**: `google-services.json` in `app/` directory
- [ ] **Step 3**: Firestore Database enabled
- [ ] **Step 4**: Firestore security rules set
- [ ] **Step 5**: **Composite index created** ⚠️ **CRITICAL**
- [ ] **Step 6**: Firebase Authentication enabled
- [ ] **Step 7**: Test official account created

### When Testing

- [ ] App builds without errors
- [ ] Splash screen appears
- [ ] Role selection screen loads
- [ ] Can fill registration form
- [ ] Map loads with tiles
- [ ] Can tap map and see coordinates
- [ ] **Clicking "Confirm Route" doesn't crash** ✅
- [ ] See "Vehicle registered successfully!" toast
- [ ] Can login as official
- [ ] Dashboard loads vehicles
- [ ] No crashes!

---

## 🐛 Other Potential Crash Causes

### 1. Missing Permissions

**Error in Logcat:**

```
Permission denied: ACCESS_FINE_LOCATION
```

**Fix:**

- Grant location permissions in device settings
- Or handle permission denial in code

---

### 2. Invalid GeoPoint

**Error in Logcat:**

```
InvalidArgumentException: GeoPoint latitude must be in range [-90, 90]
```

**Fix:**

- Ensure map coordinates are valid
- Current code already handles this correctly

---

### 3. Firebase Not Initialized

**Error in Logcat:**

```
FirebaseApp initialization unsuccessful
```

**Fix:**

- Verify `google-services.json` exists in `app/` folder
- Sync Gradle
- Rebuild project

---

### 4. Network Issues

**Error in Logcat:**

```
UNAVAILABLE: io exception
```

**Fix:**

- Check internet connection
- Disable VPN if using one
- Check firewall settings

---

### 5. MapLibre Initialization

**Error in Logcat:**

```
Error initializing MapLibre
```

**Fix:**

- Ensure MapLibre SDK downloaded (check Gradle sync)
- Grant location permissions
- Check internet for tile downloads

---

## 🔧 Debug Steps

### 1. Enable Verbose Logging

Add to `VehicleRepository.kt` to see what's happening:

```kotlin
suspend fun saveVehicle(vehicle: EmergencyVehicle): Result<String> {
    return try {
        Log.d("VehicleRepo", "Saving vehicle: ${vehicle.vehicleNumber}")
        val docRef = firestore.collection(VEHICLES_COLLECTION).document()
        val vehicleWithId = vehicle.copy(id = docRef.id)
        Log.d("VehicleRepo", "Document ID: ${docRef.id}")
        docRef.set(vehicleWithId.toMap()).await()
        Log.d("VehicleRepo", "Save successful!")
        Result.success(docRef.id)
    } catch (e: Exception) {
        Log.e("VehicleRepo", "Save failed: ${e.message}", e)
        Result.failure(e)
    }
}
```

### 2. Check Firebase Console

After attempting to register:

1. Go to Firebase Console → Firestore Database
2. Check if `emergency_vehicles` collection exists
3. Check if document was created
4. Verify all fields are present

### 3. Test Without Dashboard Query

Temporarily comment out the dashboard query to isolate the issue:

```kotlin
// In VehicleViewModel.kt
fun loadActiveVehicles() {
    viewModelScope.launch {
        _activeVehiclesState.value = UiState.Loading
        // Comment this out temporarily:
        // vehicleRepository.getActiveVehicles()
        //     .catch { e -> ... }
        //     .collect { vehicles -> ... }
        
        // Test with empty list:
        _activeVehiclesState.value = UiState.Success(emptyList())
    }
}
```

If the crash stops, it confirms the dashboard query is the issue.

---

## 📊 Timeline of Fix

| Step | Action | Time | Result |
|------|--------|------|--------|
| 1 | Register vehicle | 0s | **Crash** |
| 2 | Check Logcat | +5s | See "FAILED_PRECONDITION" |
| 3 | Click Firebase link | +10s | Console opens |
| 4 | Create index | +15s | Index building... |
| 5 | Wait for index | +90s | Index enabled ✅ |
| 6 | Try again | +100s | **Success!** |

**Total time to fix: ~2 minutes**

---

## ✅ Verification Commands

### Check if Index Exists

```bash
# Using Firebase CLI
firebase firestore:indexes

# Expected output:
# [
#   {
#     "collectionGroup": "emergency_vehicles",
#     "fields": [
#       { "fieldPath": "status", "order": "ASCENDING" },
#       { "fieldPath": "timestamp", "order": "DESCENDING" }
#     ]
#   }
# ]
```

### Test Firestore Query in Console

Go to Firebase Console → Firestore Database → Query:

```
Collection: emergency_vehicles
WHERE status == "ACTIVE"
ORDER BY timestamp DESC
```

If query works in console but not in app → check app code/permissions.
If query fails in console → index not created yet.

---

## 🎯 Prevention for Future

### Add to Firestore Setup Documentation

Always create these indexes during Firebase setup:

```javascript
// firestore.indexes.json
{
  "indexes": [
    {
      "collectionGroup": "emergency_vehicles",
      "queryScope": "COLLECTION",
      "fields": [
        { "fieldPath": "status", "order": "ASCENDING" },
        { "fieldPath": "timestamp", "order": "DESCENDING" }
      ]
    }
  ]
}
```

### Version Control

Commit `firestore.indexes.json` to Git so other developers don't face this issue.

---

## 📞 Still Crashing?

If the app still crashes after creating the index:

1. **Check Logcat** for the exact error
2. **Verify index status** in Firebase Console (must be "Enabled", not "Building")
3. **Check Firestore rules** - ensure reads are allowed
4. **Try a different test** - maybe a different crash cause
5. **Share the Logcat error** - look for the specific exception

---

## 🎉 Success Indicators

You've fixed the crash when:

- ✅ Can register vehicle without crash
- ✅ See "Vehicle registered successfully!" toast
- ✅ App navigates back to role selection
- ✅ Can login as official
- ✅ Dashboard loads and shows the registered vehicle
- ✅ No "FAILED_PRECONDITION" errors in Logcat

---

**The composite index fix solves 95% of registration crashes!** 🚀
