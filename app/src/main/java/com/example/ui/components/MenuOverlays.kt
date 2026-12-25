package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Egg
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SportsKabaddi
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Yard
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.game.GraphicsQuality
import kotlin.math.roundToInt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.game.AiDifficulty
import com.example.game.ArenaTheme
import com.example.game.AuthState
import com.example.game.BreedAccessory
import com.example.game.BreedCatalog
import com.example.game.BreedRarity
import com.example.game.HudSnapshot
import com.example.game.MetaState
import com.example.game.RoosterBreed
import com.example.game.render.RoosterTurntableView
import com.example.ui.theme.ArenaGold
import com.example.ui.theme.BungeeFontFamily
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.FiestaEmerald
import com.example.ui.theme.FiestaOrange
import com.example.ui.theme.RoosterCrimson
import com.example.ui.theme.RubikFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TwilightBase
import com.example.ui.theme.TwilightGlass
import com.example.ui.theme.TwilightSurface
import com.example.ui.theme.TwilightSurfaceHigh

@Composable
fun MainMenuOverlay(
    meta: MetaState,
    authState: AuthState,
    difficulty: AiDifficulty,
    onSelectDifficulty: (AiDifficulty) -> Unit,
    onSelectArena: (ArenaTheme) -> Unit,
    onPlayAi: () -> Unit,
    onPlayTournament: () -> Unit = {},
    onPlayLocal: () -> Unit,
    onPlayDojo: () -> Unit,
    onOpenOnline: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenCoop: () -> Unit,
    onOpenFarm: () -> Unit,
    onOpenMarket: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onToggleMute: () -> Unit,
    onToggleBgmMute: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeBreed = BreedCatalog.byId(meta.selectedP1BreedId)
    val activeStar = meta.starFor(activeBreed.id)
    val selectedArena = ArenaTheme.byId(meta.selectedArenaId)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0x9A140B24), Color(0x26140B24), Color(0xBD140B24))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Utility Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    color = TwilightGlass,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.border(1.5.dp, ArenaGold, RoundedCornerShape(50))
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
                        Icon(Icons.Rounded.MonetizationOn, contentDescription = "Trophy Coins", tint = ArenaGold, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("${meta.coins}", fontFamily = BungeeFontFamily, fontSize = 13.sp, color = ArenaGold)
                    }
                }

                Surface(
                    color = TwilightGlass,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .border(1.dp, ArenaGold.copy(alpha = 0.65f), RoundedCornerShape(50))
                        .clickable { onOpenLeaderboard() }
                        .testTag("open_leaderboard_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = "Leaderboard", tint = ArenaGold, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("${meta.trophies()}", fontFamily = ChakraPetchFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color.White)
                    }
                }

                if (meta.currentStreak > 0 || meta.bestStreak > 0) {
                    val hot = meta.currentStreak >= 2
                    val streakColor = if (hot) Color(0xFFFF7A18) else FiestaEmerald
                    Surface(
                        color = TwilightGlass,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .border(1.2.dp, streakColor, RoundedCornerShape(50))
                            .testTag("win_streak_badge")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = "Win streak",
                                tint = streakColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = if (meta.currentStreak > 0) "${meta.currentStreak} STREAK" else "BEST ${meta.bestStreak}",
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = streakColor
                            )
                        }
                    }
                }

                Surface(
                    color = TwilightGlass,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.border(1.dp, if (authState.isTestAccount) TextMuted else CyberCyan.copy(alpha = 0.8f), RoundedCornerShape(50))
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = if (authState.isTestAccount) ArenaGold else CyberCyan, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = authState.displayName.ifBlank { "Fighter" },
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Surface(
                    color = TwilightGlass,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .border(1.5.dp, activeBreed.rarity.color, RoundedCornerShape(50))
                        .clickable { onOpenCoop() }
                        .testTag("open_coop_pill")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(activeBreed.uiColor))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "${activeBreed.name.uppercase()} ★$activeStar",
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                            color = activeBreed.rarity.color
                        )
                    }
                }

                IconButton(
                    onClick = onToggleBgmMute,
                    modifier = Modifier
                        .testTag("menu_bgm_button")
                        .background(TwilightGlass, CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                ) {
                    Icon(
                        imageVector = if (meta.bgmMuted) Icons.Rounded.MusicOff else Icons.Rounded.MusicNote,
                        contentDescription = if (meta.bgmMuted) "Unmute music" else "Mute music",
                        tint = if (meta.bgmMuted) TextMuted else CyberCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier
                        .testTag("menu_mute_button")
                        .background(TwilightGlass, CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                ) {
                    Icon(
                        imageVector = if (meta.muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = if (meta.muted) "Unmute audio" else "Mute audio",
                        tint = if (meta.muted) RoosterCrimson else ArenaGold,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .testTag("menu_settings_button")
                        .background(TwilightGlass, CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Graphics and camera settings",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .testTag("sign_out_button")
                        .background(TwilightGlass, CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Sign out", tint = TextSecondary, modifier = Modifier.size(17.dp))
                }
            }
        }

        // Main Landscape Split Content
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 52.dp, bottom = 10.dp, start = 22.dp, end = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left Column: Emblem + Arena Picker
            Column(
                modifier = Modifier
                    .weight(0.95f)
                    .padding(end = 12.dp),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = "POLY\nSABONG",
                    fontFamily = BungeeFontFamily,
                    fontSize = 38.sp,
                    lineHeight = 38.sp,
                    color = ArenaGold,
                    style = MaterialTheme.typography.displayLarge.copy(
                        shadow = Shadow(color = RoosterCrimson, offset = Offset(0f, 5f), blurRadius = 3f)
                    )
                )
                Surface(
                    color = RoosterCrimson,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .border(1.5.dp, ArenaGold, RoundedCornerShape(6.dp))
                ) {
                    Text(
                        text = "KUNG-FU ARENA",
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 2.2.sp,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "SELECT 3D ARENA",
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.5.sp,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    ArenaTheme.entries.forEach { arena ->
                        val active = arena.id == selectedArena.id
                        Surface(
                            color = if (active) arena.uiColor else TwilightGlass,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .border(1.dp, if (active) Color.White else arena.uiColor.copy(alpha = 0.55f), RoundedCornerShape(50))
                                .clickable { onSelectArena(arena) }
                                .testTag("arena_${arena.id}")
                        ) {
                            Text(
                                text = arena.label.substringBefore(" ").uppercase(),
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = if (active) TwilightBase else Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Right Landscape Command Deck
            Column(
                modifier = Modifier
                    .weight(1.05f)
                    .widthIn(max = 440.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                    AiDifficulty.entries.forEach { diff ->
                        val selected = difficulty == diff
                        Surface(
                            color = if (selected) ArenaGold else TwilightGlass,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .border(1.5.dp, if (selected) Color.White else Color.White.copy(alpha = 0.25f), RoundedCornerShape(50))
                                .clickable { onSelectDifficulty(diff) }
                                .testTag("diff_${diff.name.lowercase()}")
                        ) {
                            Text(
                                text = "${diff.label.uppercase()} +${diff.coinReward}",
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.5.sp,
                                textAlign = TextAlign.Center,
                                color = if (selected) TwilightBase else Color.White,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Button(
                        onClick = onPlayAi,
                        colors = ButtonDefaults.buttonColors(containerColor = RoosterCrimson, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .border(2.dp, ArenaGold, RoundedCornerShape(14.dp))
                            .testTag("play_ai_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("VS AI", fontFamily = BungeeFontFamily, fontSize = 13.5.sp)
                    }
                    Button(
                        onClick = onPlayTournament,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB5179E), contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.08f)
                            .height(48.dp)
                            .border(2.dp, ArenaGold, RoundedCornerShape(14.dp))
                            .testTag("play_tournament_button")
                    ) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = ArenaGold, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ARCADE 4", fontFamily = BungeeFontFamily, fontSize = 12.5.sp, color = ArenaGold)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    ModeButton(
                        title = "ONLINE 1V1",
                        subtitle = "Live Rooms",
                        icon = Icons.Rounded.Public,
                        accent = CyberCyan,
                        testTag = "open_online_button",
                        onClick = onOpenOnline,
                        modifier = Modifier.weight(1f)
                    )
                    ModeButton(
                        title = "2P DUEL",
                        subtitle = "Same Device",
                        icon = Icons.Rounded.Groups,
                        accent = FiestaOrange,
                        testTag = "play_local_button",
                        onClick = onPlayLocal,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    OutlinedButton(
                        onClick = onOpenMarket,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0xCC3B1D4E), contentColor = ArenaGold),
                        border = BorderStroke(1.5.dp, FiestaOrange),
                        modifier = Modifier.weight(0.95f).height(48.dp).testTag("open_market_button")
                    ) {
                        Icon(Icons.Rounded.Egg, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("EGGS", fontFamily = ChakraPetchFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    }
                    OutlinedButton(
                        onClick = onOpenFarm,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0xCC183A26), contentColor = FiestaEmerald),
                        border = BorderStroke(1.5.dp, FiestaEmerald),
                        modifier = Modifier.weight(0.95f).height(48.dp).testTag("open_farm_button")
                    ) {
                        Icon(Icons.Rounded.Yard, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("FARM", fontFamily = ChakraPetchFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    }
                    OutlinedButton(
                        onClick = onOpenCoop,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = TwilightGlass, contentColor = ArenaGold),
                        border = BorderStroke(1.5.dp, ArenaGold),
                        modifier = Modifier.weight(1.1f).height(48.dp).testTag("open_coop_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("${meta.unlockedBreedIds.size}/${BreedCatalog.ALL.size}", fontFamily = ChakraPetchFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    }
                    OutlinedButton(
                        onClick = onPlayDojo,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = TwilightGlass, contentColor = CyberCyan),
                        border = BorderStroke(1.5.dp, CyberCyan),
                        modifier = Modifier.weight(0.92f).height(48.dp).testTag("play_dojo_button")
                    ) {
                        Icon(Icons.Rounded.FitnessCenter, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("DOJO", fontFamily = ChakraPetchFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeButton(
    title: String, subtitle: String, icon: ImageVector, accent: Color,
    testTag: String, onClick: () -> Unit, modifier: Modifier = Modifier
) {
    Surface(
        color = TwilightGlass,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .height(50.dp)
            .border(1.5.dp, accent, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(title, fontFamily = BungeeFontFamily, fontSize = 11.5.sp, color = Color.White)
                Text(subtitle, fontFamily = RubikFontFamily, fontSize = 9.sp, color = TextSecondary)
            }
        }
    }
}

@Composable
fun VictoryOverlay(
    hud: HudSnapshot,
    onRematch: () -> Unit,
    onMainMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.fillMaxSize().background(Color(0xAA12091F)).padding(16.dp)
    ) {
        Surface(
            color = TwilightSurface,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp).border(2.5.dp, ArenaGold, RoundedCornerShape(24.dp))
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp), modifier = Modifier.padding(22.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(72.dp).clip(CircleShape).background(Brush.radialGradient(listOf(ArenaGold, FiestaOrange)))
                    ) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = "Trophy", tint = TwilightBase, modifier = Modifier.size(40.dp))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(color = TwilightSurfaceHigh, shape = RoundedCornerShape(50), modifier = Modifier.border(1.dp, ArenaGold, RoundedCornerShape(50))) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                            Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = ArenaGold, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("+${hud.lastCoinsEarned}", fontFamily = BungeeFontFamily, fontSize = 14.sp, color = ArenaGold)
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(hud.winnerLabel.ifEmpty { "MATCH OVER" }, fontFamily = BungeeFontFamily, fontSize = 24.sp, color = ArenaGold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("P1: ${hud.p1Rounds}", fontFamily = ChakraPetchFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = hud.p1Breed.uiColor)
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = ArenaGold, modifier = Modifier.size(14.dp))
                        Text("P2: ${hud.p2Rounds}", fontFamily = ChakraPetchFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = hud.p2Breed.uiColor)
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onRematch,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (hud.tournamentAdvanceReady) FiestaEmerald else RoosterCrimson,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp).border(1.5.dp, ArenaGold, RoundedCornerShape(12.dp)).testTag("rematch_button")
                        ) {
                            Icon(
                                imageVector = if (hud.tournamentAdvanceReady) Icons.Rounded.PlayArrow else Icons.Rounded.Replay,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (hud.tournamentAdvanceReady) "STAGE ${hud.tournamentStage + 1}" else "REMATCH",
                                fontFamily = BungeeFontFamily,
                                fontSize = 13.sp
                            )
                        }
                        OutlinedButton(
                            onClick = onMainMenu,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.35f)),
                            modifier = Modifier.weight(0.85f).height(48.dp).testTag("victory_menu_button")
                        ) {
                            Text("MENU", fontFamily = ChakraPetchFontFamily, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

private enum class CoopSort(val label: String) {
    RARITY("RARITY"),
    POWER("POWER"),
    OWNED("OWNED")
}

@Composable
fun CoopBreedsModal(
    meta: MetaState,
    onSelectOrUnlock: (RoosterBreed, Boolean) -> Unit,
    onOpenMarket: () -> Unit,
    onOpenFarm: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }
    var selectingP2 by remember { mutableStateOf(false) }
    var rarityFilter by remember { mutableStateOf<BreedRarity?>(null) }
    var sortMode by remember { mutableStateOf(CoopSort.RARITY) }
    var previewBreedId by remember(selectingP2) {
        mutableStateOf(if (selectingP2) meta.selectedP2BreedId else meta.selectedP1BreedId)
    }

    val previewBreed = BreedCatalog.byId(previewBreedId)
    val previewStar = meta.starFor(previewBreed.id)
    val previewElement = meta.elementFor(previewBreed.id)

    val filteredBreeds = remember(rarityFilter, sortMode, meta.unlockedBreedIds) {
        val base = if (rarityFilter == null) BreedCatalog.ALL else BreedCatalog.ALL.filter { it.rarity == rarityFilter }
        when (sortMode) {
            CoopSort.RARITY -> base.sortedByDescending { it.rarity.ordinal }
            CoopSort.POWER -> base.sortedByDescending { it.powerRating + it.speedRating + it.staminaRating }
            CoopSort.OWNED -> base.sortedByDescending { (it.id in meta.unlockedBreedIds).compareTo(false) * 10 + it.rarity.ordinal }
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD20F071C))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Surface(
            color = TwilightSurface,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 940.dp)
                .border(2.dp, ArenaGold, RoundedCornerShape(22.dp))
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ROOSTER COOP (${meta.unlockedBreedIds.size}/${BreedCatalog.ALL.size})",
                        fontFamily = BungeeFontFamily,
                        fontSize = 17.sp,
                        color = ArenaGold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            color = Color(0xCC183A26),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .border(1.dp, FiestaEmerald, RoundedCornerShape(50))
                                .clickable { onOpenFarm() }
                                .testTag("coop_open_farm_button")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Icon(Icons.Rounded.Yard, contentDescription = "Open farm", tint = FiestaEmerald, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("FARM", fontFamily = ChakraPetchFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = FiestaEmerald)
                            }
                        }
                        Surface(
                            color = if (!selectingP2) RoosterCrimson else TwilightSurfaceHigh,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.minimumInteractiveComponentSize().clickable { selectingP2 = false }.testTag("coop_tab_p1")
                        ) {
                            Text("P1", fontFamily = ChakraPetchFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color.White, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                        }
                        Surface(
                            color = if (selectingP2) CyberCyan else TwilightSurfaceHigh,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.minimumInteractiveComponentSize().clickable { selectingP2 = true }.testTag("coop_tab_p2")
                        ) {
                            Text("P2", fontFamily = ChakraPetchFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = if (selectingP2) TwilightBase else Color.White, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                        }
                        IconButton(onClick = onClose, modifier = Modifier.testTag("close_coop_button")) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close coop", tint = Color.White)
                        }
                    }
                }

                // Filter & Sort Strip
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChipPill("ALL", rarityFilter == null, ArenaGold) { rarityFilter = null }
                    BreedRarity.entries.forEach { r ->
                        FilterChipPill(r.label.take(3), rarityFilter == r, r.color) { rarityFilter = r }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        color = TwilightSurfaceHigh,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .border(1.dp, CyberCyan.copy(alpha = 0.7f), RoundedCornerShape(50))
                            .clickable {
                                sortMode = CoopSort.entries[(sortMode.ordinal + 1) % CoopSort.entries.size]
                            }
                            .testTag("coop_sort_toggle")
                    ) {
                        Text(
                            text = "SORT: ${sortMode.label}",
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.5.sp,
                            color = CyberCyan,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Split Body: Left 3D Turntable Spotlight + Right Filtered Grid
                Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Live Spinning 3D Preview Spotlight Panel
                    Surface(
                        color = Color(0xFF160E28),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .width(204.dp)
                            .fillMaxHeight()
                            .border(
                                1.6.dp,
                                if (previewElement != com.example.game.RoosterElement.NONE) previewElement.uiColor else previewBreed.rarity.color.copy(alpha = 0.7f),
                                RoundedCornerShape(16.dp)
                            )
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(color = previewBreed.rarity.color.copy(alpha = 0.22f), shape = RoundedCornerShape(50)) {
                                    Text(
                                        text = "${previewBreed.rarity.label} • ★$previewStar",
                                        fontFamily = ChakraPetchFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 8.5.sp,
                                        color = previewBreed.rarity.color,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                if (previewElement != com.example.game.RoosterElement.NONE) {
                                    Surface(color = previewElement.uiColor, shape = RoundedCornerShape(50)) {
                                        Text(
                                            text = previewElement.label,
                                            fontFamily = BungeeFontFamily,
                                            fontSize = 7.5.sp,
                                            color = TwilightBase,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            AndroidView(
                                factory = { ctx ->
                                    RoosterTurntableView(ctx).apply {
                                        setBreed(previewBreed, previewStar, previewElement)
                                    }
                                },
                                update = { view ->
                                    view.setBreed(previewBreed, previewStar, previewElement)
                                },
                                modifier = Modifier.size(134.dp)
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(previewBreed.name.uppercase(), fontFamily = BungeeFontFamily, fontSize = 15.sp, color = Color.White)
                                Text(
                                    text = if (previewElement != com.example.game.RoosterElement.NONE) previewElement.blessingTitle else previewBreed.title,
                                    fontFamily = RubikFontFamily,
                                    fontSize = 9.sp,
                                    color = if (previewElement != com.example.game.RoosterElement.NONE) previewElement.uiColor else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (previewElement != com.example.game.RoosterElement.NONE) {
                                    Text(
                                        text = previewElement.bonusText,
                                        fontFamily = ChakraPetchFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 8.sp,
                                        color = Color.White.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                StatBar("SPD", previewBreed.speedRating, CyberCyan)
                                StatBar("PWR", previewBreed.powerRating, FiestaOrange)
                                StatBar("STA", previewBreed.staminaRating, FiestaEmerald)
                            }
                        }
                    }

                    // Right Scrollable Breeds List
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        filteredBreeds.chunked(2).forEach { rowItems ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                rowItems.forEach { breed ->
                                    CoopBreedCard(
                                        breed = breed,
                                        starLevel = meta.starFor(breed.id),
                                        element = meta.elementFor(breed.id),
                                        unlocked = selectingP2 || breed.id in meta.unlockedBreedIds,
                                        selected = if (selectingP2) meta.selectedP2BreedId == breed.id else meta.selectedP1BreedId == breed.id,
                                        canAfford = meta.coins >= breed.cost,
                                        onClick = {
                                            previewBreedId = breed.id
                                            if (!selectingP2 && breed.id !in meta.unlockedBreedIds && breed.rarity == BreedRarity.LEGEND) {
                                                onOpenMarket()
                                            } else {
                                                onSelectOrUnlock(breed, selectingP2)
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowItems.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterChipPill(label: String, active: Boolean, color: Color, onClick: () -> Unit) {
    Surface(
        color = if (active) color else TwilightSurfaceHigh,
        shape = RoundedCornerShape(50),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .border(1.dp, color.copy(alpha = if (active) 1f else 0.45f), RoundedCornerShape(50))
            .clickable { onClick() }
    ) {
        Text(
            text = label,
            fontFamily = ChakraPetchFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 9.5.sp,
            color = if (active) TwilightBase else Color.White,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun CoopBreedCard(
    breed: RoosterBreed,
    starLevel: Int,
    element: com.example.game.RoosterElement = com.example.game.RoosterElement.NONE,
    unlocked: Boolean,
    selected: Boolean,
    canAfford: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLegendLocked = !unlocked && breed.rarity == BreedRarity.LEGEND
    val accessoryLabel = when (breed.accessory) {
        BreedAccessory.BOXING_GLOVES -> "Gloves"
        BreedAccessory.GOLDEN_CROWN -> "Crown"
        BreedAccessory.CYBER_VISOR -> "Visor"
        BreedAccessory.NINJA_HEADBAND -> "Headband"
    }

    Surface(
        color = if (selected) TwilightSurfaceHigh else Color(0xFF1C132E),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) breed.rarity.color else breed.rarity.color.copy(alpha = 0.28f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable { onClick() }
            .testTag("breed_card_${breed.id}")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(Brush.linearGradient(listOf(breed.uiColor, breed.uiAccent)))
            ) {
                Icon(
                    imageVector = if (unlocked) Icons.Rounded.SportsKabaddi else Icons.Rounded.Lock,
                    contentDescription = breed.name,
                    tint = Color.White,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = breed.name.uppercase() + if (unlocked) " ★$starLevel" else "",
                    fontFamily = BungeeFontFamily,
                    fontSize = 11.5.sp,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${breed.rarity.label.take(4)} • $accessoryLabel",
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.5.sp,
                        color = breed.rarity.color,
                        maxLines = 1
                    )
                    if (element != com.example.game.RoosterElement.NONE) {
                        Surface(color = element.uiColor.copy(alpha = 0.25f), shape = RoundedCornerShape(4.dp)) {
                            Text(
                                text = element.label,
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 7.5.sp,
                                color = element.uiColor,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp)
                            )
                        }
                    }
                }
            }
            when {
                selected -> Icon(Icons.Rounded.Verified, contentDescription = "Equipped", tint = ArenaGold, modifier = Modifier.size(20.dp))
                unlocked -> Surface(color = breed.uiColor, shape = RoundedCornerShape(6.dp)) {
                    Text("USE", fontFamily = ChakraPetchFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.sp, color = Color.White, modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp))
                }
                isLegendLocked -> Surface(color = Color(0xFF472166), shape = RoundedCornerShape(6.dp)) {
                    Text("EGG", fontFamily = BungeeFontFamily, fontSize = 9.sp, color = BreedRarity.LEGEND.color, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp))
                }
                else -> Surface(color = if (canAfford) ArenaGold else Color(0xFF3E3054), shape = RoundedCornerShape(6.dp)) {
                    Text("${breed.cost}", fontFamily = BungeeFontFamily, fontSize = 9.5.sp, color = if (canAfford) TwilightBase else TextMuted, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp))
                }
            }
        }
    }
}

@Composable
private fun StatBar(label: String, rating: Int, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontFamily = ChakraPetchFontFamily, fontWeight = FontWeight.Bold, fontSize = 8.sp, color = TextMuted, modifier = Modifier.width(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            repeat(5) { idx ->
                Box(modifier = Modifier.width(14.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(if (idx < rating) color else Color.White.copy(alpha = 0.14f)))
            }
        }
    }
}
