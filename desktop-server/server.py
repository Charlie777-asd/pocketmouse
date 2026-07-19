import socket
import pyautogui
import threading
import sys
import os
import ctypes
import subprocess
import tkinter as tk
from PIL import ImageTk, Image, ImageDraw
import qrcode
import pystray
import queue
from urllib.parse import urlparse, parse_qs
from http.server import BaseHTTPRequestHandler, HTTPServer

# Premium Cursor Physics Config (Standard TV Remote Pointer Curve)
# Direct translation (no low-pass filter lag) with linear acceleration.

class CursorFilter:
    def __init__(self):
        self.accum_x = 0.0
        self.accum_y = 0.0
        
    def process(self, raw_dx, raw_dy):
        # Calculate speed (magnitude)
        speed = (raw_dx**2 + raw_dy**2)**0.5
        if speed == 0:
            return 0, 0
            
        # Standard TV remote pointer acceleration curve:
        # Linear/progressive scale based on speed, with precision at low speeds.
        scale = 1.0 + (speed * 0.08)
        if scale > 3.5:
            scale = 3.5 # Clamp max acceleration to prevent jumpiness
            
        target_dx = raw_dx * scale
        target_dy = raw_dy * scale
        
        # Accumulate sub-pixel deltas
        self.accum_x += target_dx
        self.accum_y += target_dy
        
        move_x = int(self.accum_x)
        move_y = int(self.accum_y)
        
        self.accum_x -= move_x
        self.accum_y -= move_y
        
        return move_x, move_y

cursor_filter = CursorFilter()
last_move_seq = 0

def parse_and_accumulate(msg, total_dx, total_dy):
    global last_move_seq
    try:
        payload = msg.split(":", 1)[1] if ":" in msg else msg
        parts = payload.split(",")
        if len(parts) == 3:
            seq = int(parts[0])
            dx = float(parts[1])
            dy = float(parts[2])
            if seq > last_move_seq:
                last_move_seq = seq
                return total_dx + dx, total_dy + dy
        elif len(parts) == 2:
            dx = float(parts[0])
            dy = float(parts[1])
            return total_dx + dx, total_dy + dy
    except Exception:
        pass
    return total_dx, total_dy

