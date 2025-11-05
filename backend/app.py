from deep_sort_realtime.deepsort_tracker import DeepSort
from flask import Flask, request, render_template, send_from_directory, jsonify
from flask_cors import CORS
from ultralytics import YOLO
import cv2
import os
from datetime import datetime
import threading
import json

app = Flask(__name__)
CORS(app)  # Enable CORS for mobile app access

model = YOLO("best.pt")
tracker = DeepSort(max_age=50)

# Store processing status and results
processing_status = {}
processing_results = {}
processing_lock = threading.Lock()

UPLOAD_FOLDER = 'uploads'
OUTPUT_FOLDER = 'static/outputs'
os.makedirs(UPLOAD_FOLDER, exist_ok=True)
os.makedirs(OUTPUT_FOLDER, exist_ok=True)

app.config['UPLOAD_FOLDER'] = UPLOAD_FOLDER
app.config['OUTPUT_FOLDER'] = OUTPUT_FOLDER
app.config['MAX_CONTENT_LENGTH'] = 100 * 1024 * 1024  # 100MB max file size

def process_vid(path, output_path):
    """Process video and return vehicle counts"""
    cap = cv2.VideoCapture(path)
    vehicle_counts = {}
    tracked_ids = set()

    width  = int(cap.get(cv2.CAP_PROP_FRAME_WIDTH))
    height = int(cap.get(cv2.CAP_PROP_FRAME_HEIGHT))
    fps    = int(cap.get(cv2.CAP_PROP_FPS))

    fourcc = cv2.VideoWriter_fourcc(*"avc1")
    out = cv2.VideoWriter(output_path, fourcc, fps, (width, height))

    frame_count = 0
    total_frames = int(cap.get(cv2.CAP_PROP_FRAME_COUNT))

    while True:
        ret, frame = cap.read()
        if not ret:
            break

        frame_count += 1
        results = model(frame)
        names = model.names

        detections = []
        for obj in results[0].boxes:
            x1, y1, x2, y2 = obj.xyxy[0].tolist()
            cls_id = int(obj.cls[0])
            conf = float(obj.conf[0])
            detections.append(([x1, y1, x2, y2], conf, names[cls_id]))

        tracks = tracker.update_tracks(detections, frame=frame)

        for track in tracks:
            if not track.is_confirmed() or track.time_since_update > 0:
                continue  # skip ghost tracks

            track_id = track.track_id
            cls_name = track.get_det_class()

            if track_id not in tracked_ids:
                vehicle_counts[cls_name] = vehicle_counts.get(cls_name, 0) + 1
                tracked_ids.add(track_id)

            x1, y1, x2, y2 = track.to_tlbr().astype(int)
            cv2.rectangle(frame, (x1, y1), (x2, y2), (255, 0, 0), 2)
            cv2.putText(frame, f"{cls_name} {track_id}", (x1, y1 - 10),
                        cv2.FONT_HERSHEY_SIMPLEX, 0.6, (255, 0, 0), 2)

        out.write(frame)
        
        # Update progress
        progress = int((frame_count / total_frames) * 100) if total_frames > 0 else 0

    cap.release()
    out.release()
    vehicle_counts["total"] = sum(vehicle_counts.values())
    return vehicle_counts

def calculate_signal_timings(lane_data):
    """Calculate optimal traffic signal timings based on vehicle counts"""
    num_of_vehicles = []
    for lane, data in lane_data.items():
        num_of_vehicles.append(data.get('total', 0))

    total_num_of_vehicles = sum(num_of_vehicles)
    
    if total_num_of_vehicles == 0:
        total_num_of_vehicles = 1  # Avoid division by zero

    baseTimer = 120
    timeLimits = [5, 30]
    yellow_duration = 5
    green_durations = []
    
    for total in num_of_vehicles:
        time = (total / total_num_of_vehicles) * baseTimer
        if timeLimits[0] < time < timeLimits[1]:
            green_durations.append(time)
        else:
            green_durations.append(min(timeLimits, key=lambda x: abs(x - time)))

    total_cycle = baseTimer
    wait_times = [0.5 * (total_cycle - g) for g in green_durations]
    avg_wait_time = sum(w * v for w, v in zip(wait_times, num_of_vehicles)) / total_num_of_vehicles if total_num_of_vehicles > 0 else 0

    green_durations = [int(round(g)) for g in green_durations]

    return {
        "green_durations": green_durations,
        "yellow_duration": yellow_duration,
        "total_cycle_time": total_cycle,
        "avg_wait_time": round(avg_wait_time, 2),
        "total_vehicles": total_num_of_vehicles
    }

# ==================== WEB ROUTES ====================

@app.route("/")
def index():
    """Web interface homepage"""
    return render_template("index.html")

@app.route("/dashboard")
def dashboard():
    """Web interface dashboard"""
    lane_data = {
        "lane 1": process_vid("static/lane1.mp4", "static/output_lane1.mp4"),
        "lane 2": process_vid("static/lane2.mp4", "static/output_lane2.mp4"),
        "lane 3": process_vid("static/lane3.mp4", "static/output_lane3.mp4"),
        "lane 4": process_vid("static/lane4.mp4", "static/output_lane4.mp4")
    }
    
    signal_timings = calculate_signal_timings(lane_data)
    
    return render_template(
        "dashboard.html", 
        avg_wait_time=signal_timings['avg_wait_time'],
        lane_data=lane_data, 
        grand_total=signal_timings['total_vehicles'],
        green_durations=signal_timings['green_durations']
    )

