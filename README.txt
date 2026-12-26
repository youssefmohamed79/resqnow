ResQNow (Java)
1. Extract this zip.
2. Android Studio > Open > choose the ResQNow folder.
3. Trust Project, wait for Gradle sync (internet needed the first time).
4. Press Run (this is a debug build, so the DEBUG ONLY mock panel is visible).

Mock test: open HEART RATE > Start Mock Receiver > in the simulator press
"DEBUG: Connect Mock Bluetooth".
Simulator on the PC and ResQNow on an emulator/phone: first run
    adb forward tcp:8765 tcp:8765
