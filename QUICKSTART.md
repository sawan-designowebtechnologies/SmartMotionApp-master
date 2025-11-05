# Quick Start Guide - Smart Traffic System

This guide will help you get the Smart Traffic system running in **5 minutes**!

## ⚡ Quick Setup (TL;DR)

### Backend (Terminal 1)

```bash
cd backend
pip install -r requirements.txt
python app.py
```

### Android App (Android Studio)

1. Open project in Android Studio
2. Update IP in `RetrofitClient.kt` → Line 18
3. Run on device/emulator

---

## 📋 Prerequisites Checklist

- [ ] Python 3.8+ installed
- [ ] Android Studio installed
- [ ] YOLO model file (`best.pt`) available
- [ ] Android device/emulator ready

---

## 🚀 Step-by-Step Setup

### Part 1: Backend Setup (5 minutes)

#### 1. Install Dependencies

```bash
cd backend
pip install -r requirements.txt
```

**If you encounter errors**, try:

```bash
pip install --upgrade pip
pip install -r requirements.txt --no-cache-dir
```

#### 2. Add YOLO Model

Place your `best.pt` file in the `backend` directory:

```
backend/
├── app.py
├── best.pt  ← Your model file here
└── requirements.txt
```

#### 3. Create Directories

```bash
# Windows PowerShell
mkdir static, uploads, static\outputs

# Mac/Linux
mkdir -p static uploads static/outputs
```

#### 4. (Optional) Add Sample Videos

If you have test videos, place them in `static/`:

- `static/lane1.mp4`
- `static/lane2.mp4`
- `static/lane3.mp4`
- `static/lane4.mp4`

#### 5. Start Server

```bash
python app.py
```

You should see:

```
* Running on http://0.0.0.0:5000
```

#### 6. Get Your IP Address

**Windows:**

```bash
ipconfig
# Look for "IPv4 Address" (e.g., 192.168.1.100)
```

**Mac/Linux:**

```bash
ifconfig
# or
ip addr
# Look for your local network IP
```

**Save this IP address** - you'll need it for the Android app!

---

### Part 2: Android App Setup (2 minutes)

#### 1. Open in Android Studio

- Launch Android Studio
- File → Open → Select the project directory
- Wait for Gradle sync to complete

#### 2. Update Backend URL

Open: `app/src/main/java/com/cc/SmartTraffic/data/api/RetrofitClient.kt`

**Line 18**, change:

```kotlin
private const val BASE_URL = "http://10.0.2.2:5000/"
```

To your IP address:

```kotlin
private const val BASE_URL = "http://YOUR_IP_HERE:5000/"
// Example: "http://192.168.1.100:5000/"
```

**Important Notes:**

- **For Android Emulator**: Keep `http://10.0.2.2:5000/`
- **For Physical Device**: Use your computer's IP (from Step 6 above)
- **Don't forget** the trailing slash `/`

#### 3. Sync Gradle

- File → Sync Project with Gradle Files
- Wait for sync to complete

#### 4. Run the App

- Connect Android device **OR** start emulator
- Click green "Run" button (▶️)
- Wait for app to install and launch

---

## ✅ Verify Everything Works

### 1. Check Backend

Open browser and visit: `http://localhost:5000/api/health`

You should see:

```json
{
  "status": "ok",
  "message": "Smart Traffic API is running",
  "timestamp": "2024-..."
}
```

### 2. Check Android App

- App should launch with "Smart Traffic" home screen
- Look for green "Backend Connected" indicator at bottom
- If red "Backend Disconnected", check your IP address

### 3. Test Analysis

1. In the app, tap "Analyze Default Lanes"
2. Tap "Start Analysis"
3. Wait for processing (this takes time!)
4. View results with vehicle counts and signal timings

---

## 🐛 Common Issues & Fixes

### ❌ "Backend Disconnected" in App

**Solution 1**: Check IP Address

```kotlin
// In RetrofitClient.kt, make sure BASE_URL matches your backend
private const val BASE_URL = "http://192.168.1.100:5000/"  // Your actual IP
```

**Solution 2**: Check Same Network

- Computer and phone must be on **same WiFi network**
- Disable VPN if running

**Solution 3**: Check Firewall

```bash
# Windows: Allow Python through firewall
# Settings → Windows Security → Firewall → Allow an app
```

### ❌ "ModuleNotFoundError" in Backend

**Solution**:

```bash
pip install -r requirements.txt

# If still failing, install individually:
pip install flask flask-cors ultralytics opencv-python deep-sort-realtime torch
```

### ❌ "FileNotFoundError: best.pt"

**Solution**: Make sure `best.pt` is in the `backend` folder:

```bash
ls backend/best.pt  # Should show the file
```

### ❌ "Address already in use" (Port 5000)

**Solution**:

```bash
# Windows
netstat -ano | findstr :5000
taskkill /PID <PID_NUMBER> /F

# Mac/Linux
lsof -i :5000
kill -9 <PID>
```

### ❌ App crashes on startup

**Solution 1**: Check AndroidManifest.xml has:

```xml
<uses-permission android:name="android.permission.INTERNET" />
```

**Solution 2**: Invalidate Android Studio cache:

- File → Invalidate Caches → Invalidate and Restart

---

## 📱 Using the App

### Home Screen

- 🟢 Green indicator = Backend connected
- 🔴 Red indicator = Backend disconnected
- Tap info icon (ⓘ) for connection details

### Analyze Traffic

1. Tap "Analyze Default Lanes"
2. Tap "Start Analysis"
3. Wait for processing (⏱️ can take 2-10 minutes)
4. View results:
    - **Summary**: Total vehicles, avg wait time
    - **Signal Timings**: Green/yellow durations per lane
    - **Lane Details**: Vehicle breakdown by type

---

## 🎯 Test with Sample Request

### Using curl

```bash
curl http://localhost:5000/api/health
```

### Using Python

```python
import requests
response = requests.get('http://localhost:5000/api/health')
print(response.json())
```

### Using Browser

Visit: `http://localhost:5000/api/health`

---

## 📞 Need Help?

1. **Check logs**:
    - Backend: Look at terminal where `python app.py` is running
    - Android: Check Logcat in Android Studio

2. **Common fixes**:
    - Restart backend server
    - Clean and rebuild Android app
    - Check IP address again
    - Ensure same network

3. **Still stuck?**
    - Check the detailed README.md
    - Look at backend/README.md for API details

---

## 🎉 Success!

If you see:

- ✅ Backend server running
- ✅ App shows green "Backend Connected"
- ✅ Can analyze traffic and see results

**Congratulations!** Your Smart Traffic system is working! 🚦🎊

---

## 🚀 Next Steps

- Add your own traffic videos
- Customize signal timing parameters in `backend/app.py`
- Modify UI colors in `app/src/main/java/com/cc/SmartTraffic/ui/theme/`
- Deploy to production server
- Share with others!

---

**Made with ❤️ for smarter cities**
