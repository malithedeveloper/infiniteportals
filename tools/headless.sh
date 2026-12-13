#!/bin/sh
# Runs a command on a private virtual X display with software OpenGL, so a client test opens no window on the
# desktop. Needs Xvnc (TigerVNC) and Mesa. GPU drivers on a virtual display can stall every frame, hence Mesa.
# The game gets OpenAL's null output too, so a test makes no sound on the desktop either. From 26.4 the game opens its
# window with SDL, whose GLX path finds no matching visual on Xvnc; SDL's EGL path works.
#
#     tools/headless.sh ./gradlew :1.21.4-fabric:runClientGametest
set -u
dir=$(mktemp -d)
display=${HEADLESS_DISPLAY:-77}
Xvnc ":$display" -geometry 1280x720 -depth 24 -SecurityTypes None -rfbunixpath "$dir/vnc.sock" -nolisten tcp > "$dir/xvnc.log" 2>&1 &
server=$!
for _ in 1 2 3 4 5 6 7 8 9 10; do [ -S "/tmp/.X11-unix/X$display" ] && break; sleep 0.5; done
env -u WAYLAND_DISPLAY DISPLAY=":$display" __GLX_VENDOR_LIBRARY_NAME=mesa LIBGL_ALWAYS_SOFTWARE=1 GALLIUM_DRIVER=llvmpipe vblank_mode=0 ALSOFT_DRIVERS=null SDL_VIDEO_FORCE_EGL=1 "$@"
status=$?
kill "$server"
rm -rf "$dir"
exit $status
