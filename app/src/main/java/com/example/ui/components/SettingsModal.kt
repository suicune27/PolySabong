package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.BreedCatalog
import com.example.game.GraphicsQuality
import com.example.game.MatchHistoryEntry
import com.example.game.MetaState
import com.example.ui.theme.ArenaGold
import com.example.ui.theme.BungeeFontFamily
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.FiestaEmerald
import com.example.ui.theme.RoosterCrimson
import com.example.ui.theme.RubikFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TwilightBase
import com.example.ui.theme.TwilightGlass
import com.example.ui.theme.TwilightSurface
import com.example.ui.theme.TwilightSurfaceHigh
import kotlin.math.roundToInt

@Composable
fun SettingsModal(
    meta: MetaState,
    onSetGraphicsQuality: (GraphicsQuality) -> Unit,
    onSetCameraShakeScale: (Float) -> Unit,
    onToggleHaptics: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleBgmMute: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }
    val activeQuality = GraphicsQuality.fromLevel(meta.graphicsQuality)
    val shakePercent = (meta.cameraShakeScale * 100).roundToInt()

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xC80F071C))
            .padding(16.dp)
    ) {
        Surface(
            color = TwilightSurface,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 500.dp)
                .border(2.dp, CyberCyan, RoundedCornerShape(22.dp))
                .testTag("settings_modal")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(22.dp))
                        Text("GAME SETTINGS", fontFamily = BungeeFontFamily, fontSize = 18.sp, color = ArenaGold)
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .testTag("close_settings_button")
                            .background(TwilightGlass, CircleShape)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close settings", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }

                // Graphics Quality Selector
                Surface(
                    color = TwilightSurfaceHigh,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("GRAPHICS QUALITY", fontFamily = ChakraPetchFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White)
                            Text(
                                text = when (activeQuality) {
                                    GraphicsQuality.LOW -> "Smooth FPS • Light VFX"
                                    GraphicsQuality.MEDIUM -> "Balanced • Weather On"
                                    GraphicsQuality.HIGH -> "Full VFX • Spotlights"
                                },
                                fontFamily = RubikFontFamily,
                                fontSize = 10.sp,
                                color = CyberCyan
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            GraphicsQuality.entries.forEach { q ->
                                val selected = activeQuality == q
                                Surface(
                                    color = if (selected) CyberCyan else TwilightGlass,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .border(1.5.dp, if (selected) Color.White else Color.White.copy(alpha = 0.22f), RoundedCornerShape(10.dp))
                                        .clickable { onSetGraphicsQuality(q) }
                                        .testTag("graphics_${q.label.lowercase()}")
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                        Text(
                                            text = q.label,
                                            fontFamily = BungeeFontFamily,
                                            fontSize = 12.sp,
                                            color = if (selected) TwilightBase else Color.White,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Camera Shake Intensity Slider
                Surface(
                    color = TwilightSurfaceHigh,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("CAMERA SHAKE", fontFamily = ChakraPetchFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White)
                            Text(
                                text = if (shakePercent == 0) "OFF" else "$shakePercent%",
                                fontFamily = BungeeFontFamily,
                                fontSize = 12.sp,
                                color = if (shakePercent == 0) TextMuted else ArenaGold
                            )
                        }
                        Slider(
                            value = meta.cameraShakeScale.coerceIn(0f, 1.5f),
                            onValueChange = onSetCameraShakeScale,
                            valueRange = 0f..1.5f,
                            colors = SliderDefaults.colors(
                                thumbColor = ArenaGold,
                                activeTrackColor = CyberCyan,
                                inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("camera_shake_slider")
                        )
                    }
                }

                // Audio & Haptics Quick Toggles
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsTogglePill(
                        label = "HAPTICS",
                        active = meta.hapticsEnabled,
                        icon = Icons.Rounded.Vibration,
                        activeColor = FiestaEmerald,
                        testTag = "settings_haptics_toggle",
                        onClick = onToggleHaptics,
                        modifier = Modifier.weight(1f)
                    )
                    SettingsTogglePill(
                        label = "MUSIC",
                        active = !meta.bgmMuted,
                        icon = if (meta.bgmMuted) Icons.Rounded.MusicOff else Icons.Rounded.MusicNote,
                        activeColor = CyberCyan,
                        testTag = "settings_bgm_toggle",
                        onClick = onToggleBgmMute,
                        modifier = Modifier.weight(1f)
                    )
                    SettingsTogglePill(
                        label = "SFX",
                        active = !meta.muted,
                        icon = if (meta.muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        activeColor = ArenaGold,
                        testTag = "settings_sfx_toggle",
                        onClick = onToggleMute,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Match Stats & Recent History
                val decodedHistory = meta.recentHistory.mapNotNull { MatchHistoryEntry.decode(it) }
                Surface(
                    color = TwilightSurfaceHigh,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ArenaGold.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                        .testTag("match_history_card")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "MATCH STATS",
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = ArenaGold
                            )
                            Text(
                                text = "${meta.totalMatches} PLAYED • ${meta.totalWins} WINS • BEST ${meta.bestStreak}",
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = CyberCyan
                            )
                        }
                        if (decodedHistory.isEmpty()) {
                            Text(
                                text = "Finish a match to record your streak and recent results.",
                                fontFamily = RubikFontFamily,
                                fontSize = 10.5.sp,
                                color = TextSecondary
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                decodedHistory.take(4).forEach { entry ->
                                    val p2Name = BreedCatalog.byId(entry.p2BreedId).name.uppercase()
                                    val chipColor = if (entry.won) FiestaEmerald else RoosterCrimson
                                    Surface(
                                        color = chipColor.copy(alpha = 0.18f),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .border(1.dp, chipColor.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 5.dp)
                                        ) {
                                            Text(
                                                text = if (entry.won) "WIN" else "LOSS",
                                                fontFamily = BungeeFontFamily,
                                                fontSize = 9.5.sp,
                                                color = chipColor
                                            )
                                            Text(
                                                text = "vs $p2Name",
                                                fontFamily = ChakraPetchFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 8.sp,
                                                color = Color.White,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                Button(
                    onClick = onClose,
                    colors = ButtonDefaults.buttonColors(containerColor = RoosterCrimson, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .border(1.5.dp, ArenaGold, RoundedCornerShape(12.dp))
                        .testTag("settings_done_button")
                ) {
                    Text("DONE", fontFamily = BungeeFontFamily, fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
private fun SettingsTogglePill(
    label: String,
    active: Boolean,
    icon: ImageVector,
    activeColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (active) activeColor.copy(alpha = 0.22f) else TwilightGlass,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .minimumInteractiveComponentSize()
            .border(1.5.dp, if (active) activeColor else Color.White.copy(alpha = 0.22f), RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            Icon(icon, contentDescription = label, tint = if (active) activeColor else TextSecondary, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                fontFamily = ChakraPetchFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.5.sp,
                color = if (active) Color.White else TextSecondary
            )
        }
    }
}
