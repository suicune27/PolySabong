package com.example.game

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

class GameEngine(
    private val sound: SoundSynthesizer,
    private val onCoinsAwarded: (Int, Boolean) -> Unit,
    private val onHaptic: (HapticEvent) -> Unit = {}
) {
    companion object {
        const val ARENA_RADIUS = 8.60f
        const val FIGHTER_RADIUS = 0.72f
        const val ROUND_DURATION = 45f
    }

    val p1 = FighterState(true, BreedCatalog.PULA, x = -3.40f, z = 0f, yaw = PI.toFloat() / 2f)
    val p2 = FighterState(false, BreedCatalog.GINTO, x = 3.40f, z = 0f, yaw = -PI.toFloat() / 2f)

    val feathers = ArrayList<FeatherParticle>(200)
    val rings = ArrayList<ShockwaveRing>(28)
    val sparks = ArrayList<SparkParticle>(120)
    val dust = ArrayList<DustParticle>(64)
    val slashes = ArrayList<SlashEffect>(18)
    val ghosts = ArrayList<AfterimageGhost>(30)
    val projectiles = ArrayList<Projectile>(20)
    val powerUps = ArrayList<ArenaPowerUp>(6)
    val decals = ArrayList<GroundDecal>(16)
    val ropeFlex = FloatArray(8)
    private val popups = ArrayList<FloatingDamagePopup>(24)
    private var nextPopupId = 1
    private val cachedVpMatrix = FloatArray(16)
    private var hasVpMatrix = false

    fun updateViewProjection(vp: FloatArray) = synchronized(lock) {
        System.arraycopy(vp, 0, cachedVpMatrix, 0, 16)
        hasVpMatrix = true
    }

    var arenaTheme: ArenaTheme = ArenaTheme.SUNSET
        private set
    var phase: MatchPhase = MatchPhase.MENU
        private set
    var mode: GameMode = GameMode.AI_BOT
        private set
    var difficulty: AiDifficulty = AiDifficulty.PRO
        private set

    var roundNumber: Int = 1
        private set
    var roundTimeLeft: Float = ROUND_DURATION
        private set
    var phaseTimer: Float = 0f
        private set
    var globalTime: Float = 0f
        private set
    var hitStopTimer: Float = 0f
        private set
    var cameraShake: Float = 0f
        private set
    var cameraZoomBonus: Float = 0f
        private set
    var slowMoScale: Float = 1f
        private set
    var bannerText: String = ""
        private set
    var bannerSubtext: String = ""
        private set
    var winnerLabel: String = ""
        private set
    var lastCoinsEarned: Int = 0
        private set
    var crowdExcitement: Float = 0f
        private set
    var impactFlash: Float = 0f
        private set
    var speedLines: Float = 0f
        private set
    var calloutText: String = ""
        private set
    var calloutTimer: Float = 0f
        private set
    var calloutColorHex: Long = 0xFFFFD700L
        private set

    var onlineRoomCode: String = ""
        private set
    var onlineOpponentName: String = ""
        private set
    var dojoLastDamage: Int = 0
        private set
    var onOnlineMatchEnded: ((didWin: Boolean) -> Unit)? = null
    var onTournamentWon: (() -> Unit)? = null
    var onMatchFinished: ((won: Boolean, mode: GameMode, p1BreedId: String, p2BreedId: String) -> Unit)? = null

    @Volatile var cameraShakeScale: Float = 1.0f
    @Volatile var graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH
    @Volatile var paused: Boolean = false

    private var announcerText: String = ""
    private var announcerTimer: Float = 0f
    private var announcerColorHex: Long = 0xFFFFD700L
    private var introClashFlash: Float = 0f
    private var tournamentStage: Int = 0
    private var tournamentAdvanceReady: Boolean = false
    private var firstStrikeAwarded = false
    private var unstoppableAwarded = false
    private var tauntFxTimer = 0f
    private var tauntCrowDone = false

    private var lastRoundAnnounced = false
    private var aiThinkTimer = 0f
    private var aiDesiredStrafe = 1f
    private var aiDemoTimer = 0f
    private var ghostAccum = 0f
    private var dustAccum = 0f
    private var elementSparkAccum = 0f
    private var powerUpSpawnTimer = 6.5f
    private var nextPowerUpId = 1
    private var dojoHealTimer = 0f
    private var netSeq = 0L
    private var netEventSeq = 0L
    private var lastRemoteEventSeq = 0L
    private var pendingEvent: NetCombatEvent? = null
    private var remoteTarget: NetFighterState? = null
    private var onlineFinishedReported = false

    private val p1Input = InputCommand()
    private val p2Input = InputCommand()

    private val lock = Any()

    fun setP1Move(x: Float, z: Float) = synchronized(lock) {
        p1Input.moveX = x.coerceIn(-1f, 1f)
        p1Input.moveZ = z.coerceIn(-1f, 1f)
    }

    fun triggerP1Jump() = synchronized(lock) { p1Input.jumpPressed = true }
    fun triggerP1Peck() = synchronized(lock) { p1Input.peckPressed = true }
    fun triggerP1Dash() = synchronized(lock) { p1Input.dashPressed = true }
    fun triggerP1Guard() = synchronized(lock) { p1Input.guardPressed = true }
    fun triggerP1Shuriken() = synchronized(lock) { p1Input.shurikenPressed = true }
    fun triggerP1Dive() = synchronized(lock) { p1Input.divePressed = true }
    fun triggerP1Kick() = synchronized(lock) { p1Input.kickPressed = true }

    fun setP2Move(x: Float, z: Float) = synchronized(lock) {
        p2Input.moveX = x.coerceIn(-1f, 1f)
        p2Input.moveZ = z.coerceIn(-1f, 1f)
    }

    fun triggerP2Jump() = synchronized(lock) { p2Input.jumpPressed = true }
    fun triggerP2Peck() = synchronized(lock) { p2Input.peckPressed = true }
    fun triggerP2Dash() = synchronized(lock) { p2Input.dashPressed = true }
    fun triggerP2Guard() = synchronized(lock) { p2Input.guardPressed = true }
    fun triggerP2Shuriken() = synchronized(lock) { p2Input.shurikenPressed = true }
    fun triggerP2Dive() = synchronized(lock) { p2Input.divePressed = true }
    fun triggerP2Kick() = synchronized(lock) { p2Input.kickPressed = true }

    fun setArenaTheme(theme: ArenaTheme) = synchronized(lock) {
        arenaTheme = theme
    }

    fun setSelectedBreeds(
        p1Breed: RoosterBreed,
        p2Breed: RoosterBreed,
        p1Star: Int = 1,
        p2Star: Int = 1,
        p1Element: RoosterElement = RoosterElement.NONE,
        p2Element: RoosterElement = RoosterElement.NONE
    ) = synchronized(lock) {
        p1.starLevel = p1Star.coerceIn(1, EggMarketCatalog.MAX_STAR)
        p2.starLevel = p2Star.coerceIn(1, EggMarketCatalog.MAX_STAR)
        p1.element = p1Element
        p2.element = p2Element
        p1.breed = p1Breed.withStarBoost(p1.starLevel).withElementBoost(p1Element)
        p2.breed = p2Breed.withStarBoost(p2.starLevel).withElementBoost(p2Element)
        if (phase == MatchPhase.MENU) {
            p1.maxHp = p1.breed.maxHp
            p1.hp = p1.breed.maxHp
            p2.maxHp = p2.breed.maxHp
            p2.hp = p2.breed.maxHp
        }
    }

    fun startMatch(
        gameMode: GameMode,
        aiDifficulty: AiDifficulty,
        p1Breed: RoosterBreed,
        p2Breed: RoosterBreed,
        p1Star: Int = 1,
        p2Star: Int = 1,
        roomCode: String = "",
        opponentName: String = "",
        tournamentStageNum: Int = 0,
        p1Element: RoosterElement = RoosterElement.NONE,
        p2Element: RoosterElement = RoosterElement.NONE
    ) = synchronized(lock) {
        mode = gameMode
        difficulty = aiDifficulty
        tournamentStage = if (gameMode == GameMode.TOURNAMENT) tournamentStageNum.coerceIn(1, 4) else 0
        tournamentAdvanceReady = false
        p1.starLevel = p1Star.coerceIn(1, EggMarketCatalog.MAX_STAR)
        p2.starLevel = p2Star.coerceIn(1, EggMarketCatalog.MAX_STAR)
        p1.element = p1Element
        p2.element = p2Element
        p1.breed = p1Breed.withStarBoost(p1.starLevel).withElementBoost(p1Element)
        p2.breed = p2Breed.withStarBoost(p2.starLevel).withElementBoost(p2Element)
        p1.roundsWon = 0
        p2.roundsWon = 0
        roundNumber = 1
        lastCoinsEarned = 0
        winnerLabel = ""
        dojoLastDamage = 0
        dojoHealTimer = 0f
        onlineRoomCode = roomCode
        onlineOpponentName = opponentName
        onlineFinishedReported = false
        remoteTarget = null
        pendingEvent = null
        lastRemoteEventSeq = 0L
        powerUps.clear()
        powerUpSpawnTimer = if (gameMode == GameMode.PRACTICE_DOJO) 4.0f else 6.5f
        startRound(resetHype = true)
    }

    fun applyRemoteState(state: NetFighterState) = synchronized(lock) {
        if (mode != GameMode.ONLINE_PVP) return
        remoteTarget = state
        p2.roundsWon = state.rounds.coerceIn(0, 2)
    }

    fun applyRemoteEvent(event: NetCombatEvent) = synchronized(lock) {
        if (mode != GameMode.ONLINE_PVP) return
        if (event.seq <= lastRemoteEventSeq || event.type.isBlank()) return
        lastRemoteEventSeq = event.seq
        when (event.type) {
            "HIT", "SPECIAL" -> {
                if (p1.action == FighterAction.GUARD) {
                    p1.hype = (p1.hype + 20f).coerceAtMost(100f)
                    sound.playShieldBlock()
                    spawnShockwave(p1.x, 1.0f, p1.z, 2.5f, 0.1f, 0.96f, 1.0f)
                    calloutText = "PARRY!"
                    calloutColorHex = 0xFF00E5FFL
                    calloutTimer = 0.45f
                } else {
                    val dmg = event.damage.coerceIn(0f, 45f)
                    p1.hp = (p1.hp - dmg).coerceAtLeast(0f)
                    p1.hitFlashTimer = 0.16f
                    sound.playPeckHit(heavy = event.type == "SPECIAL")
                    spawnFeatherBurst(p1.x, 1.1f, p1.z, p1.breed, if (event.type == "SPECIAL") 22 else 12)
                    spawnSparks(p1.x, 1.1f, p1.z, 12, 1.0f, 0.85f, 0.28f)
                    cameraShake = (cameraShake + 0.45f).coerceAtMost(1.2f)
                }
            }
            "KO" -> {
                p1.hp = 0f
            }
            else -> {
                if (event.type.startsWith("EMOTE_")) {
                    val code = event.type.removePrefix("EMOTE_")
                    spawnPopup(p2.x, p2.y + 2.25f, p2.z, emoteLabel(code), 0xFF00E5FFL, isCrit = true)
                    sound.playEmoteChime()
                }
            }
        }
    }

    fun sendEmote(code: String) = synchronized(lock) {
        if (phase == MatchPhase.MENU) return
        val label = emoteLabel(code)
        spawnPopup(p1.x, p1.y + 2.25f, p1.z, label, 0xFFFFD700L, isCrit = true)
        sound.playEmoteChime()
        if (mode == GameMode.ONLINE_PVP) {
            netEventSeq++
            pendingEvent = NetCombatEvent(type = "EMOTE_$code", damage = 0f, seq = netEventSeq)
        }
    }

    private fun emoteLabel(code: String): String = when (code) {
        "GG" -> "GG!"
        "FIRE" -> "🔥"
        "COOL" -> "😎"
        "POW" -> "POW!"
        else -> "GG!"
    }

    fun localNetState(): NetFighterState = synchronized(lock) {
        netSeq++
        NetFighterState(
            x = p1.x, y = p1.y, z = p1.z, yaw = p1.yaw,
            hp = p1.hp, hype = p1.hype,
            action = p1.action.name,
            rounds = p1.roundsWon,
            seq = netSeq
        )
    }

    fun drainLocalEvent(): NetCombatEvent? = synchronized(lock) {
        val ev = pendingEvent
        pendingEvent = null
        ev
    }

    fun returnToMenu() = synchronized(lock) {
        phase = MatchPhase.MENU
        bannerText = ""
        bannerSubtext = ""
        slowMoScale = 1f
        onlineRoomCode = ""
        onlineOpponentName = ""
        remoteTarget = null
        pendingEvent = null
        resetFighterPositions()
        p1.hp = p1.breed.maxHp
        p1.maxHp = p1.breed.maxHp
        p1.hype = 0f
        p2.hp = p2.breed.maxHp
        p2.maxHp = p2.breed.maxHp
        p2.hype = 0f
        feathers.clear()
        rings.clear()
        sparks.clear()
        dust.clear()
        slashes.clear()
        ghosts.clear()
        projectiles.clear()
        powerUps.clear()
        decals.clear()
        for (i in ropeFlex.indices) ropeFlex[i] = 0f
        popups.clear()
        paused = false
        impactFlash = 0f
        speedLines = 0f
        calloutTimer = 0f
        announcerTimer = 0f
        introClashFlash = 0f
        tournamentStage = 0
        tournamentAdvanceReady = false
    }

    private fun startRound(resetHype: Boolean) {
        phase = MatchPhase.ROUND_INTRO
        phaseTimer = 2.15f
        roundTimeLeft = ROUND_DURATION
        slowMoScale = 1f
        hitStopTimer = 0f
        lastRoundAnnounced = false
        firstStrikeAwarded = false
        unstoppableAwarded = false
        introClashFlash = 0f
        tauntFxTimer = 0f
        tauntCrowDone = false
        val isBossStage = mode == GameMode.TOURNAMENT && tournamentStage == 4
        val isFinalRound = roundNumber >= 3 || (p1.roundsWon == 1 && p2.roundsWon == 1)
        bannerText = when {
            isBossStage && roundNumber == 1 -> "BOSS BATTLE!"
            isFinalRound -> "FINAL ROUND!"
            mode == GameMode.TOURNAMENT -> "STAGE $tournamentStage / 4"
            else -> "ROUND $roundNumber"
        }
        bannerSubtext = "${p1.breed.name.uppercase()} VS ${p2.breed.name.uppercase()}"
        if (isBossStage && roundNumber == 1) {
            triggerAnnouncer("LEGENDARY BOSS!", 0xFFFFD700L, big = true)
        } else if (isFinalRound) {
            triggerAnnouncer("DECISIVE CLASH!", 0xFFFF4D94L, big = true)
        } else if (mode == GameMode.TOURNAMENT && roundNumber == 1) {
            triggerAnnouncer("ARCADE STAGE $tournamentStage", 0xFF00E5FFL, big = false)
        }
        crowdExcitement = 0.78f
        projectiles.clear()
        decals.clear()
        for (i in ropeFlex.indices) ropeFlex[i] = 0f
        paused = false
        resetFighterPositions()
        p1.x = -3.85f
        p2.x = 3.85f
        p1.maxHp = p1.breed.maxHp
        p1.hp = p1.breed.maxHp
        p2.maxHp = p2.breed.maxHp
        p2.hp = p2.breed.maxHp
        if (resetHype) {
            p1.hype = 15f
            p2.hype = 15f
        }
        p1Input.jumpPressed = false
        p1Input.peckPressed = false; p1Input.dashPressed = false
        p1Input.guardPressed = false; p1Input.shurikenPressed = false
        p1Input.divePressed = false; p1Input.kickPressed = false
        p2Input.jumpPressed = false
        p2Input.peckPressed = false; p2Input.dashPressed = false
        p2Input.guardPressed = false; p2Input.shurikenPressed = false
        p2Input.divePressed = false; p2Input.kickPressed = false
        sound.playGong()
    }

    private fun resetFighterPositions() {
        p1.x = -3.40f; p1.z = 0f; p1.y = 0f
        p1.vx = 0f; p1.vz = 0f; p1.vy = 0f
        p1.yaw = (PI / 2.0).toFloat()
        p1.action = FighterAction.IDLE
        p1.actionTimer = 0f; p1.hitApplied = false
        p1.peckCooldown = 0f; p1.dashCooldown = 0f
        p1.guardCooldown = 0f; p1.shurikenCooldown = 0f; p1.diveCooldown = 0f
        p1.invulnTimer = 0f; p1.hitFlashTimer = 0f
        p1.comboCount = 0; p1.comboTimer = 0f
        p1.powerBoostTimer = 0f; p1.speedBoostTimer = 0f
        p1.jumpsUsed = 0; p1.airDashUsed = false; p1.wasAirborne = false
        p1.leanPitch = 0f; p1.leanRoll = 0f; p1.flipPitch = 0f; p1.flipSpinSpeed = 0f
        p1.landingSquash = 0f; p1.ninjaRunBlend = 0f; p1.headLookDeg = 0f; p1.chakraAuraTimer = 0f

        p2.x = 3.40f; p2.z = 0f; p2.y = 0f
        p2.vx = 0f; p2.vz = 0f; p2.vy = 0f
        p2.yaw = (-PI / 2.0).toFloat()
        p2.action = FighterAction.IDLE
        p2.actionTimer = 0f; p2.hitApplied = false
        p2.peckCooldown = 0f; p2.dashCooldown = 0f
        p2.guardCooldown = 0f; p2.shurikenCooldown = 0f; p2.diveCooldown = 0f
        p2.invulnTimer = 0f; p2.hitFlashTimer = 0f
        p2.comboCount = 0; p2.comboTimer = 0f
        p2.powerBoostTimer = 0f; p2.speedBoostTimer = 0f
        p2.jumpsUsed = 0; p2.airDashUsed = false; p2.wasAirborne = false
        p2.leanPitch = 0f; p2.leanRoll = 0f; p2.flipPitch = 0f; p2.flipSpinSpeed = 0f
        p2.landingSquash = 0f; p2.ninjaRunBlend = 0f; p2.headLookDeg = 0f; p2.chakraAuraTimer = 0f
    }

    fun step(rawDt: Float) = synchronized(lock) {
        if (paused && phase != MatchPhase.MENU) return
        val clamped = rawDt.coerceIn(0f, 0.05f)
        globalTime += clamped

        // Decay elastic octagon rope bounce flex
        for (i in ropeFlex.indices) {
            if (ropeFlex[i] > 0.001f) {
                ropeFlex[i] = (ropeFlex[i] - clamped * 2.6f).coerceAtLeast(0f)
            }
        }

        // Decay camera shake, crowd excitement, and screen FX
        cameraShake = (cameraShake - clamped * 3.4f).coerceAtLeast(0f)
        crowdExcitement = (crowdExcitement - clamped * 0.42f).coerceAtLeast(0.18f)
        impactFlash = (impactFlash - clamped * 3.2f).coerceAtLeast(0f)
        speedLines = (speedLines - clamped * 1.9f).coerceAtLeast(0f)
        if (calloutTimer > 0f) {
            calloutTimer = (calloutTimer - clamped).coerceAtLeast(0f)
        }
        if (announcerTimer > 0f) {
            announcerTimer = (announcerTimer - clamped).coerceAtLeast(0f)
        }
        introClashFlash = (introClashFlash - clamped * 2.4f).coerceAtLeast(0f)
        ghostAccum += clamped
        dustAccum += clamped

        // Hit-stop micro-freeze for juicy arcade impacts
        if (hitStopTimer > 0f) {
            hitStopTimer -= clamped
            updateParticles(clamped * 0.35f)
            return
        }

        val dt = clamped * slowMoScale

        when (phase) {
            MatchPhase.MENU -> {
                // Live lively showcase sparring/circling in the background!
                updateMenuDemo(dt)
            }
            MatchPhase.ROUND_INTRO -> {
                phaseTimer -= clamped
                // Dramatic 3D clash intro charge-in toward center before exploding apart on FIGHT!
                val introProg = (1f - (phaseTimer / 2.15f)).coerceIn(0f, 1f)
                if (!lastRoundAnnounced) {
                    val targetOffset = if (introProg < 0.58f) {
                        3.85f - (introProg / 0.58f) * 2.05f
                    } else {
                        1.80f
                    }
                    p1.x += (-targetOffset - p1.x) * (clamped * 8f).coerceAtMost(1f)
                    p2.x += (targetOffset - p2.x) * (clamped * 8f).coerceAtMost(1f)
                    p1.ninjaRunBlend = (introProg * 1.4f).coerceIn(0f, 0.9f)
                    p2.ninjaRunBlend = (introProg * 1.4f).coerceIn(0f, 0.9f)
                    p1.walkCycle += dt * 14f
                    p2.walkCycle += dt * 14f
                }
                if (phaseTimer < 0.85f && !lastRoundAnnounced) {
                    lastRoundAnnounced = true
                    bannerText = "FIGHT!"
                    bannerSubtext = if (mode == GameMode.TOURNAMENT && tournamentStage == 4) "DEFEAT THE LEGEND!" else "BEST OF 3"
                    introClashFlash = 0.72f
                    speedLines = 0.92f
                    cameraShake = (cameraShake + 0.65f).coerceAtMost(1.2f)
                    // Twin elemental clash burst at the center of the pit!
                    spawnShockwave(0f, 0.95f, 0f, 5.8f, p1.breed.uiColor.red, p1.breed.uiColor.green, p1.breed.uiColor.blue)
                    spawnShockwave(0f, 0.95f, 0f, 4.2f, p2.breed.uiColor.red, p2.breed.uiColor.green, p2.breed.uiColor.blue)
                    spawnSparks(0f, 1.0f, 0f, 26, 1.0f, 0.90f, 0.25f)
                    spawnFeatherBurst(0f, 1.0f, 0f, p1.breed, 10)
                    spawnFeatherBurst(0f, 1.0f, 0f, p2.breed, 10)
                    sound.playIntroClash()
                    onHaptic(HapticEvent.HEAVY)
                    crowdExcitement = 1.0f
                    p1.vx = -3.2f
                    p2.vx = 3.2f
                    p1.vy = 4.2f
                    p2.vy = 4.2f
                    p1.ninjaRunBlend = 0f
                    p2.ninjaRunBlend = 0f
                }
                if (lastRoundAnnounced) {
                    updateFighterPhysicsOnly(p1, dt)
                    updateFighterPhysicsOnly(p2, dt)
                    p1.vx *= (1f - (clamped * 3.8f).coerceAtMost(0.8f))
                    p2.vx *= (1f - (clamped * 3.8f).coerceAtMost(0.8f))
                }
                if (phaseTimer <= 0f) {
                    phase = MatchPhase.FIGHTING
                    bannerText = ""
                    bannerSubtext = ""
                }
                faceEachOther()
                p1.wingFlap += dt * 7f
                p2.wingFlap += dt * 7f
            }
            MatchPhase.FIGHTING -> {
                if (mode == GameMode.PRACTICE_DOJO) {
                    roundTimeLeft = 99f
                    p1.hype = (p1.hype + dt * 11f).coerceAtMost(100f)
                } else {
                    roundTimeLeft = (roundTimeLeft - clamped).coerceAtLeast(0f)
                }

                val c1 = copyAndConsume(p1Input)
                updateFighter(p1, p2, c1, dt)

                when (mode) {
                    GameMode.LOCAL_PVP -> {
                        val c2 = copyAndConsume(p2Input)
                        updateFighter(p2, p1, c2, dt)
                    }
                    GameMode.PRACTICE_DOJO -> {
                        // Stationary bouncy dummy that auto-heals so players can practice combos!
                        p2.hitFlashTimer = (p2.hitFlashTimer - dt).coerceAtLeast(0f)
                        p2.wingFlap += dt * 2.4f
                        p2.vx *= (1f - (dt * 6f).coerceAtMost(0.85f))
                        p2.vz *= (1f - (dt * 6f).coerceAtMost(0.85f))
                        if (p2.action == FighterAction.HITSTUN) {
                            p2.actionTimer -= dt
                            if (p2.actionTimer <= 0f) p2.action = FighterAction.IDLE
                        }
                        updateFighterPhysicsOnly(p2, dt)
                        if (p2.hp < p2.maxHp * 0.99f) {
                            dojoHealTimer += dt
                            if (dojoHealTimer > 1.8f) {
                                p2.hp = (p2.hp + dt * 38f).coerceAtMost(p2.maxHp)
                                if (p2.hp >= p2.maxHp) dojoHealTimer = 0f
                            }
                        }
                    }
                    GameMode.ONLINE_PVP -> {
                        // Smoothly interpolate remote opponent from Firestore state
                        remoteTarget?.let { rt ->
                            val k = (dt * 12f).coerceAtMost(1f)
                            p2.x += (rt.x - p2.x) * k
                            p2.y += (rt.y - p2.y) * k
                            p2.z += (rt.z - p2.z) * k
                            p2.yaw = rt.yaw
                            p2.hp = rt.hp.coerceIn(0f, p2.maxHp)
                            p2.hype = rt.hype.coerceIn(0f, 100f)
                            p2.action = try { FighterAction.valueOf(rt.action) } catch (_: Exception) { FighterAction.IDLE }
                            p2.wingFlap += dt * 6f
                            p2.hitFlashTimer = (p2.hitFlashTimer - dt).coerceAtLeast(0f)
                        }
                    }
                    else -> {
                        val c2 = computeAiInput(p2, p1, difficulty, dt)
                        updateFighter(p2, p1, c2, dt)
                    }
                }

                updateProjectiles(dt)
                updatePowerUps(dt)
                resolveBodySeparation()
                faceEachOther()

                // Check KO or Timeout (disabled in Practice Dojo)
                if (mode != GameMode.PRACTICE_DOJO) {
                    if (p1.hp <= 0f || p2.hp <= 0f) {
                        triggerRoundKo()
                    } else if (roundTimeLeft <= 0f) {
                        triggerTimeOver()
                    }
                }
            }
            MatchPhase.ROUND_KO -> {
                phaseTimer -= clamped
                // Smoothly recover from slow-mo
                if (phaseTimer < 1.3f) {
                    slowMoScale = (slowMoScale + clamped * 1.4f).coerceAtMost(1f)
                }
                updateFighterPhysicsOnly(p1, dt)
                updateFighterPhysicsOnly(p2, dt)
                resolveBodySeparation()

                if (phaseTimer <= 0f) {
                    if (p1.roundsWon >= 2 || p2.roundsWon >= 2) {
                        finishMatch()
                    } else {
                        roundNumber++
                        startRound(resetHype = false)
                    }
                }
            }
            MatchPhase.MATCH_OVER -> {
                val champ = if (p1.roundsWon >= 2) p1 else p2
                champ.action = FighterAction.TAUNT
                p1.wingFlap += dt * if (p1.roundsWon >= 2) 12f else 1.5f
                p2.wingFlap += dt * if (p2.roundsWon >= 2) 12f else 1.5f
                tauntFxTimer += clamped
                if (tauntFxTimer >= 1.15f) {
                    tauntFxTimer = 0f
                    if (champ.y <= 0.05f) champ.vy = 5.4f
                    spawnFeatherBurst(champ.x, 1.25f, champ.z, champ.breed, 10)
                    spawnSparks(champ.x, 1.35f, champ.z, 10, 1.0f, 0.88f, 0.24f)
                    if (!tauntCrowDone) {
                        tauntCrowDone = true
                        sound.playVictoryCrow()
                    }
                }
                updateFighterPhysicsOnly(p1, dt)
                updateFighterPhysicsOnly(p2, dt)
            }
        }

        // Dynamic close-clash & aerial ninja camera zoom
        val dist = hypot(p2.x - p1.x, p2.z - p1.z)
        val specialActive = p1.action == FighterAction.KUNG_FU_KICK || p2.action == FighterAction.KUNG_FU_KICK ||
            p1.action == FighterAction.METEOR_DIVE || p2.action == FighterAction.METEOR_DIVE
        val targetZoom = when {
            phase == MatchPhase.ROUND_KO -> 2.3f
            specialActive -> 1.6f
            dist < 2.6f -> 1.15f
            dist < 4.0f -> 0.50f
            else -> 0f
        }
        cameraZoomBonus += (targetZoom - cameraZoomBonus) * (clamped * 4.8f).coerceAtMost(1f)

        // Ambient rising elemental sparks from blessed chickens in the arena
        if (graphicsQuality != GraphicsQuality.LOW && phase != MatchPhase.ROUND_KO) {
            elementSparkAccum += clamped
            if (elementSparkAccum >= 0.14f) {
                elementSparkAccum = 0f
                if (p1.element != RoosterElement.NONE && p1.action != FighterAction.KO) {
                    spawnElementSpark(p1)
                }
                if (p2.element != RoosterElement.NONE && p2.action != FighterAction.KO) {
                    spawnElementSpark(p2)
                }
            }
        }

        updateParticles(dt)
    }

    private fun spawnElementSpark(f: FighterState) {
        if (sparks.size > 96) sparks.removeAt(0)
        val el = f.element
        val useSec = Random.nextFloat() < 0.35f
        val rgb = if (useSec) el.secondaryRgb else el.primaryRgb
        val a = Random.nextFloat() * 2f * PI.toFloat()
        val r = 0.25f + Random.nextFloat() * 0.58f
        sparks.add(
            SparkParticle(
                x = f.x + cos(a) * r,
                y = f.y + 0.35f + Random.nextFloat() * 0.9f,
                z = f.z + sin(a) * r,
                vx = cos(a) * 0.6f,
                vy = 2.8f + Random.nextFloat() * 2.2f,
                vz = sin(a) * 0.6f,
                scale = 0.18f + Random.nextFloat() * 0.18f,
                life = 0.32f + Random.nextFloat() * 0.18f,
                maxLife = 0.50f,
                r = rgb[0], g = rgb[1], b = rgb[2]
            )
        )
    }

    private fun updateMenuDemo(dt: Float) {
        val t = globalTime
        val target1X = cos(t * 0.85f) * 3.1f
        val target1Z = sin(t * 0.85f) * 2.0f
        val target2X = -target1X
        val target2Z = -target1Z

        p1.vx = (target1X - p1.x) * 3.2f
        p1.vz = (target1Z - p1.z) * 3.2f
        p2.vx = (target2X - p2.x) * 3.2f
        p2.vz = (target2Z - p2.z) * 3.2f
        p1.walkCycle += dt * 10.5f
        p2.walkCycle += dt * 10.5f
        p1.wingFlap += dt * 7f
        p2.wingFlap += dt * 7f
        faceEachOther()

        aiDemoTimer -= dt
        if (aiDemoTimer <= 0f) {
            aiDemoTimer = 1.45f
            val attacker = if (Random.nextBoolean()) p1 else p2
            val defender = if (attacker === p1) p2 else p1
            val moveRoll = Random.nextFloat()
            when {
                moveRoll < 0.36f -> {
                    // Parkour flip jump showcase!
                    attacker.vy = 9.0f
                    attacker.flipSpinSpeed = 860f
                    attacker.landingSquash = -0.22f
                    attacker.chakraAuraTimer = 0.55f
                    spawnShockwave(attacker.x, attacker.y + 0.16f, attacker.z, 2.2f, 0.25f, 0.96f, 1.0f)
                    spawnSmokePuff(attacker.x, attacker.y + 0.2f, attacker.z, 5, 0.85f, 0.90f, 0.98f, 1.0f)
                    spawnGhost(attacker)
                }
                moveRoll < 0.68f -> {
                    attacker.action = FighterAction.DASH
                    attacker.actionTimer = 0.28f
                    attacker.actionDuration = 0.28f
                    attacker.vy = 2.6f
                    attacker.chakraAuraTimer = 0.45f
                    spawnGhost(attacker)
                    spawnShockwave(attacker.x, 0.28f, attacker.z, 2.0f, attacker.breed.accentRgb[0], attacker.breed.accentRgb[1], attacker.breed.accentRgb[2])
                }
                else -> {
                    attacker.action = FighterAction.PECK
                    attacker.actionTimer = 0.26f
                    attacker.actionDuration = 0.26f
                    val yawDeg = Math.toDegrees(attacker.yaw.toDouble()).toFloat()
                    spawnSlash(attacker.x, 1.05f + attacker.y, attacker.z, yawDeg, 12f, 22f, 2.5f, attacker.breed.uiColorRgb(0), attacker.breed.uiColorRgb(1), attacker.breed.uiColorRgb(2))
                    spawnFeatherBurst(defender.x, 1.0f + defender.y, defender.z, defender.breed, 10)
                    spawnSparks(defender.x, 1.05f + defender.y, defender.z, 10, 1.0f, 0.9f, 0.35f)
                    spawnShockwave(defender.x, 0.85f, defender.z, 2.4f, 1.0f, 0.82f, 0.22f)
                }
            }
        }
        if (p1.actionTimer > 0f) {
            p1.actionTimer -= dt
            if (p1.actionTimer <= 0f) p1.action = FighterAction.IDLE
        }
        if (p2.actionTimer > 0f) {
            p2.actionTimer -= dt
            if (p2.actionTimer <= 0f) p2.action = FighterAction.IDLE
        }
        updateFighterPhysicsOnly(p1, dt)
        updateFighterPhysicsOnly(p2, dt)
    }

    private fun copyAndConsume(src: InputCommand): InputCommand {
        val copy = InputCommand(
            src.moveX, src.moveZ,
            src.jumpPressed, src.peckPressed, src.dashPressed,
            src.guardPressed, src.shurikenPressed, src.divePressed,
            src.kickPressed
        )
        src.jumpPressed = false
        src.peckPressed = false
        src.dashPressed = false
        src.guardPressed = false
        src.shurikenPressed = false
        src.divePressed = false
        src.kickPressed = false
        return copy
    }

    private fun computeAiInput(ai: FighterState, foe: FighterState, diff: AiDifficulty, dt: Float): InputCommand {
        val cmd = InputCommand()
        val dx = foe.x - ai.x
        val dz = foe.z - ai.z
        val dist = hypot(dx, dz).coerceAtLeast(0.01f)
        val nx = dx / dist
        val nz = dz / dist

        aiThinkTimer -= dt
        if (aiThinkTimer <= 0f) {
            aiThinkTimer = diff.reactionDelay + Random.nextFloat() * 0.20f
            if (Random.nextFloat() < 0.38f) aiDesiredStrafe = -aiDesiredStrafe

            val foeAttacking = foe.action == FighterAction.PECK || foe.action == FighterAction.KUNG_FU_KICK || foe.action == FighterAction.METEOR_DIVE
            val incomingStar = projectiles.any { it.ownerIsP1 == ai.isPlayerOne.not() && hypot(it.x - ai.x, it.z - ai.z) < 3.6f }
            if (incomingStar && Random.nextFloat() < diff.aggression * 0.72f) {
                cmd.jumpPressed = true
            }
            if (foeAttacking && dist < 3.2f && Random.nextFloat() < diff.aggression * 0.62f) {
                when {
                    Random.nextFloat() < 0.38f -> cmd.guardPressed = true
                    Random.nextFloat() < 0.72f -> cmd.dashPressed = true
                    else -> cmd.jumpPressed = true
                }
            }
            // Occasional agile parkour hop/double-jump while closing distance
            if (ai.jumpsUsed < 2 && dist in 2.8f..6.4f && Random.nextFloat() < diff.aggression * 0.24f) {
                cmd.jumpPressed = true
            }
            if (ai.hype >= 100f && dist < 4.2f && Random.nextFloat() < diff.aggression) {
                cmd.kickPressed = true
            }
            if (dist in 3.2f..7.2f && ai.shurikenCooldown <= 0f && Random.nextFloat() < diff.aggression * 0.44f) {
                cmd.shurikenPressed = true
            }
            if (dist in 2.6f..5.0f && ai.diveCooldown <= 0f && Random.nextFloat() < diff.aggression * 0.28f) {
                cmd.divePressed = true
            }
            if (dist < 2.25f && Random.nextFloat() < diff.aggression * 0.85f) {
                cmd.peckPressed = true
            }
        }

        val desiredRange = 1.75f
        val forwardWeight = when {
            dist > desiredRange + 0.55f -> 0.90f
            dist < desiredRange - 0.35f -> -0.55f
            else -> 0.12f
        }
        val strafeWeight = 0.76f * aiDesiredStrafe
        val perpX = -nz
        val perpZ = nx
        cmd.moveX = (nx * forwardWeight + perpX * strafeWeight).coerceIn(-1f, 1f)
        cmd.moveZ = (nz * forwardWeight + perpZ * strafeWeight).coerceIn(-1f, 1f)
        return cmd
    }

    private fun updateFighter(f: FighterState, foe: FighterState, cmd: InputCommand, dt: Float) {
        f.peckCooldown = (f.peckCooldown - dt).coerceAtLeast(0f)
        f.dashCooldown = (f.dashCooldown - dt).coerceAtLeast(0f)
        f.guardCooldown = (f.guardCooldown - dt).coerceAtLeast(0f)
        f.shurikenCooldown = (f.shurikenCooldown - dt).coerceAtLeast(0f)
        f.diveCooldown = (f.diveCooldown - dt).coerceAtLeast(0f)
        f.powerBoostTimer = (f.powerBoostTimer - dt).coerceAtLeast(0f)
        f.speedBoostTimer = (f.speedBoostTimer - dt).coerceAtLeast(0f)
        f.invulnTimer = (f.invulnTimer - dt).coerceAtLeast(0f)
        f.hitFlashTimer = (f.hitFlashTimer - dt).coerceAtLeast(0f)
        f.comboTimer = (f.comboTimer - dt).coerceAtLeast(0f)
        if (f.comboTimer <= 0f) f.comboCount = 0

        val dx = foe.x - f.x
        val dz = foe.z - f.z
        val dist = hypot(dx, dz).coerceAtLeast(0.01f)
        val dirX = dx / dist
        val dirZ = dz / dist

        val canAct = f.action == FighterAction.IDLE || f.action == FighterAction.MOVE || f.action == FighterAction.JUMP
        val canCancelPeck = f.action == FighterAction.PECK && f.actionTimer < 0.14f
        val isAirborne = f.y > 0.08f
        val moveLen = hypot(cmd.moveX, cmd.moveZ)

        // Responsive jump / double-jump cancel (can interrupt idle, move, dash, shuriken, or peck recovery!)
        val canJump = f.jumpsUsed < 2 && f.action != FighterAction.HITSTUN && f.action != FighterAction.KO &&
            f.action != FighterAction.KUNG_FU_KICK && f.action != FighterAction.METEOR_DIVE
        if (cmd.jumpPressed && canJump) {
            val isDoubleJump = f.jumpsUsed >= 1 || isAirborne
            f.jumpsUsed = if (isDoubleJump) 2 else 1
            f.action = FighterAction.JUMP
            f.actionTimer = 0.22f
            f.actionDuration = 0.22f
            f.vy = if (isDoubleJump) 8.9f else 9.4f
            f.landingSquash = -0.22f // crisp upward takeoff stretch
            f.chakraAuraTimer = if (isDoubleJump) 0.48f else 0.28f
            // Parkour directional pop along joystick!
            val popX = if (moveLen > 0.15f) cmd.moveX / moveLen else dirX
            val popZ = if (moveLen > 0.15f) cmd.moveZ / moveLen else dirZ
            f.vx = f.vx * 0.45f + popX * (if (isDoubleJump) 6.8f else 4.2f)
            f.vz = f.vz * 0.45f + popZ * (if (isDoubleJump) 6.8f else 4.2f)
            sound.playDashWhoosh()
            onHaptic(HapticEvent.LIGHT)
            if (isDoubleJump) {
                f.flipSpinSpeed = 880f
                spawnShockwave(f.x, f.y + 0.18f, f.z, 2.3f, 0.16f, 0.96f, 1.0f)
                spawnSmokePuff(f.x, f.y + 0.12f, f.z, 6, 0.85f, 0.86f, 0.98f, 1.0f)
                spawnSparks(f.x, f.y + 0.25f, f.z, 8, 0.28f, 0.98f, 1.0f)
                spawnGhost(f)
            } else {
                spawnShockwave(f.x, 0.14f, f.z, 1.65f, 0.55f, 1.0f, 0.78f)
                spawnSmokePuff(f.x, 0.10f, f.z, 4, 0.70f, 0.95f, 0.92f, 0.84f)
            }
        } else if ((canAct || canCancelPeck) && (cmd.kickPressed && f.hype >= 100f)) {
            val ult = UltimateType.forAccessory(f.breed.accessory)
            f.activeUltimate = ult
            f.ultimatePhase = 0
            f.action = FighterAction.KUNG_FU_KICK
            f.hitApplied = false
            f.hype = 0f
            f.chakraAuraTimer = 1.05f
            speedLines = 1.0f
            impactFlash = 0.40f
            calloutText = ult.callout
            calloutTimer = 0.88f
            calloutColorHex = when (ult) {
                UltimateType.BLAZING_FLURRY -> 0xFFFF5238L
                UltimateType.SOLAR_NOVA -> 0xFFFFD700L
                UltimateType.THUNDER_BLINK -> 0xFF00E5FFL
                UltimateType.RASEN_CYCLONE -> 0xFFC06CFFL
            }
            sound.playKungFuKick()
            onHaptic(HapticEvent.HEAVY)
            when (ult) {
                UltimateType.BLAZING_FLURRY -> {
                    f.actionDuration = 0.78f
                    f.actionTimer = 0.78f
                    f.invulnTimer = 0.62f
                    f.vx = dirX * 13.0f
                    f.vz = dirZ * 13.0f
                    f.vy = 2.6f
                    spawnShockwave(f.x, f.y + 0.5f, f.z, 3.2f, 1.0f, 0.34f, 0.14f)
                    spawnSparks(f.x, f.y + 0.8f, f.z, 18, 1.0f, 0.68f, 0.14f)
                }
                UltimateType.SOLAR_NOVA -> {
                    f.actionDuration = 0.82f
                    f.actionTimer = 0.82f
                    f.invulnTimer = 0.72f
                    f.vy = 11.8f
                    f.vx = dirX * (dist.coerceIn(0f, 5.2f) * 1.4f)
                    f.vz = dirZ * (dist.coerceIn(0f, 5.2f) * 1.4f)
                    spawnShockwave(f.x, f.y + 0.25f, f.z, 4.2f, 1.0f, 0.84f, 0.12f)
                    spawnSmokePuff(f.x, 0.14f, f.z, 9, 1.25f, 1.0f, 0.92f, 0.55f)
                }
                UltimateType.THUNDER_BLINK -> {
                    f.actionDuration = 0.72f
                    f.actionTimer = 0.72f
                    f.invulnTimer = 0.68f
                    f.vy = 2.0f
                    spawnShockwave(f.x, f.y + 0.7f, f.z, 3.2f, 0.08f, 0.96f, 1.0f)
                    spawnSparks(f.x, f.y + 0.8f, f.z, 20, 0.20f, 0.98f, 1.0f)
                    spawnGhost(f)
                }
                UltimateType.RASEN_CYCLONE -> {
                    f.actionDuration = 0.74f
                    f.actionTimer = 0.74f
                    f.invulnTimer = 0.58f
                    f.flipSpinSpeed = 1180f
                    f.vy = 6.8f
                    f.vx = dirX * 11.6f
                    f.vz = dirZ * 11.6f
                    spawnShockwave(f.x, f.y + 0.35f, f.z, 3.8f, 0.76f, 0.36f, 1.0f)
                    spawnShockwave(f.x, f.y + 0.42f, f.z, 2.7f, 0.18f, 0.96f, 1.0f)
                }
            }
            spawnFeatherBurst(f.x, f.y + 0.8f, f.z, f.breed, 14)
            spawnSmokePuff(f.x, 0.12f, f.z, 7, 1.15f, 0.92f, 0.96f, 1.0f)
        } else if ((canAct || canCancelPeck) && cmd.dashPressed && f.dashCooldown <= 0f && (!isAirborne || !f.airDashUsed)) {
            f.action = FighterAction.DASH
            f.actionDuration = 0.28f
            f.actionTimer = 0.28f
            f.dashCooldown = f.breed.dodgeCooldown * 0.88f
            if (isAirborne) f.airDashUsed = true
            f.invulnTimer = 0.34f
            f.chakraAuraTimer = 0.44f
            f.landingSquash = -0.14f
            val dashX = if (moveLen > 0.18f) cmd.moveX / moveLen else dirX
            val dashZ = if (moveLen > 0.18f) cmd.moveZ / moveLen else dirZ
            f.vx = dashX * 14.0f
            f.vz = dashZ * 14.0f
            f.vy = if (isAirborne) maxOf(f.vy * 0.2f, 1.8f) else 3.2f
            speedLines = maxOf(speedLines, 0.45f)
            sound.playDashWhoosh()
            onHaptic(HapticEvent.LIGHT)
            spawnShockwave(f.x, f.y + 0.55f, f.z, 1.85f, f.breed.accentRgb[0], f.breed.accentRgb[1], f.breed.accentRgb[2])
            spawnSmokePuff(f.x, f.y + 0.25f, f.z, 6, 0.86f, 0.94f, 0.98f, 1.0f)
            spawnFeatherBurst(f.x, f.y + 0.7f, f.z, f.breed, 6)
            spawnGhost(f)
        } else if (canAct) {
            when {
                cmd.guardPressed && f.guardCooldown <= 0f -> {
                    f.action = FighterAction.GUARD
                    f.actionDuration = 0.85f
                    f.actionTimer = 0.85f
                    f.guardCooldown = 2.0f
                    f.vx *= 0.25f
                    f.vz *= 0.25f
                    f.chakraAuraTimer = 0.35f
                    sound.playShieldBlock()
                    spawnShockwave(f.x, f.y + 0.9f, f.z, 1.85f, 0.18f, 0.94f, 1.0f)
                }
                cmd.shurikenPressed && f.shurikenCooldown <= 0f -> {
                    f.action = FighterAction.SHURIKEN
                    f.actionDuration = 0.24f
                    f.actionTimer = 0.24f
                    f.shurikenCooldown = 1.65f
                    // Agile ninja hop-throw!
                    if (f.y < 0.2f) f.vy = maxOf(f.vy, 3.8f)
                    if (dist < 3.6f) {
                        f.vx -= dirX * 3.8f
                        f.vz -= dirZ * 3.8f
                    }
                    f.chakraAuraTimer = 0.26f
                    val spd = 13.8f
                    projectiles.add(
                        Projectile(
                            ownerIsP1 = f.isPlayerOne,
                            x = f.x + dirX * 0.9f,
                            y = 1.02f + f.y,
                            z = f.z + dirZ * 0.9f,
                            vx = dirX * spd,
                            vz = dirZ * spd,
                            rotY = 0f,
                            life = 1.35f,
                            damage = 9.5f * f.breed.damageMultiplier,
                            r = f.breed.accentRgb[0],
                            g = f.breed.accentRgb[1],
                            b = f.breed.accentRgb[2]
                        )
                    )
                    sound.playShurikenThrow()
                    spawnSparks(f.x + dirX * 0.7f, f.y + 1.02f, f.z + dirZ * 0.7f, 6, f.breed.accentRgb[0], f.breed.accentRgb[1], f.breed.accentRgb[2])
                    spawnFeatherBurst(f.x + dirX * 0.6f, f.y + 1.0f, f.z + dirZ * 0.6f, f.breed, 4)
                }
                cmd.divePressed && f.diveCooldown <= 0f -> {
                    f.action = FighterAction.METEOR_DIVE
                    f.actionDuration = 0.72f
                    f.actionTimer = 0.72f
                    f.diveCooldown = 2.9f
                    f.hitApplied = false
                    f.chakraAuraTimer = 0.85f
                    f.flipSpinSpeed = 960f
                    f.vy = maxOf(f.vy + 4f, 11.4f)
                    f.vx = dirX * (dist.coerceIn(1.8f, 6.2f) * 1.95f)
                    f.vz = dirZ * (dist.coerceIn(1.8f, 6.2f) * 1.95f)
                    speedLines = maxOf(speedLines, 0.55f)
                    sound.playDashWhoosh()
                    spawnSmokePuff(f.x, f.y + 0.14f, f.z, 7, 0.95f, 1.0f, 0.82f, 0.55f)
                    spawnShockwave(f.x, f.y + 0.25f, f.z, 2.2f, 1.0f, 0.56f, 0.14f)
                    spawnGhost(f)
                }
                cmd.peckPressed && f.peckCooldown <= 0f -> {
                    f.action = FighterAction.PECK
                    f.actionDuration = 0.26f
                    f.actionTimer = 0.26f
                    f.peckCooldown = 0.30f
                    f.hitApplied = false
                    f.vx = dirX * 8.6f
                    f.vz = dirZ * 8.6f
                    if (isAirborne) f.vy = maxOf(f.vy, 1.8f)
                    val yawDeg = Math.toDegrees(f.yaw.toDouble()).toFloat()
                    spawnSlash(
                        f.x, 1.0f + f.y, f.z, yawDeg,
                        pitchDeg = 10f,
                        rollDeg = (Random.nextFloat() - 0.5f) * 52f,
                        maxScale = 2.35f,
                        r = f.breed.accentRgb[0], g = f.breed.accentRgb[1], b = f.breed.accentRgb[2]
                    )
                    spawnDustPuff(f.x, f.y + 0.1f, f.z, 2, 0.55f)
                }
                else -> {
                    val speed = f.breed.moveSpeed * 1.12f * (if (f.speedBoostTimer > 0f) 1.32f else 1f)
                    if (moveLen > 0.08f) {
                        val norm = moveLen.coerceAtLeast(1f)
                        val accel = if (isAirborne) 8.0f else 14.5f
                        f.vx += ((cmd.moveX / norm) * speed - f.vx) * (dt * accel).coerceAtMost(1f)
                        f.vz += ((cmd.moveZ / norm) * speed - f.vz) * (dt * accel).coerceAtMost(1f)
                        if (!isAirborne) {
                            f.action = FighterAction.MOVE
                            f.walkCycle += dt * (10.5f + moveLen * 6f)
                            f.wingFlap += dt * 7.5f
                        } else {
                            f.wingFlap += dt * 14f
                        }
                    } else {
                        val decel = if (isAirborne) 2.5f else 11.5f
                        f.vx *= (1f - (dt * decel).coerceAtMost(0.92f))
                        f.vz *= (1f - (dt * decel).coerceAtMost(0.92f))
                        if (!isAirborne) f.action = FighterAction.IDLE
                        f.wingFlap += dt * (if (isAirborne) 11f else 3.2f)
                    }
                }
            }
        } else {
            f.actionTimer -= dt
            if (f.action == FighterAction.PECK && !f.hitApplied && f.actionTimer in 0.06f..0.20f) {
                tryHit(f, foe, range = 2.15f, baseDamage = 11.5f, knockback = 7.6f, isSpecial = false)
            } else if (f.action == FighterAction.KUNG_FU_KICK) {
                val elapsed = f.actionDuration - f.actionTimer
                when (f.activeUltimate) {
                    UltimateType.BLAZING_FLURRY -> {
                        // 4-hit rapid blazing combo flurry with rising uppercut finisher!
                        val targetPhase = (elapsed / 0.16f).toInt()
                        if (targetPhase > f.ultimatePhase && f.ultimatePhase < 4) {
                            f.ultimatePhase = targetPhase
                            f.vx = dirX * 10.5f
                            f.vz = dirZ * 10.5f
                            val yawDeg = Math.toDegrees(f.yaw.toDouble()).toFloat()
                            spawnSlash(f.x, f.y + 1.05f, f.z, yawDeg, 8f, (targetPhase - 2) * 32f, 2.8f, 1.0f, 0.34f, 0.14f)
                            spawnSparks(f.x + dirX * 0.8f, f.y + 1.0f, f.z + dirZ * 0.8f, 10, 1.0f, 0.72f, 0.18f)
                            val isLast = targetPhase >= 4
                            if (isLast) f.vy = 6.2f
                            tryHit(f, foe, range = 3.0f, baseDamage = if (isLast) 13.5f else 6.2f, knockback = if (isLast) 14.5f else 3.2f, isSpecial = isLast, allowMultiHit = true)
                        }
                    }
                    UltimateType.SOLAR_NOVA -> {
                        // High solar leap followed by massive golden arena nova slam!
                        if (!f.hitApplied && elapsed > 0.32f && f.y <= 0.45f) {
                            f.hitApplied = true
                            sound.playMeteorSlam()
                            onHaptic(HapticEvent.HEAVY)
                            cameraShake = (cameraShake + 1.15f).coerceAtMost(1.4f)
                            impactFlash = 0.72f
                            spawnShockwave(f.x, 0.22f, f.z, 6.2f, 1.0f, 0.84f, 0.12f)
                            spawnShockwave(f.x, 0.32f, f.z, 4.4f, 1.0f, 0.48f, 0.08f)
                            spawnShockwave(f.x, 0.42f, f.z, 2.8f, 1.0f, 0.98f, 0.78f)
                            spawnSmokePuff(f.x, 0.20f, f.z, 14, 1.55f, 1.0f, 0.90f, 0.45f)
                            spawnSparks(f.x, 0.55f, f.z, 26, 1.0f, 0.92f, 0.25f)
                            spawnDecal(f.x, f.z, 2.8f, isSolar = true)
                            tryHit(f, foe, range = 5.4f, baseDamage = 32f, knockback = 16.0f, isSpecial = true, allowMultiHit = true)
                        }
                    }
                    UltimateType.THUNDER_BLINK -> {
                        // 3 lightning zig-zag teleport slashes across the target!
                        val targetPhase = (elapsed / 0.20f).toInt()
                        if (targetPhase > f.ultimatePhase && f.ultimatePhase < 3) {
                            f.ultimatePhase = targetPhase
                            spawnGhost(f)
                            spawnSparks(f.x, f.y + 0.9f, f.z, 12, 0.10f, 0.96f, 1.0f)
                            val angle = foe.yaw + (targetPhase * 2.1f)
                            val tx = foe.x + sin(angle) * 1.45f
                            val tz = foe.z + cos(angle) * 1.45f
                            val d = hypot(tx, tz)
                            val maxR = ARENA_RADIUS - 1.1f
                            f.x = if (d > maxR) tx * (maxR / d) else tx
                            f.z = if (d > maxR) tz * (maxR / d) else tz
                            f.y = if (targetPhase == 2) 1.5f else 0.4f
                            f.yaw = atan2(foe.x - f.x, foe.z - f.z)
                            spawnGhost(f)
                            spawnShockwave(f.x, f.y + 0.8f, f.z, 2.8f, 0.08f, 0.96f, 1.0f)
                            spawnSlash(foe.x, foe.y + 1.0f, foe.z, Math.toDegrees(f.yaw.toDouble()).toFloat(), 0f, (targetPhase - 1) * 48f, 3.2f, 0.10f, 0.96f, 1.0f)
                            tryHit(f, foe, range = 3.6f, baseDamage = if (targetPhase >= 3) 14f else 9.0f, knockback = if (targetPhase >= 3) 14.5f else 2.2f, isSpecial = targetPhase >= 3, allowMultiHit = true)
                        }
                    }
                    UltimateType.RASEN_CYCLONE -> {
                        // Spinning chakra cyclone multi-hit finisher!
                        val targetPhase = (elapsed / 0.18f).toInt()
                        if (targetPhase > f.ultimatePhase && f.ultimatePhase < 3) {
                            f.ultimatePhase = targetPhase
                            spawnShockwave(f.x, f.y + 0.8f, f.z, 3.4f, 0.76f, 0.36f, 1.0f)
                            spawnSparks(f.x, f.y + 0.85f, f.z, 12, 0.18f, 0.96f, 1.0f)
                            if (targetPhase >= 3) spawnDecal(f.x, f.z, 1.85f, isSolar = false)
                            tryHit(f, foe, range = 3.2f, baseDamage = if (targetPhase >= 3) 15f else 8.0f, knockback = if (targetPhase >= 3) 15.0f else 1.8f, isSpecial = targetPhase >= 3, allowMultiHit = true)
                        }
                    }
                }
            } else if (f.action == FighterAction.METEOR_DIVE && !f.hitApplied && f.actionTimer < 0.44f && f.y <= 0.30f) {
                f.hitApplied = true
                sound.playMeteorSlam()
                onHaptic(HapticEvent.HEAVY)
                cameraShake = (cameraShake + 0.95f).coerceAtMost(1.3f)
                spawnSmokePuff(f.x, 0.16f, f.z, 12, 1.38f, 1.0f, 0.78f, 0.44f)
                spawnShockwave(f.x, 0.16f, f.z, 4.8f, 1.0f, 0.52f, 0.10f)
                spawnShockwave(f.x, 0.22f, f.z, 3.1f, 1.0f, 0.94f, 0.35f)
                spawnSparks(f.x, 0.35f, f.z, 18, 1.0f, 0.68f, 0.14f)
                spawnDecal(f.x, f.z, 1.95f, isSolar = false)
                tryHit(f, foe, range = 3.55f, baseDamage = 18.5f, knockback = 11.0f, isSpecial = true)
            }

            // Mid-air steering during jump/dive so parkour feels silky & controllable
            if (f.action == FighterAction.JUMP && moveLen > 0.1f) {
                val airSpeed = f.breed.moveSpeed * 1.1f
                f.vx += (cmd.moveX / moveLen.coerceAtLeast(1f) * airSpeed - f.vx) * (dt * 6.5f).coerceAtMost(1f)
                f.vz += (cmd.moveZ / moveLen.coerceAtLeast(1f) * airSpeed - f.vz) * (dt * 6.5f).coerceAtMost(1f)
            }

            if (f.action == FighterAction.KUNG_FU_KICK || f.action == FighterAction.DASH || f.action == FighterAction.METEOR_DIVE) {
                f.wingFlap += dt * 26f
                if (ghostAccum >= 0.045f) {
                    spawnGhost(f)
                    if (f.action == FighterAction.METEOR_DIVE) {
                        spawnSparks(f.x, f.y + 0.6f, f.z, 2, 1.0f, 0.58f, 0.12f)
                    } else if (f.action == FighterAction.KUNG_FU_KICK) {
                        spawnSparks(f.x, f.y + 0.7f, f.z, 2, 0.18f, 0.96f, 1.0f)
                    }
                }
            }

            if (f.actionTimer <= 0f) {
                f.action = if (f.y > 0.08f) FighterAction.JUMP else FighterAction.IDLE
            }
        }

        if (f.action == FighterAction.MOVE && dustAccum >= 0.14f && f.y <= 0.05f) {
            spawnDustPuff(f.x, 0.08f, f.z, 1, 0.44f)
        }
        if (ghostAccum >= 0.045f) ghostAccum = 0f
        if (dustAccum >= 0.14f) dustAccum = 0f

        // Smooth friction tuned for agile momentum
        if (f.action == FighterAction.PECK || f.action == FighterAction.HITSTUN) {
            f.vx *= (1f - (dt * 5.0f).coerceAtMost(0.85f))
            f.vz *= (1f - (dt * 5.0f).coerceAtMost(0.85f))
        } else if (f.action == FighterAction.DASH) {
            f.vx *= (1f - (dt * 3.2f).coerceAtMost(0.65f))
            f.vz *= (1f - (dt * 3.2f).coerceAtMost(0.65f))
        } else if (f.action == FighterAction.KUNG_FU_KICK) {
            f.vx *= (1f - (dt * 2.1f).coerceAtMost(0.55f))
            f.vz *= (1f - (dt * 2.1f).coerceAtMost(0.55f))
        }

        updateFighterPhysicsOnly(f, dt)
    }

    private fun tryHit(
        attacker: FighterState,
        defender: FighterState,
        range: Float,
        baseDamage: Float,
        knockback: Float,
        isSpecial: Boolean,
        allowMultiHit: Boolean = false
    ) {
        val dx = defender.x - attacker.x
        val dz = defender.z - attacker.z
        val dist = hypot(dx, dz)
        if (dist > range || defender.invulnTimer > 0f || defender.action == FighterAction.KO) return

        if (!allowMultiHit) attacker.hitApplied = true
        // Substitution Jutsu Parry Counter! (Poof smoke + blink behind attacker!)
        if (defender.action == FighterAction.GUARD) {
            triggerSubstitution(defender, attacker)
            return
        }
        val pwrMul = if (attacker.powerBoostTimer > 0f) 1.35f else 1f
        val damage = baseDamage * attacker.breed.damageMultiplier * pwrMul
        if (mode == GameMode.PRACTICE_DOJO && attacker.isPlayerOne) {
            dojoLastDamage = damage.toInt()
            dojoHealTimer = 0f
        }
        if (mode == GameMode.ONLINE_PVP && attacker.isPlayerOne) {
            netEventSeq++
            pendingEvent = NetCombatEvent(
                type = if (isSpecial) "SPECIAL" else "HIT",
                damage = damage,
                seq = netEventSeq
            )
        }
        defender.hp = (defender.hp - damage).coerceAtLeast(if (mode == GameMode.PRACTICE_DOJO && !defender.isPlayerOne) 1f else 0f)
        defender.hitFlashTimer = 0.16f
        defender.action = FighterAction.HITSTUN
        defender.actionDuration = if (isSpecial) 0.48f else 0.24f
        defender.actionTimer = defender.actionDuration

        val nx = if (dist > 0.01f) dx / dist else 1f
        val nz = if (dist > 0.01f) dz / dist else 0f
        defender.vx = nx * knockback
        defender.vz = nz * knockback
        defender.vy = if (isSpecial) 5.5f else 2.2f

        // Build Hype Meter
        if (!isSpecial && !allowMultiHit) {
            attacker.hype = (attacker.hype + 19f * attacker.breed.hypeGainMultiplier).coerceAtMost(100f)
        }
        defender.hype = (defender.hype + 13f * defender.breed.hypeGainMultiplier).coerceAtMost(100f)

        attacker.comboCount++
        attacker.comboTimer = 2.4f

        val isCrit = isSpecial || attacker.powerBoostTimer > 0f || damage >= 14f
        spawnPopup(
            wx = defender.x + (Random.nextFloat() - 0.5f) * 0.65f,
            wy = defender.y + 1.9f,
            wz = defender.z,
            text = if (isCrit) "-${damage.toInt()}!" else "-${damage.toInt()}",
            colorHex = if (isSpecial) 0xFFFF2E93L else if (isCrit) 0xFFFFD700L else 0xFFFFFFFFL,
            isCrit = isCrit
        )

        // Juice: Feathers, Sparks, Dust, Dual Shockwave Rings, Slash, Shake, Flash, Callout, Audio, Haptics!
        val midX = (attacker.x + defender.x) * 0.5f
        val midZ = (attacker.z + defender.z) * 0.5f
        spawnFeatherBurst(defender.x, 1.15f + defender.y, defender.z, defender.breed, if (isSpecial) 30 else 14)
        spawnSparks(midX, 1.12f + defender.y * 0.5f, midZ, if (isSpecial) 22 else 11, 1.0f, if (isSpecial) 0.85f else 0.96f, if (isSpecial) 0.25f else 0.55f)
        spawnDustPuff(defender.x, 0.12f, defender.z, if (isSpecial) 7 else 3, if (isSpecial) 1.05f else 0.65f)
        spawnShockwave(
            midX, 1.0f + defender.y * 0.5f, midZ,
            maxRadius = if (isSpecial) 4.4f else 2.4f,
            r = 1.0f,
            g = if (isSpecial) 0.24f else 0.85f,
            b = if (isSpecial) 0.68f else 0.22f
        )
        spawnShockwave(
            midX, 1.04f + defender.y * 0.5f, midZ,
            maxRadius = if (isSpecial) 2.8f else 1.5f,
            r = 1.0f, g = 0.98f, b = 0.86f
        )
        if (isSpecial) {
            val yawDeg = Math.toDegrees(attacker.yaw.toDouble()).toFloat()
            spawnSlash(midX, 1.1f + defender.y * 0.5f, midZ, yawDeg, 0f, 18f, 3.8f, 1.0f, 0.90f, 0.20f)
            impactFlash = 0.65f
            speedLines = 1.0f
            calloutText = "SMASH!!"
            calloutColorHex = 0xFFFF2E93L
            calloutTimer = 0.80f
            onHaptic(HapticEvent.HEAVY)
        } else {
            impactFlash = 0.24f
            calloutText = if (attacker.comboCount >= 3) "COMBO!" else listOf("POW!", "BAM!", "WHAM!").random()
            calloutColorHex = 0xFFFFD700L
            calloutTimer = 0.45f
            onHaptic(HapticEvent.HIT)
        }
        if (!firstStrikeAwarded && mode != GameMode.PRACTICE_DOJO) {
            firstStrikeAwarded = true
            triggerAnnouncer("FIRST STRIKE!", 0xFF00E5FFL, big = false)
        } else if (attacker.comboCount == 5 && !unstoppableAwarded) {
            unstoppableAwarded = true
            triggerAnnouncer("UNSTOPPABLE!", 0xFFFF4D94L, big = true)
        }
        hitStopTimer = if (isSpecial) 0.10f else 0.042f
        cameraShake = (cameraShake + if (isSpecial) 0.92f else 0.36f).coerceAtMost(1.35f)
        crowdExcitement = (crowdExcitement + if (isSpecial) 0.85f else 0.36f).coerceAtMost(1.0f)
        sound.playPeckHit(heavy = isSpecial)
    }

    private fun triggerAnnouncer(text: String, colorHex: Long, big: Boolean = false) {
        announcerText = text
        announcerColorHex = colorHex
        announcerTimer = if (big) 1.55f else 1.25f
        sound.playAnnouncerStinger(big = big)
    }

    private fun triggerSubstitution(defender: FighterState, attacker: FighterState) {
        val oldX = defender.x
        val oldY = defender.y
        val oldZ = defender.z
        // Big Naruto-style substitution smoke puff at old spot!
        spawnSmokePuff(oldX, oldY + 0.85f, oldZ, 12, 1.35f, 0.95f, 0.98f, 1.0f)
        spawnShockwave(oldX, oldY + 0.85f, oldZ, 2.9f, 0.18f, 0.96f, 1.0f)
        spawnSparks(oldX, oldY + 0.9f, oldZ, 12, 0.28f, 0.98f, 1.0f)
        spawnPopup(oldX, oldY + 1.85f, oldZ, "SUB!", 0xFF00E5FFL, isCrit = true)

        // Blink behind the attacker inside the arena ring
        val behindX = attacker.x - sin(attacker.yaw) * 2.4f
        val behindZ = attacker.z - cos(attacker.yaw) * 2.4f
        val distFromCenter = hypot(behindX, behindZ)
        val maxDist = ARENA_RADIUS - 1.25f
        if (distFromCenter > maxDist) {
            defender.x = behindX * (maxDist / distFromCenter)
            defender.z = behindZ * (maxDist / distFromCenter)
        } else {
            defender.x = behindX
            defender.z = behindZ
        }
        defender.y = maxOf(defender.y, 0.45f)
        defender.vy = 3.6f
        defender.invulnTimer = 0.42f
        defender.chakraAuraTimer = 0.60f
        defender.action = FighterAction.IDLE
        defender.actionTimer = 0f
        defender.hype = (defender.hype + 28f * defender.breed.hypeGainMultiplier).coerceAtMost(100f)

        spawnSmokePuff(defender.x, defender.y + 0.7f, defender.z, 7, 1.0f, 0.86f, 0.96f, 1.0f)
        spawnShockwave(defender.x, defender.y + 0.7f, defender.z, 2.2f, 0.18f, 0.96f, 1.0f)
        sound.playShieldBlock()
        sound.playDashWhoosh()
        onHaptic(HapticEvent.PARRY)
        calloutText = "SUB!"
        calloutColorHex = 0xFF00E5FFL
        calloutTimer = 0.58f
        impactFlash = 0.22f
        speedLines = maxOf(speedLines, 0.42f)
    }

    private fun updateFighterPhysicsOnly(f: FighterState, dt: Float) {
        if (f.chakraAuraTimer > 0f) {
            f.chakraAuraTimer = (f.chakraAuraTimer - dt).coerceAtLeast(0f)
        }

        val wasAir = f.y > 0.08f
        f.x += f.vx * dt
        f.z += f.vz * dt
        f.vy -= 19.6f * dt
        f.y += f.vy * dt
        if (f.y <= 0f) {
            if (wasAir && f.action != FighterAction.KO) {
                // Juicy parkour landing squash + dust puff!
                f.landingSquash = 0.24f
                f.jumpsUsed = 0
                f.airDashUsed = false
                f.flipSpinSpeed = 0f
                f.flipPitch = 0f
                if (f.vy < -5.5f) {
                    spawnShockwave(f.x, 0.12f, f.z, 1.45f, 0.94f, 0.84f, 0.66f)
                    spawnDustPuff(f.x, 0.08f, f.z, 4, 0.72f)
                }
                if (f.action == FighterAction.JUMP) {
                    f.action = FighterAction.IDLE
                }
            }
            f.y = 0f
            f.vy = 0f
            f.wasAirborne = false
        } else {
            f.wasAirborne = true
        }

        // Smooth spring-damped Naruto-run lean, turn banking, somersault flip & landing squash
        val sinY = sin(f.yaw)
        val cosY = cos(f.yaw)
        val localFwd = f.vx * sinY + f.vz * cosY
        val localRight = f.vx * cosY - f.vz * sinY
        val horizSpeed = hypot(f.vx, f.vz)

        val targetLeanPitch = when (f.action) {
            FighterAction.DASH -> 42f
            FighterAction.JUMP -> (-f.vy * 1.6f).coerceIn(-18f, 18f) + (localFwd * 2.2f).coerceIn(-12f, 24f)
            FighterAction.KO -> 0f
            FighterAction.HITSTUN -> -18f
            else -> (localFwd * 4.4f).coerceIn(-16f, 32f)
        }
        val targetLeanRoll = when (f.action) {
            FighterAction.KO, FighterAction.HITSTUN -> 0f
            else -> (-localRight * 4.2f).coerceIn(-26f, 26f)
        }
        val targetNinjaBlend = when (f.action) {
            FighterAction.DASH -> 1.0f
            FighterAction.JUMP -> 0.82f
            FighterAction.METEOR_DIVE -> 0.95f
            FighterAction.KUNG_FU_KICK -> 0.90f
            FighterAction.MOVE -> (horizSpeed / 6.2f).coerceIn(0f, 1f)
            else -> 0f
        }
        val targetHeadLook = (-targetLeanRoll * 0.5f).coerceIn(-14f, 14f)

        val spring = (dt * 12.5f).coerceAtMost(1f)
        f.leanPitch += (targetLeanPitch - f.leanPitch) * spring
        f.leanRoll += (targetLeanRoll - f.leanRoll) * spring
        f.ninjaRunBlend += (targetNinjaBlend - f.ninjaRunBlend) * (dt * 10.5f).coerceAtMost(1f)
        f.headLookDeg += (targetHeadLook - f.headLookDeg) * spring

        // Elastic recovery of squash & stretch
        f.landingSquash += (0f - f.landingSquash) * (dt * 13.5f).coerceAtMost(1f)

        // Mid-air somersault flip rotation
        if (f.flipSpinSpeed > 1f) {
            f.flipPitch += f.flipSpinSpeed * dt
            if (f.flipPitch >= 360f && f.action != FighterAction.KUNG_FU_KICK && f.action != FighterAction.METEOR_DIVE) {
                f.flipPitch = 0f
                f.flipSpinSpeed = 0f
            } else {
                f.flipPitch %= 360f
            }
        } else if (f.flipPitch != 0f) {
            f.flipPitch *= (1f - (dt * 14f).coerceAtMost(1f))
        }

        // Keep inside octagonal ring with springy elastic rope bounce physics!
        val dist = hypot(f.x, f.z)
        val maxDist = ARENA_RADIUS - FIGHTER_RADIUS * 0.6f
        if (dist > maxDist) {
            val nx = f.x / dist
            val nz = f.z / dist
            f.x = nx * maxDist
            f.z = nz * maxDist
            val speed = hypot(f.vx, f.vz)
            val outwardSpeed = f.vx * nx + f.vz * nz
            if (phase == MatchPhase.FIGHTING && (outwardSpeed > 3.5f || (f.action == FighterAction.HITSTUN && speed > 2.2f))) {
                var ang = atan2(f.z, f.x)
                if (ang < 0f) ang += (2.0 * PI).toFloat()
                val seg = ((ang / (2.0 * PI).toFloat()) * 8f).toInt().coerceIn(0, 7)
                ropeFlex[seg] = 1.0f
                val bounceSpd = maxOf(speed * 0.82f, 7.6f)
                f.vx = -nx * bounceSpd + (-nz * (f.vx * -nz + f.vz * nx) * 0.25f)
                f.vz = -nz * bounceSpd + (nx * (f.vx * -nz + f.vz * nx) * 0.25f)
                f.vy = maxOf(f.vy, 4.0f)
                f.landingSquash = 0.22f
                spawnSparks(f.x, f.y + 0.9f, f.z, 10, 1.0f, 0.86f, 0.28f)
                spawnDustPuff(f.x, 0.14f, f.z, 5, 0.8f)
                spawnPopup(f.x, f.y + 1.85f, f.z, "BOUNCE!", 0xFFFFD700L, isCrit = true)
                cameraShake = (cameraShake + 0.34f).coerceAtMost(1.2f)
                crowdExcitement = (crowdExcitement + 0.18f).coerceAtMost(1f)
                sound.playRopeBounce()
                onHaptic(HapticEvent.HIT)
            } else {
                f.vx *= -0.25f
                f.vz *= -0.25f
            }
        }
        if (f.action == FighterAction.KO) {
            f.vx *= (1f - (dt * 3f).coerceAtMost(0.8f))
            f.vz *= (1f - (dt * 3f).coerceAtMost(0.8f))
        }
    }

    private fun resolveBodySeparation() {
        val dx = p2.x - p1.x
        val dz = p2.z - p1.z
        val dist = hypot(dx, dz)
        val minDist = FIGHTER_RADIUS * 1.42f
        if (dist < minDist) {
            val nx = if (dist > 0.001f) dx / dist else 1f
            val nz = if (dist > 0.001f) dz / dist else 0f
            val overlap = (minDist - dist) * 0.5f
            p1.x -= nx * overlap
            p1.z -= nz * overlap
            p2.x += nx * overlap
            p2.z += nz * overlap
        }
    }

    private fun faceEachOther() {
        if (p1.action != FighterAction.KO) {
            p1.yaw = atan2(p2.x - p1.x, p2.z - p1.z)
        }
        if (p2.action != FighterAction.KO) {
            p2.yaw = atan2(p1.x - p2.x, p1.z - p2.z)
        }
    }

    private fun triggerRoundKo() {
        phase = MatchPhase.ROUND_KO
        phaseTimer = 2.65f
        slowMoScale = 0.28f
        cameraShake = 1.15f
        crowdExcitement = 1.0f

        val p1Won = p2.hp <= 0f && p1.hp > p2.hp
        val loser = if (p1Won) p2 else p1
        val winner = if (p1Won) p1 else p2
        winner.roundsWon++
        winner.action = FighterAction.TAUNT
        winner.vy = 5.8f
        loser.action = FighterAction.KO
        loser.actionTimer = 99f
        spawnFeatherBurst(loser.x, 1.2f, loser.z, loser.breed, 44)
        spawnSparks(loser.x, 1.25f, loser.z, 34, 1.0f, 0.88f, 0.22f)
        spawnDustPuff(loser.x, 0.14f, loser.z, 12, 1.35f)
        spawnShockwave(loser.x, 0.8f, loser.z, 5.4f, 1.0f, 0.2f, 0.35f)
        spawnShockwave(loser.x, 0.85f, loser.z, 3.6f, 1.0f, 0.96f, 0.7f)
        spawnDecal(loser.x, loser.z, 2.2f, isSolar = false)
        impactFlash = 0.85f
        speedLines = 1.0f
        bannerText = "K.O.!"
        bannerSubtext = "${winner.breed.name.uppercase()} WINS ROUND $roundNumber!"
        if (winner.hp >= winner.maxHp * 0.99f) {
            triggerAnnouncer("PERFECT!", 0xFFFFD700L, big = true)
        }
        sound.playRoosterCrowKO()
        sound.playCrowdCheer()
        onHaptic(HapticEvent.KO)
    }

    private fun triggerTimeOver() {
        phase = MatchPhase.ROUND_KO
        phaseTimer = 2.3f
        slowMoScale = 0.6f
        crowdExcitement = 0.9f
        val p1Won = p1.hp >= p2.hp
        val winner = if (p1Won) p1 else p2
        winner.roundsWon++
        winner.action = FighterAction.TAUNT
        bannerText = "TIME UP!"
        bannerSubtext = "${winner.breed.name.uppercase()} TAKES THE ROUND"
        sound.playGong()
        sound.playCrowdCheer()
    }

    private fun finishMatch() {
        phase = MatchPhase.MATCH_OVER
        slowMoScale = 1f
        tauntFxTimer = 0f
        tauntCrowDone = false
        val p1Champion = p1.roundsWon >= 2
        val champ = if (p1Champion) p1 else p2
        champ.action = FighterAction.TAUNT
        champ.vy = 6.2f
        val isTourneyClear = mode == GameMode.TOURNAMENT && p1Champion && tournamentStage >= 4
        val isTourneyNext = mode == GameMode.TOURNAMENT && p1Champion && tournamentStage in 1..3
        tournamentAdvanceReady = isTourneyNext

        winnerLabel = if (p1Champion) {
            when (mode) {
                GameMode.TOURNAMENT -> if (isTourneyClear) "GRAND CHAMPION!" else "STAGE $tournamentStage CLEARED!"
                GameMode.LOCAL_PVP -> "P1 ${p1.breed.name.uppercase()} WINS!"
                GameMode.ONLINE_PVP -> "ONLINE VICTORY!"
                else -> "VICTORY!"
            }
        } else {
            when (mode) {
                GameMode.TOURNAMENT -> "ELIMINATED AT STAGE $tournamentStage"
                GameMode.LOCAL_PVP -> "P2 ${p2.breed.name.uppercase()} WINS!"
                GameMode.ONLINE_PVP -> "DEFEAT!"
                else -> "DEFEAT!"
            }
        }
        val coins = when {
            isTourneyClear -> 350
            isTourneyNext -> 70 + tournamentStage * 25
            mode == GameMode.TOURNAMENT -> 20
            mode == GameMode.ONLINE_PVP && p1Champion -> 160
            mode == GameMode.ONLINE_PVP -> 40
            mode == GameMode.LOCAL_PVP -> 25
            p1Champion -> difficulty.coinReward
            else -> 15
        }
        lastCoinsEarned = coins
        bannerText = winnerLabel
        bannerSubtext = "+$coins TROPHY COINS"
        if (isTourneyClear) {
            triggerAnnouncer("TOURNAMENT CHAMPION!", 0xFFFFD700L, big = true)
            sound.playLegendFanfare()
            onTournamentWon?.invoke()
        } else if (isTourneyNext) {
            triggerAnnouncer("NEXT CHALLENGER!", 0xFF22E58BL, big = true)
        } else if (p1Champion) {
            triggerAnnouncer("VICTORY!", 0xFFFFD700L, big = true)
        }
        if (mode == GameMode.ONLINE_PVP) {
            if (!onlineFinishedReported) {
                onlineFinishedReported = true
                onCoinsAwarded(coins, false)
                onOnlineMatchEnded?.invoke(p1Champion)
                onMatchFinished?.invoke(p1Champion, mode, p1.breed.id, p2.breed.id)
            }
        } else if (mode != GameMode.PRACTICE_DOJO) {
            onCoinsAwarded(coins, p1Champion && (mode == GameMode.AI_BOT || mode == GameMode.TOURNAMENT))
            if (mode == GameMode.AI_BOT || mode == GameMode.TOURNAMENT) {
                onMatchFinished?.invoke(p1Champion, mode, p1.breed.id, p2.breed.id)
            }
        }
        sound.playCoin()
        sound.playTauntBawk()
    }

    private fun updatePowerUps(dt: Float) {
        if (mode == GameMode.ONLINE_PVP) return // keep remote match pure/symmetric
        powerUpSpawnTimer -= dt
        if (powerUpSpawnTimer <= 0f && powerUps.size < 2) {
            powerUpSpawnTimer = if (mode == GameMode.PRACTICE_DOJO) 5.5f else 9.0f
            val angle = Random.nextFloat() * 2f * PI.toFloat()
            val rad = 2.0f + Random.nextFloat() * 4.4f
            val types = PowerUpType.entries
            val picked = types[Random.nextInt(types.size)]
            powerUps.add(
                ArenaPowerUp(
                    id = nextPowerUpId++,
                    type = picked,
                    x = cos(angle) * rad,
                    z = sin(angle) * rad,
                    life = 11f,
                    maxLife = 11f
                )
            )
            spawnShockwave(cos(angle) * rad, 0.25f, sin(angle) * rad, 1.8f, picked.rgb[0], picked.rgb[1], picked.rgb[2])
        }

        val iter = powerUps.iterator()
        while (iter.hasNext()) {
            val pu = iter.next()
            pu.life -= dt
            if (pu.life <= 0f) {
                iter.remove()
                continue
            }
            val collector = when {
                hypot(p1.x - pu.x, p1.z - pu.z) < 1.05f && p1.action != FighterAction.KO -> p1
                mode != GameMode.PRACTICE_DOJO && hypot(p2.x - pu.x, p2.z - pu.z) < 1.05f && p2.action != FighterAction.KO -> p2
                else -> null
            }
            if (collector != null) {
                when (pu.type) {
                    PowerUpType.HEAL -> collector.hp = (collector.hp + 24f).coerceAtMost(collector.maxHp)
                    PowerUpType.HYPE -> collector.hype = (collector.hype + 45f).coerceAtMost(100f)
                    PowerUpType.POWER -> collector.powerBoostTimer = 6.5f
                    PowerUpType.SPEED -> collector.speedBoostTimer = 6.5f
                }
                spawnShockwave(pu.x, 0.8f, pu.z, 2.6f, pu.type.rgb[0], pu.type.rgb[1], pu.type.rgb[2])
                spawnSparks(pu.x, 0.9f, pu.z, 16, pu.type.rgb[0], pu.type.rgb[1], pu.type.rgb[2])
                calloutText = pu.type.label
                calloutColorHex = when (pu.type) {
                    PowerUpType.HEAL -> 0xFF38EF7DL
                    PowerUpType.HYPE -> 0xFFFFD700L
                    PowerUpType.POWER -> 0xFFFF5247L
                    PowerUpType.SPEED -> 0xFF14E6FFL
                }
                calloutTimer = 0.65f
                sound.playCoin()
                iter.remove()
            }
        }
    }

    private fun spawnFeatherBurst(x: Float, y: Float, z: Float, breed: RoosterBreed, count: Int) {
        repeat(count) {
            if (feathers.size > 135) feathers.removeAt(0)
            val pick = Random.nextInt(4)
            val color = when (pick) {
                0 -> breed.primaryRgb
                1 -> breed.secondaryRgb
                2 -> breed.tailRgb
                else -> breed.accentRgb
            }
            val angle = Random.nextFloat() * 2f * PI.toFloat()
            val spd = 1.8f + Random.nextFloat() * 4.8f
            feathers.add(
                FeatherParticle(
                    x = x,
                    y = y,
                    z = z,
                    vx = cos(angle) * spd,
                    vy = 2.5f + Random.nextFloat() * 4.2f,
                    vz = sin(angle) * spd,
                    rotX = Random.nextFloat() * 6.28f,
                    rotY = Random.nextFloat() * 6.28f,
                    rotZ = Random.nextFloat() * 6.28f,
                    vRotX = (Random.nextFloat() - 0.5f) * 14f,
                    vRotY = (Random.nextFloat() - 0.5f) * 14f,
                    scale = 0.24f + Random.nextFloat() * 0.24f,
                    life = 0.9f + Random.nextFloat() * 0.65f,
                    maxLife = 1.55f,
                    r = color[0],
                    g = color[1],
                    b = color[2]
                )
            )
        }
    }

    private fun spawnShockwave(x: Float, y: Float, z: Float, maxRadius: Float, r: Float, g: Float, b: Float) {
        if (rings.size > 18) rings.removeAt(0)
        rings.add(
            ShockwaveRing(
                x = x,
                y = y,
                z = z,
                radius = 0.35f,
                maxRadius = maxRadius,
                life = 0.38f,
                maxLife = 0.38f,
                r = r,
                g = g,
                b = b
            )
        )
    }

    private fun spawnDecal(x: Float, z: Float, radius: Float, isSolar: Boolean) {
        if (decals.size >= 10) decals.removeAt(0)
        decals.add(
            GroundDecal(
                x = x,
                z = z,
                radius = radius,
                isSolar = isSolar,
                life = 9.0f,
                maxLife = 9.0f
            )
        )
    }

    private fun spawnSparks(x: Float, y: Float, z: Float, count: Int, r: Float, g: Float, b: Float) {
        repeat(count) {
            if (sparks.size > 90) sparks.removeAt(0)
            val a = Random.nextFloat() * 2f * PI.toFloat()
            val elev = (Random.nextFloat() - 0.15f) * 2.1f
            val spd = 5.2f + Random.nextFloat() * 8.4f
            sparks.add(
                SparkParticle(
                    x = x, y = y, z = z,
                    vx = cos(a) * spd,
                    vy = 1.8f + elev * 4.5f,
                    vz = sin(a) * spd,
                    scale = 0.28f + Random.nextFloat() * 0.34f,
                    life = 0.22f + Random.nextFloat() * 0.22f,
                    maxLife = 0.44f,
                    r = r, g = g, b = b
                )
            )
        }
    }

    private fun spawnDustPuff(x: Float, y: Float, z: Float, count: Int, scaleMul: Float) {
        spawnSmokePuff(x, y, z, count, scaleMul, 0.94f, 0.80f, 0.58f)
    }

    private fun spawnSmokePuff(x: Float, y: Float, z: Float, count: Int, scaleMul: Float, r: Float, g: Float, b: Float) {
        repeat(count) {
            if (dust.size > 54) dust.removeAt(0)
            val a = Random.nextFloat() * 2f * PI.toFloat()
            val spd = 0.8f + Random.nextFloat() * 2.6f
            dust.add(
                DustParticle(
                    x = x + cos(a) * 0.28f,
                    y = y + 0.08f,
                    z = z + sin(a) * 0.28f,
                    vx = cos(a) * spd,
                    vy = 0.7f + Random.nextFloat() * 1.5f,
                    vz = sin(a) * spd,
                    scale = 0.24f * scaleMul,
                    maxScale = (0.82f + Random.nextFloat() * 0.48f) * scaleMul,
                    life = 0.38f + Random.nextFloat() * 0.28f,
                    maxLife = 0.66f,
                    r = r, g = g, b = b
                )
            )
        }
    }

    private fun spawnSlash(
        x: Float, y: Float, z: Float,
        yawDeg: Float, pitchDeg: Float, rollDeg: Float,
        maxScale: Float, r: Float, g: Float, b: Float
    ) {
        if (slashes.size > 14) slashes.removeAt(0)
        slashes.add(
            SlashEffect(
                x = x, y = y, z = z,
                yawDeg = yawDeg, pitchDeg = pitchDeg, rollDeg = rollDeg,
                scale = maxScale * 0.55f,
                maxScale = maxScale,
                life = 0.20f,
                maxLife = 0.20f,
                r = r, g = g, b = b
            )
        )
    }

    private fun spawnGhost(f: FighterState) {
        if (ghosts.size > 20) ghosts.removeAt(0)
        ghosts.add(
            AfterimageGhost(
                x = f.x, y = f.y, z = f.z,
                yaw = f.yaw,
                pitchDeg = f.leanPitch + f.flipPitch,
                rollDeg = f.leanRoll,
                wingSweepDeg = f.ninjaRunBlend * 52f,
                r = f.breed.accentRgb[0], g = f.breed.accentRgb[1], b = f.breed.accentRgb[2],
                life = 0.26f, maxLife = 0.26f
            )
        )
    }

    private fun updateProjectiles(dt: Float) {
        val iter = projectiles.iterator()
        while (iter.hasNext()) {
            val proj = iter.next()
            proj.life -= dt
            if (proj.life <= 0f) {
                iter.remove()
                continue
            }
            proj.x += proj.vx * dt
            proj.z += proj.vz * dt
            proj.rotY += dt * 20f
            // Chakra spark trail behind spinning shuriken!
            if (Random.nextFloat() < 0.65f) {
                spawnSparks(proj.x, proj.y, proj.z, 1, proj.r, proj.g, proj.b)
            }
            if (hypot(proj.x, proj.z) > ARENA_RADIUS + 0.5f) {
                spawnSparks(proj.x, proj.y, proj.z, 6, proj.r, proj.g, proj.b)
                iter.remove()
                continue
            }
            val target = if (proj.ownerIsP1) p2 else p1
            val owner = if (proj.ownerIsP1) p1 else p2
            if (hypot(proj.x - target.x, proj.z - target.z) < FIGHTER_RADIUS + 0.40f &&
                kotlin.math.abs(proj.y - (target.y + 0.9f)) < 1.15f &&
                target.invulnTimer <= 0f && target.action != FighterAction.KO
            ) {
                if (target.action == FighterAction.GUARD) {
                    triggerSubstitution(target, owner)
                } else {
                    target.hp = (target.hp - proj.damage).coerceAtLeast(0f)
                    target.hitFlashTimer = 0.14f
                    owner.hype = (owner.hype + 14f * owner.breed.hypeGainMultiplier).coerceAtMost(100f)
                    target.hype = (target.hype + 8f).coerceAtMost(100f)
                    owner.comboCount++
                    owner.comboTimer = 2.4f
                    spawnPopup(target.x, target.y + 1.85f, target.z, "-${proj.damage.toInt()}", 0xFF00E5FFL, isCrit = false)
                    spawnFeatherBurst(target.x, 1.1f + target.y, target.z, target.breed, 10)
                    spawnSparks(proj.x, proj.y, proj.z, 12, proj.r, proj.g, proj.b)
                    spawnShockwave(proj.x, proj.y, proj.z, 1.9f, proj.r, proj.g, proj.b)
                    sound.playPeckHit(heavy = false)
                    onHaptic(HapticEvent.HIT)
                    cameraShake = (cameraShake + 0.24f).coerceAtMost(1.2f)
                }
                iter.remove()
            }
        }
    }

    private fun RoosterBreed.uiColorRgb(channel: Int): Float = when (channel) {
        0 -> primaryRgb[0]
        1 -> primaryRgb[1]
        else -> primaryRgb[2]
    }

    private fun updateParticles(dt: Float) {
        val fIter = feathers.iterator()
        while (fIter.hasNext()) {
            val f = fIter.next()
            f.life -= dt
            if (f.life <= 0f) {
                fIter.remove()
                continue
            }
            f.vy -= 7.2f * dt
            f.vx *= (1f - dt * 2.1f).coerceAtLeast(0.4f)
            f.vz *= (1f - dt * 2.1f).coerceAtLeast(0.4f)
            f.x += f.vx * dt
            f.y += f.vy * dt
            f.z += f.vz * dt
            if (f.y < 0.08f) {
                f.y = 0.08f
                f.vy = 0f
                f.vx *= 0.6f
                f.vz *= 0.6f
            }
            f.rotX += f.vRotX * dt
            f.rotY += f.vRotY * dt
        }

        val rIter = rings.iterator()
        while (rIter.hasNext()) {
            val r = rIter.next()
            r.life -= dt
            if (r.life <= 0f) {
                rIter.remove()
                continue
            }
            val progress = 1f - (r.life / r.maxLife)
            r.radius = 0.35f + (r.maxRadius - 0.35f) * (1f - (1f - progress) * (1f - progress))
        }

        val sIter = sparks.iterator()
        while (sIter.hasNext()) {
            val s = sIter.next()
            s.life -= dt
            if (s.life <= 0f) {
                sIter.remove()
                continue
            }
            s.vy -= 14.0f * dt
            s.x += s.vx * dt
            s.y += s.vy * dt
            s.z += s.vz * dt
        }

        val dIter = dust.iterator()
        while (dIter.hasNext()) {
            val d = dIter.next()
            d.life -= dt
            if (d.life <= 0f) {
                dIter.remove()
                continue
            }
            val u = 1f - (d.life / d.maxLife)
            d.scale = d.maxScale * (0.4f + u * 0.85f)
            d.vx *= (1f - dt * 3.0f).coerceAtLeast(0.5f)
            d.vz *= (1f - dt * 3.0f).coerceAtLeast(0.5f)
            d.x += d.vx * dt
            d.y += d.vy * dt
            d.z += d.vz * dt
        }

        val slIter = slashes.iterator()
        while (slIter.hasNext()) {
            val sl = slIter.next()
            sl.life -= dt
            if (sl.life <= 0f) {
                slIter.remove()
                continue
            }
            val u = 1f - (sl.life / sl.maxLife)
            sl.scale = sl.maxScale * (0.55f + u * 0.55f)
        }

        val gIter = ghosts.iterator()
        while (gIter.hasNext()) {
            val g = gIter.next()
            g.life -= dt
            if (g.life <= 0f) gIter.remove()
        }

        val decIter = decals.iterator()
        while (decIter.hasNext()) {
            val dec = decIter.next()
            dec.life -= dt
            if (dec.life <= 0f) decIter.remove()
        }

        val pIter = popups.listIterator()
        while (pIter.hasNext()) {
            val p = pIter.next()
            val nextAge = p.age + dt
            if (nextAge >= p.maxAge) {
                pIter.remove()
            } else {
                val nextWy = p.worldY + dt * 1.45f
                val (sx, sy) = projectToScreen(p.worldX, nextWy, p.worldZ)
                pIter.set(p.copy(worldY = nextWy, screenX = sx, screenY = sy, age = nextAge))
            }
        }
    }

    private fun spawnPopup(wx: Float, wy: Float, wz: Float, text: String, colorHex: Long, isCrit: Boolean) {
        if (popups.size >= 16) popups.removeAt(0)
        val (sx, sy) = projectToScreen(wx, wy, wz)
        popups.add(
            FloatingDamagePopup(
                id = nextPopupId++,
                worldX = wx, worldY = wy, worldZ = wz,
                screenX = sx, screenY = sy,
                text = text,
                colorHex = colorHex,
                isCrit = isCrit,
                age = 0f,
                maxAge = if (isCrit) 0.92f else 0.72f
            )
        )
    }

    private fun projectToScreen(wx: Float, wy: Float, wz: Float): Pair<Float, Float> {
        if (!hasVpMatrix) return 0.5f to 0.4f
        val m = cachedVpMatrix
        val cx = m[0] * wx + m[4] * wy + m[8] * wz + m[12]
        val cy = m[1] * wx + m[5] * wy + m[9] * wz + m[13]
        val cw = (m[3] * wx + m[7] * wy + m[11] * wz + m[15]).coerceAtLeast(0.001f)
        val sx = ((cx / cw) * 0.5f + 0.5f).coerceIn(0.08f, 0.92f)
        val sy = (1f - ((cy / cw) * 0.5f + 0.5f)).coerceIn(0.14f, 0.80f)
        return sx to sy
    }

    private fun comboRank(combo: Int): String = when {
        combo >= 12 -> "SSS"
        combo >= 9 -> "SS"
        combo >= 7 -> "S"
        combo >= 5 -> "A"
        combo >= 4 -> "B"
        combo >= 3 -> "C"
        combo >= 2 -> "D"
        else -> ""
    }

    fun snapshot(): HudSnapshot = synchronized(lock) {
        HudSnapshot(
            phase = phase,
            mode = mode,
            difficulty = difficulty,
            arenaTheme = arenaTheme,
            roundNumber = roundNumber,
            roundTimer = roundTimeLeft.toInt().coerceAtLeast(0),
            bannerText = bannerText,
            bannerSubtext = bannerSubtext,
            winnerLabel = winnerLabel,
            lastCoinsEarned = lastCoinsEarned,
            p1Breed = p1.breed,
            p2Breed = p2.breed,
            p1Star = p1.starLevel,
            p2Star = p2.starLevel,
            p1Element = p1.element,
            p2Element = p2.element,
            p1Hp = p1.hp,
            p1MaxHp = p1.maxHp,
            p1Hype = p1.hype,
            p1Rounds = p1.roundsWon,
            p1Combo = p1.comboCount,
            p1PowerBoost = p1.powerBoostTimer > 0f,
            p1SpeedBoost = p1.speedBoostTimer > 0f,
            p2Hp = p2.hp,
            p2MaxHp = p2.maxHp,
            p2Hype = p2.hype,
            p2Rounds = p2.roundsWon,
            p2Combo = p2.comboCount,
            p2PowerBoost = p2.powerBoostTimer > 0f,
            p2SpeedBoost = p2.speedBoostTimer > 0f,
            p1KickReady = p1.hype >= 100f,
            p2KickReady = p2.hype >= 100f,
            p1DashReadyRatio = (1f - (p1.dashCooldown / p1.breed.dodgeCooldown)).coerceIn(0f, 1f),
            p1GuardReadyRatio = (1f - (p1.guardCooldown / 2.1f)).coerceIn(0f, 1f),
            p1ShurikenReadyRatio = (1f - (p1.shurikenCooldown / 1.65f)).coerceIn(0f, 1f),
            p1DiveReadyRatio = (1f - (p1.diveCooldown / 2.9f)).coerceIn(0f, 1f),
            p1JumpsLeft = (2 - p1.jumpsUsed).coerceIn(0, 2),
            p1AirDashReady = !p1.airDashUsed && p1.dashCooldown <= 0f,
            p1Ultimate = UltimateType.forAccessory(p1.breed.accessory),
            p1ComboRank = comboRank(p1.comboCount),
            p2ComboRank = comboRank(p2.comboCount),
            popups = popups.toList(),
            isSlowMo = slowMoScale < 0.8f,
            impactFlash = impactFlash,
            speedLines = speedLines,
            calloutText = if (calloutTimer > 0f) calloutText else "",
            calloutAlpha = (calloutTimer / 0.45f).coerceIn(0f, 1f),
            calloutColor = androidx.compose.ui.graphics.Color(calloutColorHex),
            announcerText = if (announcerTimer > 0f) announcerText else "",
            announcerAlpha = (announcerTimer / 0.55f).coerceIn(0f, 1f),
            announcerColor = androidx.compose.ui.graphics.Color(announcerColorHex),
            introClashFlash = introClashFlash,
            tournamentStage = tournamentStage,
            tournamentTotalStages = 4,
            tournamentAdvanceReady = tournamentAdvanceReady,
            onlineRoomCode = onlineRoomCode,
            onlineOpponentName = onlineOpponentName,
            dojoLastDamage = dojoLastDamage,
            isPaused = paused
        )
    }

    fun renderSnapshot(): RenderSnapshot = synchronized(lock) {
        RenderSnapshot(
            p1 = p1.copy(),
            p2 = p2.copy(),
            feathers = feathers.map { it.copy() },
            rings = rings.map { it.copy() },
            sparks = sparks.map { it.copy() },
            dust = dust.map { it.copy() },
            slashes = slashes.map { it.copy() },
            ghosts = ghosts.map { it.copy() },
            projectiles = projectiles.map { it.copy() },
            powerUps = powerUps.map { it.copy() },
            decals = decals.map { it.copy() },
            ropeFlex = ropeFlex.copyOf(),
            arenaTheme = arenaTheme,
            globalTime = globalTime,
            cameraShake = cameraShake * cameraShakeScale.coerceIn(0f, 1.5f),
            cameraZoomBonus = cameraZoomBonus,
            crowdExcitement = crowdExcitement,
            phase = phase,
            graphicsQuality = graphicsQuality
        )
    }
}

data class RenderSnapshot(
    val p1: FighterState,
    val p2: FighterState,
    val feathers: List<FeatherParticle>,
    val rings: List<ShockwaveRing>,
    val sparks: List<SparkParticle>,
    val dust: List<DustParticle>,
    val slashes: List<SlashEffect>,
    val ghosts: List<AfterimageGhost>,
    val projectiles: List<Projectile>,
    val powerUps: List<ArenaPowerUp>,
    val decals: List<GroundDecal> = emptyList(),
    val ropeFlex: FloatArray = FloatArray(8),
    val arenaTheme: ArenaTheme,
    val globalTime: Float,
    val cameraShake: Float,
    val cameraZoomBonus: Float,
    val crowdExcitement: Float,
    val phase: MatchPhase,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH
)
