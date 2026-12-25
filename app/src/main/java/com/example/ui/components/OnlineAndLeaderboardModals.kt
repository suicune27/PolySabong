package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SportsKabaddi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.ArenaTheme
import com.example.game.AuthState
import com.example.game.BreedCatalog
import com.example.game.LeaderboardEntryUi
import com.example.game.PvpRoomSummary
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
import com.example.ui.theme.TwilightSurface
import com.example.ui.theme.TwilightSurfaceHigh

@Composable
fun OnlinePvpLobbyModal(
    authState: AuthState,
    openRooms: List<PvpRoomSummary>,
    activeRoom: PvpRoomSummary?,
    isMatchmaking: Boolean,
    matchmakingSeconds: Int,
    lobbyMessage: String,
    onFindMatch: () -> Unit,
    onCancelMatchmaking: () -> Unit,
    onCreateRoom: () -> Unit,
    onJoinRoom: (String) -> Unit,
    onLeaveRoom: () -> Unit,
    onLaunchLocalDuel: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler {
        if (isMatchmaking) onCancelMatchmaking()
        onClose()
    }
    var roomCodeInput by remember { mutableStateOf("") }
    var showPrivate by remember { mutableStateOf(false) }

    val mmStr = remember(matchmakingSeconds) {
        val m = matchmakingSeconds / 60
        val s = matchmakingSeconds % 60
        "${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD20E071C))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        Surface(
            color = TwilightSurface,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 820.dp)
                .border(2.dp, if (isMatchmaking) ArenaGold else CyberCyan, RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Public, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "ONLINE 1V1 MATCHMAKING",
                                fontFamily = BungeeFontFamily,
                                fontSize = 18.sp,
                                color = CyberCyan
                            )
                            Text(
                                text = if (authState.isTestAccount) {
                                    "Google Sign-In required for real-time player matchmaking"
                                } else {
                                    "Auto-pairs you with a real player • Live Firestore queue"
                                },
                                fontFamily = RubikFontFamily,
                                fontSize = 10.5.sp,
                                color = TextSecondary
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = FiestaEmerald.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.border(1.dp, FiestaEmerald.copy(alpha = 0.65f), RoundedCornerShape(50))
                        ) {
                            Text(
                                text = "${openRooms.size} IN QUEUE",
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.5.sp,
                                color = FiestaEmerald,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                if (isMatchmaking) onCancelMatchmaking()
                                onClose()
                            },
                            modifier = Modifier.testTag("close_online_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close online lobby", tint = Color.White)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                when {
                    isMatchmaking -> {
                        Surface(
                            color = Color(0xFF190F2E),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(2.dp, ArenaGold, RoundedCornerShape(18.dp))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(18.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(54.dp)) {
                                        CircularProgressIndicator(
                                            color = ArenaGold,
                                            trackColor = CyberCyan.copy(alpha = 0.22f),
                                            strokeWidth = 4.dp,
                                            modifier = Modifier.size(54.dp)
                                        )
                                        Icon(
                                            Icons.Rounded.SportsKabaddi,
                                            contentDescription = null,
                                            tint = CyberCyan,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "FINDING RIVAL...",
                                            fontFamily = BungeeFontFamily,
                                            fontSize = 20.sp,
                                            color = ArenaGold
                                        )
                                        Text(
                                            text = "Elapsed $mmStr • Auto-starting when a real player joins",
                                            fontFamily = ChakraPetchFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.5.sp,
                                            color = CyberCyan
                                        )
                                        activeRoom?.let {
                                            Text(
                                                text = "Queue Slot ${it.roomCode} • ${ArenaTheme.byId(it.arenaId).label}",
                                                fontFamily = RubikFontFamily,
                                                fontSize = 10.sp,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                }
                                OutlinedButton(
                                    onClick = onCancelMatchmaking,
                                    border = BorderStroke(1.5.dp, RoosterCrimson),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(48.dp).testTag("cancel_matchmaking_button")
                                ) {
                                    Text("CANCEL", fontFamily = BungeeFontFamily, fontSize = 12.sp, color = RoosterCrimson)
                                }
                            }
                        }
                    }

                    activeRoom != null && activeRoom.status == "waiting" -> {
                        Surface(
                            color = Color(0xFF1A1030),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(2.dp, ArenaGold, RoundedCornerShape(16.dp))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    CircularProgressIndicator(color = ArenaGold, modifier = Modifier.size(28.dp))
                                    Column {
                                        Text(
                                            text = "PRIVATE CODE: ${activeRoom.roomCode}",
                                            fontFamily = BungeeFontFamily,
                                            fontSize = 22.sp,
                                            color = ArenaGold
                                        )
                                        Text(
                                            text = "Share this code with your friend • ${ArenaTheme.byId(activeRoom.arenaId).label}",
                                            fontFamily = RubikFontFamily,
                                            fontSize = 12.sp,
                                            color = TextSecondary
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = onLeaveRoom,
                                    border = BorderStroke(1.5.dp, RoosterCrimson),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("CANCEL", fontFamily = BungeeFontFamily, fontSize = 12.sp, color = RoosterCrimson)
                                }
                            }
                        }
                    }

                    else -> {
                        // Primary Quick Match Hero Card
                        Surface(
                            color = Color(0xFF18102C),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.8.dp, CyberCyan.copy(alpha = 0.72f), RoundedCornerShape(18.dp))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "RANKED QUICK MATCH",
                                        fontFamily = BungeeFontFamily,
                                        fontSize = 17.sp,
                                        color = ArenaGold
                                    )
                                    Text(
                                        text = "Instant 1v1 pairing with real players. +40 Trophies per victory!",
                                        fontFamily = RubikFontFamily,
                                        fontSize = 11.sp,
                                        color = TextSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Button(
                                    onClick = onFindMatch,
                                    enabled = !authState.isTestAccount,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = FiestaEmerald,
                                        contentColor = TwilightBase
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .height(54.dp)
                                        .testTag("find_match_button")
                                ) {
                                    Icon(Icons.Rounded.SportsKabaddi, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(7.dp))
                                    Text("FIND MATCH", fontFamily = BungeeFontFamily, fontSize = 14.sp)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showPrivate = !showPrivate },
                                border = BorderStroke(1.2.dp, CyberCyan.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("toggle_private_room_button")
                            ) {
                                Icon(Icons.Rounded.AddCircle, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (showPrivate) "HIDE PRIVATE ROOM" else "PLAY WITH FRIEND",
                                    fontFamily = ChakraPetchFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp,
                                    color = CyberCyan
                                )
                            }
                            OutlinedButton(
                                onClick = onLaunchLocalDuel,
                                border = BorderStroke(1.2.dp, ArenaGold),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("lobby_play_local_button")
                            ) {
                                Icon(Icons.Rounded.Groups, contentDescription = null, tint = ArenaGold, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "2P LOCAL DUEL",
                                    fontFamily = ChakraPetchFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = ArenaGold,
                                    fontSize = 10.5.sp
                                )
                            }
                        }

                        if (showPrivate) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                color = Color(0xFF1A102C),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Button(
                                        onClick = onCreateRoom,
                                        enabled = !authState.isTestAccount,
                                        colors = ButtonDefaults.buttonColors(containerColor = FiestaOrange, contentColor = Color.White),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.height(48.dp).testTag("create_room_button")
                                    ) {
                                        Text("HOST CODE", fontFamily = BungeeFontFamily, fontSize = 11.sp)
                                    }
                                    OutlinedTextField(
                                        value = roomCodeInput,
                                        onValueChange = { roomCodeInput = it.uppercase().filter { ch -> ch in 'A'..'Z' }.take(4) },
                                        label = { Text("Code", fontFamily = ChakraPetchFontFamily) },
                                        placeholder = { Text("ABCD") },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = CyberCyan,
                                            unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White
                                        ),
                                        modifier = Modifier.weight(1f).testTag("room_code_input")
                                    )
                                    Button(
                                        onClick = { onJoinRoom(roomCodeInput) },
                                        enabled = !authState.isTestAccount && roomCodeInput.length == 4,
                                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = TwilightBase),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.height(48.dp).testTag("join_room_button")
                                    ) {
                                        Text("JOIN", fontFamily = BungeeFontFamily, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                if (lobbyMessage.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = Color(0xFF1A102B),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ArenaGold.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    ) {
                        Text(
                            text = lobbyMessage,
                            fontFamily = RubikFontFamily,
                            fontSize = 11.sp,
                            color = Color.White,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LeaderboardModal(
    entries: List<LeaderboardEntryUi>,
    currentUserId: String,
    isLoading: Boolean,
    isTestAccount: Boolean,
    onRefresh: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD20E071C))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        Surface(
            color = TwilightSurface,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .border(2.dp, ArenaGold, RoundedCornerShape(24.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = ArenaGold, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "CLOUD LEADERBOARD",
                                fontFamily = BungeeFontFamily,
                                fontSize = 19.sp,
                                color = ArenaGold
                            )
                            Text(
                                text = if (isTestAccount) "Offline preview • Sign in with Google to compete globally" else "Ranked by Trophies (Online Win +40 • AI Win +15 • Breed +10)",
                                fontFamily = RubikFontFamily,
                                fontSize = 10.5.sp,
                                color = TextSecondary
                            )
                        }
                    }
                    Row {
                        IconButton(onClick = onRefresh, modifier = Modifier.testTag("refresh_leaderboard_button")) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh leaderboard", tint = CyberCyan)
                        }
                        IconButton(onClick = onClose, modifier = Modifier.testTag("close_leaderboard_button")) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close leaderboard", tint = Color.White)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = ArenaGold)
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (entries.isEmpty()) {
                            Text(
                                text = "No champions ranked yet. Win a match to claim #1!",
                                fontFamily = RubikFontFamily,
                                fontSize = 12.sp,
                                color = TextMuted,
                                modifier = Modifier.padding(16.dp)
                            )
                        } else {
                            entries.forEach { entry ->
                                val isMe = entry.userId == currentUserId
                                val breed = BreedCatalog.byId(entry.favoriteBreedId)
                                val rankColor = when (entry.rank) {
                                    1 -> Color(0xFFFFD700)
                                    2 -> Color(0xFFD8E1EC)
                                    3 -> Color(0xFFFFA04D)
                                    else -> TextMuted
                                }
                                Surface(
                                    color = if (isMe) Color(0xFF332056) else Color(0xFF1C132E),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(
                                            width = if (isMe) 1.5.dp else 1.dp,
                                            color = if (isMe) ArenaGold else Color.White.copy(alpha = 0.12f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(rankColor.copy(alpha = 0.22f))
                                                .border(1.2.dp, rankColor, CircleShape)
                                        ) {
                                            Text(
                                                text = "#${entry.rank}",
                                                fontFamily = BungeeFontFamily,
                                                fontSize = 11.sp,
                                                color = rankColor
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(breed.uiColor)
                                        ) {
                                            Icon(Icons.Rounded.SportsKabaddi, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = entry.displayName + if (isMe) " (YOU)" else "",
                                                fontFamily = ChakraPetchFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = if (isMe) ArenaGold else Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Online W: ${entry.onlineWins} • AI W: ${entry.totalWins} • ${breed.name}",
                                                fontFamily = RubikFontFamily,
                                                fontSize = 10.sp,
                                                color = TextSecondary
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = ArenaGold, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "${entry.trophies}",
                                                fontFamily = BungeeFontFamily,
                                                fontSize = 14.sp,
                                                color = ArenaGold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
