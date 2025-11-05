# Smart Traffic Backend API

Flask-based backend for Smart Traffic system with YOLO vehicle detection and traffic signal
optimization.

## Features

- 🚗 Vehicle detection and counting using YOLO
- 🎯 Multi-object tracking with DeepSORT
- 🚦 Intelligent traffic signal timing optimization
- 📹 Video processing and analysis
- 🌐 RESTful API for mobile and web apps
- 📊 Real-time traffic analytics

## Installation

1. Install Python 3.8+ if not already installed

2. Install dependencies:

```bash
pip install -r requirements.txt
```

3. Place your YOLO model file (`best.pt`) in the backend directory

4. Create necessary directories:

```bash
mkdir static uploads static/outputs
```

5. Place your lane videos in the `static` folder:
    - `static/lane1.mp4`
    - `static/lane2.mp4`
    - `static/lane3.mp4`
    - `static/lane4.mp4`

## Running the Server

```bash
python app.py
```

The server will start on `http://0.0.0.0:5000`

## API Endpoints

### Web Routes

- `GET /` - Web interface homepage
- `GET /dashboard` - Web interface dashboard with analytics

### API Routes (for Mobile App)

#### Health Check

```
GET /api/health
```

Response:

```json
{
  "status": "ok",
  "message": "Smart Traffic API is running",
  "timestamp": "2024-01-01T12:00:00"
}
```

#### Upload Video

```
POST /api/upload
Content-Type: multipart/form-data

Parameters:
- video: Video file
- lane_name: Lane identifier (e.g., "lane1")
```

Response:

```json
{
  "message": "Video uploaded successfully",
  "filename": "lane1_20240101_120000.mp4",
  "lane_name": "lane1"
}
```

#### Process Single Video

```
POST /api/process
Content-Type: application/json

Body:
{
  "filename": "lane1_20240101_120000.mp4"
}
```

Response:

```json
{
  "filename": "lane1_20240101_120000.mp4",
  "output_filename": "output_lane1_20240101_120000.mp4",
  "vehicle_counts": {
    "car": 15,
    "truck": 3,
    "bus": 2,
    "total": 20
  },
  "processed_at": "2024-01-01T12:05:00"
}
```

#### Analyze Default Lanes

```
POST /api/analyze-default-lanes
```

Response:

```json
{
  "lane_data": {
    "lane 1": {
      "car": 15,
      "truck": 3,
      "total": 18
    },
    "lane 2": {
      "car": 12,
      "truck": 2,
      "total": 14
    },
    "lane 3": {
      "car": 20,
      "truck": 5,
      "total": 25
    },
    "lane 4": {
      "car": 10,
      "truck": 1,
      "total": 11
    }
  },
  "signal_timings": {
    "green_durations": [32, 25, 44, 19],
    "yellow_duration": 5,
    "total_cycle_time": 120,
    "avg_wait_time": 45.5,
    "total_vehicles": 68
  },
  "processed_at": "2024-01-01T12:10:00"
}
```

#### Process Multiple Lanes

```
POST /api/process-lanes
Content-Type: application/json

Body:
{
  "lanes": [
    {"name": "lane 1", "filename": "lane1_20240101_120000.mp4"},
    {"name": "lane 2", "filename": "lane2_20240101_120000.mp4"}
  ]
}
```

#### Download Processed Video

```
GET /api/download/<filename>
```

## Configuration

Edit these variables in `app.py` to customize:

- `UPLOAD_FOLDER`: Directory for uploaded videos
- `OUTPUT_FOLDER`: Directory for processed videos
- `MAX_CONTENT_LENGTH`: Maximum upload file size (default: 100MB)
- `baseTimer`: Total cycle time for all signals (default: 120 seconds)
- `timeLimits`: Min and max green light duration (default: [5, 30] seconds)

## Traffic Signal Algorithm

The system calculates optimal green light durations based on:

1. **Vehicle Count**: More vehicles = longer green time
2. **Proportional Distribution**: Green time proportional to vehicle density
3. **Constraints**: Min 5s, Max 30s per lane
4. **Fixed Cycle**: Total cycle time is 120 seconds
5. **Wait Time Optimization**: Minimizes average wait time

Formula:

```
green_time = (lane_vehicles / total_vehicles) * base_timer
Constrained to: 5s ≤ green_time ≤ 30s
```

## CORS Configuration

CORS is enabled for all origins to allow mobile app access. For production, restrict to specific
origins:

```python
CORS(app, resources={r"/api/*": {"origins": "https://yourdomain.com"}})
```

## Notes

- Video processing can be CPU/GPU intensive
- Ensure YOLO model (`best.pt`) is compatible with ultralytics
- For production, use a production WSGI server (gunicorn, uwsgi)
- Consider implementing authentication for API endpoints
- Add database for persistent storage of results

## Deployment

For production deployment:

```bash
pip install gunicorn
gunicorn -w 4 -b 0.0.0.0:5000 app:app
```

Or use Docker:

```dockerfile
FROM python:3.9
WORKDIR /app
COPY requirements.txt .
RUN pip install -r requirements.txt
COPY . .
CMD ["gunicorn", "-w", "4", "-b", "0.0.0.0:5000", "app:app"]
```
