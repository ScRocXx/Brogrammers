@echo off
echo ===============================================
echo Finding SDK Model Path
echo ===============================================
echo.

echo Step 1: Killing app...
adb shell am force-stop com.runanywhere.startup_hackathon20
timeout /t 2 > nul

echo Step 2: Clearing logs...
adb logcat -c

echo Step 3: Starting app...
adb shell am start -n com.runanywhere.startup_hackathon20/.MainActivity
timeout /t 5 > nul

echo Step 4: Checking logs for SDK paths...
echo.
adb logcat -d | findstr /i "MyApp SDK"
echo.

echo Step 5: Checking file structure...
echo.
adb shell "run-as com.runanywhere.startup_hackathon20 find files/ -type d 2>/dev/null"
echo.

echo ===============================================
echo Done! Look for lines containing "path" or "file"
echo ===============================================
pause
