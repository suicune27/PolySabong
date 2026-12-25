package com.example.game

import androidx.compose.ui.graphics.Color

enum class BreedRarity(
    val label: String,
    val color: Color,
    val dupCoins: Int,
    val auraRgb: FloatArray
) {
    COMMON("COMMON", Color(0xFFA3B1C6), 25, floatArrayOf(0.75f, 0.80f, 0.88f)),
    UNCOMMON("UNCOMMON", Color(0xFF22E58B), 50, floatArrayOf(0.14f, 0.90f, 0.55f)),
    RARE("RARE", Color(0xFF00E5FF), 100, floatArrayOf(0.05f, 0.90f, 1.0f)),
    EPIC("EPIC", Color(0xFFC06CFF), 180, floatArrayOf(0.76f, 0.35f, 1.0f)),
    LEGEND("LEGEND", Color(0xFFFFD700), 400, floatArrayOf(1.0f, 0.84f, 0.14f))
}

enum class BreedAccessory {
    BOXING_GLOVES,
    GOLDEN_CROWN,
    CYBER_VISOR,
    NINJA_HEADBAND
}

enum class UltimateType(
    val shortLabel: String,
    val callout: String,
    val uiColor: Color,
    val rgb: FloatArray
) {
    BLAZING_FLURRY("FLURRY", "BLAZING FLURRY!", Color(0xFFFF4D38), floatArrayOf(1.0f, 0.34f, 0.16f)),
    SOLAR_NOVA("NOVA", "SOLAR NOVA!", Color(0xFFFFD700), floatArrayOf(1.0f, 0.84f, 0.14f)),
    THUNDER_BLINK("BLINK", "THUNDER BLINK!", Color(0xFF00E5FF), floatArrayOf(0.10f, 0.94f, 1.0f)),
    RASEN_CYCLONE("CYCLONE", "RASEN CYCLONE!", Color(0xFFC06CFF), floatArrayOf(0.76f, 0.38f, 1.0f));

    companion object {
        fun forAccessory(accessory: BreedAccessory): UltimateType = when (accessory) {
            BreedAccessory.BOXING_GLOVES -> BLAZING_FLURRY
            BreedAccessory.GOLDEN_CROWN -> SOLAR_NOVA
            BreedAccessory.CYBER_VISOR -> THUNDER_BLINK
            BreedAccessory.NINJA_HEADBAND -> RASEN_CYCLONE
        }
    }
}

data class RoosterBreed(
    val id: String,
    val name: String,
    val title: String,
    val rarity: BreedRarity,
    val cost: Int,
    val speedRating: Int,      // 1..5
    val powerRating: Int,      // 1..5
    val staminaRating: Int,    // 1..5
    val moveSpeed: Float,
    val damageMultiplier: Float,
    val maxHp: Float,
    val dodgeCooldown: Float,
    val hypeGainMultiplier: Float,
    val accessory: BreedAccessory,
    val primaryRgb: FloatArray,
    val secondaryRgb: FloatArray,
    val tailRgb: FloatArray,
    val wingRgb: FloatArray,
    val accentRgb: FloatArray,
    val combRgb: FloatArray,
    val uiColor: Color,
    val uiAccent: Color
) {
    /** Applies star-level stat boost (+7% damage and max HP per star above 1★). */
    fun withStarBoost(starLevel: Int): RoosterBreed {
        val clamped = starLevel.coerceIn(1, EggMarketCatalog.MAX_STAR)
        if (clamped <= 1) return this
        val mul = 1f + (clamped - 1) * 0.07f
        return copy(
            damageMultiplier = damageMultiplier * mul,
            maxHp = (maxHp * mul).toInt().toFloat(),
            moveSpeed = moveSpeed + (clamped - 1) * 0.12f
        )
    }

    /** Applies an elemental blessing buff from hatching or the Farm Shrine. */
    fun withElementBoost(element: RoosterElement): RoosterBreed = when (element) {
        RoosterElement.NONE -> this
        RoosterElement.FIRE -> copy(damageMultiplier = damageMultiplier * 1.08f)
        RoosterElement.ICE -> copy(maxHp = (maxHp * 1.08f).toInt().toFloat())
        RoosterElement.LIGHTNING -> copy(moveSpeed = moveSpeed + 0.42f, dodgeCooldown = (dodgeCooldown * 0.90f).coerceAtLeast(0.35f))
        RoosterElement.WIND -> copy(hypeGainMultiplier = hypeGainMultiplier * 1.15f, moveSpeed = moveSpeed + 0.22f)
        RoosterElement.SHADOW -> copy(damageMultiplier = damageMultiplier * 1.06f, dodgeCooldown = (dodgeCooldown * 0.88f).coerceAtLeast(0.35f))
        RoosterElement.EARTH -> copy(maxHp = (maxHp * 1.12f).toInt().toFloat())
        RoosterElement.SOLAR -> copy(
            damageMultiplier = damageMultiplier * 1.09f,
            maxHp = (maxHp * 1.09f).toInt().toFloat(),
            hypeGainMultiplier = hypeGainMultiplier * 1.14f
        )
    }
}

