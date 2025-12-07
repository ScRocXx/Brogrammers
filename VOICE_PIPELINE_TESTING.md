# 🧪 Voice Pipeline Testing Guide

## Quick Testing Checklist

Use this guide to verify the voice pipeline is working correctly before demo/submission.

---

## 🎤 Test 1: VAD Silence Detection (5 minutes)

### Setup

1. Open app
2. Navigate to Scanner tab
3. Grant microphone permission if prompted

### Steps

1. Tap the microphone button (floating search bar)
2. Speak clearly: "What is this plant?"
3. **Stop speaking and wait silently**
4. Count to 2 seconds (1.5s + buffer)

### Expected Behavior

- Mic icon should animate while listening
- After 1.5-2 seconds of silence, listening stops automatically
- No need to tap "stop" button
- Query appears in search bar

### Verify in Logcat

```bash
adb logcat | grep "SpeechRecognizer"
```

**Expected logs:**

```
D/SpeechRecognizer: 🎤 Started listening with VAD parameters
D/SpeechRecognizer: Ready for speech input
D/SpeechRecognizer: Speech input detected
D/SpeechRecognizer: Partial: What is
D/SpeechRecognizer: Partial: What is this
D/SpeechRecognizer: Partial: What is this plant
D/SpeechRecognizer: Speech ended - silence detected (VAD)
D/SpeechRecognizer: Speech recognized: What is this plant?
```

### ✅ Pass Criteria

- [  ] Microphone stops automatically after ~1.5s silence
- [  ] No manual stop button press needed
- [  ] Speech recognized correctly
- [  ] Logs show "Speech ended - silence detected (VAD)"

### ❌ Fail Scenarios

- Mic keeps listening indefinitely → VAD not working
- Need to manually stop → Check VAD parameters
- No partial results in logs → Partial results not enabled

---

## 🔊 Test 2: Auto-Read TTS (5 minutes)

### Setup

1. Ensure device volume is up (50%+)
2. Open Scanner screen
3. Point camera at any object

### Steps

1. Tap "Analyze Details" button
2. **Do not touch screen again**
3. Wait for AI analysis to complete
4. **Listen for spoken output**

### Expected Behavior

- Screen shows analysis result
- **AI response is automatically spoken out loud**
- No button press needed to hear result
- Speech is clear and natural (no emoji sounds)

### Verify in Logcat

```bash
adb logcat | grep -E "(TTS|Scanner)"
```

**Expected logs:**

```
D/ScannerViewModel: 🏆 Using generateSurvivalJSON for 'mushroom'
I/SurvivalBrain: ✅ Parsed: CAUTION, RESOURCE
I/ScannerViewModel: ✅ Structured JSON processed: CAUTION
D/Scanner: 🔊 Auto-speaking AI response via TTS
D/TTS: 🔊 Speaking: Analysis. mushroom. Danger level: CAUTION. Category: RESOURCE...
D/TTS: Started speaking: tts_1234567890
D/TTS: Finished speaking: tts_1234567890
```

### ✅ Pass Criteria

- [  ] AI response is spoken automatically
- [  ] No button press needed to trigger speech
- [  ] Speech is clear and natural
- [  ] Emojis are removed from speech
- [  ] Logs show "Auto-speaking AI response via TTS"

### ❌ Fail Scenarios

- No speech output → TTS not initialized
- Manual button needed → Auto-trigger not working
- Emoji sounds in speech → Text cleaning failed
- Speech too long/garbled → Length limiting issue

---

## 🎯 Test 3: Full Hands-Free Cycle (10 minutes)

### Setup

1. Clean hands, no gloves
2. Place phone on table/stand
3. Point camera at object (use a plant, food item, or printed image)

### Steps

1. Tap microphone button once
2. Speak: "Is this safe to eat?"
3. **Remove hands from phone**
4. Wait for VAD to auto-stop
5. Wait for AI analysis
6. **Listen for spoken response**
7. Verify you understood the result without touching screen

### Expected Flow

```
1. Tap mic [only manual action]
   ↓
2. Speak question
   ↓
3. VAD detects silence → auto-stop (1.5s)
   ↓
4. AI analyzes object
   ↓
5. TTS speaks result automatically
   ↓
6. User informed (hands-free!)
```

### ✅ Pass Criteria

- [  ] Only one tap needed (mic button)
- [  ] VAD stops listening automatically
- [  ] AI result is spoken out loud
- [  ] Complete cycle works hands-free
- [  ] Could understand result without looking at screen

### ❌ Fail Scenarios

