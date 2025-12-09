# 📸 Screenshot Guide

## How to Capture Screenshots

### Method 1: Using ADB (Recommended for Quality)

```bash
# Connect device
adb devices

# Capture screenshot
adb exec-out screencap -p > screenshot.png

# Or with specific naming
adb exec-out screencap -p > docs/screenshots/01-home-screen.png
```

### Method 2: Device Buttons

1. Press **Power + Volume Down** simultaneously
2. Hold for 1 second
3. Screenshot saved to device
4. Transfer via USB or Google Photos

### Method 3: Android Studio

1. Open Device File Explorer
2. Navigate to `/sdcard/Pictures/Screenshots/`
3. Right-click screenshot → Save As

---

## Required Screenshots

### Priority 1: Must Have (6 screenshots)

#### 1. Home Screen

- **Filename:** `01-home-screen.png`
- **Show:** Dashboard with feature cards, bottom navigation
- **State:** Fresh app, no errors
- **Tips:** Make sure all icons visible, good lighting

#### 2. Scanner - Detection Active

- **Filename:** `02-scanner-detection.png`
- **Show:** Camera view with object detected, label showing
- **State:** ML Kit actively detecting (green indicator)
- **Tips:** Use real object (bottle, plant, stick), good lighting

#### 3. Analysis - SAFE Result

- **Filename:** `03-analysis-safe.png`
- **Show:** Detailed analysis with GREEN danger level
- **Example:** Dandelion, Cattail, Water bottle
- **Tips:** Show full structured output, color clearly visible

#### 4. Analysis - DEADLY Result

- **Filename:** `04-analysis-deadly.png`
- **Show:** Detailed analysis with RED danger level
- **Example:** Death Cap, Hemlock, Poison Ivy
- **Tips:** Show warning indicators clearly

#### 5. Voice Command Active

- **Filename:** `05-voice-command.png`
- **Show:** Microphone active, transcription visible
- **Example:** "What can I do with this?"
- **Tips:** Show waveform or listening indicator

#### 6. Wiki Browse

- **Filename:** `06-wiki-list.png`
- **Show:** Knowledge base with multiple items
- **State:** Scrolled to show variety
- **Tips:** Show search bar, categories visible

### Priority 2: Nice to Have (4 screenshots)

#### 7. Model Download

- **Filename:** `07-onboarding-download.png`
- **Show:** Download progress (if model not yet downloaded)
- **State:** 50% complete with progress bar
- **Tips:** Shows hackathon requirement (model download)

#### 8. Offline Indicator

- **Filename:** `08-offline-mode.png`
- **Show:** Airplane mode ON, app still working
- **State:** Same as screenshot #3 but with status bar showing airplane
- **Tips:** Proves offline capability

#### 9. Wiki Detail

- **Filename:** `09-wiki-detail.png`
- **Show:** Full item detail with all sections
- **Example:** Pine tree with identification, uses, warnings
- **Tips:** Show comprehensive information structure

#### 10. Settings

- **Filename:** `10-settings.png`
- **Show:** Configuration options
- **State:** Clean, organized
- **Tips:** Optional but shows polish

---

## Screenshot Standards

### Technical Requirements:

- **Resolution:** 1080x2400 or higher
- **Format:** PNG (lossless)
- **File Size:** < 2MB each
- **Color Depth:** 24-bit RGB
- **Aspect Ratio:** 9:20 (phone)

### Content Requirements:

- ✅ Actual app running (not mockup)
- ✅ Real data visible
- ✅ Text readable
- ✅ No debug overlays
- ✅ Good lighting
- ✅ Clean UI (no errors)
- ✅ Status bar visible (for context)
- ✅ Navigation bar visible

### What to Avoid:

- ❌ Emulator chrome visible
- ❌ Debug text overlays
- ❌ Error messages (unless intentional)
- ❌ Lorem ipsum placeholder text
- ❌ Blurry images
- ❌ Poor lighting
- ❌ Cut off content

---

## Sample Objects for Screenshots

### Safe Items (Green):

- Water bottle (commonly available)
- Dandelion (if available outside)
- Stick/branch
- Rope
- Knife (be careful!)

### Caution Items (Yellow):

- Generic "plant" (no specific ID)
- Mushroom (store-bought is fine)
- Unknown berry
- Tool without clear identification

### Deadly Items (Red):

- Type "poison ivy" in search
- Type "death cap mushroom"
- Type "hemlock"
- Or scan plant and manually trigger warning

---

## Screenshot Workflow

### Step-by-Step:

1. **Prepare Device**
   ```bash
   # Full charge
   # Good lighting
   # Airplane mode OFF (for first screenshots)
   ```

