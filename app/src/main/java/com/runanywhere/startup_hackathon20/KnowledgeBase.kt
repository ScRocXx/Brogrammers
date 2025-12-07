package com.runanywhere.startup_hackathon20

/**
 * KnowledgeBase - Comprehensive Survival Knowledge Database
 *
 * Contains detailed, realistic survival analysis for various objects/scenarios.
 * Each entry provides 3-4 sentences with actionable survival information.
 */
object KnowledgeBase {

    /**
     * Knowledge entries mapped by keywords
     * Format: List of keywords -> Detailed survival analysis
     *
     * PRIORITY ORDER: Strict categories checked first to prevent hallucinations
     */
    private val knowledgeMap = mapOf(
        // ========================================
        // STRICT CATEGORY 1: BIOLOGICAL/ANIMALS
        // ========================================
        listOf(
            "dog",
            "cat",
            "bird",
            "animal",
            "living",
            "creature",
            "pet",
            "wildlife",
            "mammal",
            "canine",
            "feline"
        ) to """
            • Biological Entity Detected: Non-human living organism identified. Classification: Fauna/Animal Kingdom. Behavior assessment required before approach.
            • Safety Protocol: Approach with extreme caution or avoid contact entirely. Wild animals are unpredictable and may carry rabies, ticks, fleas, or other disease vectors. Domesticated animals in survival scenarios may be scared, injured, or protecting territory - unpredictable behavior is common.
            • Survival Applications: If domesticated (collar visible, friendly behavior), potential assistance with guarding perimeter or tracking/hunting small game. However, feeding an additional creature in survival situation creates resource competition. Do not provoke, corner, or make sudden movements toward any animal - triggers defensive attack response.
        """.trimIndent(),

        // ========================================
        // STRICT CATEGORY 2: TOOLS/TECH/ELECTRONICS
        // ========================================
        listOf(
            "phone",
            "laptop",
            "keyboard",
            "mouse",
            "screen",
            "computer",
            "tablet",
            "electronic",
            "device",
            "smartphone"
        ) to """
            • Scavengeable Technology Detected: Electronic device identified. Post-civilization or off-grid survival scenarios make technology valuable for component harvesting, not original function.
            • Resource Extraction: Contains lithium-ion batteries (extreme fire starter potential via short-circuit - DANGEROUS but effective), glass/plastic components (signaling mirror when polished), copper wiring (snares, bindings), and circuit boards (reflective elements for rescue signaling).
            • Survival Utility Assessment: LOW in current state. Device requires electricity which is unavailable. Systematic deconstruction yields better returns than attempting to power. Battery acid is corrosive - handle with caution. Screen glass can be broken and shaped into cutting tools (wrap handle edge with cloth to prevent hand lacerations).
        """.trimIndent(),

        // ========================================
        // STRICT CATEGORY 3: FLORA/PLANTS
        // ========================================
        listOf("plant", "flower", "leaf", "vegetation", "foliage", "weed") to """
            • Botanical Specimen Identified: Flora classification detected. Visual scan suggests generic plant structure.
            • Critical Warning: Precise identification requires close-up examination of leaves, berries, flowers, and stem structure. Without these details, identification is IMPOSSIBLE and consumption is DEADLY. Assume toxic unless you can perform the Universal Edibility Test.
            • Universal Edibility Test Protocol: 24-hour staged process - (1) Skin contact test, (2) Lip contact test, (3) Tongue test, (4) Chew-and-spit test, (5) Small swallow test, (6) Wait 8 hours. ANY irritation at ANY stage = toxic. Never skip steps or rush process. When in doubt, DO NOT EAT.
        """.trimIndent(),

        listOf("berry", "berries", "fruit") to """
            • Botanical Identification: Wild berry detected - potentially from Rubus (raspberry/blackberry) or Solanaceae (nightshade) family. Color and clustering pattern are critical for safe identification.
            • Toxicity Warning: EXTREME CAUTION REQUIRED. Red/white berries are often toxic (80% rule). Crushing reveals juice color - milky/white juice typically indicates poison. Never eat berries with umbrella-shaped flower clusters.
            • Universal Edibility Test: If desperate, perform 24-hour test: Rub on wrist (wait 15min), touch to lips (wait 15min), place on tongue (wait 15min), chew and spit (wait 15min), swallow small amount (wait 8 hours). Any irritation = toxic.
        """.trimIndent(),

        listOf("mushroom", "fungi", "toadstool") to """
            • Mycological Assessment: Fungal specimen detected. CRITICAL WARNING: Mushroom identification requires expert knowledge. 95% of mushroom poisonings involve "little brown mushrooms" (LBMs) which are nearly impossible to distinguish.
            • Fatal Risk Analysis: Several deadly species (Death Cap, Destroying Angel) cause liver failure with no antidote. Initial symptoms appear 6-24 hours post-ingestion when damage is irreversible.
            • Survival Recommendation: NEVER consume wild mushrooms unless you have professional mycology training. The risk-to-reward ratio is catastrophically poor. Focus on safer protein sources like insects or fish.
        """.trimIndent(),

        listOf("tree", "bark", "wood", "branch") to """
            • Dendrology Identification: Woody plant structure detected. Bark texture and branching pattern suggest temperate climate species. Inner bark (cambium layer) of many trees is edible when processed correctly.
            • Resource Utilization: Exceptional multi-use survival resource. Straight branches create shelter framework and spear shafts. Dry wood provides fuel. Green branches produce signal smoke. Bark can be fashioned into containers or cordage.
            • Tool Crafting: Hardwood branches (oak, ash, hickory) make superior tool handles. Resinous woods (pine, fir) are ideal fire starters. Flexible saplings construct snares and spring traps for small game.
        """.trimIndent(),

        // WATER & CONTAINERS
        listOf("bottle", "container", "cup", "vessel", "jar") to """
            • Resource Classification: Water Container Detected - CRITICAL survival asset. Hydration is your #2 priority after shelter (Rule of 3s: 3 days without water = death).
            • Material Safety: If plastic/polymer, DO NOT boil water directly (releases toxins). Use for cold storage and collection only. If metal (steel/aluminum), safe for direct boiling - place in fire for 3+ minute rolling boil.
            • Alternative Applications: Rainwater collection system, food storage, signaling device (reflection), cordage holder, small animal trap with funnel entrance. Can also be used to transport hot coals for fire relocation.
        """.trimIndent(),

        listOf("water", "stream", "river", "pond", "lake") to """
            • Hydration Source Analysis: Natural water body identified. Clear, flowing water from elevated sources is preferable to stagnant pools. Test water clarity by filling container - if you can't see your fingers through it, pre-filter through cloth.
            • Pathogen Elimination Protocol: ALL wild water contains harmful microorganisms (Giardia, Cryptosporidium, bacteria). Boil at rolling temperature for minimum 3 minutes (5 minutes above 5,000ft elevation). Chemical tablets (iodine/chlorine) require 30min wait time.
            • Collection Strategy: Morning dew can be harvested with absorbent cloth wrung into container (1-2 cups per hour). Solar still produces 1 pint/day in sunny conditions. Never drink urine or seawater - accelerates dehydration through salt concentration.
        """.trimIndent(),

        // MEDICAL & HUMAN
        listOf("hand", "person", "face", "human", "body", "man", "woman") to """
            • Biological Subject Assessment: Human individual detected. Immediate triage priorities: Check ABC (Airway, Breathing, Circulation). Assess consciousness level using AVPU scale (Alert, Voice, Pain, Unresponsive).
            • Environmental Threat Monitoring: Scan for hypothermia indicators - shivering, confusion, slurred speech, blue extremities. Check for dehydration signs - dry mouth, dark urine, dizziness, sunken eyes. Frostbite appears as white/gray waxy skin on fingers, toes, nose, ears.
            • Life-Sustaining Actions: If conscious and responsive, establish shelter immediately to prevent heat loss. Core body temperature drops 25x faster in wet clothing. Pulse should be 60-100bpm at rest. Respiratory rate 12-20 breaths/min. Deviation requires immediate intervention.
        """.trimIndent(),

        listOf("broken", "fracture", "injury", "hurt", "pain", "leg", "arm") to """
            • Trauma Assessment: Suspected bone fracture or soft tissue injury detected. CRITICAL: Do not attempt to "reset" or realign displaced bones - causes permanent nerve/blood vessel damage and excruciating pain. Immobilization is your only goal.
            • Field Splinting Protocol: Find two rigid straight objects (branches, poles) longer than the injured limb. Pad with cloth/moss. Secure splint above and below the injury site using strips of fabric, belts, or paracord. Immobilize joints above AND below fracture point.
            • Shock Prevention: Elevate injured limb above heart level if possible. Monitor for shock symptoms - pale/clammy skin, rapid weak pulse, confusion. Keep victim warm and calm. Open fractures (bone visible) require immediate cloth covering to prevent infection. Seek rescue immediately.
        """.trimIndent(),

        // ELECTRONICS & TECHNOLOGY
        listOf("keyboard", "computer", "laptop", "electronic", "device", "phone", "tablet") to """
            • Salvageable Technology Identification: Electronic device detected. Post-civilization survival makes ALL technology valuable for component harvesting. Do not discard - systematic deconstruction yields critical resources.
            • Resource Extraction Guide: Internal wiring provides excellent snare wire and binding material. LCD/screen layers contain reflective components for emergency signaling (visible for miles). Circuit boards have small amounts of copper and gold (though extraction is complex).
            • Battery Protocols: Lithium batteries are EXTREMELY valuable but volatile. Can provide fire starting through short-circuit sparking (use with extreme caution). Battery acid is corrosive - avoid skin contact. Store batteries separately from metal objects to prevent accidental ignition.
        """.trimIndent(),

        listOf("watch", "clock", "timepiece") to """
            • Chronometric Navigation Tool: Analog watch detected - underrated survival instrument. Modern digital watches are useless for navigation, but analog watches provide directional orientation without compass.
            • Solar Compass Method: Point hour hand directly at the sun. Bisect the angle between hour hand and 12 o'clock position - this line points SOUTH in Northern Hemisphere (NORTH in Southern Hemisphere). Accuracy ±15 degrees, sufficient for general orientation.
            • Time-Based Strategies: Knowing time helps estimate remaining daylight for shelter construction. Each hour of work requires 10min rest to prevent exhaustion. Track water consumption intervals (1 cup every 2-3 hours in temperate climates, more in heat).
        """.trimIndent(),

        // TOOLS & IMPLEMENTS
        listOf("knife", "blade", "tool", "cutting", "sharp") to """
            • Critical Survival Tool Classification: Cutting implement detected - ranks as THE most versatile survival tool. A quality knife replaces 20+ specialized tools and enables 90% of survival tasks.
            • Operational Applications: Shelter construction (cutting branches, shaping stakes), food preparation (skinning game, filleting fish), fire craft (feather sticks, bark processing), tool creation (spear points, trap triggers), cordage processing (splitting fibers), and first aid (cutting bandages, removing splinters).
            • Maintenance Protocol: Keep edge sharp at all times - dull blade requires more force and increases injury risk. Always cut away from your body and major blood vessels. Stone sharpening: 20-degree angle, circular motion, test on thumbnail (should catch, not slide).
        """.trimIndent(),

        listOf("rope", "cord", "string", "wire", "cable") to """
            • Cordage Resource Identified: Binding material detected - second most valuable survival resource after cutting tools. Length and tensile strength determine utility - minimum 50lb breaking strength needed for most applications.
            • Construction Applications: Shelter lashing (ridge poles, A-frame joints), snare and trap construction, bow-drill fire starting, fishing line, climbing assists, gear securing. Synthetic cordage resists rot better than natural fibers but melts near flame.
            • Emergency Substitutes: If cordage unavailable, make primitive rope by twisting plant fibers (bark strips, dead grass, yucca leaves). Two-ply reverse wrap method: twist clockwise, wrap counterclockwise. Creates surprisingly strong cordage - ancient cultures built suspension bridges with this technique.
        """.trimIndent(),

        listOf("lighter", "match", "fire", "spark", "flame") to """
            • Ignition Source Detected: Fire-starting implement identified - PRESERVE AT ALL COSTS. Fire provides warmth (hypothermia prevention), water purification, food cooking, predator deterrent, psychological comfort, and rescue signaling. The value cannot be overstated.
            • Fire Triangle Mastery: Requires three elements - Heat (your ignition source), Fuel (progressive sizing: tinder→kindling→logs), and Oxygen (proper air flow). Build structure before lighting: tinder nest in center, pencil-sized kindling in teepee formation, forearm-sized fuel on standby.
            • Ignition Preservation: Protect lighter/matches from moisture in waterproof container. One lighter = approximately 1,500 lights if used carefully. Matches: strike-anywhere type superior to safety matches. Backup methods: bow drill friction, flint and steel, battery + steel wool, magnifying glass on sunny days.
        """.trimIndent(),

        // FOOD & SUSTENANCE
        listOf("food", "meat", "fish", "protein", "edible") to """
            • Nutrition Source Assessment: Potential food item identified. Remember Rule of 3s: humans survive 3 weeks without food (but only 3 days without water, 3 hours without shelter in harsh conditions). Prioritize water and warmth over foraging initially.
            • Safe Food Hierarchy: (1) Insects - grasshoppers, crickets, grubs = high protein, low risk. Remove wings/legs, cook thoroughly. (2) Fish - universal food source, always cook. (3) Plants - HIGH RISK, requires expert ID. (4) Mammals - difficult to catch, require significant energy expenditure, disease vectors.
            • Preparation Protocol: ALWAYS cook wild food when possible. Cooking kills parasites, bacteria, and breaks down toxins. Roasting over coals is safest (no cross-contamination). Boiling preserves nutrients but requires container. Raw consumption risks severe gastrointestinal illness even from "clean-looking" sources.
        """.trimIndent(),

        listOf("can", "tin", "package", "wrapper", "packaging") to """
            • Preserved Food Container: Sealed food container detected - potential jackpot in survival scenario. Canned goods remain safe indefinitely if seal is intact (no rust, bulging, or leaks). Protein sources (meat, fish, beans) are most valuable.
            • Opening Techniques: If no can opener, use flat rock as friction surface - rub can lid against rock in circular motion until metal wears through. Alternatively, carefully puncture with knife tip around lid circumference. Sharp edges are extremely dangerous - file smooth with rock.
            • Container Reuse: Empty can becomes multi-purpose tool - cooking pot, water boiler, food storage, fish hook holder, signal mirror (polish interior with ash), cutting blade (flatten and sharpen edge). Aluminum cans can be cut into reflective signal panels visible from aircraft.
        """.trimIndent(),

        // SHELTER & PROTECTION
        listOf("tent", "shelter", "tarp", "cover", "roof") to """
            • Shelter Structure Identified: Protective covering detected - addresses your PRIMARY survival need. Rule of 3s places shelter FIRST: you can die of exposure in 3 hours under harsh conditions (rain, wind, freezing temperatures). Dehydration (3 days) and starvation (3 weeks) are slower killers.
            • Hypothermia Prevention: Wet clothing accelerates heat loss by 25x compared to dry. Core body temperature drops from 98.6°F to 95°F = mild hypothermia. Below 90°F = severe (fatal without intervention). Shelter must block wind, trap body heat, and insulate from cold ground.
            • Construction Priorities: Location is critical - elevated ground (avoids water pooling), away from dead trees (widow-makers), near water but not in flood zones. Minimum adequate shelter: 45-degree lean-to with debris covering. Insulation layer between body and ground is non-negotiable - 6+ inches of leaves, pine needles, or moss.
        """.trimIndent(),

        listOf("blanket", "cloth", "fabric", "clothing", "jacket") to """
            • Insulation Material Detected: Fabric/textile resource identified - critical for thermoregulation. Layering principle: base layer (moisture wicking), insulation layer (traps air), outer layer (wind/water protection). Cotton kills when wet - synthetics or wool are superior.
            • Heat Retention Strategy: Heat loss occurs through five pathways - conduction (ground contact), convection (wind), radiation (exposed skin), respiration (breathing cold air), evaporation (sweat). Fabric addresses multiple pathways simultaneously when used correctly.
            • Multi-Purpose Applications: Beyond clothing - water filtration (pre-filter sediment), wound bandaging, cordage material (tear into strips), fire tinder (char cloth preparation), pack/bag construction, signaling flag, moisture collection (dew rag). Bright-colored fabric = visual signal for rescue.
        """.trimIndent(),

        // SIGNALING & RESCUE
        listOf("mirror", "glass", "reflective", "shiny", "metal") to """
            • Signal Device Identified: Reflective surface detected - one of the most effective rescue signaling methods. Mirror flash visible up to 10 miles on clear days, and can attract aircraft attention from extreme distances where voice/whistle cannot reach.
            • Signaling Protocol: Universal distress signal is THREE of anything (3 flashes, 3 fires, 3 whistle blasts, 3 rock piles). Hold mirror at arm's length, create V-peace sign, position target aircraft/searcher in the V, reflect sunlight through V toward target. Sweep horizon periodically even without visible aircraft.
            • Emergency Substitutes: Aluminum foil, polished can bottom, CD/DVD disc, smartphone screen, eyeglasses lens, belt buckle. Even still water in dark container can reflect light. At night, use flashlight or fire - flash three times rapidly, pause, repeat. Smoke during day (green branches create white smoke), flame at night.
        """.trimIndent(),

        listOf("whistle", "sound", "noise", "signal") to """
            • Auditory Signal Device: Sound-producing implement detected - essential component of survival kit. Human voice carries approximately 200-300 meters in forest, while whistle reaches 1+ mile and requires no energy expenditure (voice shouting causes fatigue and dehydration).
            • Universal Distress Code: THREE short blasts, pause, repeat. Internationally recognized distress signal. Response: TWO blasts (I hear you and I'm coming). Continue signaling periodically to maintain auditory beacon. Sound propagates farther in morning/evening due to temperature inversion layers.
            • Sound Strategy Principles: High-pitched frequencies (whistle, metal-on-metal) travel farther than low frequencies. Sound reflects off water surfaces and canyon walls - use terrain to amplify. If no whistle, bang rocks together, strike metal, or use voice in short controlled bursts to preserve energy.
        """.trimIndent(),

        // NAVIGATION & ORIENTATION
        listOf("compass", "direction", "north", "navigation", "map") to """
            • Navigation Instrument Detected: Directional orientation tool identified - enables purposeful movement and prevents deadly circular wandering (documented phenomenon where lost people walk in circles without landmarks, typically 20m diameter loops despite believing they're walking straight).
            • Alternative Navigation Methods: (1) Sun rises in East, sets in West (roughly). (2) Moss grows on north side of trees IN NORTHERN HEMISPHERE (unreliable in dense forest). (3) North Star (Polaris) found via Big Dipper pointer stars - unmoving reference point. (4) Stick shadow method: vertical stick, mark shadow tip, wait 15min, mark again, line = East-West axis.
            • Movement Protocol: STAY PUT if lost and someone knows your intended location. Searchers cover a grid pattern from last known position. Movement dramatically expands search area. If you must move: follow drainages downhill (leads to water, civilization), walk ridgelines for visibility, mark trail with arrows using rocks/sticks, create signal sites in clearings.
        """.trimIndent(),

        // DEFAULT / UNKNOWN OBJECTS
        listOf("object", "thing", "item", "unknown") to """
            • Analysis Status: Inconclusive identification. Visual parameters suggest man-made or modified natural object. Surface structure, material composition, and form factor require manual tactile inspection for utility determination.
            • Survival Assessment Framework: Evaluate object through three criteria - (1) Material hardness and durability (tool potential), (2) Thermal properties (fire starting or insulation), (3) Functional shape (container, cutting edge, fastener). Approximately 40% of random debris has at least one survival application.
            • Recommended Actions: Inspect for sharp edges (cutting/scraping), hollow interior (container), rigid structure (shelter framework), flammable properties (fuel), reflective surfaces (signaling). Even seemingly useless items can serve psychological benefit - maintaining morale in survival situations directly correlates with survival outcome.
        """.trimIndent()
    )

