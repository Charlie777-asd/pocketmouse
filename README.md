# Pocket Mouse 🖱️📱

Pocket Mouse turns your Android device into a wireless touchpad, keyboard, and remote control for your PC.

## Project Structure

```
POCKET-MOUSE/
├── android-client/    # Android application (Kotlin, Jetpack Compose)
├── desktop-server/    # PC server application (Python, PyAutoGUI / PySide / Tkinter)
├── server.spec        # PyInstaller specification for packaging the desktop server
└── README.md
```

## Components

### 1. Android Client (`/android-client`)
- Mobile application built with Kotlin and Jetpack Compose.
- Connects to the Desktop Server via Wi-Fi (socket/UDP/HTTP communication).
- Features: Touchpad controls, click actions, volume control, media control, presentation mode, etc.

### 2. Desktop Server (`/desktop-server`)
- Background server application for Windows/macOS/Linux.
- Listens for input events from the Android app and simulates mouse and keyboard actions.

## Getting Started

### Running the Desktop Server
```bash
cd desktop-server
python server.py
```

### Building the Desktop Server Executable
```bash
pyinstaller server.spec
```

### Running the Android Client
Open the `android-client` directory in Android Studio and run it on an Android device or emulator.