enum class RoosterElement(
    val id: String,
    val label: String,
    val blessingTitle: String,
    val bonusText: String,
    val tierWeight: Int,
    val uiColor: Color,
    val primaryRgb: FloatArray,
    val secondaryRgb: FloatArray
) {
    NONE(
        id = "none",
        label = "PLAIN",
        blessingTitle = "Unblessed",
        bonusText = "Visit Farm Shrine or hatch eggs for an element",
        tierWeight = 0,
        uiColor = Color(0xFF9EA8B8),
        primaryRgb = floatArrayOf(0.8f, 0.8f, 0.8f),
        secondaryRgb = floatArrayOf(0.6f, 0.6f, 0.6f)
    ),
    FIRE(
        id = "fire",
        label = "FIRE",
        blessingTitle = "King of Fire's Blessing",
        bonusText = "+8% DMG • Burning Flame Aura",
        tierWeight = 2,
        uiColor = Color(0xFFFF5A1F),
        primaryRgb = floatArrayOf(1.0f, 0.34f, 0.08f),
        secondaryRgb = floatArrayOf(1.0f, 0.82f, 0.14f)
    ),
    ICE(
        id = "ice",
        label = "ICE",
        blessingTitle = "Frost Queen's Blessing",
        bonusText = "+8% HP • Frost Crystal Aura",
        tierWeight = 2,
        uiColor = Color(0xFF56E5FF),
        primaryRgb = floatArrayOf(0.24f, 0.88f, 1.0f),
        secondaryRgb = floatArrayOf(0.84f, 0.97f, 1.0f)
    ),
    LIGHTNING(
        id = "lightning",
        label = "STORM",
        blessingTitle = "Thunder God's Blessing",
        bonusText = "+Speed & Agility • Storm Aura",
        tierWeight = 3,
        uiColor = Color(0xFFFFEA38),
        primaryRgb = floatArrayOf(1.0f, 0.92f, 0.18f),
        secondaryRgb = floatArrayOf(0.22f, 0.92f, 1.0f)
    ),
    WIND(
        id = "wind",
        label = "WIND",
        blessingTitle = "Tempest Spirit's Blessing",
        bonusText = "+15% Hype • Gale Vortex Aura",
        tierWeight = 2,
        uiColor = Color(0xFF42F5A7),
        primaryRgb = floatArrayOf(0.26f, 0.96f, 0.66f),
        secondaryRgb = floatArrayOf(0.86f, 1.0f, 0.92f)
    ),
    SHADOW(
        id = "shadow",
        label = "SHADOW",
        blessingTitle = "Void King's Blessing",
        bonusText = "+6% DMG & Dash • Eclipse Aura",
        tierWeight = 3,
        uiColor = Color(0xFFB35CFF),
        primaryRgb = floatArrayOf(0.66f, 0.22f, 1.0f),
        secondaryRgb = floatArrayOf(0.96f, 0.18f, 0.72f)
    ),
    EARTH(
        id = "earth",
        label = "EARTH",
        blessingTitle = "Titan King's Blessing",
        bonusText = "+12% HP • Stone Guard Aura",
        tierWeight = 2,
        uiColor = Color(0xFFE0A44B),
        primaryRgb = floatArrayOf(0.88f, 0.64f, 0.26f),
        secondaryRgb = floatArrayOf(0.56f, 0.36f, 0.16f)
    ),
    SOLAR(
        id = "solar",
        label = "SOLAR",
        blessingTitle = "Sun Emperor's Blessing",
        bonusText = "+9% DMG/HP & +14% Hype • Radiant Halo",
        tierWeight = 4,
        uiColor = Color(0xFFFFD700),
        primaryRgb = floatArrayOf(1.0f, 0.86f, 0.18f),
        secondaryRgb = floatArrayOf(1.0f, 0.44f, 0.14f)
    );

    companion object {
        val BLESSED: List<RoosterElement> = entries.filter { it != NONE }

        fun byId(id: String?): RoosterElement =
            entries.find { it.id == id?.lowercase() } ?: NONE

        fun rollForEgg(tierId: String, roll0to100: Float): RoosterElement {
            val blessChance = when (tierId) {
                "dragon" -> 100f
                "fiesta" -> 75f
                else -> 45f
            }
            if (roll0to100 >= blessChance) return NONE
            val sub = (roll0to100 / blessChance) * 100f
            return if (tierId == "dragon") {
                when {
                    sub < 14f -> SOLAR
                    sub < 30f -> SHADOW
                    sub < 46f -> LIGHTNING
                    sub < 62f -> FIRE
                    sub < 76f -> ICE
                    sub < 89f -> WIND
                    else -> EARTH
                }
            } else {
                when {
                    sub < 6f -> SOLAR
                    sub < 17f -> SHADOW
                    sub < 30f -> LIGHTNING
                    sub < 50f -> FIRE
                    sub < 67f -> ICE
                    sub < 84f -> WIND
                    else -> EARTH
                }
            }
        }

        fun rollShrine(roll0to100: Float): RoosterElement = when {
            roll0to100 < 9f -> SOLAR
            roll0to100 < 23f -> SHADOW
            roll0to100 < 38f -> LIGHTNING
            roll0to100 < 56f -> FIRE
            roll0to100 < 72f -> ICE
            roll0to100 < 86f -> WIND
            else -> EARTH
        }
    }
}

object BreedCatalog {
    // --- COMMON ---
    val PULA = RoosterBreed(
        id = "pula", name = "Pula", title = "Crimson Classic", rarity = BreedRarity.COMMON, cost = 0,
        speedRating = 3, powerRating = 3, staminaRating = 3,
        moveSpeed = 5.4f, damageMultiplier = 1.0f, maxHp = 100f, dodgeCooldown = 0.85f, hypeGainMultiplier = 1.0f,
        accessory = BreedAccessory.BOXING_GLOVES,
        primaryRgb = floatArrayOf(0.89f, 0.17f, 0.24f), secondaryRgb = floatArrayOf(0.98f, 0.56f, 0.14f),
        tailRgb = floatArrayOf(0.11f, 0.45f, 0.55f), wingRgb = floatArrayOf(0.75f, 0.12f, 0.19f),
        accentRgb = floatArrayOf(0.96f, 0.22f, 0.25f), combRgb = floatArrayOf(1.0f, 0.12f, 0.22f),
        uiColor = Color(0xFFE32B3D), uiAccent = Color(0xFFFF9024)
    )

