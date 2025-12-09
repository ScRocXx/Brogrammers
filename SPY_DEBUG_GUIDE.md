# SPY Debug Mode - Finding the Exact Error 🔍

## ✅ SPY VERSION INSTALLED

Your ModelDownloader now has detailed debug logging to show exactly what's happening during the
download.

---

## 📋 How to Use

### 1. Install the SPY Version

```bash
# Build with spy logging
.\gradlew.bat assembleDebug

# Install on device/emulator
adb install -r -t app/build/outputs/apk/debug/app-debug.apk
```

### 2. Clear Old Model (if exists)

```bash
adb shell rm /data/data/com.runanywhere.startup_hackathon20/files/model.gguf
```

### 3. Launch App and Start Download

```bash
# Launch app
adb shell am start -n com.runanywhere.startup_hackathon20/.MainActivity

# App will show OnboardingScreen
# Tap "START DOWNLOAD"
```

### 4. Watch Debug Output in Real-Time

```bash
# Filter for DEBUG messages
adb logcat | grep "DEBUG:"

# Or see everything from ModelDownloader
adb logcat | grep -E "(DEBUG|ModelDownloader)"
```

---

## 🔍 What the SPY Output Shows

### Successful Download Sequence

```
DEBUG: ========== DOWNLOAD START ==========
DEBUG: URL: https://huggingface.co/bartowski/Llama-3.2-3B-Instruct-GGUF/resolve/main/Llama-3.2-3B-Instruct-Q4_K_M.gguf?download=true
DEBUG: Destination: /data/data/com.runanywhere.startup_hackathon20/files/model.gguf
DEBUG: Parent directory created: /data/data/com.runanywhere.startup_hackathon20/files
DEBUG: Request built, executing...
DEBUG: ========== HTTP RESPONSE ==========
DEBUG: Response Code: 200
DEBUG: Response Message: OK
DEBUG: Is Successful: true
DEBUG: Headers: [content-type=application/octet-stream, ...]
DEBUG: Response successful, proceeding with download...
⏳ 5% (125.00 MB / 2.50 GB) @ 2.50 MB/s
⏳ 10% (250.00 MB / 2.50 GB) @ 2.48 MB/s
...
DEBUG: ========== FILE VERIFICATION ==========
DEBUG: File exists: true
DEBUG: File size: 2621440000 bytes
DEBUG: ✅ VERIFICATION PASSED!
DEBUG: Final file size: 2.50 GB
```

### Error Scenarios

#### Scenario 1: 403 Forbidden (Access Denied)

```
DEBUG: ========== HTTP RESPONSE ==========
DEBUG: Response Code: 403
DEBUG: Response Message: Forbidden
DEBUG: Is Successful: false
DEBUG: FAILED! Error Code: 403
DEBUG: 403 FORBIDDEN - Access denied. URL might need authentication or is blocked
```

**Fix:** URL needs different authentication or is blocked by HuggingFace

#### Scenario 2: 404 Not Found (Wrong Link)

```
DEBUG: Response Code: 404
DEBUG: Response Message: Not Found
DEBUG: FAILED! Error Code: 404
DEBUG: 404 NOT FOUND - Wrong link or file doesn't exist
```

**Fix:** Check if file exists at that URL, verify spelling

#### Scenario 3: 429 Rate Limited

```
DEBUG: Response Code: 429
DEBUG: Response Message: Too Many Requests
DEBUG: FAILED! Error Code: 429
DEBUG: 429 TOO MANY REQUESTS - Rate limited, try again later
```

**Fix:** Wait 10-30 minutes before trying again

#### Scenario 4: 500/502/503 Server Error

```
DEBUG: Response Code: 502
DEBUG: Response Message: Bad Gateway
DEBUG: FAILED! Error Code: 502
DEBUG: 502 SERVER ERROR - HuggingFace server issue
```

**Fix:** HuggingFace is having issues, try again later

#### Scenario 5: Network Error

```
DEBUG: ========== CRITICAL ERROR ==========
DEBUG: Exception Type: UnknownHostException
DEBUG: Error Message: Unable to resolve host "huggingface.co"
DEBUG: NETWORK ERROR - Cannot resolve hostname. Check internet connection!
```

**Fix:** Check WiFi/data connection

#### Scenario 6: Timeout Error

```
DEBUG: ========== CRITICAL ERROR ==========
DEBUG: Exception Type: SocketTimeoutException
DEBUG: Error Message: timeout
DEBUG: TIMEOUT ERROR - Connection or read timeout. Check network speed!
```

**Fix:** Network too slow, connection dropped

#### Scenario 7: Permission Error

```
DEBUG: ========== CRITICAL ERROR ==========
DEBUG: Exception Type: SecurityException
DEBUG: Error Message: Permission denied
DEBUG: PERMISSION ERROR - Cannot write to file location!
```

**Fix:** Check app permissions

#### Scenario 8: Out of Storage

```
DEBUG: ========== CRITICAL ERROR ==========
DEBUG: Exception Type: IOException
DEBUG: Error Message: No space left on device
DEBUG: IO ERROR - File write issue or network problem
```

**Fix:** Free up storage space (need 3GB+)

---

## 📊 Interpreting HTTP Response Codes