WEB_APP_HTML = """<!DOCTYPE html>
<html>
<head>
    <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
    <title>Pocket Mouse Web Console</title>
    <style>
        * { box-sizing: border-box; margin: 0; padding: 0; user-select: none; }
        body { background: #0f172a; color: #f8fafc; font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; display: flex; flex-direction: column; height: 100vh; overflow: hidden; }
        header { background: #1e293b; padding: 14px; text-align: center; font-weight: bold; font-size: 1.1rem; color: #38bdf8; border-bottom: 1px solid #334155; letter-spacing: 1.5px; }
        
        .tabs { display: flex; background: #1e293b; padding: 4px; gap: 4px; border-bottom: 1px solid #334155; }
        .tab { flex: 1; padding: 10px 4px; text-align: center; font-size: 0.75rem; font-weight: bold; border-radius: 8px; cursor: pointer; color: #94a3b8; transition: all 0.2s; white-space: nowrap; }
        .tab.active { background: linear-gradient(135deg, #38bdf8, #ec4899); color: white; }
        
        .tab-content { flex: 1; display: none; padding: 16px; overflow-y: auto; flex-direction: column; gap: 16px; }
        .tab-content.active { display: flex; }
        
        .touch-container { flex: 1; display: flex; flex-direction: column; gap: 12px; height: 100%; }
        .touchpad { flex: 1; min-height: 200px; background: #1e293b; border: 2px dashed #334155; border-radius: 16px; position: relative; display: flex; align-items: center; justify-content: center; color: #64748b; font-size: 0.9rem; touch-action: none; }
        .touchpad:active { border-color: #38bdf8; }
        
        .row-sens { display: flex; align-items: center; gap: 12px; font-size: 0.8rem; color: #94a3b8; }
        .row-sens input { flex: 1; accent-color: #38bdf8; }
        
        .btn-grid { display: flex; gap: 12px; width: 100%; }
        .btn-grid-3 { display: flex; gap: 12px; width: 100%; }
        
        .btn { flex: 1; background: #1e293b; border: 1px solid #334155; border-radius: 12px; padding: 14px; text-align: center; font-weight: bold; font-size: 0.85rem; color: #f8fafc; cursor: pointer; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 6px; text-decoration: none; min-height: 54px; }
        .btn:active { background: #334155; transform: scale(0.98); }
        .btn.primary { background: linear-gradient(135deg, #38bdf8, #0284c7); border: none; }
        .btn.accent { background: linear-gradient(135deg, #ec4899, #be185d); border: none; }
        
        .dpad-container { display: flex; justify-content: center; align-items: center; padding: 12px 0; }
        .dpad { position: relative; width: 180px; height: 180px; background: #1e293b; border-radius: 50%; border: 3px solid #38bdf8; box-shadow: 0 8px 16px rgba(0,0,0,0.3); }
        .dpad-btn { position: absolute; width: 44px; height: 44px; display: flex; align-items: center; justify-content: center; font-size: 1.25rem; cursor: pointer; border-radius: 50%; }
        .dpad-btn:active { background: rgba(56, 189, 248, 0.2); }
        .dpad-up { top: 8px; left: 68px; }
        .dpad-down { bottom: 8px; left: 68px; }
        .dpad-left { left: 8px; top: 68px; }
        .dpad-right { right: 8px; top: 68px; }
        .dpad-ok { left: 60px; top: 60px; width: 60px; height: 60px; background: #0f172a; border: 1px solid #334155; font-size: 0.95rem; font-weight: bold; color: #38bdf8; display: flex; align-items: center; justify-content: center; border-radius: 50%; }
        .dpad-ok:active { background: #38bdf8; color: white; }
        
        .gyro-bar { display: flex; align-items: center; justify-content: space-between; background: #1e293b; padding: 12px 16px; border-radius: 12px; font-size: 0.85rem; }
        
        .switch { position: relative; display: inline-block; width: 44px; height: 24px; }
        .switch input { opacity: 0; width: 0; height: 0; }
        .slider { position: absolute; cursor: pointer; top: 0; left: 0; right: 0; bottom: 0; background-color: #334155; transition: .4s; border-radius: 24px; }
        .slider:before { position: absolute; content: ""; height: 16px; width: 16px; left: 4px; bottom: 4px; background-color: white; transition: .4s; border-radius: 50%; }
        input:checked + .slider { background-color: #38bdf8; }
        input:checked + .slider:before { transform: translateX(20px); }
    </style>
</head>
<body>
    <header>POCKET MOUSE WEB</header>
    
    <div class="tabs">
        <div class="tab active" onclick="switchTab(0)">🖱️ Touchpad</div>
        <div class="tab" onclick="switchTab(1)">🎮 D-Pad</div>
        <div class="tab" onclick="switchTab(2)">🚀 Launch</div>
        <div class="tab" onclick="switchTab(3)">🖥️ System</div>
        <div class="tab" onclick="switchTab(4)">📊 Slides</div>
    </div>
    
    <div id="tab0" class="tab-content active">
        <div class="touch-container">
            <div class="gyro-bar">
                <span>🚀 Enable Air Mouse (Gyro)</span>
                <label class="switch">
                    <input type="checkbox" id="gyro-toggle" onchange="toggleGyro(this)">
                    <span class="slider"></span>
                </label>
            </div>
            
            <div class="row-sens">
                <span>Sensitivity:</span>
                <input type="range" id="sens" min="0.5" max="3" step="0.1" value="1.5" oninput="updateSens(this.value)">
                <span id="sens-val">1.5x</span>
            </div>
            
            <div id="pad" class="touchpad">
                Touchpad Area (Tap to Left Click)
            </div>
            
            <div class="btn-grid">
                <div class="btn" onclick="sendClick('left')">🖱️ Left Click</div>
                <div class="btn" onclick="sendClick('right')">🖱️ Right Click</div>
            </div>
            <div class="btn-grid">
                <div class="btn" onclick="sendScroll('up')">▲ Scroll Up</div>
                <div class="btn" onclick="sendScroll('down')">▼ Scroll Down</div>
            </div>
        </div>
    </div>
    
    <div id="tab1" class="tab-content">
        <div class="dpad-container">
            <div class="dpad">
                <div class="dpad-btn dpad-up" onclick="sendDpad('up')">▲</div>
                <div class="dpad-btn dpad-down" onclick="sendDpad('down')">▼</div>
                <div class="dpad-btn dpad-left" onclick="sendDpad('left')">◀</div>
                <div class="dpad-btn dpad-right" onclick="sendDpad('right')">▶</div>
                <div class="dpad-ok" onclick="sendDpad('ok')">OK</div>
            </div>
        </div>
        <div class="btn-grid">
            <div class="btn" onclick="sendKey('escape')">← BACK</div>
            <div class="btn" onclick="sendKey('win')">🏠 HOME</div>
        </div>
        <div class="btn-grid-3">
            <div class="btn" onclick="sendMedia('prevtrack')">⏮</div>
            <div class="btn primary" onclick="sendMedia('playpause')">⏸</div>
            <div class="btn" onclick="sendMedia('nexttrack')">⏭</div>
        </div>
        <div class="btn-grid">
            <div class="btn" onclick="sendMedia('volumedown')">🔈 VOL -</div>
            <div class="btn" onclick="sendMedia('volumeup')">🔊 VOL +</div>
        </div>
    </div>
    
    <div id="tab2" class="tab-content">
        <div class="btn-grid">
            <div class="btn primary" onclick="sendLaunch('https://google.com')">🌐 Browser</div>
            <div class="btn accent" onclick="sendLaunch('https://youtube.com')">📺 YouTube</div>
        </div>
        <div class="btn-grid">
            <div class="btn primary" onclick="sendLaunch('https://netflix.com')">🎬 Netflix</div>
            <div class="btn accent" onclick="sendLaunch('https://spotify.com')">🎵 Spotify</div>
        </div>
        <div class="btn-grid">
            <div class="btn primary" onclick="sendLaunch('calc')">🧮 Calculator</div>
            <div class="btn accent" onclick="sendLaunch('notepad')">📝 Notepad</div>
        </div>
    </div>
    
    <div id="tab3" class="tab-content">
        <div class="btn-grid">
            <div class="btn" onclick="sendHotkey('win,d')">💻 Show Desktop</div>
            <div class="btn" onclick="sendHotkey('ctrl,shift,escape')">⚙️ Task Manager</div>
        </div>
        <div class="btn-grid">
            <div class="btn" onclick="sendHotkey('win,l')">🔒 Lock PC</div>
            <div class="btn" onclick="sendHotkey('alt,f4')">❌ Close App</div>
        </div>
        <div class="btn-grid">
            <div class="btn" onclick="sendHotkey('alt,tab')">🔁 Alt + Tab</div>
            <div class="btn" onclick="sendHotkey('win,s')">🔍 Search PC</div>
        </div>
    </div>
    
    <div id="tab4" class="tab-content">
        <div class="btn-grid">
            <div class="btn primary" onclick="sendKey('f5')">⏵ Start (F5)</div>
            <div class="btn accent" onclick="sendKey('escape')">⏹ End (ESC)</div>
        </div>
        <div class="btn-grid">
            <div class="btn" onclick="sendKey('pageup')">◀ Prev Slide</div>
            <div class="btn" onclick="sendKey('pagedown')">▶ Next Slide</div>
        </div>
        <div class="btn-grid">
            <div class="btn" onclick="sendKey('b')">⬛ Black Screen</div>
            <div class="btn" onclick="sendHotkey('ctrl,p')">🔴 Laser Pointer</div>
        </div>
    </div>
    
    <script>
        let sensitivity = 1.5;
        let gyroActive = false;
        
        function switchTab(index) {
            document.querySelectorAll('.tab').forEach((t, i) => {
                t.classList.toggle('active', i === index);
            });
            document.querySelectorAll('.tab-content').forEach((c, i) => {
                c.classList.toggle('active', i === index);
            });
        }
        
        function updateSens(val) {
            sensitivity = parseFloat(val);
            document.getElementById('sens-val').innerText = val + 'x';
        }
        
        function callApi(endpoint, queryParams = {}) {
            let url = '/api/' + endpoint;
            let q = new URLSearchParams(queryParams).toString();
            if (q) url += '?' + q;
            fetch(url).catch(console.error);
        }
        
        function sendMove(dx, dy) {
            callApi('move', { dx: dx, dy: dy });
        }
        
        function sendClick(btn) {
            callApi('click', { btn: btn });
        }
        
        function sendScroll(dir) {
            callApi('scroll', { dir: dir });
        }
        
        function sendKey(val) {
            callApi('key', { val: val });
        }
        
        function sendHotkey(val) {
            callApi('hotkey', { val: val });
        }
        
        function sendMedia(val) {
            callApi('media', { val: val });
        }
        
        function sendDpad(val) {
            callApi('dpad', { val: val });
        }
        
        function sendLaunch(val) {
            callApi('launch', { val: val });
        }
        
        let pad = document.getElementById('pad');
        let touchStart = null;
        let lastTouchEnd = 0;
        
        pad.addEventListener('touchstart', (e) => {
            touchStart = { x: e.touches[0].clientX, y: e.touches[0].clientY };
        });
        
        pad.addEventListener('touchmove', (e) => {
            if (!touchStart) return;
            let dx = (e.touches[0].clientX - touchStart.x) * sensitivity * 1.5;
            let dy = (e.touches[0].clientY - touchStart.y) * sensitivity * 1.5;
            
            if (Math.abs(dx) > 0.5 || Math.abs(dy) > 0.5) {
                sendMove(Math.round(dx), Math.round(dy));
                touchStart = { x: e.touches[0].clientX, y: e.touches[0].clientY };
            }
            e.preventDefault();
        });
        
        pad.addEventListener('touchend', (e) => {
            touchStart = null;
            let now = Date.now();
            if (now - lastTouchEnd < 300) {
                sendClick('double');
            } else {
                setTimeout(() => {
                    if (Date.now() - lastTouchEnd >= 300) {
                        sendClick('left');
                    }
                }, 300);
            }
            lastTouchEnd = now;
        });
        
        let lastAlpha = null;
        let lastBeta = null;
        let lastGamma = null;
        
        function toggleGyro(cb) {
            if (cb.checked) {
                if (typeof DeviceOrientationEvent !== 'undefined' && 
                    typeof DeviceOrientationEvent.requestPermission === 'function') {
                    DeviceOrientationEvent.requestPermission()
                        .then(response => {
                            if (response == 'granted') {
                                enableGyro(true);
                            } else {
                                cb.checked = false;
                                alert("Permission denied!");
                            }
                        })
                        .catch(err => {
                            cb.checked = false;
                            console.error(err);
                        });
                } else {
                    enableGyro(true);
                }
            } else {
                enableGyro(false);
            }
        }
        
        function enableGyro(enable) {
            gyroActive = enable;
            lastAlpha = null;
            lastBeta = null;
            lastGamma = null;
        }
        
        window.addEventListener('deviceorientation', (e) => {
            if (!gyroActive) return;
            
            let alpha = e.alpha;
            let beta = e.beta;
            let gamma = e.gamma;
            
            if (lastAlpha === null) {
                lastAlpha = alpha;
                lastBeta = beta;
                lastGamma = gamma;
                return;
            }
            
            let dy = (beta - lastBeta);
            let dx = -(alpha - lastAlpha);
            
            if (dx > 180) dx -= 360;
            if (dx < -180) dx += 360;
            
            lastAlpha = alpha;
            lastBeta = beta;
            lastGamma = gamma;
            
            let speed = Math.sqrt(dx*dx + dy*dy);
            if (speed > 0.05) {
                let sendX = Math.round(dx * 16 * sensitivity);
                let sendY = Math.round(dy * 16 * sensitivity);
                if (sendX !== 0 || sendY !== 0) {
                    sendMove(sendX, sendY);
                }
            }
        });
    </script>
</body>
</html>"""

