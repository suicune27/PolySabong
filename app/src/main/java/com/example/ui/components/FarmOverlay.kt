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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Egg
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Grass
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SportsKabaddi
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.game.BreedCatalog
import com.example.game.MetaState
import com.example.game.RoosterBreed
import com.example.game.RoosterElement
import com.example.game.render.FarmGLSurfaceView
import com.example.ui.theme.ArenaGold
import com.example.ui.theme.BungeeFontFamily
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.FiestaEmerald
import com.example.ui.theme.FiestaOrange
import com.example.ui.theme.RoosterCrimson
import com.example.ui.theme.RubikFontFamily
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TwilightBase
import com.example.ui.theme.TwilightGlass

/**
 * Full-screen interactive 3D Chicken Farm overlay showing every unlocked rooster roaming freely.
 */
@Composable
fun FarmOverlay(
    meta: MetaState,
    blessCost: Int = 50,
    farmMessage: String = "",
    onFeedBreed: (RoosterBreed) -> Boolean,
    onScatterFeed: () -> Boolean,
    onBlessBreed: (RoosterBreed) -> Unit,
    onEquipBreed: (RoosterBreed) -> Unit,
    onOpenMarket: () -> Unit,
    onOpenCoop: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val ownedBreeds = remember(meta.unlockedBreedIds) {
        BreedCatalog.ALL.filter { it.id in meta.unlockedBreedIds }
            .sortedByDescending { it.rarity.ordinal }
    }
    var focusedBreedId by remember { mutableStateOf<String?>(null) }
    val focusedBreed = remember(focusedBreedId, ownedBreeds) {
        ownedBreeds.find { it.id == focusedBreedId }
    }

    val farmView = remember {
        FarmGLSurfaceView(context).apply {
            setFlock(meta.unlockedBreedIds, meta.breedStars, meta.breedElements, meta.selectedP1BreedId)
            setFeedLevel(meta.feedBags)
        }
    }

    LaunchedEffect(meta.unlockedBreedIds, meta.breedStars, meta.breedElements, meta.selectedP1BreedId) {
        farmView.setFlock(meta.unlockedBreedIds, meta.breedStars, meta.breedElements, meta.selectedP1BreedId)
    }

    LaunchedEffect(meta.feedBags) {
        farmView.setFeedLevel(meta.feedBags)
    }

    LaunchedEffect(focusedBreedId) {
        farmView.focusOnBreed(focusedBreedId)
    }

    DisposableEffect(lifecycleOwner, farmView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> farmView.onResume()
                Lifecycle.Event.ON_PAUSE -> farmView.onPause()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed interactive 3D Farm yard
        AndroidView(
            factory = { farmView },
            modifier = Modifier
                .fillMaxSize()
                .testTag("farm_3d_viewport")
        )

        // Subtle top/bottom atmospheric vignette so HUD stays crisp against sunny sky
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp)
                .align(Alignment.TopCenter)
                .background(Brush.verticalGradient(listOf(Color(0x99120A1E), Color.Transparent)))
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xBB120A1E))))
        )

        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = TwilightGlass,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.border(1.5.dp, ArenaGold, RoundedCornerShape(50))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "MY FARM",
                            fontFamily = BungeeFontFamily,
                            fontSize = 14.sp,
                            color = ArenaGold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            color = FiestaEmerald.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "${ownedBreeds.size}/${BreedCatalog.ALL.size} FLOCK",
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = FiestaEmerald,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(5.dp))
                        Surface(
                            color = FiestaEmerald.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Rounded.Grass, contentDescription = "Feed", tint = FiestaEmerald, modifier = Modifier.size(11.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "${meta.feedBags} FEED",
                                    fontFamily = ChakraPetchFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = if (meta.feedBags > 0) FiestaEmerald else FiestaOrange
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = ArenaGold, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "${meta.coins}",
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = ArenaGold
                        )
                    }
                }

                // Overview camera reset pill
                Surface(
                    color = if (focusedBreedId == null) FiestaEmerald else TwilightGlass,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .border(1.dp, FiestaEmerald, RoundedCornerShape(50))
                        .clickable { focusedBreedId = null }
                        .testTag("farm_view_all_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CenterFocusStrong,
                            contentDescription = "View all chickens",
                            tint = if (focusedBreedId == null) TwilightBase else Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "ALL",
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = if (focusedBreedId == null) TwilightBase else Color.White
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Zoom Controls
                IconButton(
                    onClick = { farmView.zoomBy(-2.2f) },
                    modifier = Modifier
                        .background(TwilightGlass, CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape)
                        .testTag("farm_zoom_in")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Zoom in", tint = Color.White, modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = { farmView.zoomBy(2.2f) },
                    modifier = Modifier
                        .background(TwilightGlass, CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape)
                        .testTag("farm_zoom_out")
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Zoom out", tint = Color.White, modifier = Modifier.size(18.dp))
                }

                OutlinedButton(
                    onClick = onOpenMarket,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = TwilightGlass, contentColor = FiestaEmerald),
                    border = BorderStroke(1.dp, FiestaEmerald),
                    modifier = Modifier.height(48.dp).testTag("farm_store_button")
                ) {
                    Icon(Icons.Rounded.Storefront, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("FEED STORE", fontFamily = ChakraPetchFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                }

                OutlinedButton(
                    onClick = onOpenCoop,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = TwilightGlass, contentColor = Color.White),
                    border = BorderStroke(1.dp, ArenaGold.copy(alpha = 0.7f)),
                    modifier = Modifier.height(48.dp).testTag("farm_coop_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp), tint = ArenaGold)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("COOP", fontFamily = ChakraPetchFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .background(TwilightGlass, CircleShape)
                        .border(1.5.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                        .testTag("close_farm_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close farm", tint = Color.White)
                }
            }
        }

        // Bottom Dock: Optional Focused Chicken Inspector + Scrollable Owned Flock Strip
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (farmMessage.isNotBlank()) {
                Surface(
                    color = Color(0xE62E1437),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.border(1.dp, ArenaGold.copy(alpha = 0.8f), RoundedCornerShape(50))
                ) {
                    Text(
                        text = farmMessage,
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp,
                        color = ArenaGold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
            if (focusedBreed != null) {
                val star = meta.starFor(focusedBreed.id)
                val focusedEl = meta.elementFor(focusedBreed.id)
                val isBlessed = focusedEl != RoosterElement.NONE
                val isEquipped = meta.selectedP1BreedId == focusedBreed.id
                val borderCol = if (isBlessed) focusedEl.uiColor else focusedBreed.rarity.color
                val canAffordBless = meta.coins >= blessCost
                Surface(
                    color = Color(0xE81A102B),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.border(1.8.dp, borderCol, RoundedCornerShape(16.dp))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Brush.linearGradient(listOf(focusedBreed.uiColor, if (isBlessed) focusedEl.uiColor else focusedBreed.uiAccent)))
                        ) {
                            Icon(Icons.Rounded.SportsKabaddi, contentDescription = focusedBreed.name, tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(focusedBreed.name.uppercase(), fontFamily = BungeeFontFamily, fontSize = 13.sp, color = Color.White)
                                Text("★$star", fontFamily = ChakraPetchFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = ArenaGold)
                                if (isBlessed) {
                                    Surface(color = focusedEl.uiColor, shape = RoundedCornerShape(50)) {
                                        Text(
                                            text = focusedEl.label,
                                            fontFamily = BungeeFontFamily,
                                            fontSize = 8.5.sp,
                                            color = TwilightBase,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = if (isBlessed) "${focusedEl.blessingTitle} • ${focusedEl.bonusText}" else "${focusedBreed.rarity.label} • ${focusedEl.bonusText}",
                                fontFamily = RubikFontFamily,
                                fontSize = 9.5.sp,
                                color = if (isBlessed) focusedEl.uiColor else focusedBreed.rarity.color
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            MiniStat("SPD", focusedBreed.speedRating, CyberCyan)
                            MiniStat("PWR", focusedBreed.powerRating, FiestaOrange)
                            MiniStat("STA", focusedBreed.staminaRating, FiestaEmerald)
                        }
                        Button(
                            onClick = {
                                if (canAffordBless) farmView.celebrateBreed(focusedBreed.id)
                                onBlessBreed(focusedBreed)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (canAffordBless) (if (isBlessed) focusedEl.uiColor else ArenaGold) else Color(0xFF47375F),
                                contentColor = if (canAffordBless) TwilightBase else Color.White.copy(alpha = 0.7f)
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp).testTag("farm_bless_button")
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("BLESS $blessCost", fontFamily = BungeeFontFamily, fontSize = 10.5.sp)
                        }
                        Button(
                            onClick = {
                                if (onFeedBreed(focusedBreed)) {
                                    farmView.scatterFeed(focusedBreed.id)
                                    farmView.celebrateBreed(focusedBreed.id)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (meta.feedBags > 0) FiestaOrange else Color(0xFF47375F),
                                contentColor = if (meta.feedBags > 0) TwilightBase else Color.White.copy(alpha = 0.7f)
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp).testTag("farm_pet_button")
                        ) {
                            Icon(Icons.Rounded.Grass, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("FEED (-1)", fontFamily = BungeeFontFamily, fontSize = 10.5.sp)
                        }
                        Button(
                            onClick = { onEquipBreed(focusedBreed) },
                            enabled = !isEquipped,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isEquipped) FiestaEmerald.copy(alpha = 0.35f) else RoosterCrimson,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp).testTag("farm_equip_button")
                        ) {
                            Icon(
                                if (isEquipped) Icons.Rounded.Verified else Icons.Rounded.SportsKabaddi,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(if (isEquipped) "ACTIVE" else "EQUIP", fontFamily = BungeeFontFamily, fontSize = 10.5.sp)
                        }
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            if (onScatterFeed()) {
                                farmView.scatterFeed(null)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (meta.feedBags > 0) FiestaOrange else Color(0xFF47375F),
                            contentColor = if (meta.feedBags > 0) TwilightBase else Color.White.copy(alpha = 0.8f)
                        ),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.height(48.dp).testTag("farm_scatter_feed_button")
                    ) {
                        Icon(Icons.Rounded.Grass, contentDescription = "Scatter feed", modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (meta.feedBags > 0) "SCATTER FEED (${meta.feedBags})" else "OUT OF FEED",
                            fontFamily = BungeeFontFamily,
                            fontSize = 11.sp
                        )
                    }
                    if (meta.feedBags <= 2) {
                        Button(
                            onClick = onOpenMarket,
                            colors = ButtonDefaults.buttonColors(containerColor = FiestaEmerald, contentColor = TwilightBase),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.height(48.dp).testTag("farm_buy_feed_button")
                        ) {
                            Icon(Icons.Rounded.Storefront, contentDescription = "Buy feed", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("BUY FEED", fontFamily = BungeeFontFamily, fontSize = 11.sp)
                        }
                    }
                }
            }

            // Owned Flock Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ownedBreeds.forEach { breed ->
                    val isFocused = focusedBreedId == breed.id
                    val isEquipped = meta.selectedP1BreedId == breed.id
                    val star = meta.starFor(breed.id)
                    val el = meta.elementFor(breed.id)
                    val hasEl = el != RoosterElement.NONE
                    Surface(
                        color = if (isFocused) Color(0xEE2C1B47) else TwilightGlass,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .border(
                                width = if (isFocused) 2.2.dp else if (hasEl) 1.5.dp else 1.2.dp,
                                color = if (isFocused) ArenaGold else if (hasEl) el.uiColor.copy(alpha = 0.85f) else breed.rarity.color.copy(alpha = 0.72f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                focusedBreedId = if (isFocused) null else breed.id
                            }
                            .testTag("farm_chicken_${breed.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(breed.uiColor, if (hasEl) el.uiColor else breed.uiAccent)))
                            ) {
                                Text(
                                    text = breed.name.take(1).uppercase(),
                                    fontFamily = BungeeFontFamily,
                                    fontSize = 12.sp,
                                    color = Color.White
                                )
                            }
                            Spacer(modifier = Modifier.width(7.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = breed.name.uppercase(),
                                        fontFamily = BungeeFontFamily,
                                        fontSize = 10.5.sp,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isEquipped) {
                                        Icon(Icons.Rounded.Verified, contentDescription = "Active Fighter", tint = ArenaGold, modifier = Modifier.size(12.dp))
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "${breed.rarity.label.take(3)} • ★$star",
                                        fontFamily = ChakraPetchFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 8.5.sp,
                                        color = breed.rarity.color
                                    )
                                    if (hasEl) {
                                        Surface(color = el.uiColor.copy(alpha = 0.25f), shape = RoundedCornerShape(4.dp)) {
                                            Text(
                                                text = el.label,
                                                fontFamily = ChakraPetchFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 7.5.sp,
                                                color = el.uiColor,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp)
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

@Composable
private fun MiniStat(label: String, value: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontFamily = ChakraPetchFontFamily, fontWeight = FontWeight.Bold, fontSize = 8.sp, color = TextSecondary)
        Text("$value", fontFamily = BungeeFontFamily, fontSize = 12.sp, color = color)
    }
}
