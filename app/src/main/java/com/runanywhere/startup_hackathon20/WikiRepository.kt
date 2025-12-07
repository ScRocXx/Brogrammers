package com.runanywhere.startup_hackathon20

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*

data class WikiItem(
    val title: String,
    val summary: String,
    val icon: ImageVector,
    val color: Color,
    val category: String
)

object WikiRepository {
    val allItems = listOf(
        // --- WATER & HYDRATION ---
        WikiItem(
            "Water Purification",
            "Clear water is not safe. Viruses are too small for filters. BOIL for 1 minute (3 mins at altitude) to kill pathogens. Chemical tabs take 30 mins.",
            Icons.Rounded.WaterDrop,
            Color(0xFF00BCD4), // Cyan
            "Water"
        ),
        WikiItem(
            "The Solar Still",
            "Dig a hole, place a cup in the center, cover with plastic, and weigh down the center with a rock. Condensation drips into the cup. Slow but pure.",
            Icons.Rounded.WbSunny,
            Color(0xFF00BCD4),
            "Water"
        ),
        WikiItem(
            "Morning Dew Collection",
            "Tie clean absorbent cloth around ankles and walk through tall grass at sunrise. Wring out water into a container. Can yield 1 liter per hour.",
            Icons.Rounded.Grass,
            Color(0xFF00BCD4),
            "Water"
        ),

        // --- FIRE & WARMTH ---
        WikiItem(
            "Birch Bark (Tinder)",
            "Nature's gasoline. The paper-like bark of the White Birch contains flammable oils. It will catch fire from a spark even when soaking wet.",
            Icons.Rounded.LocalFireDepartment,
            Color(0xFFFF9800), // Orange
            "Fire"
        ),
        WikiItem(
            "The Dakota Fire Hole",
            "Dig two connecting holes in the ground. Creates a high-heat, low-smoke fire that is hidden from view. efficient fuel usage.",
            Icons.Rounded.Landscape,
            Color(0xFFFF9800),
            "Fire"
        ),
        WikiItem(
            "Char Cloth",
            "Cotton cloth cooked in a tin without oxygen until black. Catches the smallest spark instantly. Critical for flint-and-steel fire starting.",
            Icons.Rounded.LocalFireDepartment,
            Color(0xFFFF9800),
            "Fire"
        ),
        WikiItem(
            "Pine Resin (Sap)",
            "Found on damaged pine trees. Highly flammable. Can be used as a candle extender, waterproof glue, or applied to wounds as an antiseptic.",
            Icons.Rounded.Forest,
            Color(0xFFFF9800),
            "Fire"
        ),

        // --- SHELTER ---
        WikiItem(
            "Insulation Logic",
            "The ground sucks heat 30x faster than air. Before building a roof, build a 'mattress' of dry leaves or pine needles at least 6 inches thick.",
            Icons.Rounded.Cabin,
            Color(0xFF795548), // Brown
            "Shelter"
        ),
        WikiItem(
            "Debris Hut",
            "A ridgepole structure covered in 3 feet of leaves/debris. Uses body heat to warm the small interior. No fire required.",
            Icons.Rounded.Home,
            Color(0xFF795548),
            "Shelter"
        ),
        WikiItem(
            "Snow Cave",
            "Dig into a drift. Create a raised sleeping platform (cold air sinks). Poke a ventilation hole in the roof to prevent carbon monoxide poisoning.",
            Icons.Rounded.AcUnit,
            Color(0xFF795548),
            "Shelter"
        ),

        // --- EDIBLE FLORA (GREEN) ---
        WikiItem(
            "Cattail (Typha)",
            "The 'Supermarket of the Swamp'. Roots are edible starch (cook like potato). Pollen is flour. Fluff is tinder. Jelly between leaves is antiseptic.",
            Icons.Rounded.Grass,
            Color(0xFF4CAF50), // Green
            "Food"
        ),
        WikiItem(
            "Dandelion",
            "Entire plant is edible. Roots can be roasted for coffee substitute. Leaves are high in Vitamin A. Flowers can be fried.",
            Icons.Rounded.EmojiNature,
            Color(0xFF4CAF50),
            "Food"
        ),
        WikiItem(
            "Stinging Nettle",
            "Touching causes pain, but boiling neutralizes the sting. High in iron and protein. Tastes like spinach. Stem fibers make strong cordage.",
            Icons.Rounded.Spa,
            Color(0xFF4CAF50),
            "Food"
        ),
        WikiItem(
            "Pine Needle Tea",
            "Steep green pine needles in hot water (do not boil). Contains 5x more Vitamin C than lemons. Prevents scurvy and boosts immunity.",
            Icons.Rounded.LocalCafe,
            Color(0xFF4CAF50),
            "Food"
        ),
        WikiItem(
            "Acorns (Oak)",
            "Nutritious but bitter due to tannins. Crush and soak in flowing water for days to leach tannins before making flour/mush.",
            Icons.Rounded.Park,
            Color(0xFF4CAF50),
            "Food"
        ),
        WikiItem(
            "Maple Tree Sap",
            "In early spring, stab the bark. Clear liquid flows out. Drink raw for hydration and sugar energy. Do not confuse with white milky sap (toxic).",
            Icons.Rounded.WaterDrop,
            Color(0xFF4CAF50),
            "Food"
        ),

        // --- FAUNA / PROTEIN ---
        WikiItem(
            "Insects (Protein)",
            "Crickets, grasshoppers, and worms are safer than unknown plants. Remove legs/wings. ALWAYS cook thoroughly to kill internal parasites.",
            Icons.Rounded.BugReport,
            Color(0xFF8BC34A), // Light Green
            "Food"
        ),
        WikiItem(
            "Crayfish",
            "Found in fresh streams under rocks. Trap with simple funnel traps. Boil until red. High protein source.",
            Icons.Rounded.SetMeal,
            Color(0xFF8BC34A),
            "Food"
        ),

        // --- MEDICAL & FIRST AID (RED) ---
        WikiItem(
            "Hemorrhage Control",
            "For bright red spurting blood (arterial), apply direct pressure immediately. Do not peek. If on a limb, apply tourniquet high and tight.",
            Icons.Rounded.MedicalServices,
            Color(0xFFE91E63), // Pink/Red
            "Medical"
        ),
        WikiItem(
            "Willow Bark",
            "Contains salicin (precursor to Aspirin). Chew on clean bark from young twigs to relieve pain, fever, and inflammation.",
            Icons.Rounded.Medication,
            Color(0xFFE91E63),
            "Medical"
        ),
        WikiItem(
            "Yarrow",
            "Feathery leaves. Crush and apply directly to wounds to stop bleeding (coagulant) and prevent infection. Nature's bandage.",
            Icons.Rounded.Healing,
            Color(0xFFE91E63),
            "Medical"
        ),
        WikiItem(
            "Plantain (Broadleaf)",
            "Common weed. Chew leaves into a poultice and apply to bee stings, insect bites, or rashes. Draws out toxins and soothes pain.",
            Icons.Rounded.Eco,
            Color(0xFFE91E63),
            "Medical"
        ),
        WikiItem(
            "Sphagnum Moss",
            "Found in bogs. Absorbs 20x its weight in liquid. Naturally sterile and acidic (kills bacteria). Use as wound dressing or diaper.",
            Icons.Rounded.Spa,
            Color(0xFFE91E63),
            "Medical"
        ),
        WikiItem(
            "Broken Bone Splint",
            "Immobilize the joint above and below the break. Use straight sticks and pad with cloth/moss. Tie securely but check for circulation (pulse).",
            Icons.Rounded.Accessibility,
            Color(0xFFE91E63),
            "Medical"
        ),

        // --- DEADLY HAZARDS (DARK RED) ---
        WikiItem(
            "Water Hemlock",
            "Most deadly plant in North America. Looks like Queen Anne's Lace but has purple blotches on the stem. Eating a small amount causes death.",
            Icons.Rounded.Warning,
            Color(0xFFB71C1C), // Dark Red
            "Hazard"
        ),
        WikiItem(
            "Death Cap Mushroom",
            "Looks like common white mushrooms. Causes liver failure days after ingestion. Survival Rule: Avoid all white-gilled mushrooms.",
            Icons.Rounded.Dangerous,
            Color(0xFFB71C1C),
            "Hazard"
        ),
        WikiItem(
            "Ticks (Lyme)",
            "Check body daily, especially warm creases. Remove by grasping head with tweezers and pulling straight up. Do not burn or smother.",
            Icons.Rounded.BugReport,
            Color(0xFFB71C1C),
            "Hazard"
        ),
        WikiItem(
            "Holly Berries",
            "Bright red berries are often toxic. Holly causes vomiting and dehydration. Only birds can eat them safely.",
            Icons.Rounded.Cancel,
            Color(0xFFB71C1C),
            "Hazard"
        ),

        // --- TOOLS & NAVIGATION ---
        WikiItem(
            "Navigation: Watch Method",
            "Point the hour hand at the sun. South is halfway between the hour hand and the 12. (North in Southern Hemisphere).",
            Icons.Rounded.Explore,
            Color(0xFF607D8B), // Blue Grey
            "Skill"
        ),
        WikiItem(
            "Cordage (Rope)",
            "Extract fibers from Dogbane, Nettle, or Yucca leaves. Twist strands in opposite directions (reverse wrap) to create strong rope.",
            Icons.Rounded.LinearScale,
            Color(0xFF607D8B),
            "Skill"
        ),
        WikiItem(
            "Universal Edibility Test",
            "Strict 24-hour protocol: Separate plant parts. Touch to lip (wait 8 hrs). Chew/spit (wait 8 hrs). Swallow small bit (wait 8 hrs). Only for extreme emergencies.",
            Icons.Rounded.Science,
            Color(0xFF607D8B),
            "Skill"
        ),
        WikiItem(
            "Mirror Signaling",
            "A signal mirror flash can be seen for 10+ miles. Use fingers to aim the flash at a passing plane or boat. Flash 3 times for SOS.",
            Icons.Rounded.Flare,
            Color(0xFF607D8B),
            "Skill"
        ),
        WikiItem(
            "Pace Counting",
            "Track distance. Measure your pace (2 steps) over 100m. Use 'ranger beads' or pebbles to count every 100m traveled to navigate blindly.",
            Icons.Rounded.DirectionsWalk,
            Color(0xFF607D8B),
            "Skill"
        )
    )
}