2. **Clean State**
   ```bash
   # Clear app data for fresh start
   adb shell pm clear com.runanywhere.startup_hackathon20
   
   # Or just restart app
   adb shell am force-stop com.runanywhere.startup_hackathon20
   adb shell am start -n com.runanywhere.startup_hackathon20/.MainActivity
   ```

3. **Home Screen**
   ```bash
   # Launch app
   # Wait for home screen to load fully
   # Capture
   adb exec-out screencap -p > docs/screenshots/01-home-screen.png
   ```

4. **Scanner Screen**
   ```bash
   # Tap Scanner in app
   # Wait for camera to open
   # Point at object (bottle, plant, etc.)
   # Wait for detection (green indicator)
   # Capture while detecting
   adb exec-out screencap -p > docs/screenshots/02-scanner-detection.png
   ```

5. **Analysis Results**
   ```bash
   # Let detection complete
   # Wait for analysis to display
   # Scroll to show full content
   # Capture with danger level visible
   adb exec-out screencap -p > docs/screenshots/03-analysis-safe.png
   ```

6. **Repeat for other screenshots**

7. **Verify All Screenshots**
   ```bash
   # Check they exist
   ls -lh docs/screenshots/
   
   # Open and review each one
   # Make sure text is readable
   # Check colors are accurate
   # Verify no cropping issues
   ```

---

## Post-Processing (Optional)

### If Needed, You Can:

1. **Crop** - Remove excess whitespace
2. **Compress** - Reduce file size (keep > 70% quality)
3. **Annotate** - Add arrows/circles for clarity (optional)
4. **Combine** - Create comparison images (before/after)

### Tools:

- **GIMP** (free, open source)
- **Photoshop** (if available)
- **Online:** TinyPNG (compression)
- **Preview** (macOS) or **Paint** (Windows) for basic edits

### But Keep It Real:

- Don't alter content
- Don't add fake data
- Don't photoshop in features that don't exist
- Screenshots should be honest representation

---

## Adding Screenshots to README

### Once You Have Screenshots:

1. **Upload to GitHub**
   ```bash
   git add docs/screenshots/
   git commit -m "Add app screenshots"
   git push
   ```

2. **Update README.md**
   ```markdown
   ## 📸 Screenshots
   
   ### Home Screen
   <img src="docs/screenshots/01-home-screen.png" width="250" />
   
   Modern glassmorphism UI with quick access to all features.
   
   ### Scanner with Detection
   <img src="docs/screenshots/02-scanner-detection.png" width="250" />
   
   Real-time object detection with ML Kit.
   
   ### Analysis Results
   <img src="docs/screenshots/03-analysis-safe.png" width="250" />
   <img src="docs/screenshots/04-analysis-deadly.png" width="250" />
   
   Color-coded danger levels with detailed survival information.
   
   ### Voice Commands
   <img src="docs/screenshots/05-voice-command.png" width="250" />
   
   Hands-free operation with speech-to-text.
   ```

3. **Or Create Grid Layout**
   ```markdown
   <div align="center">
     <img src="docs/screenshots/01-home-screen.png" width="200" />
     <img src="docs/screenshots/02-scanner-detection.png" width="200" />
     <img src="docs/screenshots/03-analysis-safe.png" width="200" />
   </div>
   ```

---

## Devpost Upload

### For Devpost Submission:

1. Select **3-5 best screenshots**
2. Upload directly to Devpost gallery
3. Add captions:
    - "Home Screen - Modern UI"
    - "Live Object Detection"
    - "Danger Level Classification"
    - "Voice Command Interface"
    - "100% Offline Capability"

### Tips:

- First screenshot = most important (shows in search)
- Use home screen or scanner as first image
- Last screenshot = call to action (result/impact)
- Captions should be concise (1 sentence)

---

## Quality Checklist

Before submitting, verify each screenshot:

- [ ] Resolution at least 1080p
- [ ] File format is PNG
- [ ] Text is readable at all sizes
- [ ] Colors accurate (especially red/yellow/green)
- [ ] No debug info visible
- [ ] Status bar shows realistic state
- [ ] Content appropriate and accurate
- [ ] No personal information visible
- [ ] File size reasonable (< 2MB)
- [ ] Filename descriptive

---

## Need Help?

If emulator is offline or you can't get screenshots:

1. Use **Android Studio's screenshot tool**
2. Take photos of emulator screen (not ideal, but works)
3. Use **screen recording** then extract frames
4. Ask teammate with working device to help

**Remember:** Screenshots show your hard work. Make them count!

---

**Once you have 6-10 good screenshots, your submission is complete!** 📸✅
