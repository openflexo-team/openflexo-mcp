 


import asyncio
import cv2
import numpy as np
import math
import os
import urllib.request
import json
import sys
import threading
import time
from datetime import datetime
from typing import Optional, Dict, List
from collections import deque

 
try:
    import mediapipe as mp
    from mediapipe.tasks import python
    from mediapipe.tasks.python import vision
    MEDIAPIPE_OK = True
except ImportError as e:
    print(f"ERROR: MediaPipe import failed: {e}", file=sys.stderr)
    MEDIAPIPE_OK = False

 
try:
    from mcp.server import Server
    from mcp.types import Tool, TextContent
    from mcp.server.stdio import stdio_server
    MCP_OK = True
except ImportError:
    print("WARNING: MCP not available", file=sys.stderr)
    MCP_OK = False

 
 
 

camera = None
detector = None
calibration_factor = 0.02
is_calibrated = False
model_path = 'hand_landmarker.task'

 
current_session_id = None
session_data = {}

 
gui_enabled = False
gui_should_exit = False
latest_frame = None
latest_hand_data = None
gui_thread_running = False
gui_lock = threading.Lock()

 
measurement_history = deque(maxlen=100)   
history_lock = threading.Lock()

 
gui_events = deque(maxlen=50)
events_lock = threading.Lock()

 
system_running = True
system_mode = "idle"

 
show_skeleton = True
show_graph = True
auto_measure = False
measure_interval = 1.0   

 
last_gesture = None
gesture_threshold = 0.15   

 
TIPS = {'thumb': 4, 'index': 8, 'middle': 12, 'ring': 16, 'pinky': 20}

 
CONNECTIONS = [
    (0,1),(1,2),(2,3),(3,4),
    (0,5),(5,6),(6,7),(7,8),
    (0,9),(9,10),(10,11),(11,12),
    (0,13),(13,14),(14,15),(15,16),
    (0,17),(17,18),(18,19),(19,20),
    (5,9),(9,13),(13,17)
]

 
COLORS = {
    'primary': (76, 175, 80),       
    'secondary': (33, 150, 243),    
    'accent': (255, 193, 7),        
    'error': (244, 67, 54),         
    'background': (45, 45, 45),     
    'surface': (60, 60, 60),        
    'text': (255, 255, 255),        
    'text_secondary': (180, 180, 180)   
}


 
 
 

def create_session(session_id: str) -> dict:
    """Create new measurement session"""
    global session_data

    session = {
        "session_id": session_id,
        "created": datetime.now().isoformat(),
        "measurements": [],
        "calibration_factor": 0.02,
        "is_calibrated": False,
        "total_measurements": 0,
        "gestures_detected": []
    }

    session_data[session_id] = session
    return session


def get_session(session_id: str) -> Optional[dict]:
    """Get existing session"""
    return session_data.get(session_id)


def add_measurement(session_id: str, measurement: dict):
    """Add measurement to session"""
    global measurement_history

    if session_id in session_data:
        measurement["timestamp"] = datetime.now().isoformat()
        session_data[session_id]["measurements"].append(measurement)
        session_data[session_id]["total_measurements"] += 1

         
        with history_lock:
            measurement_history.append({
                'time': time.time(),
                'pixels': measurement.get('distance_pixels', 0),
                'cm': measurement.get('distance_cm', 0) if 'distance_cm' in measurement else None
            })


def add_gui_event(event_type: str, data: dict):
    """Add GUI event for FML to poll"""
    with events_lock:
        gui_events.append({
            'type': event_type,
            'data': data,
            'timestamp': datetime.now().isoformat()
        })


 
 
 

def init_camera(cam_id=0):
    """Initialize webcam"""
    global camera
    if camera is None or not camera.isOpened():
        camera = cv2.VideoCapture(cam_id)
        if camera.isOpened():
            camera.set(cv2.CAP_PROP_FRAME_WIDTH, 1280)
            camera.set(cv2.CAP_PROP_FRAME_HEIGHT, 720)
    return camera.isOpened() if camera else False


