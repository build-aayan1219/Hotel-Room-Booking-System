#!/bin/bash
set -e

# Port provided by hosting provider (default 8080 or PORT env var)
HTTP_PORT=${PORT:-8080}
VNC_PORT=5900
DISPLAY_NUM=99
export DISPLAY=:${DISPLAY_NUM}

echo "=== Starting HotelFlow Web Container ==="
echo "Display: $DISPLAY"
echo "Web Port: $HTTP_PORT"

# 1. Start Xvfb (Virtual Framebuffer Display with standard HD resolution)
Xvfb :${DISPLAY_NUM} -screen 0 1280x800x24 -ac +extension GLX +render -noreset &
XVFB_PID=$!
sleep 2

# 2. Start Fluxbox lightweight window manager (clean window management)
fluxbox &
sleep 1

# 3. Start x11vnc to capture the X11 display
x11vnc -display :${DISPLAY_NUM} -forever -shared -rfbport ${VNC_PORT} -nopw -bg -quiet

# 4. Start websockify / noVNC web server to bridge WebSockets to VNC for browser viewing
websockify --web=/usr/share/novnc/ ${HTTP_PORT} localhost:${VNC_PORT} &

echo "=== noVNC Web Server running on port ${HTTP_PORT} ==="

# 5. Launch HotelFlow JavaFX Application
echo "=== Launching HotelFlow JavaFX GUI ==="
exec java --module-path /app/javafx-sdk/lib \
     --add-modules javafx.controls,javafx.fxml,javafx.graphics \
     -jar /app/hotelflow.jar
