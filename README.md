# Smart Traffic - AI-Powered Traffic Management System

An intelligent traffic management system that uses AI/ML for vehicle detection and optimal traffic
signal timing. The system consists of a **Flask backend** for video processing and an **Android
mobile app** for real-time traffic monitoring.

## 🚀 Features

### Backend (Flask + YOLO + DeepSORT)

- 🎯 Real-time vehicle detection using YOLO
- 🚗 Multi-object tracking with DeepSORT
- 🚦 Intelligent traffic signal optimization
- 📹 Video processing and analysis
- 🌐 RESTful API for mobile/web integration
- 📊 Real-time analytics

### Android App (Kotlin + Jetpack Compose)

- 📱 Modern Material Design 3 UI
- 🔄 Real-time traffic analysis
- 📈 Visual dashboards with lane statistics
- 🚦 Signal timing displays
- 📊 Vehicle count breakdowns
- 🎨 Beautiful animations and transitions

## 📱 Screenshots

The app features:

- **Home Screen**: Main dashboard with navigation options
- **Analysis Screen**: Real-time traffic analysis with vehicle counts
- **Signal Timings**: Optimized green/yellow light durations per lane
- **Lane Details**: Individual lane statistics and breakdowns

## 🏗️ Architecture

```
┌─────────────────┐
│   Android App   │
│  (Kotlin/Compose)│
└────────┬────────┘
         │ REST API
         ▼
┌─────────────────┐
│  Flask Backend  │
│   (Python)      │
└────────┬────────┘
         │
    ┌────┴────┐
    ▼         ▼
┌──────┐  ┌──���───┐
│ YOLO │  │DeepSORT│
└──────┘  └──────┘
```

## 🛠️ Tech Stack

### Backend

- **Flask**: Web framework
- **YOLO (Ultralytics)**: Object detection
- **DeepSORT**: Object tracking
- **OpenCV**: Video processing
- **PyTorch**: Deep learning framework

### Android App

- **Kotlin**: Programming language
- **Jetpack Compose**: Modern UI toolkit
- **Material Design 3**: Design system
- **Retrofit**: HTTP client
- **Coroutines**: Asynchronous programming
- **Navigation Compose**: Navigation
- **ViewModel**: State management

## 📋 Prerequisites

### Backend

- Python 3.8 or higher
- pip (Python package manager)
- YOLO model file (`best.pt`)

### Android App

- Android Studio (Latest version)
- JDK 11 or higher
- Android device/emulator (API 24+)

## 🚀 Setup Instructions

### 1. Backend Setup

#### Step 1: Navigate to backend directory

```bash
cd backend
```

#### Step 2: Install Python dependencies

```bash
pip install -r requirements.txt
```

#### Step 3: Create necessary directories

```bash
mkdir -p static uploads static/outputs
```

#### Step 4: Add your YOLO model

Place your `best.pt` model file in the `backend` directory.

#### Step 5: Add sample lane videos (optional)

Place test videos in the `static` folder:

- `static/lane1.mp4`
- `static/lane2.mp4`
- `static/lane3.mp4`
- `static/lane4.mp4`

#### Step 6: Run the backend server

```bash
python app.py
```

The server will start on `http://0.0.0.0:5000`

**Note**: For network access, find your computer's IP address:

- **Windows**: `ipconfig` (look for IPv4 Address)
- **Mac/Linux**: `ifconfig` or `ip addr`

### 2. Android App Setup

#### Step 1: Open project in Android Studio

```bash
# Open Android Studio and import the project
# File -> Open -> Select the project directory
```

#### Step 2: Update backend URL

Open `app/src/main/java/com/cc/SmartTraffic/data/api/RetrofitClient.kt`:

```kotlin
private const val BASE_URL = "http://YOUR_IP_ADDRESS:5000/"
// Example: "http://192.168.1.100:5000/"
```

**Important**:

- For **Android Emulator**: Use `http://10.0.2.2:5000/`
- For **Physical Device**: Use your computer's IP address (e.g., `http://192.168.1.100:5000/`)

#### Step 3: Sync Gradle

```bash
# In Android Studio:
# File -> Sync Project with Gradle Files
```

#### Step 4: Run the app

- Connect your Android device or start an emulator
- Click the "Run" button in Android Studio
- Or use: `./gradlew installDebug`

## 📡 API Endpoints

### Health Check

```http
GET /api/health
```

### Analyze Default Lanes

```http
POST /api/analyze-default-lanes
```

### Upload Video

```http
POST /api/upload
Content-Type: multipart/form-data
```

### Process Video

```http
POST /api/process
Content-Type: application/json
```

For detailed API documentation, see [backend/README.md](backend/README.md).

## 🎯 How It Works

### Traffic Analysis Algorithm

1. **Video Input**: System receives traffic video from lanes
2. **Vehicle Detection**: YOLO model detects vehicles in each frame
3. **Object Tracking**: DeepSORT tracks vehicles across frames
4. **Counting**: System counts unique vehicles per lane
5. **Signal Optimization**: Algorithm calculates optimal green light durations

### Signal Timing Formula

```
green_time = (lane_vehicles / total_vehicles) × base_timer
```

**Constraints**:

- Minimum green time: 5 seconds
- Maximum green time: 30 seconds
- Total cycle time: 120 seconds
- Yellow light: 5 seconds