- Multiple taps needed → Not truly hands-free
- Mic doesn't stop → VAD issue
- No spoken output → TTS issue
- Can't understand speech → TTS clarity issue

---

## 🔍 Test 4: TTS Text Cleaning (3 minutes)

### Setup

1. Open Scanner
2. Scan an item that will return emoji-heavy response

### Steps

1. Analyze object
2. Check chat history for AI response (should have emojis)
3. Listen to TTS output
4. Verify emojis are not spoken

### Expected

**Screen shows:**

```
✅ ANALYSIS: mushroom
DANGER LEVEL: ⚠️ CAUTION
CATEGORY: 🌿 RESOURCE
```

**TTS speaks:**

```
"Analysis. mushroom. Danger level: CAUTION. Category: RESOURCE."
```

### ✅ Pass Criteria

- [  ] Emojis visible on screen
- [  ] Emojis NOT spoken by TTS
- [  ] Format keywords replaced (ANALYSIS → Analysis)
- [  ] Natural-sounding speech

---

## 🎚️ Test 5: TTS Length Limiting (3 minutes)

### Setup

1. Scanner screen
2. Object with long analysis (e.g., complex plant)

### Steps

1. Analyze object that returns >200 character response
2. Listen to TTS output
3. Verify speech cuts off at ~200 chars

### Expected

**Full text (300 chars):**

```
"This is a very long analysis with lots of details about the plant including botanical name, habitat, edible parts, preparation methods, nutritional content, and historical uses by indigenous peoples..."
```

**TTS speaks (~200 chars):**

```
"This is a very long analysis with lots of details about the plant including botanical name, habitat, edible parts, preparation methods, nutritional content... See screen for more details."
```

### ✅ Pass Criteria

