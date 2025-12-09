# 🔧 FIX: Android Emulator System Image Error

## Error:

```
An error occurred while preparing SDK package Google Play Intel x86_64 Atom System Image: Not in GZIP format
```

## Cause:

The system image download was corrupted or interrupted. The file is not a valid GZIP archive.

## ✅ SOLUTION: Delete and Re-download

Follow these steps in order:

---

## METHOD 1: Delete via Android Studio (Recommended)

### Step 1: Open SDK Manager

1. Open **Android Studio**
2. Go to: **Tools** → **SDK Manager**
    - Or click the SDK Manager icon in the toolbar
    - Or press: `Ctrl+Alt+S` (Windows) / `Cmd+,` (Mac) → **SDK Manager**

### Step 2: Navigate to System Images

1. In SDK Manager, click the **SDK Tools** tab
2. Check the box: ☑️ **Show Package Details** (bottom right)
3. Look for: **Google Play Intel x86 Atom System Image**
    - Or any system image with a warning icon

### Step 3: Delete Corrupted Image

1. **Uncheck** the corrupted system image
2. Click **Apply**
3. Confirm deletion
4. Wait for uninstallation to complete

### Step 4: Re-download Clean Image

1. **Check** the same system image again
2. Click **Apply**
3. Accept license agreement
4. Wait for download to complete (may take 5-10 minutes)
5. Click **Finish**

### Step 5: Verify

1. Close SDK Manager
2. Open **AVD Manager** (Tools → Device Manager)
3. Try to start your emulator
4. Should work now! ✅

---

## METHOD 2: Manual File Deletion (If Method 1 Fails)

### Step 1: Find SDK Location

1. Open SDK Manager (Tools → SDK Manager)
2. Look at top of window for **Android SDK Location**
    - Example: `C:\Users\pc\AppData\Local\Android\Sdk`
3. Copy this path

### Step 2: Delete Corrupted Files

1. Open **File Explorer** (Windows) or **Finder** (Mac)
2. Navigate to: `[SDK Location]\system-images\`
    - Full path: `C:\Users\pc\AppData\Local\Android\Sdk\system-images\`
3. Look for folders like:
    - `android-33` or `android-34` (API level folders)
    - `google_apis_playstore` or `google_apis`
4. Inside, find: `x86_64` folder
5. **Delete the entire x86_64 folder**

### Step 3: Delete Temporary Files

Navigate to and delete:

```
C:\Users\pc\AppData\Local\Android\Sdk\temp\
```

Delete all files in this folder.

### Step 4: Re-download via SDK Manager

1. Open SDK Manager again
2. Go to **SDK Platforms** tab
3. Check ☑️ **Show Package Details**
4. Expand the Android version you need (e.g., Android 13.0)
5. Check: ☑️ **Google Play Intel x86_64 Atom System Image**
6. Click **Apply** → Download fresh copy

---

## METHOD 3: Command Line Fix (Advanced)

### Windows PowerShell:

```powershell
# Navigate to SDK directory
cd C:\Users\pc\AppData\Local\Android\Sdk

# Delete corrupted system images
Remove-Item -Recurse -Force .\system-images\*\*\x86_64\

# Delete temp files
Remove-Item -Recurse -Force .\temp\*