    val BATO = RoosterBreed(
        id = "bato", name = "Bato", title = "Granite Guard", rarity = BreedRarity.COMMON, cost = 90,
        speedRating = 2, powerRating = 3, staminaRating = 4,
        moveSpeed = 5.0f, damageMultiplier = 1.02f, maxHp = 110f, dodgeCooldown = 0.90f, hypeGainMultiplier = 0.95f,
        accessory = BreedAccessory.BOXING_GLOVES,
        primaryRgb = floatArrayOf(0.46f, 0.50f, 0.56f), secondaryRgb = floatArrayOf(0.70f, 0.75f, 0.80f),
        tailRgb = floatArrayOf(0.28f, 0.32f, 0.38f), wingRgb = floatArrayOf(0.36f, 0.40f, 0.46f),
        accentRgb = floatArrayOf(0.94f, 0.58f, 0.18f), combRgb = floatArrayOf(0.92f, 0.24f, 0.24f),
        uiColor = Color(0xFF758091), uiAccent = Color(0xFFEFA13B)
    )

    val ABO = RoosterBreed(
        id = "abo", name = "Abo", title = "Ash Brawler", rarity = BreedRarity.COMMON, cost = 90,
        speedRating = 3, powerRating = 3, staminaRating = 3,
        moveSpeed = 5.5f, damageMultiplier = 0.99f, maxHp = 102f, dodgeCooldown = 0.82f, hypeGainMultiplier = 1.05f,
        accessory = BreedAccessory.NINJA_HEADBAND,
        primaryRgb = floatArrayOf(0.62f, 0.44f, 0.34f), secondaryRgb = floatArrayOf(0.88f, 0.76f, 0.62f),
        tailRgb = floatArrayOf(0.32f, 0.22f, 0.18f), wingRgb = floatArrayOf(0.48f, 0.32f, 0.24f),
        accentRgb = floatArrayOf(0.96f, 0.96f, 0.96f), combRgb = floatArrayOf(0.95f, 0.18f, 0.20f),
        uiColor = Color(0xFF9E7057), uiAccent = Color(0xFFE0C29E)
    )

    // --- UNCOMMON ---
    val SIKLAB = RoosterBreed(
        id = "siklab", name = "Siklab", title = "Spark Feather", rarity = BreedRarity.UNCOMMON, cost = 140,
        speedRating = 4, powerRating = 3, staminaRating = 3,
        moveSpeed = 5.9f, damageMultiplier = 1.04f, maxHp = 100f, dodgeCooldown = 0.74f, hypeGainMultiplier = 1.12f,
        accessory = BreedAccessory.CYBER_VISOR,
        primaryRgb = floatArrayOf(0.98f, 0.48f, 0.12f), secondaryRgb = floatArrayOf(1.0f, 0.84f, 0.22f),
        tailRgb = floatArrayOf(0.90f, 0.18f, 0.14f), wingRgb = floatArrayOf(0.84f, 0.34f, 0.08f),
        accentRgb = floatArrayOf(1.0f, 0.92f, 0.16f), combRgb = floatArrayOf(1.0f, 0.20f, 0.10f),
        uiColor = Color(0xFFFA7A1F), uiAccent = Color(0xFFFFD638)
    )

    val ULAP = RoosterBreed(
        id = "ulap", name = "Ulap", title = "Cloud Sprinter", rarity = BreedRarity.UNCOMMON, cost = 140,
        speedRating = 4, powerRating = 2, staminaRating = 4,
        moveSpeed = 6.1f, damageMultiplier = 0.98f, maxHp = 106f, dodgeCooldown = 0.68f, hypeGainMultiplier = 1.15f,
        accessory = BreedAccessory.NINJA_HEADBAND,
        primaryRgb = floatArrayOf(0.86f, 0.92f, 0.98f), secondaryRgb = floatArrayOf(0.45f, 0.74f, 0.98f),
        tailRgb = floatArrayOf(0.24f, 0.56f, 0.88f), wingRgb = floatArrayOf(0.68f, 0.80f, 0.94f),
        accentRgb = floatArrayOf(0.16f, 0.88f, 1.0f), combRgb = floatArrayOf(0.98f, 0.28f, 0.42f),
        uiColor = Color(0xFF73BDF9), uiAccent = Color(0xFFEAF4FF)
    )

    val LUNTIAN = RoosterBreed(
        id = "luntian", name = "Luntian", title = "Bamboo Sage", rarity = BreedRarity.UNCOMMON, cost = 150,
        speedRating = 3, powerRating = 3, staminaRating = 4,
        moveSpeed = 5.6f, damageMultiplier = 1.06f, maxHp = 108f, dodgeCooldown = 0.78f, hypeGainMultiplier = 1.20f,
        accessory = BreedAccessory.GOLDEN_CROWN,
        primaryRgb = floatArrayOf(0.16f, 0.76f, 0.46f), secondaryRgb = floatArrayOf(0.68f, 0.94f, 0.42f),
        tailRgb = floatArrayOf(0.08f, 0.46f, 0.34f), wingRgb = floatArrayOf(0.12f, 0.58f, 0.36f),
        accentRgb = floatArrayOf(1.0f, 0.82f, 0.16f), combRgb = floatArrayOf(0.98f, 0.26f, 0.30f),
        uiColor = Color(0xFF29C275), uiAccent = Color(0xFFADEF6B)
    )

    // --- RARE ---
    val GINTO = RoosterBreed(
        id = "ginto", name = "Ginto", title = "Golden Crest", rarity = BreedRarity.RARE, cost = 220,
        speedRating = 3, powerRating = 5, staminaRating = 4,
        moveSpeed = 5.3f, damageMultiplier = 1.20f, maxHp = 110f, dodgeCooldown = 0.84f, hypeGainMultiplier = 1.08f,
        accessory = BreedAccessory.GOLDEN_CROWN,
        primaryRgb = floatArrayOf(0.98f, 0.76f, 0.12f), secondaryRgb = floatArrayOf(1.0f, 0.92f, 0.58f),
        tailRgb = floatArrayOf(0.92f, 0.40f, 0.08f), wingRgb = floatArrayOf(0.82f, 0.54f, 0.06f),
        accentRgb = floatArrayOf(1.0f, 0.86f, 0.16f), combRgb = floatArrayOf(0.98f, 0.20f, 0.28f),
        uiColor = Color(0xFFFFC11E), uiAccent = Color(0xFFFF7A18)
    )