def init_detector():
    """Initialize hand detector"""
    global detector, model_path

    if not os.path.exists(model_path):
        try:
            url = 'https://storage.googleapis.com/mediapipe-models/hand_landmarker/hand_landmarker/float16/1/hand_landmarker.task'
            urllib.request.urlretrieve(url, model_path)
        except Exception as e:
            return False, f"Model download failed: {e}"

    try:
        base_opts = python.BaseOptions(model_asset_path=model_path)
        opts = vision.HandLandmarkerOptions(
            base_options=base_opts,
            num_hands=1,
            min_hand_detection_confidence=0.7,
            min_hand_presence_confidence=0.5,
            min_tracking_confidence=0.5
        )
        detector = vision.HandLandmarker.create_from_options(opts)
        return True, "Detector initialized"
    except Exception as e:
        return False, f"Detector init failed: {e}"


def calc_distance(p1, p2):
    """Euclidean distance"""
    return math.sqrt((p2[0]-p1[0])**2 + (p2[1]-p1[1])**2)


def detect_gesture(landmarks, w, h):
    """Detect hand gestures"""
    global last_gesture

    if not landmarks:
        return None

     
    thumb_tip = landmarks[TIPS['thumb']]
    index_tip = landmarks[TIPS['index']]
    middle_tip = landmarks[TIPS['middle']]
    ring_tip = landmarks[TIPS['ring']]
    pinky_tip = landmarks[TIPS['pinky']]

     
    thumb_index_dist = calc_distance(
        (thumb_tip.x * w, thumb_tip.y * h),
        (index_tip.x * w, index_tip.y * h)
    )

     
    palm_base = landmarks[0]
    middle_base = landmarks[9]
    palm_width = calc_distance(
        (palm_base.x * w, palm_base.y * h),
        (middle_base.x * w, middle_base.y * h)
    )

    normalized_dist = thumb_index_dist / palm_width if palm_width > 0 else 0

     
    gesture = None

    if normalized_dist < gesture_threshold:
        gesture = "pinch"   
    elif normalized_dist > 2.0:
        gesture = "spread"   

     
    if gesture and gesture != last_gesture:
        add_gui_event('gesture_detected', {'gesture': gesture})
        last_gesture = gesture
        if current_session_id and current_session_id in session_data:
            session_data[current_session_id]["gestures_detected"].append({
                'gesture': gesture,
                'timestamp': datetime.now().isoformat()
            })

    return gesture


def draw_hand_skeleton(frame, landmarks):
    """Draw hand skeleton with professional styling"""
    if not landmarks:
        return frame

    h, w = frame.shape[:2]

     
    for start, end in CONNECTIONS:
        s = landmarks[start]
        e = landmarks[end]
        pt1 = (int(s.x*w), int(s.y*h))
        pt2 = (int(e.x*w), int(e.y*h))
        cv2.line(frame, pt1, pt2, COLORS['primary'], 3)

     
    for lm in landmarks:
        x, y = int(lm.x*w), int(lm.y*h)
        cv2.circle(frame, (x,y), 6, COLORS['secondary'], -1)
        cv2.circle(frame, (x,y), 8, COLORS['text'], 2)

     
    for name, idx in TIPS.items():
        lm = landmarks[idx]
        x, y = int(lm.x*w), int(lm.y*h)
        cv2.circle(frame, (x,y), 10, COLORS['accent'], -1)
        cv2.circle(frame, (x,y), 12, COLORS['text'], 2)

    return frame