# ==================== API ROUTES FOR MOBILE APP ====================

@app.route("/api/health", methods=["GET"])
def health_check():
    """API health check endpoint"""
    return jsonify({
        "status": "ok",
        "message": "Smart Traffic API is running",
        "timestamp": datetime.now().isoformat()
    }), 200

@app.route("/api/upload", methods=["POST"])
def upload_video():
    """Upload video for processing"""
    if 'video' not in request.files:
        return jsonify({"error": "No video file provided"}), 400
    
    file = request.files['video']
    lane_name = request.form.get('lane_name', 'default')
    
    if file.filename == '':
        return jsonify({"error": "No file selected"}), 400
    
    # Save uploaded file
    timestamp = datetime.now().strftime("%Y%m%d_%H%M%S")
    filename = f"{lane_name}_{timestamp}.mp4"
    filepath = os.path.join(app.config['UPLOAD_FOLDER'], filename)
    file.save(filepath)
    
    return jsonify({
        "message": "Video uploaded successfully",
        "filename": filename,
        "lane_name": lane_name
    }), 200

@app.route("/api/process", methods=["POST"])
def process_video_api():
    """Process a single video and return results"""
    data = request.get_json()
    
    if not data or 'filename' not in data:
        return jsonify({"error": "Filename is required"}), 400
    
    filename = data['filename']
    filepath = os.path.join(app.config['UPLOAD_FOLDER'], filename)
    
    if not os.path.exists(filepath):
        return jsonify({"error": "File not found"}), 404
    
    # Generate output path
    output_filename = f"output_{filename}"
    output_path = os.path.join(app.config['OUTPUT_FOLDER'], output_filename)
    
    try:
        # Process video
        vehicle_counts = process_vid(filepath, output_path)
        
        result = {
            "filename": filename,
            "output_filename": output_filename,
            "vehicle_counts": vehicle_counts,
            "processed_at": datetime.now().isoformat()
        }
        
        return jsonify(result), 200
    
    except Exception as e:
        return jsonify({"error": str(e)}), 500

@app.route("/api/process-lanes", methods=["POST"])
def process_multiple_lanes():
    """Process multiple lane videos and calculate signal timings"""
    data = request.get_json()
    
    if not data or 'lanes' not in data:
        return jsonify({"error": "Lanes data is required"}), 400
    
    lanes = data['lanes']  # Expected format: [{"name": "lane 1", "filename": "lane1.mp4"}, ...]
    
    lane_data = {}
    
    for lane in lanes:
        lane_name = lane.get('name')
        filename = lane.get('filename')
        
        if not lane_name or not filename:
            continue
        
        filepath = os.path.join(app.config['UPLOAD_FOLDER'], filename)
        
        if not os.path.exists(filepath):
            lane_data[lane_name] = {"error": "File not found"}
            continue
        
        output_filename = f"output_{filename}"
        output_path = os.path.join(app.config['OUTPUT_FOLDER'], output_filename)
        
        try:
            vehicle_counts = process_vid(filepath, output_path)
            lane_data[lane_name] = vehicle_counts
        except Exception as e:
            lane_data[lane_name] = {"error": str(e)}
    
    # Calculate signal timings
    signal_timings = calculate_signal_timings(lane_data)
    
    return jsonify({
        "lane_data": lane_data,
        "signal_timings": signal_timings,
        "processed_at": datetime.now().isoformat()
    }), 200

@app.route("/api/analyze-default-lanes", methods=["POST"])
def analyze_default_lanes():
    """Analyze the default lane videos (lane1.mp4 - lane4.mp4)"""
    try:
        lane_data = {}
        lane_files = [
            ("lane 1", "static/lane1.mp4", "static/output_lane1.mp4"),
            ("lane 2", "static/lane2.mp4", "static/output_lane2.mp4"),
            ("lane 3", "static/lane3.mp4", "static/output_lane3.mp4"),
            ("lane 4", "static/lane4.mp4", "static/output_lane4.mp4")
        ]
        
        for lane_name, input_path, output_path in lane_files:
            if os.path.exists(input_path):
                vehicle_counts = process_vid(input_path, output_path)
                lane_data[lane_name] = vehicle_counts
            else:
                lane_data[lane_name] = {"error": "Video file not found"}
        
        signal_timings = calculate_signal_timings(lane_data)
        
        return jsonify({
            "lane_data": lane_data,
            "signal_timings": signal_timings,
            "processed_at": datetime.now().isoformat()
        }), 200
    
    except Exception as e:
        return jsonify({"error": str(e)}), 500

@app.route("/api/download/<filename>", methods=["GET"])
def download_processed_video(filename):
    """Download processed video"""
    return send_from_directory(app.config['OUTPUT_FOLDER'], filename, as_attachment=True)

@app.route("/api/lane-data", methods=["GET"])
def get_lane_data():
    """Get cached lane data (if available)"""
    # This would typically connect to a database
    # For now, return empty or mock data
    return jsonify({
        "message": "No cached data available. Use /api/analyze-default-lanes to process videos."
    }), 200

# ==================== STATIC FILE SERVING ====================

@app.route("/static/<path:filename>")
def serve_static(filename):
    """Serve static files"""
    return send_from_directory("static", filename)

@app.route("/outputs/<path:filename>")
def serve_output(filename):
    """Serve output videos"""
    return send_from_directory(app.config['OUTPUT_FOLDER'], filename)

if __name__ == "__main__":
    app.run(host="0.0.0.0", port=5000, debug=True)