    val KIDLAT = RoosterBreed(
        id = "kidlat", name = "Kidlat", title = "Neon Cyber", rarity = BreedRarity.RARE, cost = 240,
        speedRating = 5, powerRating = 3, staminaRating = 3,
        moveSpeed = 6.5f, damageMultiplier = 1.02f, maxHp = 98f, dodgeCooldown = 0.60f, hypeGainMultiplier = 1.20f,
        accessory = BreedAccessory.CYBER_VISOR,
        primaryRgb = floatArrayOf(0.08f, 0.78f, 0.96f), secondaryRgb = floatArrayOf(0.16f, 0.22f, 0.40f),
        tailRgb = floatArrayOf(0.96f, 0.18f, 0.64f), wingRgb = floatArrayOf(0.04f, 0.55f, 0.85f),
        accentRgb = floatArrayOf(0.10f, 1.0f, 0.86f), combRgb = floatArrayOf(1.0f, 0.16f, 0.56f),
        uiColor = Color(0xFF14C7F5), uiAccent = Color(0xFFFF2E93)
    )

    val BAGYO = RoosterBreed(
        id = "bagyo", name = "Bagyo", title = "Storm Talon", rarity = BreedRarity.RARE, cost = 240,
        speedRating = 4, powerRating = 4, staminaRating = 3,
        moveSpeed = 6.0f, damageMultiplier = 1.14f, maxHp = 104f, dodgeCooldown = 0.66f, hypeGainMultiplier = 1.15f,
        accessory = BreedAccessory.CYBER_VISOR,
        primaryRgb = floatArrayOf(0.18f, 0.36f, 0.84f), secondaryRgb = floatArrayOf(0.42f, 0.82f, 1.0f),
        tailRgb = floatArrayOf(0.10f, 0.16f, 0.46f), wingRgb = floatArrayOf(0.14f, 0.26f, 0.68f),
        accentRgb = floatArrayOf(0.32f, 0.96f, 1.0f), combRgb = floatArrayOf(1.0f, 0.86f, 0.18f),
        uiColor = Color(0xFF2E5CD6), uiAccent = Color(0xFF6BD1FF)
    )

    // --- EPIC ---
    val ANINO = RoosterBreed(
        id = "anino", name = "Anino", title = "Shadow Ninja", rarity = BreedRarity.EPIC, cost = 420,
        speedRating = 4, powerRating = 4, staminaRating = 4,
        moveSpeed = 6.2f, damageMultiplier = 1.16f, maxHp = 104f, dodgeCooldown = 0.52f, hypeGainMultiplier = 1.38f,
        accessory = BreedAccessory.NINJA_HEADBAND,
        primaryRgb = floatArrayOf(0.24f, 0.18f, 0.40f), secondaryRgb = floatArrayOf(0.42f, 0.28f, 0.64f),
        tailRgb = floatArrayOf(0.68f, 0.22f, 0.92f), wingRgb = floatArrayOf(0.14f, 0.11f, 0.26f),
        accentRgb = floatArrayOf(0.95f, 0.95f, 1.0f), combRgb = floatArrayOf(0.96f, 0.16f, 0.36f),
        uiColor = Color(0xFF8A4FFF), uiAccent = Color(0xFFF5F5FF)
    )

    val ALAB = RoosterBreed(
        id = "alab", name = "Alab", title = "Ember Warlord", rarity = BreedRarity.EPIC, cost = 440,
        speedRating = 4, powerRating = 5, staminaRating = 4,
        moveSpeed = 5.9f, damageMultiplier = 1.24f, maxHp = 112f, dodgeCooldown = 0.64f, hypeGainMultiplier = 1.28f,
        accessory = BreedAccessory.GOLDEN_CROWN,
        primaryRgb = floatArrayOf(0.92f, 0.14f, 0.20f), secondaryRgb = floatArrayOf(1.0f, 0.56f, 0.08f),
        tailRgb = floatArrayOf(0.32f, 0.04f, 0.14f), wingRgb = floatArrayOf(0.70f, 0.08f, 0.16f),
        accentRgb = floatArrayOf(1.0f, 0.86f, 0.14f), combRgb = floatArrayOf(1.0f, 0.44f, 0.06f),
        uiColor = Color(0xFFEB2433), uiAccent = Color(0xFFFF8F14)
    )

    // --- LEGEND (HARD TO PULL!) ---
    val TALA = RoosterBreed(
        id = "tala", name = "Tala", title = "Solar Phoenix", rarity = BreedRarity.LEGEND, cost = 999,
        speedRating = 5, powerRating = 5, staminaRating = 5,
        moveSpeed = 6.6f, damageMultiplier = 1.30f, maxHp = 118f, dodgeCooldown = 0.50f, hypeGainMultiplier = 1.48f,
        accessory = BreedAccessory.GOLDEN_CROWN,
        primaryRgb = floatArrayOf(1.0f, 0.82f, 0.14f), secondaryRgb = floatArrayOf(1.0f, 0.30f, 0.58f),
        tailRgb = floatArrayOf(1.0f, 0.18f, 0.36f), wingRgb = floatArrayOf(1.0f, 0.54f, 0.10f),
        accentRgb = floatArrayOf(1.0f, 0.96f, 0.52f), combRgb = floatArrayOf(1.0f, 0.18f, 0.52f),
        uiColor = Color(0xFFFFD124), uiAccent = Color(0xFFFF4D94)
    )

    val BAKUNAWA = RoosterBreed(
        id = "bakunawa", name = "Bakunawa", title = "Eclipse Dragon", rarity = BreedRarity.LEGEND, cost = 999,
        speedRating = 5, powerRating = 5, staminaRating = 5,
        moveSpeed = 6.7f, damageMultiplier = 1.32f, maxHp = 116f, dodgeCooldown = 0.48f, hypeGainMultiplier = 1.50f,
        accessory = BreedAccessory.CYBER_VISOR,
        primaryRgb = floatArrayOf(0.16f, 0.08f, 0.34f), secondaryRgb = floatArrayOf(0.06f, 0.96f, 0.84f),
        tailRgb = floatArrayOf(0.92f, 0.18f, 0.88f), wingRgb = floatArrayOf(0.38f, 0.12f, 0.68f),
        accentRgb = floatArrayOf(0.16f, 1.0f, 0.90f), combRgb = floatArrayOf(1.0f, 0.84f, 0.16f),
        uiColor = Color(0xFF0FF5D6), uiAccent = Color(0xFF9D4EDD)
    )