**Optimization Goal**: Minimize average wait time across all lanes

## 📱 Using the Android App

1. **Launch the app**: Open Smart Traffic on your device
2. **Check connection**: Green indicator shows backend connectivity
3. **Analyze traffic**:
    - Tap "Analyze Default Lanes" to process pre-loaded videos
    - Or tap "Upload Custom Videos" to analyze your own footage
4. **View results**:
    - See total vehicle counts per lane
    - Check optimized signal timings
    - View detailed vehicle type breakdowns

## 🔧 Configuration

### Backend Configuration (`backend/app.py`)

```python
UPLOAD_FOLDER = 'uploads'           # Upload directory
OUTPUT_FOLDER = 'static/outputs'    # Processed videos
MAX_CONTENT_LENGTH = 100 * 1024 * 1024  # 100MB limit

baseTimer = 120                     # Total cycle time (seconds)
timeLimits = [5, 30]               # Min/max green time (seconds)
yellow_duration = 5                 # Yellow light duration
```

### Android Configuration

**Network Timeouts** (`RetrofitClient.kt`):

```kotlin
.connectTimeout(60, TimeUnit.SECONDS)
.readTimeout(60, TimeUnit.SECONDS)
.writeTimeout(60, TimeUnit.SECONDS)
```

## 🐛 Troubleshooting

### Backend Issues

**Problem**: "ModuleNotFoundError"

```bash
# Solution: Install missing packages
pip install -r requirements.txt
```

**Problem**: "FileNotFoundError: best.pt"

```bash
# Solution: Ensure YOLO model is in backend directory
ls backend/best.pt
```

**Problem**: "Address already in use"

```bash
# Solution: Kill process using port 5000
# Windows: netstat -ano | findstr :5000
# Linux/Mac: lsof -i :5000
```

### Android App Issues

**Problem**: "Backend Disconnected"

- Ensure backend server is running
- Check IP address in `RetrofitClient.kt`
- Verify device and server are on same network
- For emulator, use `10.0.2.2:5000`

**Problem**: "Connection timeout"

- Increase timeout values in `RetrofitClient.kt`
- Check firewall settings
- Ensure port 5000 is open

**Problem**: Gradle sync failed

```bash
# Solution: Clean and rebuild
./gradlew clean build
```

## 🚀 Deployment

### Backend Deployment (Production)

#### Using Gunicorn

```bash
pip install gunicorn
gunicorn -w 4 -b 0.0.0.0:5000 app:app
```

#### Using Docker

```dockerfile
FROM python:3.9
WORKDIR /app
COPY requirements.txt .
RUN pip install -r requirements.txt
COPY . .
EXPOSE 5000
CMD ["gunicorn", "-w", "4", "-b", "0.0.0.0:5000", "app:app"]
```

### Android Deployment

1. **Generate signed APK**:
    - Build -> Generate Signed Bundle/APK
    - Follow the signing wizard

2. **Release on Play Store**:
    - Create developer account
    - Upload signed APK/AAB
    - Complete store listing

## 📁 Project Structure

```
ST/
├── app/                          # Android app
│   ├── src/
│   │   └── main/
│   │       ├── java/com/cc/SmartTraffic/
│   │       │   ├── data/
│   │       │   │   ├── api/      # Retrofit API service
│   │       │   │   ├── model/    # Data models
│   │       │   │   └── repository/  # Data repository
│   │       │   ├── ui/
│   │       │   │   ├── screens/  # Compose UI screens
│   │       │   │   ├── theme/    # App theming
│   │       │   │   └── viewmodel/  # ViewModels
│   │       │   └── MainActivity.kt
│   │       └── res/              # Resources
│   └── build.gradle.kts          # App dependencies
├── backend/                      # Flask backend
│   ├── app.py                   # Main Flask app
│   ├── requirements.txt          # Python dependencies
│   ├── best.pt                  # YOLO model (not in repo)
│   ├── static/                  # Static files
│   ├── uploads/                 # Uploaded videos
│   └── README.md                # Backend docs
├── gradle/                       # Gradle wrapper
├── build.gradle.kts             # Root build file
└── README.md                    # This file
```

## 🤝 Contributing

Contributions are welcome! Please:

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/AmazingFeature`)
3. Commit changes (`git commit -m 'Add AmazingFeature'`)
4. Push to branch (`git push origin feature/AmazingFeature`)
5. Open a Pull Request

## 📝 License

This project is licensed under the MIT License - see the LICENSE file for details.

## 👥 Authors

- Your Name - Initial work

## 🙏 Acknowledgments

- **Ultralytics YOLO**: For the amazing object detection model
- **DeepSORT**: For multi-object tracking
- **Flask**: For the lightweight web framework
- **Jetpack Compose**: For modern Android UI development
- **Material Design 3**: For beautiful design guidelines

## 📞 Support

For issues and questions:

- Open an issue on GitHub
- Email: your.email@example.com

## 🗺️ Roadmap

- [ ] Real-time camera feed analysis
- [ ] Multi-city support
- [ ] Historical data analytics
- [ ] Machine learning model updates
- [ ] Integration with traffic control systems
- [ ] Dark mode for Android app
- [ ] Push notifications for traffic alerts
- [ ] User authentication
- [ ] Cloud deployment

---

**Made with ❤️ for smarter cities**
