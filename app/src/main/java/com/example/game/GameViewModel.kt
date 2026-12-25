package com.example.game

import android.app.Application
import android.view.KeyEvent
import androidx.credentials.CredentialManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.cloud.PlayerRepository
import com.example.game.cloud.PvpRoomRepository
import com.example.game.cloud.signOutGoogle
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = GamePrefs(application)
    private val playerRepo = PlayerRepository(application)
    private val roomRepo = PvpRoomRepository(application)
    private val firebaseAuth: FirebaseAuth = Firebase.auth
    val sound = SoundSynthesizer()
    private val bgm = BattleMusicPlayer()
    private val haptics = HapticManager(application)

    private val _authState = MutableStateFlow(AuthState())
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _isLoadingProfile = MutableStateFlow(false)
    val isLoadingProfile: StateFlow<Boolean> = _isLoadingProfile.asStateFlow()

    private val _authMessage = MutableStateFlow("")
    val authMessage: StateFlow<String> = _authMessage.asStateFlow()

    private val _meta = MutableStateFlow(prefs.loadMeta())
    val meta: StateFlow<MetaState> = _meta.asStateFlow()

    private val _hud = MutableStateFlow(HudSnapshot())
    val hud: StateFlow<HudSnapshot> = _hud.asStateFlow()

    private val _selectedDifficulty = MutableStateFlow(AiDifficulty.PRO)
    val selectedDifficulty: StateFlow<AiDifficulty> = _selectedDifficulty.asStateFlow()

    private val _showCoopModal = MutableStateFlow(false)
    val showCoopModal: StateFlow<Boolean> = _showCoopModal.asStateFlow()

    private val _showOnlineModal = MutableStateFlow(false)
    val showOnlineModal: StateFlow<Boolean> = _showOnlineModal.asStateFlow()

    private val _showMarketModal = MutableStateFlow(false)
    val showMarketModal: StateFlow<Boolean> = _showMarketModal.asStateFlow()

    private val _showLeaderboardModal = MutableStateFlow(false)
    val showLeaderboardModal: StateFlow<Boolean> = _showLeaderboardModal.asStateFlow()

    private val _showFarmModal = MutableStateFlow(false)
    val showFarmModal: StateFlow<Boolean> = _showFarmModal.asStateFlow()

    private val _showSettingsModal = MutableStateFlow(false)
    val showSettingsModal: StateFlow<Boolean> = _showSettingsModal.asStateFlow()

    private val _editingControls = MutableStateFlow(false)
    val editingControls: StateFlow<Boolean> = _editingControls.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    private var tournamentRoster: List<RoosterBreed> = emptyList()
    private var tournamentStageIndex: Int = 0

    private val _leaderboardEntries = MutableStateFlow<List<LeaderboardEntryUi>>(emptyList())
    val leaderboardEntries: StateFlow<List<LeaderboardEntryUi>> = _leaderboardEntries.asStateFlow()

    private val _leaderboardLoading = MutableStateFlow(false)
    val leaderboardLoading: StateFlow<Boolean> = _leaderboardLoading.asStateFlow()

    private val _openRooms = MutableStateFlow<List<PvpRoomSummary>>(emptyList())
    val openRooms: StateFlow<List<PvpRoomSummary>> = _openRooms.asStateFlow()

    private val _activeRoom = MutableStateFlow<PvpRoomSummary?>(null)
    val activeRoom: StateFlow<PvpRoomSummary?> = _activeRoom.asStateFlow()

    private val _lastHatchResult = MutableStateFlow<HatchResult?>(null)
    val lastHatchResult: StateFlow<HatchResult?> = _lastHatchResult.asStateFlow()

    private val _marketMessage = MutableStateFlow("")
    val marketMessage: StateFlow<String> = _marketMessage.asStateFlow()

    private val _lobbyMessage = MutableStateFlow("")
    val lobbyMessage: StateFlow<String> = _lobbyMessage.asStateFlow()

    private val _farmMessage = MutableStateFlow("")
    val farmMessage: StateFlow<String> = _farmMessage.asStateFlow()

    private val _marketTab = MutableStateFlow(StoreTab.EGGS)
    val marketTab: StateFlow<StoreTab> = _marketTab.asStateFlow()

    private val _isMatchmaking = MutableStateFlow(false)
    val isMatchmaking: StateFlow<Boolean> = _isMatchmaking.asStateFlow()

    private val _matchmakingSeconds = MutableStateFlow(0)
    val matchmakingSeconds: StateFlow<Int> = _matchmakingSeconds.asStateFlow()

    private var openRoomsListener: ListenerRegistration? = null
    private var activeRoomListener: ListenerRegistration? = null
    private var netSyncJob: Job? = null
    private var matchmakingTimerJob: Job? = null
    private var isCurrentRoomHost = false

    private val authListener = FirebaseAuth.AuthStateListener { auth ->
        val user = auth.currentUser
        if (user != null) {
            _authState.value = AuthState(
                isSignedIn = true,
                isTestAccount = false,
                displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Arena Fighter",
                email = user.email.orEmpty(),
                uid = user.uid
            )
        } else if (!_authState.value.isTestAccount) {
            _authState.value = AuthState()
        }
    }

    val engine: GameEngine = GameEngine(
        sound = sound,
        onCoinsAwarded = { earned, isAiWin ->
            updateMetaAndSync { current ->
                current.copy(
                    coins = current.coins + earned,
                    totalWins = if (isAiWin) current.totalWins + 1 else current.totalWins
                )
            }
        },
        onHaptic = { ev -> haptics.play(ev) }
    )

    private val heldKeys = mutableSetOf<Int>()

    init {
        val m = _meta.value
        sound.muted = m.muted
        bgm.sfxMuted = m.muted
        bgm.bgmMuted = m.bgmMuted
        haptics.enabled = m.hapticsEnabled
        engine.graphicsQuality = GraphicsQuality.fromLevel(m.graphicsQuality)
        engine.cameraShakeScale = m.cameraShakeScale
        engine.onTournamentWon = {
            updateMetaAndSync { current ->
                current.copy(tournamentsWon = current.tournamentsWon + 1)
            }
        }
        engine.onMatchFinished = { won, mode, p1Id, p2Id ->
            updateMetaAndSync { current ->
                val nextStreak = if (won) current.currentStreak + 1 else 0
                val nextBest = maxOf(current.bestStreak, nextStreak)
                val entry = MatchHistoryEntry(won = won, mode = mode.name, p1BreedId = p1Id, p2BreedId = p2Id).encode()
                val nextHistory = (listOf(entry) + current.recentHistory).take(8)
                current.copy(
                    currentStreak = nextStreak,
                    bestStreak = nextBest,
                    totalMatches = current.totalMatches + 1,
                    recentHistory = nextHistory
                )
            }
        }
        bgm.start()
        engine.setArenaTheme(ArenaTheme.byId(m.selectedArenaId))
        engine.setSelectedBreeds(
            BreedCatalog.byId(m.selectedP1BreedId),
            BreedCatalog.byId(m.selectedP2BreedId),
            p1Star = m.starFor(m.selectedP1BreedId),
            p2Star = m.starFor(m.selectedP2BreedId),
            p1Element = m.elementFor(m.selectedP1BreedId),
            p2Element = m.elementFor(m.selectedP2BreedId)
        )
        engine.onOnlineMatchEnded = { didWin ->
            updateMetaAndSync { current ->
                current.copy(
                    onlineWins = if (didWin) current.onlineWins + 1 else current.onlineWins,
                    onlineLosses = if (!didWin) current.onlineLosses + 1 else current.onlineLosses
                )
            }
            val room = _activeRoom.value
            val myUid = _authState.value.uid
            if (room != null && myUid.isNotBlank() && didWin) {
                viewModelScope.launch { roomRepo.finishRoom(room.roomCode, myUid) }
            }
        }
        firebaseAuth.addAuthStateListener(authListener)
        firebaseAuth.currentUser?.let {
            onGoogleAuthSuccess()
        }
    }

    private fun updateMetaAndSync(transform: (MetaState) -> MetaState) {
        var snapshot: MetaState? = null
        _meta.update { current ->
            val updated = transform(current)
            prefs.saveMeta(updated)
            snapshot = updated
            updated
        }
        val state = _authState.value
        val toSync = snapshot
        if (toSync != null && state.isSignedIn && !state.isTestAccount && firebaseAuth.currentUser != null) {
            viewModelScope.launch {
                playerRepo.syncMeta(toSync, state.displayName)
            }
        }
    }

    fun onGoogleAuthSuccess() {
        val user = firebaseAuth.currentUser ?: return
        val displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Arena Fighter"
        _authState.value = AuthState(
            isSignedIn = true,
            isTestAccount = false,
            displayName = displayName,
            email = user.email.orEmpty(),
            uid = user.uid
        )
        _authMessage.value = ""
        _isLoadingProfile.value = true
        viewModelScope.launch {
            val result = playerRepo.loadOrCreateProfile(_meta.value)
            result.onSuccess { profile ->
                val validIds = profile.unlockedBreedIds
                    .filter { id -> BreedCatalog.ALL.any { it.id == id } }
                    .toSet()
                    .ifEmpty { setOf("pula") } + "pula"
                val mergedStars = profile.breedStars.entries
                    .filter { (id, _) -> BreedCatalog.ALL.any { it.id == id } }
                    .associate { (id, v) -> id to v.toInt().coerceIn(1, EggMarketCatalog.MAX_STAR) }
                    .toMutableMap()
                validIds.forEach { id -> if (id !in mergedStars) mergedStars[id] = 1 }

                val arena = ArenaTheme.byId(profile.selectedArenaId)
                val merged = _meta.value.copy(
                    coins = profile.coins.toInt().coerceAtLeast(0),
                    unlockedBreedIds = validIds,
                    breedStars = mergedStars,
                    selectedP1BreedId = if (profile.selectedP1BreedId in validIds) profile.selectedP1BreedId else "pula",
                    selectedP2BreedId = BreedCatalog.byId(profile.selectedP2BreedId).id,
                    selectedArenaId = arena.id,
                    totalWins = profile.totalWins.toInt().coerceAtLeast(0),
                    onlineWins = profile.onlineWins.toInt().coerceAtLeast(0),
                    onlineLosses = profile.onlineLosses.toInt().coerceAtLeast(0),
                    eggsHatched = profile.eggsHatched.toInt().coerceAtLeast(0),
                    eggPityCount = profile.eggPityCount.toInt().coerceIn(0, EggMarketCatalog.LEGEND_PITY),
                    playroomGameId = profile.playroomGameId,
                    roomCode = profile.roomCode
                )
                _meta.value = merged
                prefs.saveMeta(merged)
                engine.setArenaTheme(arena)
                engine.setSelectedBreeds(
                    BreedCatalog.byId(merged.selectedP1BreedId),
                    BreedCatalog.byId(merged.selectedP2BreedId),
                    p1Star = merged.starFor(merged.selectedP1BreedId),
                    p2Star = merged.starFor(merged.selectedP2BreedId),
                    p1Element = merged.elementFor(merged.selectedP1BreedId),
                    p2Element = merged.elementFor(merged.selectedP2BreedId)
                )
                playerRepo.publishLeaderboard(merged, displayName)
            }.onFailure { err ->
                _authMessage.value = err.localizedMessage ?: "Cloud sync unavailable; playing offline."
            }
            _isLoadingProfile.value = false
        }
    }

    fun signInAsTestUser() {
        sound.playClick()
        _authMessage.value = ""
        _authState.value = AuthState(
            isSignedIn = true,
            isTestAccount = true,
            displayName = "Test Fighter",
            email = "test@polysabong.local",
            uid = "local_test"
        )
        val local = prefs.loadMeta()
        _meta.value = local
        sound.muted = local.muted
        bgm.sfxMuted = local.muted
        bgm.bgmMuted = local.bgmMuted
        haptics.enabled = local.hapticsEnabled
        engine.graphicsQuality = GraphicsQuality.fromLevel(local.graphicsQuality)
        engine.cameraShakeScale = local.cameraShakeScale
        engine.setArenaTheme(ArenaTheme.byId(local.selectedArenaId))
        engine.setSelectedBreeds(
            BreedCatalog.byId(local.selectedP1BreedId),
            BreedCatalog.byId(local.selectedP2BreedId),
            p1Star = local.starFor(local.selectedP1BreedId),
            p2Star = local.starFor(local.selectedP2BreedId),
            p1Element = local.elementFor(local.selectedP1BreedId),
            p2Element = local.elementFor(local.selectedP2BreedId)
        )
    }

    fun setAuthMessage(message: String) {
        _authMessage.value = message
    }

    fun signOut(credentialManager: CredentialManager) {
        sound.playClick()
        leaveOnlineRoom()
        val wasTest = _authState.value.isTestAccount
        _showCoopModal.value = false
        _showOnlineModal.value = false
        _showMarketModal.value = false
        _showLeaderboardModal.value = false
        _showFarmModal.value = false
        _showSettingsModal.value = false
        _isPaused.value = false
        engine.paused = false
        _lastHatchResult.value = null
        engine.returnToMenu()
        _hud.value = engine.snapshot()

        if (wasTest) {
            _authState.value = AuthState()
            _authMessage.value = ""
        } else {
            signOutGoogle(credentialManager, viewModelScope) {
                _authState.value = AuthState()
                _authMessage.value = ""
            }
        }
    }

    fun onHudTick(snapshot: HudSnapshot) {
        _hud.value = snapshot
        bgm.fighting = (snapshot.phase == MatchPhase.FIGHTING || snapshot.phase == MatchPhase.ROUND_INTRO)
    }

    fun selectDifficulty(difficulty: AiDifficulty) {
        sound.playClick()
        _selectedDifficulty.value = difficulty
    }

    fun selectArena(theme: ArenaTheme) {
        sound.playClick()
        engine.setArenaTheme(theme)
        updateMetaAndSync { it.copy(selectedArenaId = theme.id) }
    }

    fun startAiMatch() {
        sound.playClick()
        leaveOnlineRoom()
        val m = _meta.value
        val p1 = BreedCatalog.byId(m.selectedP1BreedId)
        val rivalPool = BreedCatalog.ALL.filter { it.id != p1.id }
        val p2 = rivalPool.random()
        closeAllModals()
        engine.setArenaTheme(ArenaTheme.byId(m.selectedArenaId))
        val rivalEl = if (Random.nextFloat() < 0.45f) RoosterElement.BLESSED.random() else RoosterElement.NONE
        engine.startMatch(
            GameMode.AI_BOT, _selectedDifficulty.value, p1, p2,
            p1Star = m.starFor(p1.id), p2Star = 1,
            p1Element = m.elementFor(p1.id), p2Element = rivalEl
        )
        _hud.value = engine.snapshot()
    }

    fun startTournament() {
        sound.playClick()
        leaveOnlineRoom()
        val m = _meta.value
        val p1 = BreedCatalog.byId(m.selectedP1BreedId)
        val stage1Pool = BreedCatalog.ALL.filter { it.rarity == BreedRarity.COMMON || it.rarity == BreedRarity.UNCOMMON }.filter { it.id != p1.id }
        val stage2Pool = BreedCatalog.ALL.filter { it.rarity == BreedRarity.RARE }.filter { it.id != p1.id }
        val stage3Pool = BreedCatalog.ALL.filter { it.rarity == BreedRarity.EPIC }.filter { it.id != p1.id }
        val bossPool = BreedCatalog.ALL.filter { it.rarity == BreedRarity.LEGEND }.filter { it.id != p1.id }
            .ifEmpty { listOf(BreedCatalog.BATHALA) }
        tournamentRoster = listOf(
            stage1Pool.randomOrNull() ?: BreedCatalog.BATO,
            stage2Pool.randomOrNull() ?: BreedCatalog.GINTO,
            stage3Pool.randomOrNull() ?: BreedCatalog.ANINO,
            bossPool.random()
        )
        tournamentStageIndex = 0
        launchTournamentStage(0)
    }

    fun advanceTournament() {
        sound.playClick()
        val next = tournamentStageIndex + 1
        if (next < tournamentRoster.size) {
            tournamentStageIndex = next
            launchTournamentStage(next)
        } else {
            returnToMenu()
        }
    }

    private fun launchTournamentStage(idx: Int) {
        val m = _meta.value
        val p1 = BreedCatalog.byId(m.selectedP1BreedId)
        val opp = tournamentRoster.getOrNull(idx) ?: BreedCatalog.BATHALA
        val stageNum = idx + 1
        val diff = when (stageNum) {
            1 -> AiDifficulty.EASY
            2, 3 -> AiDifficulty.PRO
            else -> AiDifficulty.CHAMPION
        }
        val arena = when (stageNum) {
            1 -> ArenaTheme.SUNSET
            2 -> ArenaTheme.BAMBOO
            3 -> ArenaTheme.CYBER
            else -> if (opp.id == "mayari") ArenaTheme.BAMBOO else ArenaTheme.CYBER
        }
        closeAllModals()
        engine.setArenaTheme(arena)
        val oppElement = when (stageNum) {
            4 -> when (opp.id) {
                "bathala" -> RoosterElement.SOLAR
                "mayari" -> RoosterElement.SHADOW
                "tala" -> RoosterElement.FIRE
                "bakunawa" -> RoosterElement.LIGHTNING
                else -> RoosterElement.SOLAR
            }
            3 -> RoosterElement.BLESSED.random()
            2 -> if (Random.nextFloat() < 0.6f) RoosterElement.BLESSED.random() else RoosterElement.NONE
            else -> RoosterElement.NONE
        }
        engine.startMatch(
            gameMode = GameMode.TOURNAMENT,
            aiDifficulty = diff,
            p1Breed = p1,
            p2Breed = opp,
            p1Star = m.starFor(p1.id),
            p2Star = if (stageNum == 4) 3 else stageNum,
            tournamentStageNum = stageNum,
            p1Element = m.elementFor(p1.id),
            p2Element = oppElement
        )
        _hud.value = engine.snapshot()
    }

    fun startLocalPvp() {
        sound.playClick()
        leaveOnlineRoom()
        val m = _meta.value
        val p1 = BreedCatalog.byId(m.selectedP1BreedId)
        val p2 = BreedCatalog.byId(m.selectedP2BreedId)
        closeAllModals()
        engine.setArenaTheme(ArenaTheme.byId(m.selectedArenaId))
        engine.startMatch(
            GameMode.LOCAL_PVP, _selectedDifficulty.value, p1, p2,
            p1Star = m.starFor(p1.id), p2Star = m.starFor(p2.id),
            p1Element = m.elementFor(p1.id), p2Element = m.elementFor(p2.id)
        )
        _hud.value = engine.snapshot()
    }

    fun startPracticeDojo() {
        sound.playClick()
        leaveOnlineRoom()
        val m = _meta.value
        val p1 = BreedCatalog.byId(m.selectedP1BreedId)
        val dummy = BreedCatalog.BATO
        closeAllModals()
        engine.setArenaTheme(ArenaTheme.BAMBOO)
        engine.startMatch(
            GameMode.PRACTICE_DOJO, AiDifficulty.EASY, p1, dummy,
            p1Star = m.starFor(p1.id), p2Star = 1,
            p1Element = m.elementFor(p1.id), p2Element = RoosterElement.NONE
        )
        _hud.value = engine.snapshot()
    }

    fun rematch() {
        sound.playClick()
        _isPaused.value = false
        engine.paused = false
        val snap = _hud.value
        if (snap.mode == GameMode.ONLINE_PVP) {
            returnToMenu()
            openOnlineModal(true)
            return
        }
        engine.startMatch(
            snap.mode, snap.difficulty,
            BreedCatalog.byId(snap.p1Breed.id), BreedCatalog.byId(snap.p2Breed.id),
            p1Star = snap.p1Star, p2Star = snap.p2Star,
            tournamentStageNum = snap.tournamentStage,
            p1Element = snap.p1Element, p2Element = snap.p2Element
        )
        _hud.value = engine.snapshot()
    }

    fun returnToMenu() {
        sound.playClick()
        _isPaused.value = false
        engine.paused = false
        leaveOnlineRoom()
        engine.setArenaTheme(ArenaTheme.byId(_meta.value.selectedArenaId))
        engine.returnToMenu()
        _hud.value = engine.snapshot()
    }

    fun toggleMute() {
        _meta.update { current ->
            val updated = current.copy(muted = !current.muted)
            sound.muted = updated.muted
            bgm.sfxMuted = updated.muted
            prefs.saveMeta(updated)
            updated
        }
        if (!sound.muted) sound.playClick()
    }

    fun toggleBgmMute() {
        _meta.update { current ->
            val updated = current.copy(bgmMuted = !current.bgmMuted)
            bgm.bgmMuted = updated.bgmMuted
            prefs.saveMeta(updated)
            updated
        }
        sound.playClick()
    }

    fun toggleTouchControls() {
        sound.playClick()
        _meta.update { current ->
            val updated = current.copy(showTouchControls = !current.showTouchControls)
            prefs.saveMeta(updated)
            updated
        }
        if (!_meta.value.showTouchControls) {
            _editingControls.value = false
        }
    }

    fun toggleHaptics() {
        _meta.update { current ->
            val updated = current.copy(hapticsEnabled = !current.hapticsEnabled)
            haptics.enabled = updated.hapticsEnabled
            prefs.saveMeta(updated)
            updated
        }
        if (_meta.value.hapticsEnabled) haptics.play(HapticEvent.LIGHT)
        sound.playClick()
    }

    fun setEditingControls(editing: Boolean) {
        sound.playClick()
        _editingControls.value = editing
        if (editing && !_meta.value.showTouchControls) {
            _meta.update { current ->
                val updated = current.copy(showTouchControls = true)
                prefs.saveMeta(updated)
                updated
            }
        }
    }

    fun updateJoystickOffset(x: Float, y: Float) {
        _meta.update { current ->
            val updated = current.copy(
                joyOffsetX = x.coerceIn(-60f, 260f),
                joyOffsetY = y.coerceIn(-220f, 60f)
            )
            prefs.saveMeta(updated)
            updated
        }
    }

    fun updateSkillsOffset(x: Float, y: Float) {
        _meta.update { current ->
            val updated = current.copy(
                skillsOffsetX = x.coerceIn(-260f, 60f),
                skillsOffsetY = y.coerceIn(-220f, 60f)
            )
            prefs.saveMeta(updated)
            updated
        }
    }

    fun updateControlsScale(scale: Float) {
        _meta.update { current ->
            val updated = current.copy(controlsScale = scale.coerceIn(0.75f, 1.30f))
            prefs.saveMeta(updated)
            updated
        }
    }

    fun resetControlsLayout() {
        sound.playClick()
        haptics.play(HapticEvent.LIGHT)
        _meta.update { current ->
            val updated = current.copy(
                controlsScale = 1.0f,
                joyOffsetX = 0f,
                joyOffsetY = 0f,
                skillsOffsetX = 0f,
                skillsOffsetY = 0f
            )
            prefs.saveMeta(updated)
            updated
        }
    }

    private fun closeAllModals(clearPause: Boolean = true) {
        _showCoopModal.value = false
        _showOnlineModal.value = false
        _showMarketModal.value = false
        _showLeaderboardModal.value = false
        _showFarmModal.value = false
        _showSettingsModal.value = false
        if (clearPause) {
            _isPaused.value = false
            engine.paused = false
        }
    }

    fun setPaused(paused: Boolean) {
        sound.playClick()
        _isPaused.value = paused
        engine.paused = paused
    }

    fun openSettingsModal(open: Boolean) {
        sound.playClick()
        if (open) closeAllModals(clearPause = false)
        _showSettingsModal.value = open
    }

    fun setGraphicsQuality(quality: GraphicsQuality) {
        sound.playClick()
        engine.graphicsQuality = quality
        _meta.update { current ->
            val updated = current.copy(graphicsQuality = quality.level)
            prefs.saveMeta(updated)
            updated
        }
    }

    fun setCameraShakeScale(scale: Float) {
        val clamped = scale.coerceIn(0f, 1.5f)
        engine.cameraShakeScale = clamped
        _meta.update { current ->
            val updated = current.copy(cameraShakeScale = clamped)
            prefs.saveMeta(updated)
            updated
        }
    }

    fun openFarmModal(open: Boolean) {
        sound.playClick()
        _farmMessage.value = ""
        if (open) closeAllModals()
        _showFarmModal.value = open
    }

    fun petFarmBreed(breed: RoosterBreed): Boolean {
        val current = _meta.value
        if (current.feedBags <= 0) {
            sound.playClick()
            _farmMessage.value = "No feed left! Buy feed in the Store."
            return false
        }
        updateMetaAndSync { state ->
            state.copy(feedBags = (state.feedBags - 1).coerceAtLeast(0))
        }
        sound.playCoin()
        haptics.play(HapticEvent.LIGHT)
        _farmMessage.value = "Fed ${breed.name.uppercase()}! (${_meta.value.feedBags} feed left)"
        return true
    }

    fun scatterFarmFeed(): Boolean {
        val current = _meta.value
        if (current.feedBags <= 0) {
            sound.playClick()
            _farmMessage.value = "No feed left! Buy feed in the Store."
            return false
        }
        updateMetaAndSync { state ->
            state.copy(feedBags = (state.feedBags - 1).coerceAtLeast(0))
        }
        sound.playCoin()
        haptics.play(HapticEvent.LIGHT)
        _farmMessage.value = "Scattered corn for the flock! (${_meta.value.feedBags} feed left)"
        return true
    }

    fun blessFarmBreed(breed: RoosterBreed) {
        val cost = 50
        val current = _meta.value
        if (current.coins < cost) {
            _farmMessage.value = "Need ${cost - current.coins} more Trophy Coins to bless!"
            return
        }
        val oldEl = current.elementFor(breed.id)
        var rolled = RoosterElement.rollShrine(Random.nextFloat() * 100f)
        if (rolled == oldEl) {
            rolled = RoosterElement.rollShrine(Random.nextFloat() * 100f)
        }
        updateMetaAndSync { state ->
            val nextEls = state.breedElements.toMutableMap()
            nextEls[breed.id] = rolled.id
            state.copy(
                coins = (state.coins - cost).coerceAtLeast(0),
                breedElements = nextEls
            )
        }
        val updated = _meta.value
        engine.setSelectedBreeds(
            BreedCatalog.byId(updated.selectedP1BreedId),
            BreedCatalog.byId(updated.selectedP2BreedId),
            p1Star = updated.starFor(updated.selectedP1BreedId),
            p2Star = updated.starFor(updated.selectedP2BreedId),
            p1Element = updated.elementFor(updated.selectedP1BreedId),
            p2Element = updated.elementFor(updated.selectedP2BreedId)
        )
        _farmMessage.value = "${breed.name.uppercase()} received ${rolled.blessingTitle}!"
        haptics.play(HapticEvent.HEAVY)
        if (rolled == RoosterElement.SOLAR || rolled.tierWeight >= 3) {
            sound.playLegendFanfare()
        } else {
            sound.playCoin()
        }
    }

    fun openCoopModal(open: Boolean) {
        sound.playClick()
        if (open) closeAllModals()
        _showCoopModal.value = open
    }

    fun openMarketModal(open: Boolean, initialTab: StoreTab = StoreTab.EGGS) {
        sound.playClick()
        _marketMessage.value = ""
        if (open) {
            _marketTab.value = initialTab
            closeAllModals()
        }
        _showMarketModal.value = open
    }

    fun selectMarketTab(tab: StoreTab) {
        sound.playClick()
        _marketMessage.value = ""
        _marketTab.value = tab
    }

    fun buyFeedPack(pack: FeedPack) {
        val current = _meta.value
        if (current.coins < pack.cost) {
            sound.playClick()
            _marketMessage.value = "Need ${pack.cost - current.coins} more coins to buy ${pack.name}."
            return
        }
        updateMetaAndSync { state ->
            state.copy(
                coins = (state.coins - pack.cost).coerceAtLeast(0),
                feedBags = (state.feedBags + pack.amount).coerceAtMost(999)
            )
        }
        sound.playCoin()
        haptics.play(HapticEvent.LIGHT)
        _marketMessage.value = "Bought +${pack.amount} ${pack.name}! Total feed: ${_meta.value.feedBags}"
    }

    fun openLeaderboardModal(open: Boolean) {
        sound.playClick()
        if (open) {
            closeAllModals()
            refreshLeaderboard()
        }
        _showLeaderboardModal.value = open
    }

    fun refreshLeaderboard() {
        val state = _authState.value
        if (!state.isSignedIn || state.isTestAccount || firebaseAuth.currentUser == null) {
            val m = _meta.value
            _leaderboardEntries.value = listOf(
                LeaderboardEntryUi(1, state.uid, "${state.displayName} (Local)", m.trophies(), m.onlineWins, m.totalWins, m.selectedP1BreedId)
            )
            return
        }
        _leaderboardLoading.value = true
        viewModelScope.launch {
            playerRepo.publishLeaderboard(_meta.value, state.displayName)
            playerRepo.fetchTopLeaderboard(25)
                .onSuccess { list -> _leaderboardEntries.value = list }
            _leaderboardLoading.value = false
        }
    }

    fun openOnlineModal(open: Boolean) {
        sound.playClick()
        _lobbyMessage.value = ""
        if (open) {
            closeAllModals()
            startListeningOpenRooms()
        } else {
            openRoomsListener?.remove()
            openRoomsListener = null
        }
        _showOnlineModal.value = open
    }

    private fun startListeningOpenRooms() {
        openRoomsListener?.remove()
        if (_authState.value.isTestAccount || firebaseAuth.currentUser == null) {
            _openRooms.value = emptyList()
            return
        }
        openRoomsListener = roomRepo.observeOpenRooms { rooms ->
            val myUid = _authState.value.uid
            _openRooms.value = rooms.filter { it.hostUid != myUid }
        }
    }

    fun startQuickMatch() {
        val state = _authState.value
        if (!state.isSignedIn || state.isTestAccount || firebaseAuth.currentUser == null) {
            _lobbyMessage.value = "Sign in with Google for real-time 1v1 matchmaking!"
            return
        }
        if (_isMatchmaking.value) return
        sound.playClick()
        _isMatchmaking.value = true
        _matchmakingSeconds.value = 0
        _lobbyMessage.value = "Searching for a real rival..."
        matchmakingTimerJob?.cancel()
        matchmakingTimerJob = viewModelScope.launch {
            while (isActive && _isMatchmaking.value) {
                delay(1000L)
                _matchmakingSeconds.update { it + 1 }
            }
        }
        val m = _meta.value
        viewModelScope.launch {
            roomRepo.findOrCreateMatch(state.displayName, m.selectedP1BreedId, m.selectedArenaId)
                .onSuccess { (room, isHost) ->
                    isCurrentRoomHost = isHost
                    _activeRoom.value = room
                    listenToActiveRoom(room.roomCode, isHost = isHost)
                    if (!isHost && room.status == "active") {
                        _lobbyMessage.value = "Match found vs ${room.hostName}!"
                        sound.playLegendFanfare()
                        haptics.play(HapticEvent.HEAVY)
                        launchOnlineBattle(room, isHost = false)
                    } else {
                        _lobbyMessage.value = "In queue! Waiting for another fighter to join..."
                    }
                }
                .onFailure { err ->
                    _isMatchmaking.value = false
                    matchmakingTimerJob?.cancel()
                    matchmakingTimerJob = null
                    _lobbyMessage.value = err.localizedMessage ?: "Matchmaking unavailable right now."
                }
        }
    }

    fun cancelMatchmaking() {
        sound.playClick()
        _lobbyMessage.value = "Matchmaking cancelled."
        leaveOnlineRoom()
    }

    fun createOnlineRoom() {
        val state = _authState.value
        if (!state.isSignedIn || state.isTestAccount || firebaseAuth.currentUser == null) {
            _lobbyMessage.value = "Sign in with Google to host private 1v1 rooms!"
            return
        }
        sound.playClick()
        _lobbyMessage.value = "Creating private room..."
        val m = _meta.value
        viewModelScope.launch {
            roomRepo.createRoom(state.displayName, m.selectedP1BreedId, m.selectedArenaId)
                .onSuccess { room ->
                    isCurrentRoomHost = true
                    _activeRoom.value = room
                    _lobbyMessage.value = "Room ${room.roomCode} ready! Share this code with a friend."
                    listenToActiveRoom(room.roomCode, isHost = true)
                }
                .onFailure { err ->
                    _lobbyMessage.value = err.localizedMessage ?: "Failed to create room."
                }
        }
    }

    fun joinOnlineRoom(code: String) {
        val state = _authState.value
        if (!state.isSignedIn || state.isTestAccount || firebaseAuth.currentUser == null) {
            _lobbyMessage.value = "Sign in with Google to join real-time 1v1 rooms!"
            return
        }
        sound.playClick()
        _lobbyMessage.value = "Joining room..."
        val m = _meta.value
        viewModelScope.launch {
            roomRepo.joinRoom(code, state.displayName, m.selectedP1BreedId)
                .onSuccess { room ->
                    isCurrentRoomHost = (room.hostUid == state.uid)
                    _activeRoom.value = room
                    _lobbyMessage.value = "Connected to ${room.roomCode}!"
                    listenToActiveRoom(room.roomCode, isHost = isCurrentRoomHost)
                    if (room.status == "active" && !isCurrentRoomHost) {
                        sound.playLegendFanfare()
                        haptics.play(HapticEvent.HEAVY)
                        launchOnlineBattle(room, isHost = false)
                    }
                }
                .onFailure { err ->
                    _lobbyMessage.value = err.localizedMessage ?: "Could not join room."
                }
        }
    }

    private fun listenToActiveRoom(code: String, isHost: Boolean) {
        activeRoomListener?.remove()
        activeRoomListener = roomRepo.observeRoom(code, isHost) { summary, remoteState, remoteEvent ->
            _activeRoom.value = summary
            if (isHost && summary.status == "active" && engine.mode != GameMode.ONLINE_PVP) {
                sound.playLegendFanfare()
                haptics.play(HapticEvent.HEAVY)
                launchOnlineBattle(summary, isHost = true)
            }
            if (remoteState != null) engine.applyRemoteState(remoteState)
            if (remoteEvent != null) engine.applyRemoteEvent(remoteEvent)
        }
    }

    private fun launchOnlineBattle(room: PvpRoomSummary, isHost: Boolean) {
        _isMatchmaking.value = false
        matchmakingTimerJob?.cancel()
        matchmakingTimerJob = null
        val m = _meta.value
        val myBreed = BreedCatalog.byId(m.selectedP1BreedId)
        val oppBreedId = if (isHost) room.guestBreedId else room.hostBreedId
        val oppName = if (isHost) room.guestName else room.hostName
        val arena = ArenaTheme.byId(room.arenaId)
        closeAllModals()
        openRoomsListener?.remove()
        engine.setArenaTheme(arena)
        engine.startMatch(
            gameMode = GameMode.ONLINE_PVP,
            aiDifficulty = AiDifficulty.PRO,
            p1Breed = myBreed,
            p2Breed = BreedCatalog.byId(oppBreedId.ifBlank { "ginto" }),
            p1Star = m.starFor(myBreed.id),
            p2Star = 1,
            roomCode = room.roomCode,
            opponentName = oppName.ifBlank { "Rival" },
            p1Element = m.elementFor(myBreed.id),
            p2Element = RoosterElement.NONE
        )
        _hud.value = engine.snapshot()

        // Start lightweight real-time state sync (~9 Hz)
        netSyncJob?.cancel()
        netSyncJob = viewModelScope.launch {
            while (isActive && engine.mode == GameMode.ONLINE_PVP && engine.phase != MatchPhase.MENU) {
                roomRepo.pushLocalUpdate(
                    roomCode = room.roomCode,
                    isHost = isHost,
                    state = engine.localNetState(),
                    event = engine.drainLocalEvent()
                )
                delay(110L)
            }
        }
    }

    fun leaveOnlineRoom() {
        _isMatchmaking.value = false
        _matchmakingSeconds.value = 0
        matchmakingTimerJob?.cancel()
        matchmakingTimerJob = null
        netSyncJob?.cancel()
        netSyncJob = null
        activeRoomListener?.remove()
        activeRoomListener = null
        openRoomsListener?.remove()
        openRoomsListener = null
        val existing = _activeRoom.value
        _activeRoom.value = null
        if (existing != null && isCurrentRoomHost && existing.status == "waiting") {
            viewModelScope.launch { roomRepo.deleteRoom(existing.roomCode) }
        }
    }

    fun dismissHatchResult() {
        sound.playClick()
        _lastHatchResult.value = null
    }

    fun buyAndHatchEgg(tier: EggTier) {
        val current = _meta.value
        if (current.coins < tier.cost) {
            _marketMessage.value = "Need ${tier.cost - current.coins} more Trophy Coins! Win matches to earn coins."
            return
        }
        _marketMessage.value = ""

        val nextPity = current.eggPityCount + 1
        val rawRarity = EggMarketCatalog.rollRarity(tier, Random.nextFloat() * 100f)
        var pityNote = ""
        val rarity = when {
            nextPity >= EggMarketCatalog.LEGEND_PITY -> {
                pityNote = "LEGEND PITY!"
                BreedRarity.LEGEND
            }
            nextPity == EggMarketCatalog.EPIC_PITY && rawRarity.ordinal < BreedRarity.EPIC.ordinal -> {
                pityNote = "EPIC+ PITY!"
                if (Random.nextFloat() < 0.16f) BreedRarity.LEGEND else BreedRarity.EPIC
            }
            else -> rawRarity
        }

        val pityAfter = if (rarity == BreedRarity.LEGEND) 0 else nextPity.coerceAtMost(EggMarketCatalog.LEGEND_PITY)
        val pool = BreedCatalog.byRarity(rarity).ifEmpty { BreedCatalog.ALL }
        val hatched = pool[Random.nextInt(pool.size)]
        val isDuplicate = hatched.id in current.unlockedBreedIds
        val oldStar = current.starFor(hatched.id)
        val canStarUp = isDuplicate && oldStar < EggMarketCatalog.MAX_STAR
        val newStar = if (canStarUp) oldStar + 1 else if (isDuplicate) oldStar else 1
        val bonus = if (isDuplicate && !canStarUp) rarity.dupCoins else if (canStarUp) rarity.dupCoins / 2 else 0

        val oldEl = current.elementFor(hatched.id)
        val rolledEl = RoosterElement.rollForEgg(tier.id, Random.nextFloat() * 100f)
        val finalEl = if (oldEl.tierWeight > rolledEl.tierWeight) oldEl else rolledEl
        val upgradedEl = rolledEl != RoosterElement.NONE && rolledEl != oldEl && rolledEl.tierWeight >= oldEl.tierWeight

        updateMetaAndSync { state ->
            val updatedStars = state.breedStars.toMutableMap()
            updatedStars[hatched.id] = newStar
            val updatedElements = state.breedElements.toMutableMap()
            if (finalEl != RoosterElement.NONE) {
                updatedElements[hatched.id] = finalEl.id
            }
            state.copy(
                coins = (state.coins - tier.cost + bonus).coerceAtLeast(0),
                unlockedBreedIds = state.unlockedBreedIds + hatched.id,
                breedStars = updatedStars,
                breedElements = updatedElements,
                eggsHatched = state.eggsHatched + 1,
                eggPityCount = pityAfter
            )
        }

        _lastHatchResult.value = HatchResult(
            breed = hatched,
            isDuplicate = isDuplicate,
            bonusCoins = bonus,
            newStarLevel = newStar,
            upgradedStar = canStarUp,
            pityTriggered = pityNote,
            pityCountAfter = pityAfter,
            element = finalEl,
            upgradedElement = upgradedEl
        )
        sound.playEggCrack()
        viewModelScope.launch {
            delay(520L)
            if (rarity == BreedRarity.LEGEND || rarity == BreedRarity.EPIC || canStarUp || finalEl == RoosterElement.SOLAR || finalEl.tierWeight >= 3) {
                sound.playLegendFanfare()
            } else {
                sound.playCoin()
            }
        }
    }

    fun equipHatchedBreed(breedId: String) {
        val breed = BreedCatalog.byId(breedId)
        selectOrUnlockBreed(breed, forPlayerTwo = false)
        _lastHatchResult.value = null
    }

    fun selectOrUnlockBreed(breed: RoosterBreed, forPlayerTwo: Boolean = false) {
        val current = _meta.value
        val unlocked = breed.id in current.unlockedBreedIds
        if (!unlocked && !forPlayerTwo) {
            if (breed.rarity == BreedRarity.LEGEND) {
                openMarketModal(true)
                _marketMessage.value = "${breed.name.uppercase()} is Legend rarity! Pull it from eggs."
                return
            }
            if (current.coins >= breed.cost) {
                sound.playCoin()
                updateMetaAndSync { state ->
                    val nextStars = state.breedStars.toMutableMap()
                    if (breed.id !in nextStars) nextStars[breed.id] = 1
                    state.copy(
                        coins = state.coins - breed.cost,
                        unlockedBreedIds = state.unlockedBreedIds + breed.id,
                        breedStars = nextStars,
                        selectedP1BreedId = breed.id
                    )
                }
                val updated = _meta.value
                engine.setSelectedBreeds(
                    BreedCatalog.byId(updated.selectedP1BreedId),
                    BreedCatalog.byId(updated.selectedP2BreedId),
                    p1Star = updated.starFor(updated.selectedP1BreedId),
                    p2Star = updated.starFor(updated.selectedP2BreedId),
                    p1Element = updated.elementFor(updated.selectedP1BreedId),
                    p2Element = updated.elementFor(updated.selectedP2BreedId)
                )
            }
            return
        }
        sound.playClick()
        updateMetaAndSync { state ->
            if (forPlayerTwo) state.copy(selectedP2BreedId = breed.id)
            else state.copy(selectedP1BreedId = breed.id)
        }
        val updated = _meta.value
        engine.setSelectedBreeds(
            BreedCatalog.byId(updated.selectedP1BreedId),
            BreedCatalog.byId(updated.selectedP2BreedId),
            p1Star = updated.starFor(updated.selectedP1BreedId),
            p2Star = updated.starFor(updated.selectedP2BreedId),
            p1Element = updated.elementFor(updated.selectedP1BreedId),
            p2Element = updated.elementFor(updated.selectedP2BreedId)
        )
    }

    fun handleKeyEvent(keyCode: Int, isDown: Boolean): Boolean {
        if (isDown) {
            if (!heldKeys.add(keyCode)) return true
        } else {
            heldKeys.remove(keyCode)
        }

        updateP1MoveFromKeys()
        if (isDown) {
            when (keyCode) {
                KeyEvent.KEYCODE_SPACE -> engine.triggerP1Jump()
                KeyEvent.KEYCODE_J -> engine.triggerP1Peck()
                KeyEvent.KEYCODE_K -> engine.triggerP1Dash()
                KeyEvent.KEYCODE_L -> engine.triggerP1Kick()
                KeyEvent.KEYCODE_Q -> engine.triggerP1Guard()
                KeyEvent.KEYCODE_E -> engine.triggerP1Shuriken()
                KeyEvent.KEYCODE_R -> engine.triggerP1Dive()
                KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_0 -> engine.triggerP2Jump()
                KeyEvent.KEYCODE_U, KeyEvent.KEYCODE_NUMPAD_1 -> engine.triggerP2Peck()
                KeyEvent.KEYCODE_I, KeyEvent.KEYCODE_NUMPAD_2 -> engine.triggerP2Dash()
                KeyEvent.KEYCODE_O, KeyEvent.KEYCODE_NUMPAD_3 -> engine.triggerP2Kick()
                KeyEvent.KEYCODE_7, KeyEvent.KEYCODE_NUMPAD_7 -> engine.triggerP2Guard()
                KeyEvent.KEYCODE_8, KeyEvent.KEYCODE_NUMPAD_8 -> engine.triggerP2Shuriken()
                KeyEvent.KEYCODE_9, KeyEvent.KEYCODE_NUMPAD_9 -> engine.triggerP2Dive()
            }
        }
        updateP2MoveFromKeys()
        return keyCode in handledKeyCodes
    }

    private fun updateP1MoveFromKeys() {
        var x = 0f
        var z = 0f
        if (KeyEvent.KEYCODE_A in heldKeys) x -= 1f
        if (KeyEvent.KEYCODE_D in heldKeys) x += 1f
        if (KeyEvent.KEYCODE_W in heldKeys) z -= 1f
        if (KeyEvent.KEYCODE_S in heldKeys) z += 1f
        if (x != 0f || z != 0f || p1WasKeyMoving) {
            engine.setP1Move(x, z)
            p1WasKeyMoving = (x != 0f || z != 0f)
        }
    }

    private fun updateP2MoveFromKeys() {
        var x = 0f
        var z = 0f
        if (KeyEvent.KEYCODE_DPAD_LEFT in heldKeys) x -= 1f
        if (KeyEvent.KEYCODE_DPAD_RIGHT in heldKeys) x += 1f
        if (KeyEvent.KEYCODE_DPAD_UP in heldKeys) z -= 1f
        if (KeyEvent.KEYCODE_DPAD_DOWN in heldKeys) z += 1f
        if (x != 0f || z != 0f || p2WasKeyMoving) {
            engine.setP2Move(x, z)
            p2WasKeyMoving = (x != 0f || z != 0f)
        }
    }

    private var p1WasKeyMoving = false
    private var p2WasKeyMoving = false

    private val handledKeyCodes = setOf(
        KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_D,
        KeyEvent.KEYCODE_SPACE,
        KeyEvent.KEYCODE_J, KeyEvent.KEYCODE_K, KeyEvent.KEYCODE_L,
        KeyEvent.KEYCODE_Q, KeyEvent.KEYCODE_E, KeyEvent.KEYCODE_R,
        KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
        KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
        KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_0,
        KeyEvent.KEYCODE_U, KeyEvent.KEYCODE_I, KeyEvent.KEYCODE_O,
        KeyEvent.KEYCODE_7, KeyEvent.KEYCODE_8, KeyEvent.KEYCODE_9,
        KeyEvent.KEYCODE_NUMPAD_1, KeyEvent.KEYCODE_NUMPAD_2, KeyEvent.KEYCODE_NUMPAD_3,
        KeyEvent.KEYCODE_NUMPAD_7, KeyEvent.KEYCODE_NUMPAD_8, KeyEvent.KEYCODE_NUMPAD_9
    )

    override fun onCleared() {
        leaveOnlineRoom()
        firebaseAuth.removeAuthStateListener(authListener)
        bgm.release()
        sound.release()
        super.onCleared()
    }
}