# Disable fail-safe to prevent server crash if mouse hits edge of the screen
pyautogui.FAILSAFE = False
pyautogui.PAUSE = 0  # Completely remove PyAutoGUI's default 100ms pause delay

UDP_IP = "0.0.0.0"
UDP_PORT = 5000

# Global shutdown event to close socket cleanly
shutdown_event = threading.Event()
server_socket = None
command_queue = queue.Queue()

def is_admin():
    if os.name != 'nt':
        return True
    try:
        return ctypes.windll.shell32.IsUserAnAdmin()
    except Exception:
        return False

def run_as_admin_and_configure():
    if os.name != 'nt':
        return True
    
    # Check if a marker file exists in AppData/PocketMouse to avoid running netsh
    appdata = os.environ.get('APPDATA', '')
    marker_dir = os.path.join(appdata, 'PocketMouse')
    marker_file = os.path.join(marker_dir, '.firewall_configured')
    
    if os.path.exists(marker_file):
        return True

    if is_admin():
        # Configure firewall rule silently
        try:
            os.makedirs(marker_dir, exist_ok=True)
            # Delete old rules to avoid duplicates
            subprocess.run(
                'netsh advfirewall firewall delete rule name="PocketMouseLocal"',
                shell=True,
                stdout=subprocess.DEVNULL,
                stderr=subprocess.DEVNULL,
                creationflags=0x08000000  # CREATE_NO_WINDOW
            )
            subprocess.run(
                'netsh advfirewall firewall delete rule name="PocketMouseHttp"',
                shell=True,
                stdout=subprocess.DEVNULL,
                stderr=subprocess.DEVNULL,
                creationflags=0x08000000  # CREATE_NO_WINDOW
            )
            # Add rule for UDP 5000
            subprocess.run(
                'netsh advfirewall firewall add rule name="PocketMouseLocal" dir=in action=allow protocol=UDP localport=5000 profile=any',
                shell=True,
                stdout=subprocess.DEVNULL,
                stderr=subprocess.DEVNULL,
                creationflags=0x08000000  # CREATE_NO_WINDOW
            )
            # Add rule for TCP 8080
            subprocess.run(
                'netsh advfirewall firewall add rule name="PocketMouseHttp" dir=in action=allow protocol=TCP localport=8080 profile=any',
                shell=True,
                stdout=subprocess.DEVNULL,
                stderr=subprocess.DEVNULL,
                creationflags=0x08000000  # CREATE_NO_WINDOW
            )
            # Write marker file
            with open(marker_file, 'w') as f:
                f.write('configured')
        except Exception:
            pass
        return True
    else:
        # Check if the rule is already there using netsh (non-admin can do this)
        try:
            res = subprocess.run(
                'netsh advfirewall firewall show rule name="PocketMouseLocal"',
                shell=True,
                stdout=subprocess.PIPE,
                stderr=subprocess.PIPE,
                creationflags=0x08000000
            )
            if res.returncode == 0:
                # Rule exists! Create marker file so we don't call netsh again
                try:
                    os.makedirs(marker_dir, exist_ok=True)
                    with open(marker_file, 'w') as f:
                        f.write('configured')
                except Exception:
                    pass
                return True
        except Exception:
            pass

        # Relaunch the program with admin rights
        script = os.path.abspath(sys.argv[0])
        params = f'"{script}"'
        try:
            if getattr(sys, 'frozen', False):
                ctypes.windll.shell32.ShellExecuteW(None, "runas", sys.executable, "", None, 1)
            else:
                ctypes.windll.shell32.ShellExecuteW(None, "runas", sys.executable, params, None, 1)
        except Exception:
            pass
        sys.exit(0)

