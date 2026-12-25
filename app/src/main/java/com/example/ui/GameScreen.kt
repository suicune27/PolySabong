package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.game.GameViewModel
import com.example.game.MatchPhase
import com.example.game.StoreTab
import com.example.game.cloud.attemptAutoSignIn
import com.example.game.cloud.onGoogleSignInClicked
import com.example.game.render.ArenaGLSurfaceView
import com.example.ui.components.ArcadeControls
import com.example.ui.components.ArenaHud
import com.example.ui.components.CoopBreedsModal
import com.example.ui.components.EggMarketModal
import com.example.ui.components.FarmOverlay
import com.example.ui.components.HatchRevealDialog
import com.example.ui.components.LeaderboardModal
import com.example.ui.components.LoginOverlay
import com.example.ui.components.MainMenuOverlay
import com.example.ui.components.OnlinePvpLobbyModal
import com.example.ui.components.PauseModal
import com.example.ui.components.SettingsModal
import com.example.ui.components.VictoryOverlay

@Composable
fun GameScreen(viewModel: GameViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val authState by viewModel.authState.collectAsState()
    val isLoadingProfile by viewModel.isLoadingProfile.collectAsState()
    val authMessage by viewModel.authMessage.collectAsState()
    val hud by viewModel.hud.collectAsState()
    val meta by viewModel.meta.collectAsState()
    val difficulty by viewModel.selectedDifficulty.collectAsState()
    val showCoop by viewModel.showCoopModal.collectAsState()
    val showOnline by viewModel.showOnlineModal.collectAsState()
    val showMarket by viewModel.showMarketModal.collectAsState()
    val showLeaderboard by viewModel.showLeaderboardModal.collectAsState()
    val showFarm by viewModel.showFarmModal.collectAsState()
    val leaderboardEntries by viewModel.leaderboardEntries.collectAsState()
    val leaderboardLoading by viewModel.leaderboardLoading.collectAsState()
    val openRooms by viewModel.openRooms.collectAsState()
    val activeRoom by viewModel.activeRoom.collectAsState()
    val marketMessage by viewModel.marketMessage.collectAsState()
    val marketTab by viewModel.marketTab.collectAsState()
    val lastHatchResult by viewModel.lastHatchResult.collectAsState()
    val lobbyMessage by viewModel.lobbyMessage.collectAsState()
    val farmMessage by viewModel.farmMessage.collectAsState()
    val isMatchmaking by viewModel.isMatchmaking.collectAsState()
    val matchmakingSeconds by viewModel.matchmakingSeconds.collectAsState()
    val editingControls by viewModel.editingControls.collectAsState()
    val showSettings by viewModel.showSettingsModal.collectAsState()
    val isPaused by viewModel.isPaused.collectAsState()

    val glView = remember {
        ArenaGLSurfaceView(
            context = context,
            engine = viewModel.engine,
            onHudTick = viewModel::onHudTick
        )
    }

    LaunchedEffect(Unit) {
        if (!authState.isSignedIn) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { viewModel.onGoogleAuthSuccess() },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    DisposableEffect(lifecycleOwner, glView, showFarm) {
        if (showFarm) {
            glView.onPause()
        } else {
            glView.onResume()
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> if (!showFarm) glView.onResume()
                Lifecycle.Event.ON_PAUSE -> glView.onPause()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val anyModalOpen = showCoop || showOnline || showMarket || showLeaderboard || showFarm || showSettings || lastHatchResult != null
    BackHandler(enabled = authState.isSignedIn && hud.phase != MatchPhase.MENU && !anyModalOpen) {
        if (hud.phase == MatchPhase.MATCH_OVER) {
            viewModel.returnToMenu()
        } else {
            viewModel.setPaused(!isPaused)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { glView },
            modifier = Modifier.fillMaxSize()
        )

        if (!authState.isSignedIn) {
            LoginOverlay(
                isLoading = isLoadingProfile,
                errorMessage = authMessage,
                onGoogleSignIn = {
                    viewModel.setAuthMessage("")
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = { viewModel.onGoogleAuthSuccess() },
                        onAuthError = { msg -> viewModel.setAuthMessage(msg) },
                        scope = scope
                    )
                },
                onTestLogin = { viewModel.signInAsTestUser() }
            )
        } else {
            when (hud.phase) {
                MatchPhase.MENU -> {
                    MainMenuOverlay(
                        meta = meta,
                        authState = authState,
                        difficulty = difficulty,
                        onSelectDifficulty = viewModel::selectDifficulty,
                        onSelectArena = viewModel::selectArena,
                        onPlayAi = viewModel::startAiMatch,
                        onPlayTournament = viewModel::startTournament,
                        onPlayLocal = viewModel::startLocalPvp,
                        onPlayDojo = viewModel::startPracticeDojo,
                        onOpenOnline = { viewModel.openOnlineModal(true) },
                        onOpenLeaderboard = { viewModel.openLeaderboardModal(true) },
                        onOpenCoop = { viewModel.openCoopModal(true) },
                        onOpenFarm = { viewModel.openFarmModal(true) },
                        onOpenMarket = { viewModel.openMarketModal(true) },
                        onOpenSettings = { viewModel.openSettingsModal(true) },
                        onToggleMute = viewModel::toggleMute,
                        onToggleBgmMute = viewModel::toggleBgmMute,
                        onSignOut = { viewModel.signOut(credentialManager) }
                    )
                }
                MatchPhase.ROUND_INTRO, MatchPhase.FIGHTING, MatchPhase.ROUND_KO -> {
                    ArenaHud(
                        hud = hud,
                        muted = meta.muted,
                        hapticsEnabled = meta.hapticsEnabled,
                        showTouchControls = meta.showTouchControls,
                        editingControls = editingControls,
                        onToggleMute = viewModel::toggleMute,
                        onToggleHaptics = viewModel::toggleHaptics,
                        onToggleTouchControls = viewModel::toggleTouchControls,
                        onToggleEditControls = { viewModel.setEditingControls(!editingControls) },
                        onPause = {
                            viewModel.setEditingControls(false)
                            viewModel.setPaused(true)
                        },
                        onSendEmote = viewModel.engine::sendEmote,
                        onExitToMenu = {
                            viewModel.setEditingControls(false)
                            viewModel.returnToMenu()
                        }
                    )

                    if (!isPaused && (meta.showTouchControls || editingControls) && (hud.phase != MatchPhase.ROUND_KO || editingControls)) {
                        ArcadeControls(
                            kickReady = hud.p1KickReady,
                            dashReadyRatio = hud.p1DashReadyRatio,
                            guardReadyRatio = hud.p1GuardReadyRatio,
                            shurikenReadyRatio = hud.p1ShurikenReadyRatio,
                            diveReadyRatio = hud.p1DiveReadyRatio,
                            jumpsLeft = hud.p1JumpsLeft,
                            hypePercent = hud.p1Hype,
                            ultimate = hud.p1Ultimate,
                            controlsScale = meta.controlsScale,
                            joyOffsetX = meta.joyOffsetX,
                            joyOffsetY = meta.joyOffsetY,
                            skillsOffsetX = meta.skillsOffsetX,
                            skillsOffsetY = meta.skillsOffsetY,
                            editMode = editingControls,
                            onUpdateJoyOffset = viewModel::updateJoystickOffset,
                            onUpdateSkillsOffset = viewModel::updateSkillsOffset,
                            onUpdateScale = viewModel::updateControlsScale,
                            onResetLayout = viewModel::resetControlsLayout,
                            onDoneEdit = { viewModel.setEditingControls(false) },
                            onMove = viewModel.engine::setP1Move,
                            onJump = viewModel.engine::triggerP1Jump,
                            onPeck = viewModel.engine::triggerP1Peck,
                            onDash = viewModel.engine::triggerP1Dash,
                            onGuard = viewModel.engine::triggerP1Guard,
                            onShuriken = viewModel.engine::triggerP1Shuriken,
                            onDive = viewModel.engine::triggerP1Dive,
                            onKick = viewModel.engine::triggerP1Kick,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
                MatchPhase.MATCH_OVER -> {
                    ArenaHud(
                        hud = hud,
                        muted = meta.muted,
                        hapticsEnabled = meta.hapticsEnabled,
                        showTouchControls = false,
                        editingControls = false,
                        onToggleMute = viewModel::toggleMute,
                        onToggleHaptics = viewModel::toggleHaptics,
                        onToggleTouchControls = viewModel::toggleTouchControls,
                        onExitToMenu = viewModel::returnToMenu
                    )
                    VictoryOverlay(
                        hud = hud,
                        onRematch = {
                            if (hud.tournamentAdvanceReady) viewModel.advanceTournament()
                            else viewModel.rematch()
                        },
                        onMainMenu = viewModel::returnToMenu
                    )
                }
            }

            if (isPaused && !showSettings && hud.phase in setOf(MatchPhase.ROUND_INTRO, MatchPhase.FIGHTING, MatchPhase.ROUND_KO)) {
                PauseModal(
                    hud = hud,
                    onResume = { viewModel.setPaused(false) },
                    onRestart = { viewModel.rematch() },
                    onOpenSettings = { viewModel.openSettingsModal(true) },
                    onQuitToMenu = { viewModel.returnToMenu() }
                )
            }

            if (showSettings) {
                SettingsModal(
                    meta = meta,
                    onSetGraphicsQuality = viewModel::setGraphicsQuality,
                    onSetCameraShakeScale = viewModel::setCameraShakeScale,
                    onToggleHaptics = viewModel::toggleHaptics,
                    onToggleMute = viewModel::toggleMute,
                    onToggleBgmMute = viewModel::toggleBgmMute,
                    onClose = { viewModel.openSettingsModal(false) }
                )
            }

            if (showCoop) {
                CoopBreedsModal(
                    meta = meta,
                    onSelectOrUnlock = viewModel::selectOrUnlockBreed,
                    onOpenMarket = { viewModel.openMarketModal(true) },
                    onOpenFarm = { viewModel.openFarmModal(true) },
                    onClose = { viewModel.openCoopModal(false) }
                )
            }

            if (showFarm) {
                FarmOverlay(
                    meta = meta,
                    blessCost = 50,
                    farmMessage = farmMessage,
                    onFeedBreed = viewModel::petFarmBreed,
                    onScatterFeed = viewModel::scatterFarmFeed,
                    onBlessBreed = viewModel::blessFarmBreed,
                    onEquipBreed = { breed -> viewModel.selectOrUnlockBreed(breed, forPlayerTwo = false) },
                    onOpenMarket = { viewModel.openMarketModal(true, StoreTab.FEED) },
                    onOpenCoop = { viewModel.openCoopModal(true) },
                    onClose = { viewModel.openFarmModal(false) }
                )
            }

            if (showMarket) {
                EggMarketModal(
                    meta = meta,
                    activeTab = marketTab,
                    marketMessage = marketMessage,
                    onSelectTab = viewModel::selectMarketTab,
                    onBuyEgg = viewModel::buyAndHatchEgg,
                    onBuyFeed = viewModel::buyFeedPack,
                    onClose = { viewModel.openMarketModal(false) }
                )
            }

            if (showOnline) {
                OnlinePvpLobbyModal(
                    authState = authState,
                    openRooms = openRooms,
                    activeRoom = activeRoom,
                    isMatchmaking = isMatchmaking,
                    matchmakingSeconds = matchmakingSeconds,
                    lobbyMessage = lobbyMessage,
                    onFindMatch = viewModel::startQuickMatch,
                    onCancelMatchmaking = viewModel::cancelMatchmaking,
                    onCreateRoom = viewModel::createOnlineRoom,
                    onJoinRoom = viewModel::joinOnlineRoom,
                    onLeaveRoom = viewModel::leaveOnlineRoom,
                    onLaunchLocalDuel = viewModel::startLocalPvp,
                    onClose = { viewModel.openOnlineModal(false) }
                )
            }

            if (showLeaderboard) {
                LeaderboardModal(
                    entries = leaderboardEntries,
                    currentUserId = authState.uid,
                    isLoading = leaderboardLoading,
                    isTestAccount = authState.isTestAccount,
                    onRefresh = viewModel::refreshLeaderboard,
                    onClose = { viewModel.openLeaderboardModal(false) }
                )
            }

            lastHatchResult?.let { result ->
                HatchRevealDialog(
                    result = result,
                    onEquipNow = { viewModel.equipHatchedBreed(result.breed.id) },
                    onDismiss = viewModel::dismissHatchResult
                )
            }
        }
    }
}