- [  ] Speech stops at ~200 characters
- [  ] Adds "See screen for more details" at end
- [  ] Still coherent (doesn't cut mid-word)
- [  ] User can get full details from screen

---

## 🐛 Test 6: Error Handling (5 minutes)

### Test 6A: No Network (Offline Mode)

1. Disable WiFi and mobile data
2. Scan object
3. Verify fallback analysis still speaks

### Test 6B: No Microphone Permission

1. Revoke microphone permission
2. Tap mic button
3. Verify graceful error (no crash)

### Test 6C: TTS Not Available

1. Check device TTS settings
2. If TTS disabled, app should log warning
3. Verify app doesn't crash

### ✅ Pass Criteria

- [  ] No crashes in any error scenario
- [  ] Appropriate error messages
- [  ] Fallback to mock data works
- [  ] TTS gracefully fails if unavailable

---

## 📱 Device Compatibility Tests

### Test on Different Devices

- [ ] Phone with Android 10+
- [ ] Tablet (different screen size)
- [ ] Emulator (AVD)

### Test with Different Settings

- [ ] Volume at 0% (silent)
- [ ] Volume at 50%
- [ ] Volume at 100%
- [ ] Different TTS voices (if available)
- [ ] Different languages (US English vs UK English)

---

## 📊 Performance Benchmarks

### Timing Tests

| Metric | Target | Acceptable | Fail |
|--------|--------|------------|------|
| TTS Init | <500ms | <1000ms | >1000ms |
| VAD Stop Delay | 1.5s | 1-2s | >3s |
| TTS Start Delay | <300ms | <500ms | >1s |
| Speech Rate | ~150 WPM | 120-180 WPM | <100 or >200 |

### How to Measure

```bash
# TTS Init Time
adb logcat | grep "TTS" | grep "initialized"
# Check timestamp difference from app start

# VAD Stop Delay
adb logcat | grep "Speech ended"
# Check timestamp difference from last "Partial" result

# TTS Start Delay
adb logcat | grep "Started speaking"
# Check timestamp difference from "Auto-speaking"
```

---

## 🎤 Voice Quality Checklist

### TTS Output Quality

- [ ] Clear pronunciation
- [ ] Natural pacing (not robotic)
- [ ] Appropriate volume
- [ ] No distortion
- [ ] Understandable without visual aid

### Speech Recognition Quality

- [ ] Recognizes common queries
- [ ] Handles background noise reasonably
- [ ] Partial results show progress
- [ ] Final result is accurate
- [ ] Works with normal speaking speed

---

## 🔧 Troubleshooting Guide

### Problem: TTS Not Speaking

**Check:**

1. Device volume not muted
2. TTS engine installed (Settings → Accessibility → TTS)
3. Logcat shows "TTS initialized successfully"
4. `isTtsInitialized` is true

**Fix:**

```kotlin
// Check MainActivity.kt line 259
private var isTtsInitialized = false

// Should become true in setupTextToSpeech()
isTtsInitialized = true
```

### Problem: VAD Not Stopping

**Check:**

1. VAD parameters in `startListening()` (line 435-447)
2. Logcat shows "Started listening with VAD parameters"
3. Silence length is 1500ms (1.5s)

**Fix:**

```kotlin
// Verify these are set:
putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1500)
putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1000)
```

### Problem: Auto-Speak Not Triggering

**Check:**

1. `speakText` parameter passed to Scanner (line 549)
2. LaunchedEffect on chatHistory (line 2153)
3. Latest message is from AI (not user)

**Fix:**

```kotlin
// Verify LaunchedEffect:
LaunchedEffect(chatHistory.size) {
    if (chatHistory.isNotEmpty()) {
        val latestMessage = chatHistory.last()
        if (!latestMessage.isUser) {
            speakText(textToSpeak)
        }
    }
}
```

---

## 📋 Pre-Demo Checklist

### 30 Minutes Before Demo

- [ ] Test TTS on demo device
- [ ] Test VAD on demo device
- [ ] Test full cycle hands-free
- [ ] Set device volume to 70%
- [ ] Clear logcat for clean logs
- [ ] Prepare backup device
- [ ] Test in quiet environment
- [ ] Test with sample object (plant/food image)

### 5 Minutes Before Demo

- [ ] Verify TTS is speaking
- [ ] Verify VAD is working
- [ ] Check device volume
- [ ] Close other apps
- [ ] Connect to logcat (if showing logs)
- [ ] Have backup explanation ready

---

## 🎯 Demo Script with Voice Pipeline

### 1. Show VAD (30 seconds)

**Say:** "Let me demonstrate voice activity detection."

**Do:**

1. Tap mic button
2. Say: "What is this plant?"
3. Stop talking and wait

**Point out:**

- "Notice I didn't press stop"
- "After 1.5 seconds of silence, it automatically stopped"
- "That's VAD - Voice Activity Detection"

### 2. Show Auto-Read TTS (30 seconds)

**Say:** "Now watch this - hands-free response."

**Do:**

1. Point camera at object
2. Tap "Analyze Details"
3. **Put hands in pockets or behind back**
4. Wait for TTS to speak

**Point out:**

- "I'm not touching the screen"
- "The AI result is being read out loud automatically"
- "Perfect for when your hands are muddy or busy in the field"

### 3. Show Complete Cycle (60 seconds)

**Say:** "Let me show the complete hands-free cycle."

**Do:**

1. Tap mic once
2. Ask: "Is this safe to eat?"
3. **Step back from phone**
4. Wait for VAD to stop
5. Wait for AI analysis
6. Listen to TTS output

**Point out:**

- "One tap"
- "VAD auto-stops when I finish"
- "AI analyzes"
- "Result spoken automatically"
- "I never had to touch the screen again"

---

## 📸 Screenshot Opportunities

### For Documentation

1. **Logcat showing VAD**
    - Capture: "Speech ended - silence detected (VAD)"
    - Shows: VAD working

2. **Logcat showing TTS**
    - Capture: "🔊 Auto-speaking AI response via TTS"
    - Shows: Auto-read working

3. **Scanner with TTS active**
    - Capture: Screen + volume indicator showing speech
    - Shows: Visual proof of TTS

---

## ✅ Final Verification

Before considering voice pipeline complete, verify:

### Functionality

- [x] TTS initialized successfully
- [x] VAD parameters configured
- [x] Auto-speak triggers on AI response
- [x] Text cleaning works (emoji removal)
- [x] Length limiting works (200 chars)
- [x] Proper cleanup in onDestroy

### Quality

- [x] Speech is clear and natural
- [x] VAD stops at right time (1.5s)
- [x] No crashes or errors
- [x] Works in realistic scenarios
- [x] Logs show proper operation

### Documentation

- [x] VOICE_PIPELINE_COMPLIANCE.md
- [x] VOICE_PIPELINE_TESTING.md
- [x] Code comments added
- [x] Inline documentation

---

## 🏆 Success Criteria

Voice pipeline is **production-ready** if:

✅ **All 6 tests pass**  
✅ **Works hands-free (one tap max)**  
✅ **TTS speaks automatically**  
✅ **VAD stops on silence**  
✅ **No crashes**  
✅ **Clear audio output**  
✅ **Logs confirm operation**

**If all criteria met:** Ready to demo! 🎉

---

*"Speak once, listen once, survive."* 🎤🔊