class PocketMouseHttpHandler(BaseHTTPRequestHandler):
    def log_message(self, format, *args):
        pass # Suppress http server console logs

    def do_GET(self):
        parsed = urlparse(self.path)
        if parsed.path.startswith("/api/"):
            params = parse_qs(parsed.query)
            cmd = parsed.path.split("/")[-1].upper()
            msg = None
            if cmd == "MOVE":
                dx = params.get("dx", ["0"])[0]
                dy = params.get("dy", ["0"])[0]
                msg = f"MOVE:{dx},{dy}"
            elif cmd == "CLICK":
                btn = params.get("btn", ["left"])[0]
                msg = f"CLICK:{btn}"
            elif cmd == "SCROLL":
                dir = params.get("dir", ["up"])[0]
                msg = f"SCROLL:{dir}"
            elif cmd == "KEY":
                val = params.get("val", [""])[0]
                msg = f"KEY:{val}"
            elif cmd == "HOTKEY":
                val = params.get("val", [""])[0]
                msg = f"HOTKEY:{val}"
            elif cmd == "TEXT":
                val = params.get("val", [""])[0]
                msg = f"TEXT:{val}"
            elif cmd == "MEDIA":
                val = params.get("val", [""])[0]
                msg = f"MEDIA:{val}"
            elif cmd == "DPAD":
                val = params.get("val", [""])[0]
                msg = f"DPAD:{val}"
            elif cmd == "LAUNCH":
                val = params.get("val", [""])[0]
                msg = f"LAUNCH:{val}"

            if msg:
                command_queue.put((msg, (self.client_address[0], 0), None))
                
            self.send_response(200)
            self.send_header("Content-Type", "application/json")
            self.send_header("Access-Control-Allow-Origin", "*")
            self.end_headers()
            self.wfile.write(b'{"status":"ok"}')
        else:
            self.send_response(200)
            self.send_header("Content-Type", "text/html; charset=utf-8")
            self.end_headers()
            self.wfile.write(WEB_APP_HTML.encode('utf-8'))