# Clear package cache
Remove-Item -Recurse -Force .\package.xml
```

### Then re-download via SDK Manager (Method 1, Step 4)

---

## METHOD 4: Use Different System Image (Quick Workaround)

If re-downloading fails, try a different architecture:

### Option A: Use ARM64 Image (works on all systems)

1. SDK Manager → SDK Platforms
2. Check ☑️ **Show Package Details**
3. Expand Android version
4. Select: ☑️ **Google ARM64-v8a System Image**
    - Note: Slower but more compatible
5. Apply and download

### Option B: Use Google APIs (not Play Store)

1. SDK Manager → SDK Platforms
2. Instead of "Google Play", select:
    - ☑️ **Google APIs Intel x86_64 Atom System Image**
3. Apply and download
    - Note: No Play Store, but works for development

---

## TROUBLESHOOTING

### If Downloads Keep Failing:

**1. Check Internet Connection**

```powershell
# Test download speed
Test-Connection google.com
```

**2. Disable Antivirus Temporarily**

- Some antivirus software blocks SDK downloads
- Temporarily disable during download
- Re-enable after

**3. Use SDK Manager with Proxy**

1. SDK Manager → Settings (gear icon)
2. Check: ☑️ **HTTP Proxy**
3. Try: **No proxy** or configure your network proxy

**4. Clear Android Studio Cache**

```
File → Invalidate Caches → Invalidate and Restart
```

**5. Check Disk Space**

- System images are 1-2 GB each
- Ensure you have 5+ GB free space
- Path: `C:\Users\pc\AppData\Local\Android\Sdk\`

---

## VERIFICATION STEPS

After fixing, verify emulator works:

### 1. Check System Image Installed

```powershell
# Navigate to SDK
cd C:\Users\pc\AppData\Local\Android\Sdk\system-images

# List installed images
dir
```

You should see folders for installed API levels.

### 2. Create/Verify AVD

1. Open **Device Manager** (Tools → Device Manager)
2. Click **Create Device**
3. Choose: **Pixel 5** or **Pixel 7**
4. Click **Next**
5. Select a system image (should show valid options)
6. Click **Next** → **Finish**

### 3. Start Emulator

1. Click ▶️ **Play** button next to your AVD
2. Wait 30-60 seconds for boot
3. Emulator should launch successfully! ✅

---

## RECOMMENDED SYSTEM IMAGE

For best compatibility with your project:

**Android 13 (API 33) or Android 14 (API 34)**

- Architecture: **x86_64** (Intel/AMD) or **ARM64** (M1/M2 Mac)
- Type: **Google Play** (for Play Services)

### Quick Install:

1. SDK Manager → SDK Platforms
2. Check: ☑️ **Android 13.0 (Tiramisu)** or **14.0**
3. Check ☑️ **Show Package Details**
4. Select: ☑️ **Google Play Intel x86_64 Atom System Image**
5. Apply → Wait for download

---

## ALTERNATIVE: Use Physical Device

If emulator issues persist:

### 1. Enable Developer Options on Phone

1. Go to: **Settings** → **About phone**
2. Tap **Build number** 7 times
3. Go back to **Settings** → **Developer options**
4. Enable: ☑️ **USB debugging**

### 2. Connect via USB

1. Connect phone to PC via USB cable
2. On phone, tap **Allow** when prompted for USB debugging
3. In Android Studio, phone should appear in device dropdown

### 3. Install & Test

```bash
# Install directly to phone
adb install -r app/build/outputs/apk/debug/app-debug.apk

# Launch app
adb shell am start -n com.runanywhere.startup_hackathon20/.MainActivity
```

---

## QUICK FIX SUMMARY

**Fastest solution:**

1. Open SDK Manager
2. Uncheck the corrupted system image
3. Apply (deletes it)
4. Check it again
5. Apply (downloads fresh)
6. Done! ✅

**If that fails:**

1. Delete: `C:\Users\pc\AppData\Local\Android\Sdk\system-images\[version]\[type]\x86_64\`
2. Delete: `C:\Users\pc\AppData\Local\Android\Sdk\temp\*`
3. Re-download via SDK Manager

**Time required:** 10-15 minutes (mostly download time)

---

## ✅ SUCCESS INDICATORS

You'll know it's fixed when:

- ✅ No error messages in SDK Manager
- ✅ System image shows as "Installed" (green checkmark)
- ✅ AVD Manager shows your emulator without warnings
- ✅ Emulator launches successfully
- ✅ Can install and run your app

---

**Need help?** The issue is just a corrupted download file. Deleting and re-downloading always fixes
it! 🔧
