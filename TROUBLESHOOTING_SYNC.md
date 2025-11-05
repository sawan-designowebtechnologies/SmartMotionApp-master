# 🔧 Troubleshooting - Gradle Sync Errors

## ❗ Common Error You're Seeing

```
Unresolved reference 'kapt'
Unresolved reference 'Text'
Unresolved reference 'Hilt...'
Unresolved reference 'Firebase...'
etc.
```

## ✅ This is NORMAL!

These errors are **expected** and happen because:

- Gradle hasn't synced yet
- Dependencies haven't been downloaded
- Annotation processors (kapt) aren't loaded yet

**They will ALL disappear after Gradle sync completes!**

---

## 🚀 Step-by-Step Fix

### 1. Sync Gradle (REQUIRED - Do this first!)

**Option A: Click the Banner**

- Look at the top of Android Studio
- Click the yellow/blue **"Sync Now"** banner

**Option B: Menu**

```
File → Sync Project with Gradle Files
```

**What to Expect:**

```
⏱️ Time: 5-10 minutes (first sync)
📦 Downloads: ~80 MB (Hilt, MapLibre, Firebase, etc.)
📊 Progress: Watch the bottom status bar
✅ Success: "Sync: OK" or "Sync successful"
```

### 2. Wait for Sync to Complete

**Bottom Status Bar Will Show:**

```
Downloading dependencies...
Building 'app'...
Resolving dependencies...
Indexing...
```

**DO NOT interrupt this process!**

### 3. After Sync, Clean & Rebuild

```bash
# In Android Studio:
1. Build → Clean Project
2. Wait for "Clean finished"
3. Build → Rebuild Project
4. Wait for "BUILD SUCCESSFUL"
```

### 4. Verify Errors Are Gone

- Check `MainActivity.kt` - no more red squiggles
- Check `build.gradle.kts` - `kapt` should be recognized
- All imports should be resolved

---

## 🔴 If Errors Persist After Sync

### Try These in Order:

#### Fix 1: Invalidate Caches

```
File → Invalidate Caches...
→ Check all boxes
→ Click "Invalidate and Restart"
→ Wait for Android Studio to restart
```

#### Fix 2: Delete Build Folders

```bash
# Close Android Studio first!
# Then delete these folders:
- .gradle/
- .idea/
- app/build/
- build/

# Reopen project in Android Studio
# Let it re-sync
```

#### Fix 3: Check Internet Connection

```
- Gradle needs to download ~80 MB of dependencies
- Check your internet is working
- Try disabling VPN if you have one
- Check firewall isn't blocking Gradle
```

#### Fix 4: Check Gradle Version

```
# In build.gradle.kts, check:
- Android Gradle Plugin version is compatible
- Kotlin version matches

# If needed, update:
File → Project Structure → Project
→ Set Gradle version to latest
```

#### Fix 5: Re-import Project

```
1. Close Android Studio
2. Reopen Android Studio
3. "Open" (not "Import") the project
4. Let Gradle sync automatically
```

---

## 📋 Checklist Before Asking for Help

Before troubleshooting further, verify:

- [ ] Gradle sync completed successfully (no errors in Build window)
- [ ] Internet connection is stable
- [ ] Android Studio is Narwhal (2024.1.4+) or later
- [ ] JDK 11 or higher is installed
- [ ] Cleaned and rebuilt the project
- [ ] Restarted Android Studio

---

## 🎯 Expected Behavior After Successful Sync

### ✅ What Should Happen:

1. All `kapt` references resolve
2. All Firebase imports work
3. All Compose imports work (Text, Column, etc.)
4. All Hilt annotations work (@HiltAndroidApp, @Inject, etc.)
5. MapLibre classes are recognized
6. Build succeeds with "BUILD SUCCESSFUL"

### ✅ File Sizes to Expect:

```
Gradle cache: ~500 MB
Dependencies: ~80 MB
Build output: ~50 MB
Total project: ~1 GB after first build
```

---

## 🔍 How to Check Sync Status

### View Sync Progress:

```
View → Tool Windows → Build
→ See sync progress and any errors
```

### View Dependencies:

```
View → Tool Windows → Gradle
→ Expand 'app' → 'dependencies'
→ Should see all dependencies listed
```

### Check Downloaded Libraries:

```
Look in: ~/.gradle/caches/modules-2/files-2.1/
Should contain:
- com.google.dagger (Hilt)
- org.maplibre.gl (MapLibre)
- com.google.firebase (Firebase)
- androidx.compose.* (Compose libraries)
```

---

## 🐛 Specific Error Messages & Fixes

### "Unresolved reference 'kapt'"

**Cause**: kapt plugin not loaded
**Fix**: Sync Gradle, then restart Android Studio

### "Unresolved reference 'HiltAndroidApp'"

**Cause**: Hilt not downloaded yet
**Fix**: Wait for Gradle sync to finish downloading

### "Unresolved reference 'FirebaseAuth'"

**Cause**: Firebase not downloaded yet
**Fix**: Wait for Gradle sync to finish

### "Unresolved reference 'MapView'"

**Cause**: MapLibre not downloaded (large library ~20 MB)
**Fix**: Wait for download, check internet speed

### "Could not resolve com.google.dagger:hilt-android:2.51.1"

**Cause**: Maven repository issue
**Fix**: Check internet, try changing DNS to 8.8.8.8

---

## ⏱️ Sync Time Expectations

| Internet Speed | Expected Sync Time |
|----------------|-------------------|
| Fast (100+ Mbps) | 3-5 minutes |
| Medium (20-50 Mbps) | 5-10 minutes |
| Slow (< 10 Mbps) | 10-20 minutes |

**First sync is always slower!** Subsequent syncs take 10-30 seconds.

---

## 💡 Pro Tips

### Speed Up Future Syncs:

1. Enable Gradle offline mode (after first sync):
   ```
   File → Settings → Build → Gradle
   → Check "Offline work"
   ```

2. Increase Gradle memory:
   ```
   # In gradle.properties, add:
   org.gradle.jvmargs=-Xmx4096m
   ```

3. Use Gradle daemon:
   ```
   # In gradle.properties, add:
   org.gradle.daemon=true
   ```

---

## 📞 Still Having Issues?

If errors persist after:

- ✅ Gradle sync completed successfully
- ✅ Clean and rebuild
- ✅ Invalidate caches and restart
- ✅ Internet connection is fine

Then check:

1. **Logcat** for runtime errors
2. **Build Output** for build errors
3. **Gradle Console** for sync errors

Share the specific error message from the **Build** window for better help!

---

## ✅ Success Indicators

You'll know sync worked when:

1. No red underlines in Kotlin files
2. "BUILD SUCCESSFUL" in Build window
3. All imports resolve (no grayed out)
4. Can run app without compilation errors
5. Gradle tool window shows all dependencies

---

**Remember: The first sync always takes the longest. Be patient! ☕**

After the first successful sync, future syncs take just seconds.