def get_lan_ip():
    """Retrieve the primary LAN IP using a dummy socket connection to avoid 127.0.0.1."""
    try:
        s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        s.connect(("8.8.8.8", 80))
        ip = s.getsockname()[0]
        s.close()
        return ip
    except Exception:
        return "127.0.0.1"

def worker_thread():
    while not shutdown_event.is_set():
        try:
            # Wait for a command from the queue
            item = command_queue.get(timeout=0.5)
            message, client_addr, sock = item
            
            # Coalesce MOVE commands if any are pending in the queue
            is_move = message.startswith("MOVE:") or (":" not in message and not message.startswith("CONNECT") and not message.startswith("DISCONNECT") and not message.startswith("PING") and not message.startswith("DISCOVER"))
            if is_move:
                total_dx, total_dy = parse_and_accumulate(message, 0, 0)
                
                # Check for subsequent MOVE commands in the queue to coalesce them
                while not command_queue.empty():
                    try:
                        next_item = command_queue.get_nowait()
                        next_msg, next_addr, next_sock = next_item
                        next_is_move = next_msg.startswith("MOVE:") or (":" not in next_msg and not next_msg.startswith("CONNECT") and not next_msg.startswith("DISCONNECT") and not next_msg.startswith("PING") and not next_msg.startswith("DISCOVER"))
                        
                        if next_is_move:
                            total_dx, total_dy = parse_and_accumulate(next_msg, total_dx, total_dy)
                            command_queue.task_done()
                        else:
                            # Not a MOVE command, process the accumulated MOVE first, then process this non-move command
                            if total_dx != 0 or total_dy != 0:
                                move_x, move_y = cursor_filter.process(total_dx, total_dy)
                                if move_x != 0 or move_y != 0:
                                    pyautogui.move(move_x, move_y)
                                total_dx, total_dy = 0, 0
                            process_command(next_msg, next_addr, next_sock)
                            command_queue.task_done()
                            break
                    except queue.Empty:
                        break
                
                if total_dx != 0 or total_dy != 0:
                    move_x, move_y = cursor_filter.process(total_dx, total_dy)
                    if move_x != 0 or move_y != 0:
                        pyautogui.move(move_x, move_y)
            else:
                process_command(message, client_addr, sock)
                
            command_queue.task_done()
        except queue.Empty:
            continue
        except Exception:
            pass

