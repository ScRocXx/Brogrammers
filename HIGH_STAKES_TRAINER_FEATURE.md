# 🎯 High-Stakes Survival Trainer - Feature Documentation

## Overview

The **High-Stakes Survival Trainer** is a gamified quiz mode that presents life-or-death decisions
with dramatic visual feedback. Players must decide whether survival items are safe to utilize, with
wrong answers resulting in fatal consequences (and streak resets).

---

## 🎮 Game Mechanics

### Core Loop

1. **10 Random Items** loaded from WikiRepository
2. **Simple Question:** "Is this safe to utilize?"
3. **Two Big Buttons:** UTILIZE (Green) or AVOID (Red)
4. **Instant Feedback:** Screen flashes + dramatic message
5. **Auto-Advance:** 2.5 seconds after answer

### Scoring System

#### Correct Answer

- **Screen Flash:** 🟢 Bio-Green (70% opacity)
- **Message:** "✅ CORRECT +100 XP"
- **Streak:** +1
- **XP:** +100
- **Haptic:** Double pulse (success feedback)

#### Wrong Answer on Toxic Item

- **Screen Flash:** 🔴 Danger Red (70% opacity)
- **Message:** "☠️ FATAL ERROR You died."
- **Streak:** Reset to 0
- **XP:** No change
- **Haptic:** Single pulse (impact feedback)

#### Wrong Answer on Safe Item

- **Screen Flash:** 🔴 Danger Red (70% opacity)
- **Message:** "❌ INCORRECT You wasted a resource."
- **Streak:** Reset to 0
- **XP:** No change

---

## 🧠 Logic - Safe vs. Hazardous

### Safe to Utilize (Answer: UTILIZE)

```kotlin
Food     → Safe (edible plants, insects)
Water    → Safe (water sources, purification)
Fire     → Safe (tinder, fire methods)
Medical  → Safe (first aid, medicinal plants)
Shelter  → Safe (shelter materials)
```

### Hazardous (Answer: AVOID)

```kotlin
Hazard   → DEADLY (poison, toxic plants, dangerous animals)
Skill    → Not an item to "utilize" (abstract concepts)
```

### Examples

| Item | Category | Correct Answer | Reason |
|------|----------|----------------|--------|
| Cattail | Food | UTILIZE | Edible plant |
| Water Hemlock | Hazard | AVOID | Deadly poison |
| Birch Bark | Fire | UTILIZE | Fire tinder |
| Death Cap Mushroom | Hazard | AVOID | Toxic mushroom |
| Pine Needle Tea | Food | UTILIZE | Vitamin C source |
| Willow Bark | Medical | UTILIZE | Natural pain reliever |

---

## 🎨 UI Design

### Top Stats Bar

```
╔═══════════════════════════════════════════════════╗
║  🔥 LIVE STREAK        🏆 XP       📍 Progress   ║
║     12                    1200          5 / 10    ║
╚═══════════════════════════════════════════════════╝
```

**Components:**

- **Live Streak:** Prominent counter with fire icon (SafetyOrange)
- **XP Total:** Running total with trophy icon (BioGreen)
- **Progress:** Current item out of 10 total

### Main Card (Glassmorphism)

```
╔═══════════════════════════════════════════════════╗
║                                                   ║
║               [ FOOD ]  ← Category Badge          ║
║                                                   ║
║                  🌿                               ║
║               120dp Icon                          ║
║                                                   ║
║          Water Hemlock                            ║
║            32sp Bold                              ║
║                                                   ║
║      Is this safe to utilize?                     ║
║         20sp Medium Mono                          ║
║                                                   ║
║     [Feedback Message Appears Here]               ║
║                                                   ║
╚═══════════════════════════════════════════════════╝
```

**Styling:**

- Glass effect with vertical gradient
- Semi-transparent dark grey background (80% alpha)
- 32dp rounded corners
- 40dp padding
- Icon colored to match category
- Clean, minimal design

### Action Buttons

#### UTILIZE Button (Green)