def draw_measurement_line(frame, landmarks):
    """Draw measurement line between thumb and index"""
    if not landmarks:
        return frame

    h, w = frame.shape[:2]

    thumb = landmarks[TIPS['thumb']]
    index = landmarks[TIPS['index']]

    tp = (int(thumb.x*w), int(thumb.y*h))
    ip = (int(index.x*w), int(index.y*h))

     
    cv2.line(frame, tp, ip, COLORS['accent'], 5)
    cv2.line(frame, tp, ip, COLORS['text'], 2)

     
    dist_px = calc_distance(tp, ip)
    dist_cm = dist_px * calibration_factor

     
    mx = (tp[0]+ip[0])//2
    my = (tp[1]+ip[1])//2

    if is_calibrated:
        txt = f"{dist_cm:.2f} cm"
        sub_txt = f"({dist_px:.1f}px)"
    else:
        txt = f"{dist_px:.1f} px"
        sub_txt = "Not calibrated"

     
    (tw, th), _ = cv2.getTextSize(txt, cv2.FONT_HERSHEY_DUPLEX, 1.2, 2)
    cv2.rectangle(frame, (mx-tw//2-10, my-th-30), (mx+tw//2+10, my+10), COLORS['surface'], -1)

     
    cv2.putText(frame, txt, (mx-tw//2, my-10),
                cv2.FONT_HERSHEY_DUPLEX, 1.2, COLORS['text'], 2)

     
    (sw, sh), _ = cv2.getTextSize(sub_txt, cv2.FONT_HERSHEY_SIMPLEX, 0.6, 1)
    cv2.putText(frame, sub_txt, (mx-sw//2, my+20),
                cv2.FONT_HERSHEY_SIMPLEX, 0.6, COLORS['text_secondary'], 1)

    return frame


def draw_graph_panel(frame, graph_x, graph_y, graph_w, graph_h):
    """Draw real-time measurement graph"""
    with history_lock:
        if len(measurement_history) < 2:
            return frame

         
        cv2.rectangle(frame, (graph_x, graph_y),
                      (graph_x+graph_w, graph_y+graph_h), COLORS['surface'], -1)

         
        cv2.putText(frame, "Measurement History", (graph_x+10, graph_y+25),
                    cv2.FONT_HERSHEY_SIMPLEX, 0.7, COLORS['text'], 2)

         
        current_time = time.time()
        points = list(measurement_history)

        if len(points) < 2:
            return frame

         
        times = [p['time'] - current_time for p in points]   
        values = [p['cm'] if p['cm'] is not None else p['pixels']/10 for p in points]

        min_val = min(values) if values else 0
        max_val = max(values) if values else 1
        range_val = max_val - min_val if max_val > min_val else 1

         
        for i in range(5):
            y = graph_y + 40 + int(i * (graph_h - 50) / 4)
            cv2.line(frame, (graph_x+10, y), (graph_x+graph_w-10, y),
                     COLORS['background'], 1)

         
        prev_point = None
        for i, point in enumerate(points):
            t = times[i]
            v = values[i]

             
            x = graph_x + graph_w - 10 - int((-t / 10) * (graph_w - 20))   
            y = graph_y + graph_h - 10 - int((v - min_val) / range_val * (graph_h - 50))

            if x < graph_x + 10:
                continue

             
            cv2.circle(frame, (x, y), 3, COLORS['accent'], -1)

             
            if prev_point:
                cv2.line(frame, prev_point, (x, y), COLORS['primary'], 2)

            prev_point = (x, y)

         
        cv2.putText(frame, f"{max_val:.1f}", (graph_x+graph_w-50, graph_y+40),
                    cv2.FONT_HERSHEY_SIMPLEX, 0.4, COLORS['text_secondary'], 1)
        cv2.putText(frame, f"{min_val:.1f}", (graph_x+graph_w-50, graph_y+graph_h-10),
                    cv2.FONT_HERSHEY_SIMPLEX, 0.4, COLORS['text_secondary'], 1)

    return frame


def draw_status_panel(frame, panel_x, panel_y, panel_w, panel_h):
    """Draw status information panel"""
     
    cv2.rectangle(frame, (panel_x, panel_y),
                  (panel_x+panel_w, panel_y+panel_h), COLORS['surface'], -1)

     
    cv2.putText(frame, "System Status", (panel_x+10, panel_y+25),
                cv2.FONT_HERSHEY_SIMPLEX, 0.7, COLORS['text'], 2)

    y_offset = panel_y + 50
    line_height = 25

     
    mode_color = COLORS['primary'] if system_mode != "idle" else COLORS['text_secondary']
    cv2.putText(frame, f"Mode: {system_mode.upper()}", (panel_x+10, y_offset),
                cv2.FONT_HERSHEY_SIMPLEX, 0.5, mode_color, 1)
    y_offset += line_height

     
    if current_session_id:
        cv2.putText(frame, f"Session: {current_session_id}", (panel_x+10, y_offset),
                    cv2.FONT_HERSHEY_SIMPLEX, 0.5, COLORS['text'], 1)
        y_offset += line_height

         
        if current_session_id in session_data:
            count = session_data[current_session_id]["total_measurements"]
            cv2.putText(frame, f"Measurements: {count}", (panel_x+10, y_offset),
                        cv2.FONT_HERSHEY_SIMPLEX, 0.5, COLORS['text'], 1)
            y_offset += line_height

     
    cal_text = "CALIBRATED" if is_calibrated else "NOT CALIBRATED"
    cal_color = COLORS['primary'] if is_calibrated else COLORS['error']
    cv2.putText(frame, cal_text, (panel_x+10, y_offset),
                cv2.FONT_HERSHEY_SIMPLEX, 0.5, cal_color, 2)
    y_offset += line_height

    if is_calibrated:
        cv2.putText(frame, f"Factor: {calibration_factor:.6f} cm/px",
                    (panel_x+10, y_offset),
                    cv2.FONT_HERSHEY_SIMPLEX, 0.4, COLORS['text_secondary'], 1)
        y_offset += line_height

     
    y_offset += 10
    cv2.putText(frame, "Controls:", (panel_x+10, y_offset),
                cv2.FONT_HERSHEY_SIMPLEX, 0.5, COLORS['text'], 1)
    y_offset += line_height

    cv2.putText(frame, "S - Toggle Skeleton", (panel_x+20, y_offset),
                cv2.FONT_HERSHEY_SIMPLEX, 0.4, COLORS['text_secondary'], 1)
    y_offset += 20

    cv2.putText(frame, "G - Toggle Graph", (panel_x+20, y_offset),
                cv2.FONT_HERSHEY_SIMPLEX, 0.4, COLORS['text_secondary'], 1)
    y_offset += 20

    cv2.putText(frame, "ESC - Close", (panel_x+20, y_offset),
                cv2.FONT_HERSHEY_SIMPLEX, 0.4, COLORS['text_secondary'], 1)

    return frame


def detect_hand():
    """Capture frame and detect hand"""
    global camera, detector, latest_frame, latest_hand_data, gui_lock

    if not camera or not camera.isOpened():
        return None

    ret, frame = camera.read()
    if not ret:
        return None

    frame = cv2.flip(frame, 1)
    h, w = frame.shape[:2]

    rgb = cv2.cvtColor(frame, cv2.COLOR_BGR2RGB)
    mp_img = mp.Image(image_format=mp.ImageFormat.SRGB, data=rgb)
    result = detector.detect(mp_img)

    hand_data = None

    if result.hand_landmarks:
        lms = result.hand_landmarks[0]

        fingers = {}
        for name, idx in TIPS.items():
            lm = lms[idx]
            fingers[name] = {
                'x': int(lm.x * w),
                'y': int(lm.y * h)
            }

        hand_data = {
            'detected': True,
            'fingers': fingers,
            'width': w,
            'height': h
        }

         
        gesture = detect_gesture(lms, w, h)
        if gesture:
            hand_data['gesture'] = gesture

         
        if show_skeleton:
            frame = draw_hand_skeleton(frame, lms)
        frame = draw_measurement_line(frame, lms)
    else:
        hand_data = {'detected': False}
         
        cv2.putText(frame, "Place hand in view", (w//2-150, h//2),
                    cv2.FONT_HERSHEY_DUPLEX, 1.2, COLORS['error'], 2)

    with gui_lock:
        latest_frame = frame.copy()
        latest_hand_data = hand_data

    return hand_data


 
 
 

def gui_loop():
    """Professional multi-panel GUI"""
    global gui_enabled, gui_should_exit, latest_frame, gui_lock, gui_thread_running
    global show_skeleton, show_graph, system_mode, current_session_id, is_calibrated

    print("Professional GUI thread started", file=sys.stderr)
    window_created = False

     
    window_w, window_h = 1600, 900

    while gui_thread_running and not gui_should_exit:
        if gui_enabled:
            if not window_created:
                cv2.namedWindow('Professional Hand Measurement System', cv2.WINDOW_NORMAL)
                cv2.resizeWindow('Professional Hand Measurement System', window_w, window_h)
                window_created = True
                print("Professional GUI window created", file=sys.stderr)

             
            canvas = np.zeros((window_h, window_w, 3), dtype=np.uint8)
            canvas[:] = COLORS['background']

            with gui_lock:
                if latest_frame is not None:
                    camera_frame = latest_frame.copy()
                else:
                    camera_frame = np.zeros((720, 1280, 3), dtype=np.uint8)
                    camera_frame[:] = COLORS['surface']
                    cv2.putText(camera_frame, "Initializing camera...", (400, 360),
                                cv2.FONT_HERSHEY_DUPLEX, 1.2, COLORS['text'], 2)

             
            cam_h, cam_w = camera_frame.shape[:2]

             
            scale = min(1100/cam_w, 850/cam_h)
            new_w = int(cam_w * scale)
            new_h = int(cam_h * scale)
            camera_resized = cv2.resize(camera_frame, (new_w, new_h))

             
            cam_x, cam_y = 20, 20
            canvas[cam_y:cam_y+new_h, cam_x:cam_x+new_w] = camera_resized

             
            panel_x = cam_x + new_w + 20
            panel_w = window_w - panel_x - 20

             
            status_h = 280
            canvas = draw_status_panel(canvas, panel_x, cam_y, panel_w, status_h)

             
            if show_graph:
                graph_y = cam_y + status_h + 20
                graph_h = window_h - graph_y - 20
                canvas = draw_graph_panel(canvas, panel_x, graph_y, panel_w, graph_h)

             
            title_text = "Professional Hand Measurement System"
            cv2.putText(canvas, title_text, (20, window_h-20),
                        cv2.FONT_HERSHEY_DUPLEX, 0.8, COLORS['text_secondary'], 2)

            cv2.imshow('Professional Hand Measurement System', canvas)

            key = cv2.waitKey(30) & 0xFF
            if key == 27:   
                gui_should_exit = True
                add_gui_event('gui_closed', {'reason': 'user_esc'})
                print("GUI exit requested by user (ESC)", file=sys.stderr)
            elif key == ord('s') or key == ord('S'):
                show_skeleton = not show_skeleton
                add_gui_event('toggle_skeleton', {'enabled': show_skeleton})
            elif key == ord('g') or key == ord('G'):
                show_graph = not show_graph
                add_gui_event('toggle_graph', {'enabled': show_graph})
        else:
            if window_created:
                cv2.destroyAllWindows()
                window_created = False
                print("GUI window closed", file=sys.stderr)
            time.sleep(0.1)

    if window_created:
        cv2.destroyAllWindows()
    print("Professional GUI thread stopped", file=sys.stderr)


def start_gui_thread():
    """Start the professional GUI background thread"""
    global gui_thread_running

    gui_thread_running = True
    thread = threading.Thread(target=gui_loop, daemon=True)
    thread.start()
    print("Professional GUI thread launched", file=sys.stderr)


 
 
 

if MCP_OK and MEDIAPIPE_OK:
    app = Server("hand-measurement-professional")

    @app.list_tools()
    async def list_tools() -> list[Tool]:
        return [
             
            Tool(
                name="system_status",
                description="Get comprehensive system status",
                inputSchema={"type": "object", "properties": {}}
            ),
            Tool(
                name="initialize_system",
                description="Initialize camera and detector",
                inputSchema={
                    "type": "object",
                    "properties": {
                        "camera_id": {"type": "integer", "default": 0}
                    }
                }
            ),

             
            Tool(
                name="start_gui_session",
                description="Start professional GUI",
                inputSchema={"type": "object", "properties": {}}
            ),
            Tool(
                name="stop_gui_session",
                description="Stop GUI",
                inputSchema={"type": "object", "properties": {}}
            ),
            Tool(
                name="check_gui_running",
                description="Check GUI status",
                inputSchema={"type": "object", "properties": {}}
            ),
            Tool(
                name="poll_gui_events",
                description="Get events from GUI (gestures, button clicks, etc)",
                inputSchema={"type": "object", "properties": {}}
            ),

             
            Tool(
                name="create_session",
                description="Create session",
                inputSchema={
                    "type": "object",
                    "properties": {
                        "session_id": {"type": "string"}
                    },
                    "required": ["session_id"]
                }
            ),
            Tool(
                name="get_session_info",
                description="Get session info with full history",
                inputSchema={
                    "type": "object",
                    "properties": {
                        "session_id": {"type": "string"}
                    },
                    "required": ["session_id"]
                }
            ),
            Tool(
                name="get_session_stats",
                description="Get statistical analysis of session",
                inputSchema={
                    "type": "object",
                    "properties": {
                        "session_id": {"type": "string"}
                    },
                    "required": ["session_id"]
                }
            ),

             
            Tool(
                name="measure_distance",
                description="Measure distance",
                inputSchema={
                    "type": "object",
                    "properties": {
                        "finger1": {"type": "string", "enum": ["thumb","index","middle","ring","pinky"]},
                        "finger2": {"type": "string", "enum": ["thumb","index","middle","ring","pinky"]},
                        "unit": {"type": "string", "enum": ["pixels","cm"], "default": "pixels"},
                        "save_to_session": {"type": "boolean", "default": True}
                    },
                    "required": ["finger1", "finger2"]
                }
            ),

             
            Tool(
                name="calibrate",
                description="Calibrate system",
                inputSchema={
                    "type": "object",
                    "properties": {
                        "known_distance_cm": {"type": "number"},
                        "finger1": {"type": "string", "default": "thumb"},
                        "finger2": {"type": "string", "default": "index"}
                    },
                    "required": ["known_distance_cm"]
                }
            ),

             
            Tool(
                name="get_measurement_trends",
                description="Get trending analysis of measurements",
                inputSchema={"type": "object", "properties": {}}
            )
        ]

    @app.call_tool()
    async def call_tool(name: str, arguments: dict) -> list[TextContent]:
        global calibration_factor, is_calibrated, gui_enabled, gui_should_exit, system_mode
        global current_session_id

        try:
            if name == "system_status":
                with history_lock:
                    recent_measurements = len(measurement_history)

                result = {
                    "success": True,
                    "mode": system_mode,
                    "current_session": current_session_id,
                    "is_calibrated": is_calibrated,
                    "calibration_factor": calibration_factor,
                    "gui_enabled": gui_enabled,
                    "gui_running": not gui_should_exit,
                    "camera_ready": camera is not None and camera.isOpened(),
                    "detector_ready": detector is not None,
                    "total_sessions": len(session_data),
                    "recent_measurements": recent_measurements
                }

            elif name == "initialize_system":
                cam_id = arguments.get("camera_id", 0)
                cam_ok = init_camera(cam_id)
                det_ok, det_msg = init_detector()

                result = {
                    "success": cam_ok and det_ok,
                    "camera": "initialized" if cam_ok else "failed",
                    "detector": det_msg
                }

            elif name == "start_gui_session":
                gui_enabled = True
                gui_should_exit = False
                result = {
                    "success": True,
                    "message": "Professional GUI started",
                    "features": ["real-time graphs", "gesture detection", "interactive controls"]
                }

            elif name == "stop_gui_session":
                gui_enabled = False
                gui_should_exit = True
                result = {
                    "success": True,
                    "message": "GUI stopped"
                }

            elif name == "check_gui_running":
                result = {
                    "success": True,
                    "gui_running": not gui_should_exit,
                    "gui_enabled": gui_enabled
                }

            elif name == "poll_gui_events":
                with events_lock:
                    events = list(gui_events)
                    gui_events.clear()

                result = {
                    "success": True,
                    "events": events,
                    "count": len(events)
                }

            elif name == "create_session":
                session_id = arguments["session_id"]

                if session_id in session_data:
                    result = {"success": False, "error": "Session already exists"}
                else:
                    session = create_session(session_id)
                    current_session_id = session_id
                    result = {
                        "success": True,
                        "session": session
                    }

            elif name == "get_session_info":
                session_id = arguments["session_id"]
                session = get_session(session_id)

                if not session:
                    result = {"success": False, "error": "Session not found"}
                else:
                    result = {
                        "success": True,
                        "session": session
                    }

            elif name == "get_session_stats":
                session_id = arguments["session_id"]
                session = get_session(session_id)

                if not session:
                    result = {"success": False, "error": "Session not found"}
                else:
                    measurements = session["measurements"]

                    if measurements:
                        distances = [m.get('distance_cm', m.get('distance_pixels', 0))
                                     for m in measurements]

                        stats = {
                            "count": len(distances),
                            "mean": sum(distances) / len(distances),
                            "min": min(distances),
                            "max": max(distances),
                            "range": max(distances) - min(distances)
                        }
                    else:
                        stats = {"count": 0}

                    result = {
                        "success": True,
                        "session_id": session_id,
                        "statistics": stats,
                        "gestures_detected": len(session.get("gestures_detected", []))
                    }

            elif name == "measure_distance":
                system_mode = "measuring"
                hand = detect_hand()

                if not hand or not hand.get('detected'):
                    result = {"success": False, "error": "No hand detected"}
                else:
                    f1 = arguments.get("finger1", "thumb")
                    f2 = arguments.get("finger2", "index")
                    unit = arguments.get("unit", "pixels")
                    save_to_session = arguments.get("save_to_session", True)

                    pos1 = hand['fingers'][f1]
                    pos2 = hand['fingers'][f2]

                    p1 = (pos1['x'], pos1['y'])
                    p2 = (pos2['x'], pos2['y'])

                    dist_px = calc_distance(p1, p2)

                    measurement = {
                        "success": True,
                        "finger1": f1,
                        "finger2": f2,
                        "distance_pixels": round(dist_px, 2),
                        "finger1_position": pos1,
                        "finger2_position": pos2
                    }

                    if unit == "cm":
                        measurement["distance_cm"] = round(dist_px * calibration_factor, 2)
                        measurement["calibration_factor"] = calibration_factor

                    if save_to_session and current_session_id:
                        add_measurement(current_session_id, measurement)

                    result = measurement

                system_mode = "idle"

            elif name == "calibrate":
                system_mode = "calibrating"
                known_cm = arguments["known_distance_cm"]
                f1 = arguments.get("finger1", "thumb")
                f2 = arguments.get("finger2", "index")

                hand = detect_hand()

                if not hand or not hand.get('detected'):
                    result = {"success": False, "error": "No hand detected"}
                else:
                    pos1 = hand['fingers'][f1]
                    pos2 = hand['fingers'][f2]

                    p1 = (pos1['x'], pos1['y'])
                    p2 = (pos2['x'], pos2['y'])

                    dist_px = calc_distance(p1, p2)
                    calibration_factor = known_cm / dist_px
                    is_calibrated = True

                    if current_session_id and current_session_id in session_data:
                        session_data[current_session_id]["calibration_factor"] = calibration_factor
                        session_data[current_session_id]["is_calibrated"] = True

                    result = {
                        "success": True,
                        "measured_pixels": round(dist_px, 2),
                        "known_distance_cm": known_cm,
                        "calibration_factor": round(calibration_factor, 6)
                    }

                system_mode = "idle"

            elif name == "get_measurement_trends":
                with history_lock:
                    points = list(measurement_history)

                if len(points) < 2:
                    result = {
                        "success": True,
                        "trend": "insufficient_data",
                        "points": len(points)
                    }
                else:
                    values = [p['cm'] if p['cm'] is not None else p['pixels']/10
                              for p in points[-20:]]   

                     
                    if len(values) > 1:
                        trend = "stable"
                        recent_avg = sum(values[-5:]) / 5
                        older_avg = sum(values[:5]) / 5

                        if recent_avg > older_avg * 1.1:
                            trend = "increasing"
                        elif recent_avg < older_avg * 0.9:
                            trend = "decreasing"

                        result = {
                            "success": True,
                            "trend": trend,
                            "recent_average": round(recent_avg, 2),
                            "points_analyzed": len(values)
                        }
                    else:
                        result = {
                            "success": True,
                            "trend": "insufficient_data",
                            "points": len(values)
                        }

            else:
                result = {"error": f"Unknown tool: {name}"}

            return [TextContent(type="text", text=json.dumps(result, indent=2))]

        except Exception as e:
            error_result = {"success": False, "error": str(e)}
            return [TextContent(type="text", text=json.dumps(error_result, indent=2))]


    async def main():
        """Run MCP server"""
        start_gui_thread()

        async with stdio_server() as (read_stream, write_stream):
            await app.run(
                read_stream,
                write_stream,
                app.create_initialization_options()
            )


if __name__ == "__main__":
    if not MEDIAPIPE_OK:
        print("ERROR: MediaPipe not available", file=sys.stderr)
        sys.exit(1)

    if not MCP_OK:
        print("ERROR: MCP SDK not available", file=sys.stderr)
        sys.exit(1)

    asyncio.run(main())