def start_server():
    global server_socket
    server_socket = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    server_socket.settimeout(1.0) # Set timeout to allow checking shutdown_event
    try:
        server_socket.bind((UDP_IP, UDP_PORT))
    except Exception as e:
        print(f"[ERROR] Failed to bind to port {UDP_PORT}: {e}")
        sys.exit(1)

    # Start queue processor worker thread
    worker = threading.Thread(target=worker_thread, daemon=True)
    worker.start()

    while not shutdown_event.is_set():
        try:
            data, addr = server_socket.recvfrom(1024)
            message = data.decode("utf-8").strip()
            command_queue.put((message, addr, server_socket))
        except socket.timeout:
            continue
        except Exception as e:
            pass
            
    try:
        server_socket.close()
    except Exception:
        pass

def process_command(message, client_addr, sock):
    client_ip = client_addr[0]
    try:
        if ":" in message:
            command, payload = message.split(":", 1)
        else:
            command = "MOVE"
            payload = message

        if command == "CONNECT":
            print(f"[{client_ip}] Connected")
            try:
                sock.sendto(b"CONNECTED_ACK", client_addr)
            except Exception as e:
                print(f"[WARNING] Failed to send CONNECTED_ACK to {client_ip}: {e}")

        elif command == "DISCOVER":
            try:
                sock.sendto(b"POCKET_MOUSE_SERVER:", client_addr)
            except Exception as e:
                pass

        elif command == "PING":
            try:
                sock.sendto(b"PONG", client_addr)
            except Exception as e:
                pass

        elif command == "DISCONNECT":
            print(f"[{client_ip}] Disconnected")

        elif command == "MOVE":
            parts = payload.split(",")
            if len(parts) == 3:
                seq, dx, dy = int(parts[0]), float(parts[1]), float(parts[2])
                if seq > last_move_seq:
                    last_move_seq = seq
                    move_x, move_y = cursor_filter.process(dx, dy)
                    if move_x != 0 or move_y != 0:
                        pyautogui.move(move_x, move_y)
            elif len(parts) == 2:
                dx, dy = float(parts[0]), float(parts[1])
                move_x, move_y = cursor_filter.process(dx, dy)
                if move_x != 0 or move_y != 0:
                    pyautogui.move(move_x, move_y)
            
        elif command == "CLICK":
            if payload == "left":
                pyautogui.click()
            elif payload == "right":
                pyautogui.rightClick()
            elif payload == "double":
                pyautogui.doubleClick()
                
        elif command == "SCROLL":
            if payload == "up":
                pyautogui.scroll(120)
            elif payload == "down":
                pyautogui.scroll(-120)
                
        elif command == "KEY":
            if len(payload) == 1:
                pyautogui.write(payload)
            else:
                pyautogui.press(payload)
            
        elif command == "TEXT":
            pyautogui.write(payload)
            
        elif command == "MEDIA":
            pyautogui.press(payload)
            
        elif command == "DPAD":
            dpad_key_map = {
                "up": "up",
                "down": "down",
                "left": "left",
                "right": "right",
                "ok": "enter"
            }
            mapped_key = dpad_key_map.get(payload.lower())
            if mapped_key:
                pyautogui.press(mapped_key)

        elif command == "HOTKEY":
            keys = payload.split(",")
            pyautogui.hotkey(*keys)

        elif command == "KEYDOWN":
            # Supports single key ("space") or combo ("ctrl,c")
            keys = [k.strip() for k in payload.split(",") if k.strip()]
            for k in keys:
                try:
                    pyautogui.keyDown(k)
                except Exception as e:
                    print(f"[WARNING] KEYDOWN failed for key '{k}': {e}")

        elif command == "KEYUP":
            # Release in reverse order to properly undo combos
            keys = [k.strip() for k in payload.split(",") if k.strip()]
            for k in reversed(keys):
                try:
                    pyautogui.keyUp(k)
                except Exception as e:
                    print(f"[WARNING] KEYUP failed for key '{k}': {e}")
            
        elif command == "LAUNCH":
            try:
                if payload.startswith("http://") or payload.startswith("https://"):
                    import webbrowser
                    webbrowser.open(payload)
                else:
                    import subprocess
                    subprocess.Popen(payload, shell=True)
            except Exception as e:
                print(f"[WARNING] Failed to launch {payload}: {e}")
                
    except Exception as e:
        print(f"[WARNING] Error processing '{message}' from {client_ip}: {e}")