| Code | Meaning | What to Do |
|------|---------|------------|
| 200 | OK | ✅ Download proceeds normally |
| 301/302 | Redirect | ✅ OkHttp follows automatically |
| 403 | Forbidden | ❌ URL blocked or needs auth |
| 404 | Not Found | ❌ Wrong URL or file deleted |
| 429 | Rate Limited | ⏱️ Wait 30 minutes, try again |
| 500 | Server Error | ⏱️ HuggingFace issue, wait & retry |
| 502 | Bad Gateway | ⏱️ HuggingFace CDN issue |
| 503 | Service Unavailable | ⏱️ HuggingFace maintenance |

---

## 🔧 Debug Output Checklist

### Check 1: URL

```
DEBUG: URL: https://huggingface.co/bartowski/...
```

✅ Should be: bartowski/Llama-3.2-3B-Instruct-GGUF  
✅ Should end with: `?download=true`

### Check 2: Destination Path

```
DEBUG: Destination: /data/data/com.runanywhere.startup_hackathon20/files/model.gguf
```

✅ Should be in app's internal storage  
✅ Should be writable

### Check 3: HTTP Response Code

```
DEBUG: Response Code: 200
```

✅ 200 = Good  
❌ 403, 404, 429, 500+ = Bad

### Check 4: Response Body

```
DEBUG: Is Successful: true
```

✅ true = Good  
❌ false = Check error code

### Check 5: Download Progress

```
⏳ 5% (125.00 MB / 2.50 GB) @ 2.50 MB/s
⏳ 10% (250.00 MB / 2.50 GB) @ 2.48 MB/s
```

✅ Should increase continuously  
❌ If stuck at same % for >5 minutes = timeout/stall

### Check 6: File Verification

```
DEBUG: File exists: true
DEBUG: File size: 2621440000 bytes
DEBUG: ✅ VERIFICATION PASSED!
```

✅ File should be ~2.5GB  
❌ If 0 bytes or missing = write failure

---

## 🚀 Quick Test

### Run This Command:

```bash
# Start logcat before launching app
adb logcat -c && adb logcat | grep "DEBUG:"
```

### Expected Output (First 10 Lines):

```
DEBUG: ========== DOWNLOAD START ==========
DEBUG: URL: https://huggingface.co/bartowski/Llama-3.2-3B-Instruct-GGUF/resolve/main/Llama-3.2-3B-Instruct-Q4_K_M.gguf?download=true
DEBUG: Destination: /data/data/com.runanywhere.startup_hackathon20/files/model.gguf
DEBUG: Parent directory created: /data/data/com.runanywhere.startup_hackathon20/files
DEBUG: Request built, executing...
DEBUG: ========== HTTP RESPONSE ==========
DEBUG: Response Code: 200  ← LOOK HERE!
DEBUG: Response Message: OK  ← AND HERE!
DEBUG: Is Successful: true  ← AND HERE!
DEBUG: Response successful, proceeding with download...
```

**If you see Response Code 200 and "Is Successful: true", the download should work!**

---

## 📝 Common Issues & Solutions

### Issue: Response Code 403

**Means:** HuggingFace blocked the download  
**Try:**

1. Verify URL in browser first
2. Add User-Agent header (already done)
3. Try different mirror
4. Check if file requires HuggingFace account

### Issue: Response Code 429

**Means:** Too many requests  
**Try:**

1. Wait 30-60 minutes
2. Don't retry immediately
3. Use different network (mobile data vs WiFi)

### Issue: UnknownHostException

**Means:** Can't reach huggingface.co  
**Try:**

1. Check WiFi connection
2. Try opening huggingface.co in browser
3. Check if DNS is working: `ping huggingface.co`

### Issue: Stuck at 5%

**Means:** Download stalled or timeout  
**Look for:**

```
💓 Still downloading @ X MB/s  ← Should see this every 30s
```

**If no heartbeat logs:** Connection died, timeout occurred

### Issue: "No space left on device"

**Means:** Out of storage  
**Fix:**

```bash
# Check free space
adb shell df -h /data

# Need at least 3GB free
```

---

## 🎯 What to Report

If download still fails, provide these debug lines:

1. **Response Code:**

```
DEBUG: Response Code: ???
```

2. **Error Message:**

```
DEBUG: Response Message: ???
```

3. **Is Successful:**

```
DEBUG: Is Successful: ???
```

4. **Exception (if any):**

```
DEBUG: Exception Type: ???
DEBUG: Error Message: ???
```

5. **Progress before failure:**

```
⏳ ?% (??? MB / 2.50 GB)
```

---

## ✅ Success Indicators

Download is working if you see:

- ✅ `Response Code: 200`
- ✅ `Is Successful: true`
- ✅ Progress updates: `5%`, `10%`, `15%`...
- ✅ Heartbeat logs every 30s: `💓 Still downloading`
- ✅ `✅ VERIFICATION PASSED!`

---

## 🏆 Build Status

```
BUILD SUCCESSFUL in 7s
✅ SPY version compiled
✅ Debug logging enabled
✅ Ready to diagnose
```

---

**Now when you run the app and tap "START DOWNLOAD", the logs will show EXACTLY what's happening!**
🔍

Just run:

```bash
adb logcat | grep "DEBUG:"
```

And share what you see! 📊