    val MAYARI = RoosterBreed(
        id = "mayari", name = "Mayari", title = "Lunar Empress", rarity = BreedRarity.LEGEND, cost = 999,
        speedRating = 5, powerRating = 5, staminaRating = 5,
        moveSpeed = 6.8f, damageMultiplier = 1.31f, maxHp = 115f, dodgeCooldown = 0.46f, hypeGainMultiplier = 1.52f,
        accessory = BreedAccessory.NINJA_HEADBAND,
        primaryRgb = floatArrayOf(0.78f, 0.86f, 1.0f), secondaryRgb = floatArrayOf(0.34f, 0.24f, 0.72f),
        tailRgb = floatArrayOf(0.46f, 0.90f, 1.0f), wingRgb = floatArrayOf(0.24f, 0.18f, 0.54f),
        accentRgb = floatArrayOf(0.90f, 0.96f, 1.0f), combRgb = floatArrayOf(0.68f, 0.38f, 1.0f),
        uiColor = Color(0xFFBFD7FF), uiAccent = Color(0xFF8C52FF)
    )

    val BATHALA = RoosterBreed(
        id = "bathala", name = "Bathala", title = "Sky Sovereign", rarity = BreedRarity.LEGEND, cost = 999,
        speedRating = 5, powerRating = 5, staminaRating = 5,
        moveSpeed = 6.6f, damageMultiplier = 1.35f, maxHp = 122f, dodgeCooldown = 0.50f, hypeGainMultiplier = 1.48f,
        accessory = BreedAccessory.GOLDEN_CROWN,
        primaryRgb = floatArrayOf(0.10f, 0.64f, 0.52f), secondaryRgb = floatArrayOf(1.0f, 0.84f, 0.18f),
        tailRgb = floatArrayOf(1.0f, 0.22f, 0.28f), wingRgb = floatArrayOf(0.08f, 0.46f, 0.40f),
        accentRgb = floatArrayOf(1.0f, 0.92f, 0.38f), combRgb = floatArrayOf(1.0f, 0.82f, 0.14f),
        uiColor = Color(0xFF19A385), uiAccent = Color(0xFFFFD62E)
    )

    val ALL: List<RoosterBreed> = listOf(
        PULA, BATO, ABO,
        SIKLAB, ULAP, LUNTIAN,
        GINTO, KIDLAT, BAGYO,
        ANINO, ALAB,
        TALA, BAKUNAWA, MAYARI, BATHALA
    )

    fun byId(id: String): RoosterBreed = ALL.find { it.id == id } ?: PULA

    fun byRarity(rarity: BreedRarity): List<RoosterBreed> = ALL.filter { it.rarity == rarity }
}

enum class ArenaTheme(
    val id: String,
    val label: String,
    val subtitle: String,
    val uiColor: Color,
    val skyTop: FloatArray,
    val skyMid: FloatArray,
    val skyHorizon: FloatArray,
    val fogRgb: FloatArray,
    val groundRgb: FloatArray,
    val deckRgb: FloatArray,
    val floorRgb: FloatArray,
    val inlayRgb: FloatArray,
    val ringOuterRgb: FloatArray,
    val ringInnerRgb: FloatArray,
    val postRgb: FloatArray,
    val emberRgb: FloatArray
) {
    SUNSET(
        id = "sunset", label = "Sunset Fiesta", subtitle = "Classic Pit", uiColor = Color(0xFFFF8F3D),
        skyTop = floatArrayOf(0.11f, 0.07f, 0.24f),
        skyMid = floatArrayOf(0.34f, 0.14f, 0.38f),
        skyHorizon = floatArrayOf(0.96f, 0.44f, 0.24f),
        fogRgb = floatArrayOf(0.24f, 0.13f, 0.30f),
        groundRgb = floatArrayOf(0.16f, 0.34f, 0.24f),
        deckRgb = floatArrayOf(0.56f, 0.30f, 0.14f),
        floorRgb = floatArrayOf(0.92f, 0.74f, 0.46f),
        inlayRgb = floatArrayOf(0.82f, 0.58f, 0.32f),
        ringOuterRgb = floatArrayOf(0.88f, 0.20f, 0.24f),
        ringInnerRgb = floatArrayOf(1.0f, 0.80f, 0.16f),
        postRgb = floatArrayOf(0.84f, 0.68f, 0.32f),
        emberRgb = floatArrayOf(1.0f, 0.72f, 0.26f)
    ),
    BAMBOO(
        id = "bamboo", label = "Bamboo Dojo", subtitle = "Jade Mist", uiColor = Color(0xFF22E58B),
        skyTop = floatArrayOf(0.05f, 0.18f, 0.16f),
        skyMid = floatArrayOf(0.12f, 0.36f, 0.30f),
        skyHorizon = floatArrayOf(0.66f, 0.88f, 0.64f),
        fogRgb = floatArrayOf(0.14f, 0.30f, 0.26f),
        groundRgb = floatArrayOf(0.10f, 0.26f, 0.16f),
        deckRgb = floatArrayOf(0.30f, 0.42f, 0.22f),
        floorRgb = floatArrayOf(0.84f, 0.82f, 0.66f),
        inlayRgb = floatArrayOf(0.26f, 0.58f, 0.38f),
        ringOuterRgb = floatArrayOf(0.14f, 0.64f, 0.36f),
        ringInnerRgb = floatArrayOf(0.98f, 0.86f, 0.36f),
        postRgb = floatArrayOf(0.28f, 0.68f, 0.34f),
        emberRgb = floatArrayOf(0.56f, 1.0f, 0.66f)
    ),
    CYBER(
        id = "cyber", label = "Neon Cyber", subtitle = "Synthwave Dome", uiColor = Color(0xFF00E5FF),
        skyTop = floatArrayOf(0.03f, 0.02f, 0.14f),
        skyMid = floatArrayOf(0.14f, 0.05f, 0.34f),
        skyHorizon = floatArrayOf(0.92f, 0.16f, 0.62f),
        fogRgb = floatArrayOf(0.10f, 0.05f, 0.24f),
        groundRgb = floatArrayOf(0.06f, 0.06f, 0.16f),
        deckRgb = floatArrayOf(0.16f, 0.14f, 0.34f),
        floorRgb = floatArrayOf(0.14f, 0.18f, 0.36f),
        inlayRgb = floatArrayOf(0.08f, 0.86f, 0.96f),
        ringOuterRgb = floatArrayOf(0.96f, 0.18f, 0.68f),
        ringInnerRgb = floatArrayOf(0.06f, 0.96f, 0.92f),
        postRgb = floatArrayOf(0.24f, 0.32f, 0.54f),
        emberRgb = floatArrayOf(0.12f, 0.96f, 1.0f)
    );

    companion object {
        fun byId(id: String): ArenaTheme = entries.find { it.id == id } ?: SUNSET
    }
}

