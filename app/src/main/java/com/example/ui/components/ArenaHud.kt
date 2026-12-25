package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.foundation.clickable
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import com.example.game.FloatingDamagePopup
import com.example.game.GameMode
import com.example.game.HudSnapshot
import com.example.game.MatchPhase
import com.example.game.RoosterElement
import com.example.ui.theme.ArenaGold
import com.example.ui.theme.BungeeFontFamily
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.HealthGreen
import com.example.ui.theme.HealthRed
import com.example.ui.theme.HealthYellow
import com.example.ui.theme.HypeGold
import com.example.ui.theme.HypeMagenta
import com.example.ui.theme.RoosterCrimson
import com.example.ui.theme.TwilightBase
import com.example.ui.theme.TwilightGlass

@Composable
fun ArenaHud(
    hud: HudSnapshot,
    muted: Boolean,
    hapticsEnabled: Boolean = true,
    showTouchControls: Boolean,
    editingControls: Boolean = false,
    onToggleMute: () -> Unit,
    onToggleHaptics: () -> Unit = {},
    onToggleTouchControls: () -> Unit,
    onToggleEditControls: () -> Unit = {},
    onPause: () -> Unit = {},
    onSendEmote: (String) -> Unit = {},
    onExitToMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        // Screen-space Comic Radial Speed Lines (flares on Kung-Fu Kicks & KOs!)
        if (hud.speedLines > 0.04f) {
            androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxR = kotlin.math.hypot(size.width, size.height) * 0.62f
                val innerR = maxR * (0.48f - hud.speedLines * 0.08f)
                val lineCount = 26
                for (i in 0 until lineCount) {
                    val angle = (i.toFloat() / lineCount) * 2f * kotlin.math.PI.toFloat()
                    val thick = if (i % 3 == 0) 6f else 3f
                    val start = Offset(
                        center.x + kotlin.math.cos(angle) * innerR,
                        center.y + kotlin.math.sin(angle) * innerR
                    )
                    val end = Offset(
                        center.x + kotlin.math.cos(angle) * maxR,
                        center.y + kotlin.math.sin(angle) * maxR
                    )
                    drawLine(
                        color = if (i % 2 == 0) ArenaGold.copy(alpha = hud.speedLines * 0.48f) else Color.White.copy(alpha = hud.speedLines * 0.42f),
                        start = start,
                        end = end,
                        strokeWidth = thick * hud.speedLines
                    )
                }
            }
        }

        // Screen-space Impact Flash Vignette
        if (hud.impactFlash > 0.03f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = hud.impactFlash * 0.22f),
                                ArenaGold.copy(alpha = hud.impactFlash * 0.34f)
                            )
                        )
                    )
            )
        }

        // Dramatic 3D Clash Intro Energy Flash
        if (hud.introClashFlash > 0.04f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = hud.introClashFlash * 0.55f),
                                ArenaGold.copy(alpha = hud.introClashFlash * 0.28f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        // Bold Announcer Callout Banner (FIRST STRIKE!, PERFECT!, UNSTOPPABLE!, BOSS BATTLE!)
        if (hud.announcerText.isNotEmpty() && hud.announcerAlpha > 0.05f) {
            Surface(
                color = TwilightGlass,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 74.dp)
                    .scale(0.86f + hud.announcerAlpha * 0.22f)
                    .border(2.dp, hud.announcerColor.copy(alpha = hud.announcerAlpha), RoundedCornerShape(14.dp))
                    .testTag("announcer_banner")
            ) {
                Text(
                    text = hud.announcerText,
                    fontFamily = BungeeFontFamily,
                    fontSize = 18.sp,
                    color = hud.announcerColor.copy(alpha = hud.announcerAlpha),
                    style = MaterialTheme.typography.titleMedium.copy(
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = hud.announcerAlpha),
                            offset = Offset(2f, 3f),
                            blurRadius = 4f
                        )
                    ),
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                )
            }
        }

        // Floating 3D-Projected Comic Damage Numbers
        if (hud.popups.isNotEmpty()) {
            FloatingDamageLayer(popups = hud.popups)
        }

        // Punchy Comic Hit Callout ("POW!", "BAM!", "SMASH!!", "KUNG-FU!")
        if (hud.calloutText.isNotEmpty() && hud.calloutAlpha > 0.05f) {
            Text(
                text = hud.calloutText,
                fontFamily = BungeeFontFamily,
                fontSize = if (hud.calloutText.contains("!")) 34.sp else 28.sp,
                color = hud.calloutColor.copy(alpha = hud.calloutAlpha),
                style = MaterialTheme.typography.displayMedium.copy(
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = hud.calloutAlpha),
                        offset = Offset(4f, 5f),
                        blurRadius = 6f
                    )
                ),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 128.dp)
                    .scale(0.86f + hud.calloutAlpha * 0.28f)
            )
        }

        // Top Fighter Bars + Timer + Controls Strip
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // P1 Fighter Gauge
                FighterGauge(
                    label = if (hud.p1PowerBoost) "PWR!" else if (hud.p1SpeedBoost) "FAST" else "P1",
                    breedName = "${hud.p1Breed.name.uppercase()} ★${hud.p1Star}",
                    accentColor = hud.p1Breed.uiColor,
                    element = hud.p1Element,
                    hp = hud.p1Hp,
                    maxHp = hud.p1MaxHp,
                    hype = hud.p1Hype,
                    roundsWon = hud.p1Rounds,
                    alignEnd = false,
                    modifier = Modifier.weight(1f)
                )

                // Center Round Timer Pill
                TimerBadge(
                    seconds = hud.roundTimer,
                    roundNumber = hud.roundNumber,
                    isSlowMo = hud.isSlowMo
                )

                // P2 Fighter Gauge
                FighterGauge(
                    label = when (hud.mode) {
                        GameMode.LOCAL_PVP -> "P2"
                        GameMode.ONLINE_PVP -> "RIVAL"
                        GameMode.PRACTICE_DOJO -> "DUMMY"
                        else -> "AI"
                    },
                    breedName = "${hud.p2Breed.name.uppercase()} ★${hud.p2Star}",
                    accentColor = hud.p2Breed.uiColor,
                    element = hud.p2Element,
                    hp = hud.p2Hp,
                    maxHp = hud.p2MaxHp,
                    hype = hud.p2Hype,
                    roundsWon = hud.p2Rounds,
                    alignEnd = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Compact Utility Row + Combo Badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    HudIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        description = "Back to menu",
                        testTag = "hud_back_button",
                        onClick = onExitToMenu
                    )
                    if (hud.phase != MatchPhase.MATCH_OVER) {
                        HudIconButton(
                            icon = Icons.Rounded.Pause,
                            description = "Pause match",
                            testTag = "hud_pause_button",
                            tint = ArenaGold,
                            onClick = onPause
                        )
                    }
                    if (hud.p1Combo >= 2) {
                        ComboChip(combo = hud.p1Combo, rank = hud.p1ComboRank, color = hud.p1Breed.uiColor)
                    }
                    if (hud.mode == GameMode.TOURNAMENT && hud.tournamentStage > 0) {
                        val isBoss = hud.tournamentStage >= hud.tournamentTotalStages
                        Surface(
                            color = TwilightGlass,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.border(
                                1.5.dp,
                                if (isBoss) ArenaGold else Color(0xFFFF4D94),
                                RoundedCornerShape(8.dp)
                            )
                        ) {
                            Text(
                                text = if (isBoss) "BOSS • ${hud.tournamentStage}/${hud.tournamentTotalStages}" else "TOURNEY • ${hud.tournamentStage}/${hud.tournamentTotalStages}",
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = if (isBoss) ArenaGold else Color(0xFFFF4D94),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (hud.mode == GameMode.ONLINE_PVP && hud.onlineRoomCode.isNotBlank()) {
                        Surface(
                            color = TwilightGlass,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.border(1.dp, CyberCyan, RoundedCornerShape(8.dp))
                        ) {
                            Text(
                                text = "ROOM ${hud.onlineRoomCode} vs ${hud.onlineOpponentName}",
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = CyberCyan,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (hud.mode == GameMode.PRACTICE_DOJO) {
                        Surface(
                            color = TwilightGlass,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.border(1.dp, Color(0xFF22E58B), RoundedCornerShape(8.dp))
                        ) {
                            Text(
                                text = "DOJO • LAST: ${hud.dojoLastDamage} DMG • J Peck  K Dash  Space Jump  Q Sub  E Star  R Dive  L Ult",
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.5.sp,
                                color = Color(0xFF22E58B),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (hud.p2Combo >= 2) {
                        ComboChip(combo = hud.p2Combo, rank = hud.p2ComboRank, color = hud.p2Breed.uiColor)
                    }
                    if (hud.phase != MatchPhase.MATCH_OVER) {
                        HudIconButton(
                            icon = Icons.Rounded.OpenWith,
                            description = if (editingControls) "Finish moving controls" else "Move and resize controls",
                            testTag = "edit_controls_button",
                            tint = if (editingControls) CyberCyan else Color.White.copy(alpha = 0.8f),
                            onClick = onToggleEditControls
                        )
                    }
                    HudIconButton(
                        icon = Icons.Rounded.Vibration,
                        description = if (hapticsEnabled) "Disable vibration" else "Enable vibration",
                        testTag = "toggle_haptics_button",
                        tint = if (hapticsEnabled) Color(0xFF22E58B) else Color.White.copy(alpha = 0.45f),
                        onClick = onToggleHaptics
                    )
                    HudIconButton(
                        icon = Icons.Rounded.Gamepad,
                        description = "Toggle touch controls",
                        testTag = "toggle_controls_button",
                        tint = if (showTouchControls) ArenaGold else Color.White.copy(alpha = 0.55f),
                        onClick = onToggleTouchControls
                    )
                    HudIconButton(
                        icon = if (muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        description = if (muted) "Unmute sound" else "Mute sound",
                        testTag = "mute_button",
                        tint = if (muted) RoosterCrimson else ArenaGold,
                        onClick = onToggleMute
                    )
                }
            }

            // Live reaction emote strip during Online 1v1 matches
            if (hud.mode == GameMode.ONLINE_PVP && hud.phase == MatchPhase.FIGHTING) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val emotes = listOf(
                        "GG" to "GG!",
                        "FIRE" to "🔥",
                        "COOL" to "😎",
                        "POW" to "POW!"
                    )
                    emotes.forEach { (code, label) ->
                        Surface(
                            color = TwilightGlass,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .border(1.dp, CyberCyan.copy(alpha = 0.65f), RoundedCornerShape(50))
                                .clickable { onSendEmote(code) }
                                .testTag("emote_${code.lowercase()}_button")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(width = 52.dp, height = 48.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontFamily = BungeeFontFamily,
                                    fontSize = if (label.length <= 2) 16.sp else 11.sp,
                                    color = ArenaGold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Animated Center Action Banners (ROUND 1 / FIGHT! / K.O.! / TIME UP!)
        val showBanner = hud.bannerText.isNotEmpty() &&
            (hud.phase == MatchPhase.ROUND_INTRO || hud.phase == MatchPhase.ROUND_KO)
        AnimatedVisibility(
            visible = showBanner,
            enter = scaleIn(
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
            ) + fadeIn(tween(150)),
            exit = scaleOut(tween(180)) + fadeOut(tween(180)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                Text(
                    text = hud.bannerText,
                    fontFamily = BungeeFontFamily,
                    fontSize = if (hud.bannerText == "K.O.!" || hud.bannerText == "FIGHT!") 58.sp else 40.sp,
                    color = when (hud.bannerText) {
                        "K.O.!" -> RoosterCrimson
                        "FIGHT!" -> ArenaGold
                        else -> Color.White
                    },
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.displayLarge.copy(
                        shadow = Shadow(
                            color = Color.Black,
                            offset = Offset(4f, 6f),
                            blurRadius = 10f
                        )
                    )
                )
                if (hud.bannerSubtext.isNotEmpty()) {
                    Surface(
                        color = TwilightGlass,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .border(1.5.dp, ArenaGold, RoundedCornerShape(10.dp))
                    ) {
                        Text(
                            text = hud.bannerSubtext,
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            letterSpacing = 1.5.sp,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FighterGauge(
    label: String,
    breedName: String,
    accentColor: Color,
    element: RoosterElement = RoosterElement.NONE,
    hp: Float,
    maxHp: Float,
    hype: Float,
    roundsWon: Int,
    alignEnd: Boolean,
    modifier: Modifier = Modifier
) {
    val hpFraction by animateFloatAsState(
        targetValue = (hp / maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "hp"
    )
    val hypeFraction by animateFloatAsState(
        targetValue = (hype / 100f).coerceIn(0f, 1f),
        animationSpec = tween(160),
        label = "hype"
    )
    val isFullHype = hype >= 100f
    val pulse = rememberInfiniteTransition(label = "hype_pulse")
    val glowScale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow"
    )

    val hpBrush = when {
        hpFraction > 0.52f -> Brush.horizontalGradient(listOf(HealthGreen, Color(0xFF9DF04B)))
        hpFraction > 0.25f -> Brush.horizontalGradient(listOf(HealthYellow, Color(0xFFFF9800)))
        else -> Brush.horizontalGradient(listOf(HealthRed, Color(0xFFFF7A59)))
    }

    Column(
        modifier = modifier,
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start
    ) {
        // Name + Label + Element Badge + Round Stars
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (alignEnd) {
                RoundStars(roundsWon = roundsWon)
                if (element != RoosterElement.NONE) {
                    TagPill(text = element.label, color = element.uiColor, darkText = true)
                }
                Text(
                    text = breedName,
                    fontFamily = BungeeFontFamily,
                    fontSize = 12.sp,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                TagPill(text = label, color = accentColor)
            } else {
                TagPill(text = label, color = accentColor)
                Text(
                    text = breedName,
                    fontFamily = BungeeFontFamily,
                    fontSize = 12.sp,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (element != RoosterElement.NONE) {
                    TagPill(text = element.label, color = element.uiColor, darkText = true)
                }
                RoundStars(roundsWon = roundsWon)
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Health Bar Frame
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xCC12091F))
                .border(1.5.dp, Color.White.copy(alpha = 0.72f), RoundedCornerShape(8.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(hpFraction)
                    .align(if (alignEnd) Alignment.CenterEnd else Alignment.CenterStart)
                    .clip(RoundedCornerShape(6.dp))
                    .background(hpBrush)
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Hype Meter
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = if (isFullHype) Modifier.scale(glowScale) else Modifier
        ) {
            if (!alignEnd) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = if (isFullHype) HypeGold else CyberCyan,
                    modifier = Modifier.size(13.dp)
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth(0.84f)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xCC12091F))
                    .border(
                        width = 1.dp,
                        color = if (isFullHype) HypeGold else Color.White.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(4.dp)
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(hypeFraction)
                        .align(if (alignEnd) Alignment.CenterEnd else Alignment.CenterStart)
                        .background(
                            if (isFullHype) {
                                Brush.horizontalGradient(listOf(HypeMagenta, HypeGold, CyberCyan))
                            } else {
                                Brush.horizontalGradient(listOf(CyberCyan, HypeMagenta))
                            }
                        )
                )
            }
            if (alignEnd) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = if (isFullHype) HypeGold else CyberCyan,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
private fun TagPill(text: String, color: Color, darkText: Boolean = false) {
    Surface(
        color = color,
        shape = RoundedCornerShape(5.dp)
    ) {
        Text(
            text = text,
            fontFamily = ChakraPetchFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 9.5.sp,
            color = if (darkText) TwilightBase else Color.White,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
        )
    }
}

@Composable
private fun RoundStars(roundsWon: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
        repeat(2) { idx ->
            val won = idx < roundsWon
            Icon(
                imageVector = if (won) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                contentDescription = if (won) "Round won" else "Round pending",
                tint = if (won) ArenaGold else Color.White.copy(alpha = 0.45f),
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun TimerBadge(
    seconds: Int,
    roundNumber: Int,
    isSlowMo: Boolean
) {
    val urgent = seconds <= 10
    Surface(
        color = TwilightGlass,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .width(62.dp)
            .border(
                width = 2.dp,
                color = when {
                    isSlowMo -> RoosterCrimson
                    urgent -> HealthRed
                    else -> ArenaGold
                },
                shape = RoundedCornerShape(12.dp)
            )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 4.dp)
        ) {
            Text(
                text = "R$roundNumber",
                fontFamily = ChakraPetchFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                color = ArenaGold
            )
            Text(
                text = seconds.toString().padStart(2, '0'),
                fontFamily = BungeeFontFamily,
                fontSize = 20.sp,
                lineHeight = 22.sp,
                color = if (urgent) RoosterCrimson else Color.White
            )
        }
    }
}

@Composable
private fun FloatingDamageLayer(popups: List<FloatingDamagePopup>) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val wPx = with(LocalDensity.current) { maxWidth.toPx() }
        val hPx = with(LocalDensity.current) { maxHeight.toPx() }
        for (p in popups) {
            if (p.screenX < -0.08f || p.screenX > 1.08f || p.screenY < -0.08f || p.screenY > 1.08f) continue
            val t = (p.age / p.maxAge.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
            val alpha = when {
                t < 0.15f -> t / 0.15f
                t > 0.65f -> ((1f - t) / 0.35f).coerceIn(0f, 1f)
                else -> 1f
            }
            val popScale = when {
                t < 0.18f -> 0.55f + (t / 0.18f) * (if (p.isCrit) 0.85f else 0.65f)
                else -> (if (p.isCrit) 1.32f else 1.12f) - (t - 0.18f) * 0.30f
            }
            val risePx = t * (if (p.isCrit) 96f else 68f)
            val xPx = (p.screenX * wPx - 48f).roundToInt()
            val yPx = (p.screenY * hPx - risePx - 24f).roundToInt()
            Text(
                text = p.text,
                fontFamily = BungeeFontFamily,
                fontSize = if (p.isCrit) 22.sp else 16.sp,
                color = Color(p.colorHex).copy(alpha = alpha),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium.copy(
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = alpha * 0.92f),
                        offset = Offset(3f, 4f),
                        blurRadius = 5f
                    )
                ),
                modifier = Modifier
                    .offset { IntOffset(xPx, yPx) }
                    .scale(popScale)
            )
        }
    }
}

@Composable
private fun ComboChip(combo: Int, rank: String, color: Color) {
    val rankLabel = rank.ifBlank { if (combo >= 10) "SSS" else if (combo >= 7) "SS" else if (combo >= 5) "S" else if (combo >= 4) "A" else if (combo >= 3) "B" else "C" }
    val rankColor = when (rankLabel) {
        "SSS", "SSS!" -> Color(0xFFFFD700)
        "SS" -> Color(0xFFFF4D94)
        "S" -> Color(0xFF00E5FF)
        "A" -> Color(0xFFC06CFF)
        else -> Color.White
    }
    Surface(
        color = color.copy(alpha = 0.92f),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.border(1.5.dp, rankColor, RoundedCornerShape(8.dp))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(
                text = rankLabel,
                fontFamily = BungeeFontFamily,
                fontSize = 13.sp,
                color = rankColor
            )
            Text(
                text = "${combo}x HIT!",
                fontFamily = BungeeFontFamily,
                fontSize = 10.5.sp,
                color = Color.White
            )
        }
    }
}

@Composable
private fun HudIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    testTag: String,
    tint: Color = Color.White,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .testTag(testTag)
            .background(TwilightGlass, CircleShape)
            .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}