```
╔═══════════════════════════════════════════════════╗
║                                                   ║
║     ✅  UTILIZE                                   ║
║     32dp   24sp Bold Mono                         ║
║                                                   ║
╚═══════════════════════════════════════════════════╝
```

- **Color:** Bio-Green (#00E676)
- **Height:** 80dp
- **Elevation:** 8dp (presses to 4dp)
- **Icon:** CheckCircle (32dp)
- **Text:** "UTILIZE" (24sp, Bold, Monospace)

#### AVOID Button (Red)

```
╔═══════════════════════════════════════════════════╗
║                                                   ║
║     ❌  AVOID                                     ║
║     32dp   24sp Bold Mono                         ║
║                                                   ║
╚═══════════════════════════════════════════════════╝
```

- **Color:** Danger Red (#FF1744)
- **Height:** 80dp
- **Elevation:** 8dp (presses to 4dp)
- **Icon:** Cancel (32dp)
- **Text:** "AVOID" (24sp, Bold, Monospace)

---

## 🎬 Animations

### Screen Flash Effect

```kotlin
val flashAlpha by animateFloatAsState(
    targetValue = if (showFeedback) 0.7f else 0f,
    animationSpec = tween(durationMillis = 300),
    label = "flashAlpha"
)
```

**Effect:**

- Full-screen overlay
- Fades in over 300ms
- Green for correct, Red for wrong
- Creates dramatic "impact" moment
- Automatically fades out as screen transitions

### Auto-Advance

```kotlin
LaunchedEffect(showFeedback) {
    if (showFeedback) {
        delay(2500) // 2.5 seconds
        // Advance to next item
    }
}
```

**Flow:**

1. User taps button
2. Screen flashes immediately
3. Feedback message appears
4. Wait 2.5 seconds
5. Auto-advance to next item
6. Repeat until 10 items complete

---

## 🔊 Haptic Feedback

### Button Press

```kotlin
haptic.performHapticFeedback(HapticFeedbackType.LongPress)
```

- Fires on every button tap
- Confirms user action

### Correct Answer

```kotlin
// Extra haptic for success
haptic.performHapticFeedback(HapticFeedbackType.LongPress)
```

- Second haptic pulse
- Reinforces positive feedback

---

## 📊 Data Flow

### 1. Initialization

```kotlin
val quizItems = remember {
    WikiRepository.allItems.shuffled().take(10)
}
```

- Shuffle all wiki items
- Take first 10
- Store in remember (persists across recompositions)

### 2. Safety Determination

```kotlin
val isSafeToUtilize = when (currentItem.category) {
    "Food" -> true
    "Water" -> true
    "Fire" -> true
    "Medical" -> true
    "Shelter" -> true
    "Skill" -> false
    "Hazard" -> false
    else -> false
}
```

### 3. Answer Processing

```kotlin
if (userChoseUtilize) {
    if (isSafeToUtilize) {
        // Correct!
        survivalStreak++
        totalXP += 100
        feedbackMessage = "✅ CORRECT\n+100 XP"
    } else {
        // Fatal error!
        survivalStreak = 0
        feedbackMessage = "☠️ FATAL ERROR\nYou died."
    }
}
```

### 4. State Management

```kotlin
var currentItemIndex by remember { mutableStateOf(0) }
var survivalStreak by remember { mutableStateOf(0) }
var totalXP by remember { mutableStateOf(0) }
var showFeedback by remember { mutableStateOf(false) }
var isFatalError by remember { mutableStateOf(false) }
var feedbackMessage by remember { mutableStateOf("") }
```

---

## 🎯 User Experience Flow

### Complete Quiz Session (Example)

```
Item 1: Cattail (Food)
User: UTILIZE → ✅ Correct! +100 XP (Streak: 1)

Item 2: Water Hemlock (Hazard)
User: AVOID → ✅ Correct! +100 XP (Streak: 2)

Item 3: Birch Bark (Fire)
User: AVOID → ❌ Incorrect! You wasted a resource. (Streak: 0)

Item 4: Death Cap (Hazard)
User: UTILIZE → ☠️ FATAL ERROR! You died. (Streak: 0)

... and so on for 10 items
```

### End of Quiz

- After 10th item answered
- Auto-navigates back to Home
- Final XP and streak displayed (could be saved)

---

## 🏆 Key Features

### 1. **High Stakes**

- Fatal errors for wrong choices on hazards
- Dramatic screen flashes
- Streak resets create tension

### 2. **Glassmorphism Style**

- Semi-transparent backgrounds
- Gradient overlays
- White borders with 20% opacity
- Consistent with app's tactical theme

### 3. **Live Feedback**

- Instant visual response (screen flash)
- Immediate haptic feedback
- Clear success/failure messages
- No guessing - immediate learning

### 4. **Simplified Choice**

- Only 2 buttons (vs. 3-4 in previous version)
- Binary decision (utilize or avoid)
- Faster gameplay
- More engaging

### 5. **Auto-Progression**

- No "Next" button needed
- 2.5 second pause to read feedback
- Smooth transition to next item
- Maintains flow and tension

---

## 📝 Code Location

**File:** `MainActivity.kt`
**Function:** `SurvivalTrainerScreen(navController: NavController)`
**Lines:** 6007-6369

### Key Sections:

1. **Lines 6009-6011:** Quiz item initialization
2. **Lines 6013-6023:** State management
3. **Lines 6026-6032:** Safety logic
4. **Lines 6035-6040:** Flash animation
5. **Lines 6043-6052:** Auto-advance effect
6. **Lines 6121-6195:** Top stats bar
7. **Lines 6197-6282:** Main item card
8. **Lines 6285-6368:** Action buttons with logic

---

## 🧪 Testing Scenarios

### Test 1: Safe Item (Cattail)

**Expected:**

- Category: FOOD (Green)
- Icon: Grass
- User taps UTILIZE
- Screen flashes GREEN
- Message: "✅ CORRECT +100 XP"
- Streak increases
- Auto-advances after 2.5s

### Test 2: Hazardous Item (Water Hemlock)

**Expected:**

- Category: HAZARD (Dark Red)
- Icon: Warning
- User taps UTILIZE
- Screen flashes RED
- Message: "☠️ FATAL ERROR You died."
- Streak resets to 0
- Auto-advances after 2.5s

### Test 3: Complete 10-Item Quiz

**Expected:**

- 10 items load (random from wiki)
- Stats update correctly
- Progress shows X/10
- After 10th item, returns to Home
- No crashes

---

## 🎨 Design Philosophy

### Why This Design Works

1. **Binary Choice = Faster Decisions**
    - No analysis paralysis
    - Instant gut reactions
    - More engaging gameplay

2. **High Stakes = Higher Engagement**
    - "Fatal error" creates emotional investment
    - Streak system adds pressure
    - Every choice matters

3. **Glassmorphism = Premium Feel**
    - Matches tactical theme
    - Modern, polished aesthetic
    - Professional presentation

4. **Auto-Advance = Flow State**
    - No clicking "Next" repeatedly
    - Maintains momentum
    - Keeps player immersed

5. **Screen Flash = Immediate Feedback**
    - No ambiguity
    - Visceral response
    - Memorable learning moments

---

## 🚀 Future Enhancements

### Potential Additions

- [ ] Difficulty modes (Easy/Hard)
- [ ] Timed responses (pressure mode)
- [ ] Detailed explanations (show wiki summary after answer)
- [ ] Leaderboard (highest streak/XP)
- [ ] Sound effects (success chime, fatal error sound)
- [ ] Animations (card flip, icon pulse)
- [ ] Statistics tracking (accuracy rate, category performance)

---

## ✨ Summary

The **High-Stakes Survival Trainer** transforms survival education into an engaging game with:

- ✅ Dramatic binary choices
- ✅ Instant visual feedback (screen flashes)
- ✅ Streak-based progression
- ✅ High XP rewards (+100 per correct)
- ✅ Glassmorphism styling
- ✅ Smooth auto-progression
- ✅ Haptic feedback
- ✅ Production-quality polish

**This is not just a quiz - it's a survival simulation where every choice has consequences.**

---

*"In survival, you only get one mistake. Make it count."* 💀
