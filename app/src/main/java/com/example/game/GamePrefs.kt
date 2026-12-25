package com.example.game

import android.content.Context
import android.content.SharedPreferences

class GamePrefs(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("poly_sabong_prefs", Context.MODE_PRIVATE)

    fun loadMeta(): MetaState {
        val unlockedRaw = prefs.getString(KEY_UNLOCKED, "pula") ?: "pula"
        val unlocked = unlockedRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
            .ifEmpty { setOf("pula") } + "pula"

        val starsRaw = prefs.getString(KEY_STARS, "pula:1") ?: "pula:1"
        val stars = mutableMapOf<String, Int>()
        starsRaw.split(",").forEach { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) {
                val id = parts[0].trim()
                val lvl = parts[1].trim().toIntOrNull()?.coerceIn(1, EggMarketCatalog.MAX_STAR) ?: 1
                if (id.isNotEmpty()) stars[id] = lvl
            }
        }
        unlocked.forEach { id -> if (id !in stars) stars[id] = 1 }

        val elemsRaw = prefs.getString(KEY_ELEMENTS, "") ?: ""
        val elements = mutableMapOf<String, String>()
        elemsRaw.split(",").forEach { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) {
                val id = parts[0].trim()
                val el = RoosterElement.byId(parts[1].trim())
                if (id.isNotEmpty() && el != RoosterElement.NONE) {
                    elements[id] = el.id
                }
            }
        }

        return MetaState(
            coins = prefs.getInt(KEY_COINS, 220),
            feedBags = prefs.getInt(KEY_FEED_BAGS, 5).coerceAtLeast(0),
            unlockedBreedIds = unlocked,
            breedStars = stars,
            breedElements = elements,
            selectedP1BreedId = prefs.getString(KEY_P1_BREED, "pula") ?: "pula",
            selectedP2BreedId = prefs.getString(KEY_P2_BREED, "ginto") ?: "ginto",
            selectedArenaId = prefs.getString(KEY_ARENA, "sunset") ?: "sunset",
            playroomGameId = prefs.getString(KEY_GAME_ID, "") ?: "",
            roomCode = prefs.getString(KEY_ROOM_CODE, "") ?: "",
            muted = prefs.getBoolean(KEY_MUTED, false),
            bgmMuted = prefs.getBoolean(KEY_BGM_MUTED, false),
            hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
            graphicsQuality = prefs.getInt(KEY_GRAPHICS_QUALITY, 2).coerceIn(0, 2),
            cameraShakeScale = prefs.getFloat(KEY_SHAKE_SCALE, 1.0f).coerceIn(0f, 1.5f),
            showTouchControls = prefs.getBoolean(KEY_TOUCH_CONTROLS, true),
            controlsScale = prefs.getFloat(KEY_CONTROLS_SCALE, 1.0f).coerceIn(0.75f, 1.30f),
            joyOffsetX = prefs.getFloat(KEY_JOY_OX, 0f),
            joyOffsetY = prefs.getFloat(KEY_JOY_OY, 0f),
            skillsOffsetX = prefs.getFloat(KEY_SKILLS_OX, 0f),
            skillsOffsetY = prefs.getFloat(KEY_SKILLS_OY, 0f),
            totalWins = prefs.getInt(KEY_WINS, 0),
            onlineWins = prefs.getInt(KEY_ONLINE_WINS, 0),
            onlineLosses = prefs.getInt(KEY_ONLINE_LOSSES, 0),
            tournamentsWon = prefs.getInt(KEY_TOURNAMENTS_WON, 0),
            eggsHatched = prefs.getInt(KEY_EGGS_HATCHED, 0),
            eggPityCount = prefs.getInt(KEY_PITY, 0).coerceIn(0, EggMarketCatalog.LEGEND_PITY),
            currentStreak = prefs.getInt(KEY_CURRENT_STREAK, 0).coerceAtLeast(0),
            bestStreak = prefs.getInt(KEY_BEST_STREAK, 0).coerceAtLeast(0),
            totalMatches = prefs.getInt(KEY_TOTAL_MATCHES, 0).coerceAtLeast(0),
            recentHistory = (prefs.getString(KEY_RECENT_HISTORY, "") ?: "")
                .split(";")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .take(8)
        )
    }

    fun saveMeta(meta: MetaState) {
        val starsSerialized = meta.breedStars.entries.joinToString(",") { "${it.key}:${it.value}" }
        val elemsSerialized = meta.breedElements.entries.joinToString(",") { "${it.key}:${it.value}" }
        prefs.edit()
            .putInt(KEY_COINS, meta.coins)
            .putInt(KEY_FEED_BAGS, meta.feedBags.coerceAtLeast(0))
            .putString(KEY_UNLOCKED, meta.unlockedBreedIds.joinToString(","))
            .putString(KEY_STARS, starsSerialized)
            .putString(KEY_ELEMENTS, elemsSerialized)
            .putString(KEY_P1_BREED, meta.selectedP1BreedId)
            .putString(KEY_P2_BREED, meta.selectedP2BreedId)
            .putString(KEY_ARENA, meta.selectedArenaId)
            .putString(KEY_GAME_ID, meta.playroomGameId)
            .putString(KEY_ROOM_CODE, meta.roomCode)
            .putBoolean(KEY_MUTED, meta.muted)
            .putBoolean(KEY_BGM_MUTED, meta.bgmMuted)
            .putBoolean(KEY_HAPTICS, meta.hapticsEnabled)
            .putInt(KEY_GRAPHICS_QUALITY, meta.graphicsQuality)
            .putFloat(KEY_SHAKE_SCALE, meta.cameraShakeScale)
            .putBoolean(KEY_TOUCH_CONTROLS, meta.showTouchControls)
            .putFloat(KEY_CONTROLS_SCALE, meta.controlsScale)
            .putFloat(KEY_JOY_OX, meta.joyOffsetX)
            .putFloat(KEY_JOY_OY, meta.joyOffsetY)
            .putFloat(KEY_SKILLS_OX, meta.skillsOffsetX)
            .putFloat(KEY_SKILLS_OY, meta.skillsOffsetY)
            .putInt(KEY_WINS, meta.totalWins)
            .putInt(KEY_ONLINE_WINS, meta.onlineWins)
            .putInt(KEY_ONLINE_LOSSES, meta.onlineLosses)
            .putInt(KEY_TOURNAMENTS_WON, meta.tournamentsWon)
            .putInt(KEY_EGGS_HATCHED, meta.eggsHatched)
            .putInt(KEY_PITY, meta.eggPityCount)
            .putInt(KEY_CURRENT_STREAK, meta.currentStreak)
            .putInt(KEY_BEST_STREAK, meta.bestStreak)
            .putInt(KEY_TOTAL_MATCHES, meta.totalMatches)
            .putString(KEY_RECENT_HISTORY, meta.recentHistory.take(8).joinToString(";"))
            .apply()
    }

    private companion object {
        const val KEY_COINS = "coins"
        const val KEY_FEED_BAGS = "feed_bags"
        const val KEY_UNLOCKED = "unlocked_breeds"
        const val KEY_STARS = "breed_stars"
        const val KEY_ELEMENTS = "breed_elements"
        const val KEY_P1_BREED = "p1_breed"
        const val KEY_P2_BREED = "p2_breed"
        const val KEY_ARENA = "selected_arena"
        const val KEY_GAME_ID = "playroom_game_id"
        const val KEY_ROOM_CODE = "playroom_room_code"
        const val KEY_MUTED = "muted"
        const val KEY_BGM_MUTED = "bgm_muted"
        const val KEY_HAPTICS = "haptics_enabled"
        const val KEY_GRAPHICS_QUALITY = "graphics_quality"
        const val KEY_SHAKE_SCALE = "camera_shake_scale"
        const val KEY_TOUCH_CONTROLS = "touch_controls"
        const val KEY_CONTROLS_SCALE = "controls_scale"
        const val KEY_JOY_OX = "joy_offset_x"
        const val KEY_JOY_OY = "joy_offset_y"
        const val KEY_SKILLS_OX = "skills_offset_x"
        const val KEY_SKILLS_OY = "skills_offset_y"
        const val KEY_WINS = "total_wins"
        const val KEY_ONLINE_WINS = "online_wins"
        const val KEY_ONLINE_LOSSES = "online_losses"
        const val KEY_TOURNAMENTS_WON = "tournaments_won"
        const val KEY_EGGS_HATCHED = "eggs_hatched"
        const val KEY_PITY = "egg_pity_count"
        const val KEY_CURRENT_STREAK = "current_streak"
        const val KEY_BEST_STREAK = "best_streak"
        const val KEY_TOTAL_MATCHES = "total_matches"
        const val KEY_RECENT_HISTORY = "recent_history"
    }
}