enum class PowerUpType(
    val label: String,
    val rgb: FloatArray,
    val uiColor: Color
) {
    HEAL("HEAL+", floatArrayOf(0.22f, 0.96f, 0.52f), Color(0xFF38EF7D)),
    HYPE("HYPE!", floatArrayOf(1.0f, 0.84f, 0.12f), Color(0xFFFFD700)),
    POWER("PWR x1.3", floatArrayOf(1.0f, 0.32f, 0.28f), Color(0xFFFF5247)),
    SPEED("TURBO", floatArrayOf(0.08f, 0.90f, 1.0f), Color(0xFF14E6FF))
}

data class ArenaPowerUp(
    val id: Int,
    val type: PowerUpType,
    val x: Float,
    val z: Float,
    var life: Float,
    val maxLife: Float
)

data class EggTier(
    val id: String,
    val name: String,
    val cost: Int,
    val shellColor: Color,
    val spotColor: Color,
    val commonChance: Float,
    val uncommonChance: Float,
    val rareChance: Float,
    val epicChance: Float,
    val legendChance: Float
)

object EggMarketCatalog {
    const val EPIC_PITY = 10
    const val LEGEND_PITY = 25
    const val MAX_STAR = 5

    val STREET = EggTier(
        id = "street", name = "Street Egg", cost = 60,
        shellColor = Color(0xFFFFE0B2), spotColor = Color(0xFFFF8A65),
        commonChance = 55f, uncommonChance = 28f, rareChance = 12f, epicChance = 4.2f, legendChance = 0.8f
    )
    val FIESTA = EggTier(
        id = "fiesta", name = "Fiesta Egg", cost = 140,
        shellColor = Color(0xFF80DEEA), spotColor = Color(0xFFFF4081),
        commonChance = 30f, uncommonChance = 32f, rareChance = 24f, epicChance = 11.5f, legendChance = 2.5f
    )
    val DRAGON = EggTier(
        id = "dragon", name = "Dragon Egg", cost = 320,
        shellColor = Color(0xFFFFD700), spotColor = Color(0xFF9C27B0),
        commonChance = 10f, uncommonChance = 22f, rareChance = 35f, epicChance = 27f, legendChance = 6.0f
    )

    val ALL: List<EggTier> = listOf(STREET, FIESTA, DRAGON)

    fun rollRarity(tier: EggTier, roll0to100: Float): BreedRarity = when {
        roll0to100 < tier.legendChance -> BreedRarity.LEGEND
        roll0to100 < tier.legendChance + tier.epicChance -> BreedRarity.EPIC
        roll0to100 < tier.legendChance + tier.epicChance + tier.rareChance -> BreedRarity.RARE
        roll0to100 < tier.legendChance + tier.epicChance + tier.rareChance + tier.uncommonChance -> BreedRarity.UNCOMMON
        else -> BreedRarity.COMMON
    }
}

enum class StoreTab { EGGS, FEED }

data class FeedPack(
    val id: String,
    val name: String,
    val subtitle: String,
    val cost: Int,
    val amount: Int,
    val bagColor: Color,
    val bandColor: Color
)

object FeedStoreCatalog {
    val SMALL = FeedPack(
        id = "corn",
        name = "Corn Feed",
        subtitle = "Cracked yellow corn",
        cost = 15,
        amount = 5,
        bagColor = Color(0xFFD7B584),
        bandColor = Color(0xFF4CAF50)
    )
    val MEDIUM = FeedPack(
        id = "grain",
        name = "Grain Sack",
        subtitle = "Mixed farm grains",
        cost = 40,
        amount = 15,
        bagColor = Color(0xFFCFA368),
        bandColor = Color(0xFFFF9800)
    )
    val LARGE = FeedPack(
        id = "golden",
        name = "Golden Mix",
        subtitle = "Rich pellet & corn blend",
        cost = 90,
        amount = 40,
        bagColor = Color(0xFFE6C87D),
        bandColor = Color(0xFFE53935)
    )

    val ALL: List<FeedPack> = listOf(SMALL, MEDIUM, LARGE)
}

data class HatchResult(
    val breed: RoosterBreed,
    val isDuplicate: Boolean,
    val bonusCoins: Int,
    val newStarLevel: Int = 1,
    val upgradedStar: Boolean = false,
    val pityTriggered: String = "",
    val pityCountAfter: Int = 0,
    val element: RoosterElement = RoosterElement.NONE,
    val upgradedElement: Boolean = false
)

enum class GraphicsQuality(val level: Int, val label: String) {
    LOW(0, "LOW"),
    MEDIUM(1, "MED"),
    HIGH(2, "HIGH");

