# Tactical Color Palette Reference

## 🎨 Primary Colors

### Background & Surface

```kotlin
DeepCharcoal = Color(0xFF121212)           // Main background
TranslucentDarkGrey = Color(0xFF1E1E1E)    // Card backgrounds (with alpha)
```

### Accent Colors

```kotlin
SafetyOrange = Color(0xFFFF5722)           // Primary CTA buttons, headers
BioGreen = Color(0xFF00E676)               // Safe indicators, success states
CautionYellow = Color(0xFFFFC107)          // Warning states
DangerRed = Color(0xFFFF1744)              // Error states, toxic indicators
```

### Text Colors

```kotlin
OffWhite = Color(0xFFEEEEEE)               // Primary text
OffWhite.copy(alpha = 0.7f)                // Secondary text
OffWhite.copy(alpha = 0.6f)                // Tertiary text
```

---

## 📐 Usage Guide

### Glass Effect Pattern

Every card/surface should use:

```kotlin
Box(
    modifier = Modifier
        .glassEffect()                      // Apply glass border/gradient
        .background(
            TranslucentDarkGrey.copy(alpha = 0.5f),
            RoundedCornerShape(16.dp)
        )
)
```

### Header Pattern

```kotlin
Text(
    text = "SECTION HEADER",                // UPPERCASE
    fontSize = 24.sp,
    fontWeight = FontWeight.Bold,
    fontFamily = FontFamily.Monospace,      // Terminal aesthetic
    color = SafetyOrange
)
```

### Primary Button Pattern

```kotlin
Button(
    colors = ButtonDefaults.buttonColors(
        containerColor = SafetyOrange        // High-visibility CTA
    )
) {
    Text(
        "BUTTON TEXT",                       // UPPERCASE
        fontFamily = FontFamily.Monospace
    )
}
```

### Status Indicator Pattern

```kotlin
// Safe/Success
Icon(tint = BioGreen)
Text(color = BioGreen, fontFamily = FontFamily.Monospace)

// Warning/Caution
Icon(tint = CautionYellow)
Text(color = CautionYellow, fontFamily = FontFamily.Monospace)

// Danger/Error
Icon(tint = DangerRed)
Text(color = DangerRed, fontFamily = FontFamily.Monospace)
```

---

## 🎯 Component-Specific Colors

### Home Screen

- **Top Bar Background**: `DeepCharcoal`
- **Section Headers**: `SafetyOrange`
- **Demo Card**: `BioGreen` accent on glass
- **Tool Icons**: Icon color (Red/Blue/Purple) on translucent background
- **Cards**: Glass effect with `TranslucentDarkGrey`

### Scanner Screen

- **Search Bar**: Glass effect with `SafetyOrange` icon
- **Detection Chip**: Glass effect with `SafetyOrange` background, `BioGreen` status
- **Analyze Button**: `SafetyOrange` solid background
- **HUD Frame**: Safety-level color (Green/Yellow/Red)
- **Chat - User**: `SafetyOrange.copy(alpha = 0.3f)` + glass
- **Chat - AI**: `TranslucentDarkGrey.copy(alpha = 0.6f)` + glass

### Bottom Navigation

- **Background**: `TranslucentDarkGrey`
- **Selected Icon**: `SafetyOrange`
- **Selected Text**: `SafetyOrange` + Monospace
- **Unselected**: `OffWhite.copy(alpha = 0.6f)`
- **Indicator**: `SafetyOrange.copy(alpha = 0.2f)`

### Splash Screen

- **Background**: `DeepCharcoal`
- **Logo**: `SafetyOrange`
- **Progress Bar**: `BioGreen` (success) / `DangerRed` (error)
- **Status Text**: `BioGreen` + Monospace

---

## 🔍 Alpha Transparency Guide

### Background Opacity

```kotlin
TranslucentDarkGrey.copy(alpha = 0.95f)    // Nearly opaque (modal overlays)
TranslucentDarkGrey.copy(alpha = 0.8f)     // Semi-transparent (search bar)
TranslucentDarkGrey.copy(alpha = 0.6f)     // More transparent (chat bubbles)
TranslucentDarkGrey.copy(alpha = 0.5f)     // Light background (cards)
```

### Accent Opacity

```kotlin
SafetyOrange.copy(alpha = 0.3f)            // Subtle highlight background
SafetyOrange.copy(alpha = 0.2f)            // Very subtle (icon boxes, indicators)
SafetyOrange.copy(alpha = 0.15f)           // Ultra-subtle (hover states)
```

### Text Opacity

```kotlin
OffWhite                                    // Primary text (100%)
OffWhite.copy(alpha = 0.9f)                // Body text
OffWhite.copy(alpha = 0.8f)                // Secondary labels
OffWhite.copy(alpha = 0.7f)                // Tertiary info
OffWhite.copy(alpha = 0.6f)                // Disabled/inactive
```

### Glass Effect Opacity

```kotlin
Color.White.copy(alpha = 0.1f)             // Glass gradient top
Color.White.copy(alpha = 0.05f)            // Glass gradient bottom
Color.White.copy(alpha = 0.2f)             // Glass border
```

---

## 📊 Color Psychology

### Why These Colors?

**SafetyOrange (#FF5722)**

- High visibility in low-light conditions
- International safety/emergency color
- Creates urgency for CTAs
- Stands out against dark backgrounds

**BioGreen (#00E676)**

- Represents "safe" and "go"
- Bio-luminescent aesthetic (night vision)
- Positive reinforcement
- High contrast on dark backgrounds

**DeepCharcoal (#121212)**

- Professional, tactical appearance
- Reduces eye strain in low light
- Battery-efficient for OLED screens
- Creates depth for glass effect

**TranslucentDarkGrey (#1E1E1E)**

- Perfect for glass morphism
- Subtle differentiation from background
- Creates layered depth effect
- Modern, premium aesthetic

---

## ✨ Design Philosophy

1. **High Contrast**: Essential for outdoor/survival scenarios
2. **Military Aesthetic**: Tactical, professional, trustworthy
3. **Safety-First**: Color coding for instant recognition
4. **Glass Morphism**: Modern, premium, polished
5. **Monospace Typography**: Technical, precise, terminal-like

**Remember**: Every interactive element should use SafetyOrange. Every success/safe indicator should
use BioGreen. Every card should have the glass effect.
