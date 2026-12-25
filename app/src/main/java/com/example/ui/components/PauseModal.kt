package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.GameMode
import com.example.game.HudSnapshot
import com.example.ui.theme.ArenaGold
import com.example.ui.theme.BungeeFontFamily
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.FiestaEmerald
import com.example.ui.theme.RoosterCrimson
import com.example.ui.theme.RubikFontFamily
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TwilightBase
import com.example.ui.theme.TwilightGlass
import com.example.ui.theme.TwilightSurface
import com.example.ui.theme.TwilightSurfaceHigh

@Composable
fun PauseModal(
    hud: HudSnapshot,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onOpenSettings: () -> Unit,
    onQuitToMenu: () -> Unit
) {
    BackHandler { onResume() }
    var showMoves by remember { mutableStateOf(false) }

    val subtitle = when (hud.mode) {
        GameMode.TOURNAMENT -> "ARCADE STAGE ${hud.tournamentStage}/${hud.tournamentTotalStages}"
        GameMode.ONLINE_PVP -> "ONLINE 1V1 • ROOM ${hud.onlineRoomCode.ifBlank { "LIVE" }}"
        GameMode.LOCAL_PVP -> "LOCAL 2P DUEL"
        GameMode.PRACTICE_DOJO -> "TRAINING DOJO"
        GameMode.AI_BOT -> "${hud.difficulty.label.uppercase()} VS AI"
    }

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
                .widthIn(max = 520.dp)
                .border(2.dp, ArenaGold, RoundedCornerShape(22.dp))
                .testTag("pause_modal")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Pause,
                            contentDescription = null,
                            tint = ArenaGold,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = "PAUSED",
                                fontFamily = BungeeFontFamily,
                                fontSize = 19.sp,
                                color = ArenaGold
                            )
                            Text(
                                text = subtitle,
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                color = CyberCyan
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { showMoves = !showMoves },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .testTag("pause_moves_toggle")
                            .border(
                                1.5.dp,
                                if (showMoves) CyberCyan else Color.White.copy(alpha = 0.28f),
                                RoundedCornerShape(10.dp)
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MenuBook,
                            contentDescription = "Toggle move guide",
                            tint = if (showMoves) CyberCyan else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (showMoves) "HIDE MOVES" else "MOVE GUIDE",
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = if (showMoves) CyberCyan else Color.White
                        )
                    }
                }

                if (showMoves) {
                    MoveGuideCard(ultimateLabel = hud.p1Ultimate.callout)
                }

                // Primary action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onResume,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FiestaEmerald,
                            contentColor = TwilightBase
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("pause_resume_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("RESUME", fontFamily = BungeeFontFamily, fontSize = 13.sp)
                    }

                    if (hud.mode != GameMode.ONLINE_PVP) {
                        Button(
                            onClick = onRestart,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyberCyan,
                                contentColor = TwilightBase
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("pause_restart_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Replay,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("RESTART", fontFamily = BungeeFontFamily, fontSize = 13.sp)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onOpenSettings,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TwilightSurfaceHigh,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .border(1.5.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                            .testTag("pause_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = CyberCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("SETTINGS", fontFamily = BungeeFontFamily, fontSize = 12.sp)
                    }

                    Button(
                        onClick = onQuitToMenu,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoosterCrimson,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pause_quit_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("QUIT", fontFamily = BungeeFontFamily, fontSize = 12.sp)
                    }
                }

                if (hud.mode == GameMode.ONLINE_PVP) {
                    Text(
                        text = "Online match stays live while paused — resume quickly!",
                        fontFamily = RubikFontFamily,
                        fontSize = 10.5.sp,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun MoveGuideCard(ultimateLabel: String) {
    Surface(
        color = TwilightSurfaceHigh,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, CyberCyan.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
            .testTag("pause_move_guide_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "NINJA MOVE GUIDE",
                fontFamily = ChakraPetchFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = ArenaGold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    MoveRow("PECK (J)", "Fast strike & combo starter", ArenaGold)
                    MoveRow("DASH (K)", "Air/ground ninja burst", CyberCyan)
                    MoveRow("JUMP (Space)", "Double-jump flip parkour", FiestaEmerald)
                    MoveRow("SUB (Q)", "Parry & blink counter", Color(0xFFC06CFF))
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    MoveRow("STAR (E)", "Spinning wind shuriken", CyberCyan)
                    MoveRow("DIVE (R)", "Meteor slam + ground crater", Color(0xFFFF8F3D))
                    MoveRow("ULT (L)", ultimateLabel, Color(0xFFFF4D94))
                    MoveRow("ROPE BOUNCE", "Fast hit springs off ropes!", ArenaGold)
                }
            }
        }
    }
}

@Composable
private fun MoveRow(key: String, desc: String, accent: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            color = TwilightGlass,
            shape = RoundedCornerShape(5.dp),
            modifier = Modifier.border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(5.dp))
        ) {
            Text(
                text = key,
                fontFamily = ChakraPetchFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 8.5.sp,
                color = accent,
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
            )
        }
        Text(
            text = desc,
            fontFamily = RubikFontFamily,
            fontSize = 9.5.sp,
            color = Color.White.copy(alpha = 0.88f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