    companion object {
        fun fromLevel(level: Int): GraphicsQuality =
            entries.find { it.level == level } ?: HIGH
    }
}

enum class GameMode {
    AI_BOT,
    TOURNAMENT,
    LOCAL_PVP,
    ONLINE_PVP,
    PRACTICE_DOJO
}

enum class AiDifficulty(val label: String, val reactionDelay: Float, val aggression: Float, val coinReward: Int) {
    EASY("Easy", 0.50f, 0.48f, 55),
    PRO("Pro", 0.27f, 0.72f, 95),
    CHAMPION("Champion", 0.14f, 0.90f, 155)
}

enum class MatchPhase {
    MENU,
    ROUND_INTRO,
    FIGHTING,
    ROUND_KO,
    MATCH_OVER
}

enum class FighterAction {
    IDLE,
    MOVE,
    JUMP,
    PECK,
    DASH,
    GUARD,
    SHURIKEN,
    METEOR_DIVE,
    KUNG_FU_KICK,
    HITSTUN,
    TAUNT,
    KO
}

data class FighterState(
    val isPlayerOne: Boolean,
    var breed: RoosterBreed,
    var x: Float,
    var z: Float,
    var y: Float = 0f,
    var vx: Float = 0f,
    var vz: Float = 0f,
    var vy: Float = 0f,
    var yaw: Float = 0f,
    var hp: Float = 100f,
    var maxHp: Float = 100f,
    var hype: Float = 0f,
    var roundsWon: Int = 0,
    var action: FighterAction = FighterAction.IDLE,
    var actionTimer: Float = 0f,
    var actionDuration: Float = 0f,
    var hitApplied: Boolean = false,
    var peckCooldown: Float = 0f,
    var dashCooldown: Float = 0f,
    var guardCooldown: Float = 0f,
    var shurikenCooldown: Float = 0f,
    var diveCooldown: Float = 0f,
    var invulnTimer: Float = 0f,
    var hitFlashTimer: Float = 0f,
    var walkCycle: Float = 0f,
    var wingFlap: Float = 0f,
    var comboCount: Int = 0,
    var comboTimer: Float = 0f,
    var starLevel: Int = 1,
    var powerBoostTimer: Float = 0f,
    var speedBoostTimer: Float = 0f,
    var jumpsUsed: Int = 0,
    var airDashUsed: Boolean = false,
    var wasAirborne: Boolean = false,
    var leanPitch: Float = 0f,
    var leanRoll: Float = 0f,
    var flipPitch: Float = 0f,
    var flipSpinSpeed: Float = 0f,
    var landingSquash: Float = 0f,
    var ninjaRunBlend: Float = 0f,
    var headLookDeg: Float = 0f,
    var chakraAuraTimer: Float = 0f,
    var activeUltimate: UltimateType = UltimateType.BLAZING_FLURRY,
    var ultimatePhase: Int = 0,
    var element: RoosterElement = RoosterElement.NONE
)

data class FloatingDamagePopup(
    val id: Int,
    val worldX: Float,
    val worldY: Float,
    val worldZ: Float,
    val screenX: Float,
    val screenY: Float,
    val text: String,
    val colorHex: Long,
    val isCrit: Boolean,
    val age: Float,
    val maxAge: Float
)

data class Projectile(
    val ownerIsP1: Boolean,
    var x: Float,
    var y: Float,
    var z: Float,
    val vx: Float,
    val vz: Float,
    var rotY: Float,
    var life: Float,
    val damage: Float,
    val r: Float,
    val g: Float,
    val b: Float
)

data class FeatherParticle(
    var x: Float, var y: Float, var z: Float,
    var vx: Float, var vy: Float, var vz: Float,
    var rotX: Float, var rotY: Float, var rotZ: Float,
    var vRotX: Float, var vRotY: Float,
    var scale: Float, var life: Float, var maxLife: Float,
    val r: Float, val g: Float, val b: Float
)

data class ShockwaveRing(
    var x: Float, var y: Float, var z: Float,
    var radius: Float, var maxRadius: Float,
    var life: Float, var maxLife: Float,
    val r: Float, val g: Float, val b: Float
)

data class GroundDecal(
    val x: Float,
    val z: Float,
    val radius: Float,
    val isSolar: Boolean,
    var life: Float,
    val maxLife: Float
)

data class MatchHistoryEntry(
    val won: Boolean,
    val mode: String,
    val p1BreedId: String,
    val p2BreedId: String
) {
    fun encode(): String = "${if (won) "W" else "L"}|$mode|$p1BreedId|$p2BreedId"

    companion object {
        fun decode(raw: String): MatchHistoryEntry? {
            val parts = raw.split("|")
            if (parts.size != 4) return null
            return MatchHistoryEntry(
                won = parts[0] == "W",
                mode = parts[1],
                p1BreedId = parts[2],
                p2BreedId = parts[3]
            )
        }
    }
}

data class SparkParticle(
    var x: Float, var y: Float, var z: Float,
    var vx: Float, var vy: Float, var vz: Float,
    var scale: Float, var life: Float, var maxLife: Float,
    val r: Float, val g: Float, val b: Float
)

data class DustParticle(
    var x: Float, var y: Float, var z: Float,
    var vx: Float, var vy: Float, var vz: Float,
    var scale: Float, var maxScale: Float,
    var life: Float, var maxLife: Float,
    val r: Float = 0.94f, val g: Float = 0.80f, val b: Float = 0.58f
)

data class SlashEffect(
    var x: Float, var y: Float, var z: Float,
    var yawDeg: Float, var pitchDeg: Float, var rollDeg: Float,
    var scale: Float, var maxScale: Float,
    var life: Float, var maxLife: Float,
    val r: Float, val g: Float, val b: Float
)

data class AfterimageGhost(
    val x: Float, val y: Float, val z: Float,
    val yaw: Float, val pitchDeg: Float, val rollDeg: Float,
    val wingSweepDeg: Float,
    val r: Float, val g: Float, val b: Float,
    var life: Float, val maxLife: Float
)