    /**
     * Retrieves the best matching survival knowledge for given input
     *
     * @param input User input text (label + optional question)
     * @return Detailed survival analysis text
     */
    fun getSurvivalKnowledge(input: String): String {
        val normalizedInput = input.lowercase().trim()

        // Find the first matching keyword set
        val matchedEntry = knowledgeMap.entries.firstOrNull { (keywords, _) ->
            keywords.any { keyword -> normalizedInput.contains(keyword) }
        }

        return matchedEntry?.value ?: getDefaultResponse()
    }

    /**
     * Default response when no specific knowledge entry matches (UNKNOWN DEFAULT)
     */
    private fun getDefaultResponse(): String {
        return """
            • Object Unidentified: Classification inconclusive. Structure analysis incomplete.
            • Assessment Required: Recommend manual inspection of object. Examine physical properties - texture, weight, material composition, structural integrity. Look for obvious functional features.
            • Survival Evaluation Question: Can this be useful for Shelter construction, Water collection/purification, or Fire starting? These are your three critical priorities. If object doesn't address these needs, lower priority but retain - unexpected utility often emerges in extended survival scenarios.
        """.trimIndent()
    }

    /**
     * Gets all available knowledge categories for debugging
     */
    fun getAvailableCategories(): List<String> {
        return knowledgeMap.keys.flatten().sorted()
    }
}