tray_icon = None

def setup_tray(root):
    global tray_icon
    # Generate simple mouse icon in memory
    image = Image.new('RGB', (64, 64), color='#121212')
    draw = ImageDraw.Draw(image)
    draw.rectangle([16, 16, 48, 48], fill='#121212', outline='#00FFCC', width=4)
    draw.line([32, 16, 32, 32], fill='#00FFCC', width=4)

    def on_show(icon, item):
        root.after(0, lambda: (root.deiconify(), root.lift()))

    def on_exit(icon, item):
        icon.stop()
        shutdown_event.set()
        try:
            if server_socket:
                server_socket.close()
        except Exception:
            pass
        root.after(0, lambda: (root.destroy(), root.quit()))

    menu = pystray.Menu(
        pystray.MenuItem('Show QR Code', on_show, default=True),
        pystray.MenuItem('Exit', on_exit)
    )

    tray_icon = pystray.Icon("pocketmouse", image, "Pocket Mouse Server", menu)
    threading.Thread(target=tray_icon.run, daemon=True).start()

def run_gui(local_ip):
    root = tk.Tk()
    root.title("Pocket Mouse Server")
    root.geometry("350x450")
    root.resizable(False, False)
    root.configure(bg="#121212")

    # Construct connection URL (works for both native client scan & web browsers)
    conn_str = f"http://{local_ip}:8080"

    # Generate QR Code
    qr = qrcode.QRCode(
        version=1,
        error_correction=qrcode.constants.ERROR_CORRECT_L,
        box_size=6,
        border=4,
    )
    qr.add_data(conn_str)
    qr.make(fit=True)

    # Convert QR Code to PIL Image and resize
    qr_img = qr.make_image(fill_color="black", back_color="white")
    qr_img = qr_img.resize((200, 200), Image.Resampling.LANCZOS)
    
    # Convert to ImageTk
    img = ImageTk.PhotoImage(qr_img)

    # UI Header
    header = tk.Label(
        root,
        text="POCKET MOUSE",
        font=("Helvetica", 16, "bold"),
        fg="#00FFCC",
        bg="#121212",
        pady=15
    )
    header.pack()

    # Subheader / Scan Instruction
    subheader = tk.Label(
        root,
        text="Scan QR code to connect instantly",
        font=("Helvetica", 10),
        fg="#FFFFFF",
        bg="#121212",
        pady=5
    )
    subheader.pack()

    # QR Code Label
    qr_label = tk.Label(root, image=img, bg="#121212", borderwidth=0)
    qr_label.image = img # Keep a reference
    qr_label.pack(pady=15)

    # IP Readout
    ip_label = tk.Label(
        root,
        text=f"IP Address: {local_ip}",
        font=("Helvetica", 12, "bold"),
        fg="#00FFCC",
        bg="#121212",
        pady=5
    )
    ip_label.pack()

    # Port & Status Readout
    status_label = tk.Label(
        root,
        text="Port: 5000 | Status: Listening...",
        font=("Helvetica", 10, "italic"),
        fg="#AAAAAA",
        bg="#121212",
        pady=5
    )
    status_label.pack()

    def on_close():
        # Hide the GUI window instead of destroying it
        root.withdraw()

    root.protocol("WM_DELETE_WINDOW", on_close)
    
    # Setup system tray icon
    setup_tray(root)
    
    root.mainloop()

def start_http_server():
    try:
        httpd = HTTPServer(("0.0.0.0", 8080), PocketMouseHttpHandler)
        print(f"[HTTP] Web Client Server running at http://{get_lan_ip()}:8080")
        httpd.serve_forever()
    except Exception as e:
        print(f"[WARNING] Failed to start HTTP server: {e}")

if __name__ == "__main__":
    # Check UAC privileges and silently configure Windows Firewall
    run_as_admin_and_configure()
    
    # Retrieve local LAN IP address
    local_ip = get_lan_ip()
    
    # Start the HTTP web client server thread as a persistent background thread
    http_thread = threading.Thread(target=start_http_server, daemon=True)
    http_thread.start()
    
    # Start the UDP socket server thread as a persistent background thread (daemon=False)
    server_thread = threading.Thread(target=start_server, daemon=False)
    server_thread.start()
    
    # Run the dark-themed Tkinter GUI in the main thread
    run_gui(local_ip)