data class InputCommand(
    var moveX: Float = 0f,
    var moveZ: Float = 0f,
    var jumpPressed: Boolean = false,
    var peckPressed: Boolean = false,
    var dashPressed: Boolean = false,
    var guardPressed: Boolean = false,
    var shurikenPressed: Boolean = false,
    var divePressed: Boolean = false,
    var kickPressed: Boolean = false
)

data class NetFighterState(
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f,
    val yaw: Float = 0f,
    val hp: Float = 100f,
    val hype: Float = 0f,
    val action: String = "IDLE",
    val rounds: Int = 0,
    val seq: Long = 0L
)

data class NetCombatEvent(
    val type: String = "",
    val damage: Float = 0f,
    val seq: Long = 0L
)

data class PvpRoomSummary(
    val roomCode: String = "",
    val hostUid: String = "",
    val hostName: String = "",
    val hostBreedId: String = "pula",
    val guestUid: String = "",
    val guestName: String = "",
    val guestBreedId: String = "",
    val arenaId: String = "sunset",
    val status: String = "waiting",
    val winnerUid: String = ""
)

data class LeaderboardEntryUi(
    val rank: Int = 1,
    val userId: String = "",
    val displayName: String = "",
    val trophies: Int = 0,
    val onlineWins: Int = 0,
    val totalWins: Int = 0,
    val favoriteBreedId: String = "pula"
)

data class HudSnapshot(
    val phase: MatchPhase = MatchPhase.MENU,
    val mode: GameMode = GameMode.AI_BOT,
    val difficulty: AiDifficulty = AiDifficulty.PRO,
    val arenaTheme: ArenaTheme = ArenaTheme.SUNSET,
    val roundNumber: Int = 1,
    val roundTimer: Int = 45,
    val bannerText: String = "",
    val bannerSubtext: String = "",
    val winnerLabel: String = "",
    val lastCoinsEarned: Int = 0,
    val p1Breed: RoosterBreed = BreedCatalog.PULA,
    val p2Breed: RoosterBreed = BreedCatalog.GINTO,
    val p1Star: Int = 1,
    val p2Star: Int = 1,
    val p1Element: RoosterElement = RoosterElement.NONE,
    val p2Element: RoosterElement = RoosterElement.NONE,
    val p1Hp: Float = 100f,
    val p1MaxHp: Float = 100f,
    val p1Hype: Float = 0f,
    val p1Rounds: Int = 0,
    val p1Combo: Int = 0,
    val p1PowerBoost: Boolean = false,
    val p1SpeedBoost: Boolean = false,
    val p2Hp: Float = 100f,
    val p2MaxHp: Float = 100f,
    val p2Hype: Float = 0f,
    val p2Rounds: Int = 0,
    val p2Combo: Int = 0,
    val p2PowerBoost: Boolean = false,
    val p2SpeedBoost: Boolean = false,
    val p1KickReady: Boolean = false,
    val p2KickReady: Boolean = false,
    val p1DashReadyRatio: Float = 1f,
    val p1GuardReadyRatio: Float = 1f,
    val p1ShurikenReadyRatio: Float = 1f,
    val p1DiveReadyRatio: Float = 1f,
    val p1JumpsLeft: Int = 2,
    val p1AirDashReady: Boolean = true,
    val p1Ultimate: UltimateType = UltimateType.BLAZING_FLURRY,
    val p1ComboRank: String = "",
    val p2ComboRank: String = "",
    val popups: List<FloatingDamagePopup> = emptyList(),
    val isSlowMo: Boolean = false,
    val impactFlash: Float = 0f,
    val speedLines: Float = 0f,
    val calloutText: String = "",
    val calloutAlpha: Float = 0f,
    val calloutColor: Color = Color(0xFFFFD700),
    val announcerText: String = "",
    val announcerAlpha: Float = 0f,
    val announcerColor: Color = Color(0xFFFFD700),
    val introClashFlash: Float = 0f,
    val tournamentStage: Int = 0,
    val tournamentTotalStages: Int = 4,
    val tournamentAdvanceReady: Boolean = false,
    val onlineRoomCode: String = "",
    val onlineOpponentName: String = "",
    val dojoLastDamage: Int = 0,
    val isPaused: Boolean = false
)

data class AuthState(
    val isSignedIn: Boolean = false,
    val isTestAccount: Boolean = false,
    val displayName: String = "",
    val email: String = "",
    val uid: String = ""
)

data class MetaState(
    val coins: Int = 220,
    val feedBags: Int = 5,
    val unlockedBreedIds: Set<String> = setOf("pula"),
    val breedStars: Map<String, Int> = mapOf("pula" to 1),
    val breedElements: Map<String, String> = emptyMap(),
    val selectedP1BreedId: String = "pula",
    val selectedP2BreedId: String = "ginto",
    val selectedArenaId: String = "sunset",
    val playroomGameId: String = "",
    val roomCode: String = "",
    val muted: Boolean = false,
    val bgmMuted: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val graphicsQuality: Int = 2,
    val cameraShakeScale: Float = 1.0f,
    val showTouchControls: Boolean = true,
    val controlsScale: Float = 1.0f,
    val joyOffsetX: Float = 0f,
    val joyOffsetY: Float = 0f,
    val skillsOffsetX: Float = 0f,
    val skillsOffsetY: Float = 0f,
    val totalWins: Int = 0,
    val onlineWins: Int = 0,
    val onlineLosses: Int = 0,
    val tournamentsWon: Int = 0,
    val eggsHatched: Int = 0,
    val eggPityCount: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val totalMatches: Int = 0,
    val recentHistory: List<String> = emptyList()
) {
    fun starFor(breedId: String): Int =
        (breedStars[breedId] ?: 1).coerceIn(1, EggMarketCatalog.MAX_STAR)

    fun elementFor(breedId: String): RoosterElement =
        RoosterElement.byId(breedElements[breedId])

    fun trophies(): Int =
        onlineWins * 40 + totalWins * 15 + tournamentsWon * 50 + unlockedBreedIds.size * 10
}
