package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Egg
import androidx.compose.material.icons.rounded.Grass
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SportsKabaddi
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.BreedAccessory
import com.example.game.BreedCatalog
import com.example.game.BreedRarity
import com.example.game.EggMarketCatalog
import com.example.game.EggTier
import com.example.game.FeedPack
import com.example.game.FeedStoreCatalog
import com.example.game.HatchResult
import com.example.game.MetaState
import com.example.game.StoreTab
import com.example.game.render.RoosterTurntableView
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.ArenaGold
import com.example.ui.theme.BungeeFontFamily
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.FiestaEmerald
import com.example.ui.theme.FiestaOrange
import com.example.ui.theme.HypeGold
import com.example.ui.theme.RoosterCrimson
import com.example.ui.theme.RubikFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TwilightBase
import com.example.ui.theme.TwilightGlass
import com.example.ui.theme.TwilightSurface
import com.example.ui.theme.TwilightSurfaceHigh
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LoginOverlay(
    isLoading: Boolean,
    errorMessage: String,
    onGoogleSignIn: () -> Unit,
    onTestLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color(0xB8140B24),
                        Color(0x5A140B24),
                        Color(0xCC140B24)
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 920.dp)
                .align(Alignment.Center),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            // Left Hero Column
            Column(
                modifier = Modifier.weight(1.1f),
                horizontalAlignment = Alignment.Start
            ) {
                Surface(
                    color = RoosterCrimson,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.border(1.5.dp, ArenaGold, RoundedCornerShape(6.dp))
                ) {
                    Text(
                        text = "LOW-POLY 3D FIGHTER",
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 2.sp,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "POLY\nSABONG",
                    fontFamily = BungeeFontFamily,
                    fontSize = 46.sp,
                    lineHeight = 46.sp,
                    color = ArenaGold,
                    style = MaterialTheme.typography.displayLarge.copy(
                        shadow = Shadow(color = RoosterCrimson, offset = Offset(0f, 6f), blurRadius = 4f)
                    )
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "KUNG-FU ARENA",
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    letterSpacing = 3.sp,
                    color = CyberCyan
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FeatureBadge("6 SKILLS", CyberCyan)
                    FeatureBadge("13 BREEDS", ArenaGold)
                    FeatureBadge("EGG MARKET", FiestaOrange)
                }
            }

            // Right Login Card
            Surface(
                color = TwilightGlass,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .weight(0.9f)
                    .widthIn(max = 360.dp)
                    .border(2.dp, ArenaGold.copy(alpha = 0.85f), RoundedCornerShape(22.dp))
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(22.dp)
                ) {
                    Text(
                        text = "ENTER THE ARENA",
                        fontFamily = BungeeFontFamily,
                        fontSize = 19.sp,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Sign in to sync coins, hatched eggs & Legend roosters to the cloud.",
                        fontFamily = RubikFontFamily,
                        fontSize = 11.5.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                    )

                    if (isLoading) {
                        CircularProgressIndicator(
                            color = ArenaGold,
                            modifier = Modifier
                                .padding(vertical = 12.dp)
                                .size(34.dp)
                        )
                    } else {
                        Button(
                            onClick = onGoogleSignIn,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = TwilightBase
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("google_sign_in_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = "Google Sign-In",
                                tint = RoosterCrimson,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "SIGN IN WITH GOOGLE",
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                letterSpacing = 0.6.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedButton(
                            onClick = onTestLogin,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = TwilightSurfaceHigh.copy(alpha = 0.85f),
                                contentColor = ArenaGold
                            ),
                            border = BorderStroke(1.5.dp, ArenaGold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("test_login_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = "Test Login",
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "TEST LOGIN (OFFLINE)",
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                letterSpacing = 0.6.sp
                            )
                        }
                    }

                    if (errorMessage.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            color = Color(0xCC3B1328),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, RoosterCrimson.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                        ) {
                            Text(
                                text = errorMessage,
                                fontFamily = RubikFontFamily,
                                fontSize = 10.5.sp,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeatureBadge(text: String, accent: Color) {
    Surface(
        color = TwilightGlass,
        shape = RoundedCornerShape(50),
        modifier = Modifier.border(1.dp, accent.copy(alpha = 0.75f), RoundedCornerShape(50))
    ) {
        Text(
            text = text,
            fontFamily = ChakraPetchFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = accent,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun EggMarketModal(
    meta: MetaState,
    activeTab: StoreTab = StoreTab.EGGS,
    marketMessage: String,
    onSelectTab: (StoreTab) -> Unit = {},
    onBuyEgg: (EggTier) -> Unit,
    onBuyFeed: (FeedPack) -> Unit = {},
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD00E071B))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        Surface(
            color = TwilightSurface,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 880.dp)
                .border(2.dp, ArenaGold, RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 18.dp, vertical = 14.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (activeTab == StoreTab.FEED) Icons.Rounded.Storefront else Icons.Rounded.Egg,
                            contentDescription = null,
                            tint = ArenaGold,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "FARM & EGG STORE",
                                fontFamily = BungeeFontFamily,
                                fontSize = 19.sp,
                                color = ArenaGold
                            )
                            Text(
                                text = "Feed: ${meta.feedBags} • Hatched: ${meta.eggsHatched} • Unlocked: ${meta.unlockedBreedIds.size}/${BreedCatalog.ALL.size}",
                                fontFamily = RubikFontFamily,
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = TwilightSurfaceHigh,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.border(1.5.dp, FiestaEmerald, RoundedCornerShape(50))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.Grass, contentDescription = "Feed bags", tint = FiestaEmerald, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${meta.feedBags}",
                                    fontFamily = BungeeFontFamily,
                                    fontSize = 13.sp,
                                    color = FiestaEmerald
                                )
                            }
                        }
                        Surface(
                            color = TwilightSurfaceHigh,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.border(1.5.dp, ArenaGold, RoundedCornerShape(50))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = ArenaGold, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "${meta.coins}",
                                    fontFamily = BungeeFontFamily,
                                    fontSize = 14.sp,
                                    color = ArenaGold
                                )
                            }
                        }
                        IconButton(onClick = onClose, modifier = Modifier.testTag("close_market_button")) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close store", tint = Color.White)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Store Tabs: Eggs vs Chicken Feed
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StoreTabButton(
                        label = "EGGS",
                        icon = Icons.Rounded.Egg,
                        selected = activeTab == StoreTab.EGGS,
                        accent = ArenaGold,
                        tag = "store_tab_eggs",
                        onClick = { onSelectTab(StoreTab.EGGS) },
                        modifier = Modifier.weight(1f)
                    )
                    StoreTabButton(
                        label = "CHICKEN FEED",
                        icon = Icons.Rounded.Grass,
                        selected = activeTab == StoreTab.FEED,
                        accent = FiestaEmerald,
                        tag = "store_tab_feed",
                        onClick = { onSelectTab(StoreTab.FEED) },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (marketMessage.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    val isGood = marketMessage.startsWith("Bought")
                    Surface(
                        color = if (isGood) Color(0xCC133A29) else Color(0xCC3D182F),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                (if (isGood) FiestaEmerald else RoosterCrimson).copy(alpha = 0.8f),
                                RoundedCornerShape(10.dp)
                            )
                    ) {
                        Text(
                            text = marketMessage,
                            fontFamily = RubikFontFamily,
                            fontSize = 11.5.sp,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (activeTab == StoreTab.FEED) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FeedStoreCatalog.ALL.forEach { pack ->
                            FeedPackCard(
                                pack = pack,
                                canAfford = meta.coins >= pack.cost,
                                isBestValue = pack.id == "golden",
                                onBuy = { onBuyFeed(pack) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Feed fills the wooden trough in your farm and lets you scatter corn for your flock!",
                            fontFamily = RubikFontFamily,
                            fontSize = 10.5.sp,
                            color = FiestaEmerald.copy(alpha = 0.92f)
                        )
                    }
                    return@Column
                }

                // Pity Counter Progress Strip
                val epicLeft = (EggMarketCatalog.EPIC_PITY - meta.eggPityCount).coerceAtLeast(0)
                val legendLeft = (EggMarketCatalog.LEGEND_PITY - meta.eggPityCount).coerceAtLeast(0)
                val pityFrac = (meta.eggPityCount.toFloat() / EggMarketCatalog.LEGEND_PITY.toFloat()).coerceIn(0f, 1f)
                Surface(
                    color = Color(0xAA140A24),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BreedRarity.LEGEND.color.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "PITY ${meta.eggPityCount}/${EggMarketCatalog.LEGEND_PITY}",
                            fontFamily = BungeeFontFamily,
                            fontSize = 10.sp,
                            color = BreedRarity.LEGEND.color
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(pityFrac)
                                    .height(8.dp)
                                    .background(Brush.horizontalGradient(listOf(BreedRarity.EPIC.color, BreedRarity.LEGEND.color)))
                            )
                        }
                        Text(
                            text = if (epicLeft > 0) "EPIC+ in $epicLeft • LEG in $legendLeft" else "LEGEND in $legendLeft",
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.5.sp,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 3-Column Landscape Egg Cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    EggMarketCatalog.ALL.forEach { tier ->
                        val canAfford = meta.coins >= tier.cost
                        val isDragon = tier.id == "dragon"
                        EggTierCard(
                            tier = tier,
                            canAfford = canAfford,
                            isHighlight = isDragon,
                            onBuy = { onBuyEgg(tier) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Duplicate Star-Up Legend Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Duplicates upgrade ★ Star Level (+7% HP/PWR) up to ★5, then refund coins!",
                        fontFamily = RubikFontFamily,
                        fontSize = 10.sp,
                        color = ArenaGold.copy(alpha = 0.9f)
                    )
                }
            }
        }
    }
}

@Composable
private fun EggTierCard(
    tier: EggTier,
    canAfford: Boolean,
    isHighlight: Boolean,
    onBuy: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (isHighlight) Color(0xFF2F1D4D) else Color(0xFF1C132E),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .border(
                width = if (isHighlight) 2.dp else 1.5.dp,
                color = if (isHighlight) HypeGold else tier.spotColor.copy(alpha = 0.7f),
                shape = RoundedCornerShape(18.dp)
            )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(12.dp)
        ) {
            Text(
                text = tier.name.uppercase(),
                fontFamily = BungeeFontFamily,
                fontSize = 13.sp,
                color = if (isHighlight) HypeGold else Color.White,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Stylized Custom Drawn Egg Artwork
            StylizedEggArt(
                shellColor = tier.shellColor,
                spotColor = tier.spotColor,
                isDragon = isHighlight,
                size = 68.dp
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Transparent Drop Rate Table
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0x88110A20))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                OddsRow("Common", "${tier.commonChance.toInt()}%", BreedRarity.COMMON.color)
                OddsRow("Uncommon", "${tier.uncommonChance.toInt()}%", BreedRarity.UNCOMMON.color)
                OddsRow("Rare", "${tier.rareChance.toInt()}%", BreedRarity.RARE.color)
                OddsRow("Epic", "${tier.epicChance}%", BreedRarity.EPIC.color)
                OddsRow("LEGEND", "${tier.legendChance}%", BreedRarity.LEGEND.color, bold = true)
                val elemChance = when (tier.id) {
                    "dragon" -> "100%"
                    "fiesta" -> "75%"
                    else -> "45%"
                }
                OddsRow("ELEMENT", elemChance, Color(0xFFFF7A29), bold = true)
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = onBuy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (canAfford) {
                        if (isHighlight) HypeGold else tier.spotColor
                    } else {
                        Color(0xFF3E3054)
                    },
                    contentColor = if (canAfford && isHighlight) TwilightBase else Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("buy_egg_${tier.id}")
            ) {
                Icon(Icons.Rounded.MonetizationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "HATCH ${tier.cost}",
                    fontFamily = BungeeFontFamily,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun StoreTabButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) accent else TwilightSurfaceHigh,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .height(48.dp)
            .border(1.5.dp, if (selected) accent else Color.White.copy(alpha = 0.18f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) TwilightBase else accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontFamily = BungeeFontFamily,
                fontSize = 12.sp,
                color = if (selected) TwilightBase else Color.White
            )
        }
    }
}

@Composable
private fun FeedPackCard(
    pack: FeedPack,
    canAfford: Boolean,
    isBestValue: Boolean,
    onBuy: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (isBestValue) Color(0xFF28203E) else Color(0xFF1C132E),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.border(
            width = if (isBestValue) 2.dp else 1.5.dp,
            color = if (isBestValue) HypeGold else pack.bandColor.copy(alpha = 0.78f),
            shape = RoundedCornerShape(18.dp)
        )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(14.dp)
        ) {
            Text(
                text = pack.name.uppercase(),
                fontFamily = BungeeFontFamily,
                fontSize = 13.5.sp,
                color = if (isBestValue) HypeGold else Color.White,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            StylizedFeedBagArt(
                bagColor = pack.bagColor,
                bandColor = pack.bandColor,
                size = 66.dp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                color = pack.bandColor.copy(alpha = 0.22f),
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = "+${pack.amount} FEED",
                    fontFamily = BungeeFontFamily,
                    fontSize = 12.sp,
                    color = pack.bandColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = pack.subtitle,
                fontFamily = RubikFontFamily,
                fontSize = 10.5.sp,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onBuy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (canAfford) pack.bandColor else Color(0xFF3E3054),
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("buy_feed_${pack.id}")
            ) {
                Icon(Icons.Rounded.MonetizationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "BUY ${pack.cost}",
                    fontFamily = BungeeFontFamily,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun StylizedFeedBagArt(
    bagColor: Color,
    bandColor: Color,
    size: Dp
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f

        // Tied top ears
        val topPath = Path().apply {
            moveTo(cx - w * 0.14f, h * 0.24f)
            lineTo(cx - w * 0.22f, h * 0.10f)
            lineTo(cx, h * 0.18f)
            lineTo(cx + w * 0.22f, h * 0.10f)
            lineTo(cx + w * 0.14f, h * 0.24f)
            close()
        }
        drawPath(path = topPath, color = bagColor)

        // Burlap sack body
        val bodyPath = Path().apply {
            moveTo(cx - w * 0.16f, h * 0.24f)
            lineTo(cx + w * 0.16f, h * 0.24f)
            cubicTo(w * 0.80f, h * 0.36f, w * 0.84f, h * 0.82f, w * 0.70f, h * 0.90f)
            lineTo(w * 0.30f, h * 0.90f)
            cubicTo(w * 0.16f, h * 0.82f, w * 0.20f, h * 0.36f, cx - w * 0.16f, h * 0.24f)
            close()
        }
        drawPath(path = bodyPath, color = bagColor)

        // Colored label stripe
        drawRect(
            color = bandColor,
            topLeft = Offset(w * 0.23f, h * 0.50f),
            size = androidx.compose.ui.geometry.Size(w * 0.54f, h * 0.20f)
        )
        // Golden corn kernel dots
        drawCircle(color = Color(0xFFFFD54F), radius = w * 0.055f, center = Offset(cx - w * 0.09f, h * 0.60f))
        drawCircle(color = Color(0xFFFFD54F), radius = w * 0.055f, center = Offset(cx + w * 0.09f, h * 0.60f))
        drawCircle(color = Color(0xFFFFE082), radius = w * 0.06f, center = Offset(cx, h * 0.56f))

        // Rope tie
        drawLine(
            color = Color(0xFF6D4C41),
            start = Offset(cx - w * 0.18f, h * 0.25f),
            end = Offset(cx + w * 0.18f, h * 0.25f),
            strokeWidth = 5f
        )

        drawPath(
            path = bodyPath,
            color = Color.White.copy(alpha = 0.45f),
            style = Stroke(width = 2.5f)
        )
    }
}

@Composable
private fun OddsRow(label: String, pct: String, color: Color, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontFamily = ChakraPetchFontFamily,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            fontSize = 9.5.sp,
            color = color
        )
        Text(
            text = pct,
            fontFamily = ChakraPetchFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 9.5.sp,
            color = color
        )
    }
}

@Composable
private fun StylizedEggArt(
    shellColor: Color,
    spotColor: Color,
    isDragon: Boolean,
    size: Dp
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f

        // Halo glow behind egg
        drawCircle(
            brush = Brush.radialGradient(
                listOf(
                    (if (isDragon) HypeGold else spotColor).copy(alpha = 0.55f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = w * 0.56f
            ),
            radius = w * 0.56f,
            center = Offset(cx, cy)
        )

        // Egg silhouette path (narrower top, rounded base)
        val eggPath = Path().apply {
            moveTo(cx, h * 0.12f)
            cubicTo(w * 0.78f, h * 0.14f, w * 0.84f, h * 0.62f, w * 0.72f, h * 0.80f)
            cubicTo(w * 0.64f, h * 0.90f, w * 0.36f, h * 0.90f, w * 0.28f, h * 0.80f)
            cubicTo(w * 0.16f, h * 0.62f, w * 0.22f, h * 0.14f, cx, h * 0.12f)
            close()
        }

        drawPath(
            path = eggPath,
            brush = Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.95f), shellColor, spotColor.copy(alpha = 0.75f)),
                start = Offset(w * 0.25f, h * 0.15f),
                end = Offset(w * 0.78f, h * 0.88f)
            )
        )

        // Decorative polygon spots / cracks
        drawCircle(color = spotColor.copy(alpha = 0.85f), radius = w * 0.08f, center = Offset(w * 0.40f, h * 0.44f))
        drawCircle(color = spotColor.copy(alpha = 0.75f), radius = w * 0.06f, center = Offset(w * 0.62f, h * 0.60f))
        drawCircle(color = spotColor.copy(alpha = 0.7f), radius = w * 0.05f, center = Offset(w * 0.46f, h * 0.70f))

        // Glossy specular shine
        drawCircle(color = Color.White.copy(alpha = 0.65f), radius = w * 0.07f, center = Offset(w * 0.38f, h * 0.30f))

        drawPath(
            path = eggPath,
            color = if (isDragon) HypeGold else Color.White.copy(alpha = 0.85f),
            style = Stroke(width = if (isDragon) 4f else 2.5f)
        )
    }
}

@Composable
fun HatchRevealDialog(
    result: HatchResult,
    onEquipNow: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    var revealed by remember(result) { mutableStateOf(false) }
    val wobble = remember(result) { Animatable(0f) }

    LaunchedEffect(result) {
        // Dramatic egg shake before bursting open
        repeat(4) { i ->
            val target = if (i % 2 == 0) -14f else 14f
            wobble.animateTo(target, tween(80, easing = FastOutSlowInEasing))
        }
        wobble.animateTo(0f, tween(60))
        delay(80L)
        revealed = true
    }

    val revealScale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.75f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "hatch_reveal_scale"
    )

    val rarityColor = result.breed.rarity.color
    val accessoryLabel = when (result.breed.accessory) {
        BreedAccessory.BOXING_GLOVES -> "Boxing Gloves"
        BreedAccessory.GOLDEN_CROWN -> "Golden Crown"
        BreedAccessory.CYBER_VISOR -> "Cyber Visor"
        BreedAccessory.NINJA_HEADBAND -> "Ninja Headband"
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xDC0C0617))
            .padding(20.dp)
    ) {
        if (!revealed) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(modifier = Modifier.rotate(wobble.value)) {
                    StylizedEggArt(
                        shellColor = rarityColor,
                        spotColor = Color.White,
                        isDragon = result.breed.rarity == BreedRarity.LEGEND,
                        size = 150.dp
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "CRACKING...",
                    fontFamily = BungeeFontFamily,
                    fontSize = 24.sp,
                    color = ArenaGold
                )
            }
        } else {
            val hasEl = result.element != com.example.game.RoosterElement.NONE
            val haloColor = if (hasEl) result.element.uiColor else rarityColor
            Surface(
                color = TwilightSurface,
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier
                    .scale(revealScale)
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .border(3.dp, haloColor, RoundedCornerShape(26.dp))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier.padding(22.dp)
                ) {
                    // Left Live 3D Spinning Rooster Turntable Preview
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(156.dp)) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val r = size.minDimension / 2f
                            for (i in 0 until 12) {
                                val a = (i / 12f) * 2f * Math.PI.toFloat()
                                drawLine(
                                    color = haloColor.copy(alpha = if (hasEl) 0.62f else 0.42f),
                                    start = center,
                                    end = Offset(center.x + cos(a) * r, center.y + sin(a) * r),
                                    strokeWidth = if (hasEl) 7f else 6f
                                )
                            }
                        }
                        AndroidView(
                            factory = { ctx ->
                                RoosterTurntableView(ctx).apply {
                                    setBreed(result.breed, result.newStarLevel, result.element)
                                }
                            },
                            update = { view ->
                                view.setBreed(result.breed, result.newStarLevel, result.element)
                            },
                            modifier = Modifier.size(148.dp)
                        )
                    }

                    // Right Details & Actions
                    Column(modifier = Modifier.weight(1f)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(color = rarityColor, shape = RoundedCornerShape(50)) {
                                Text(
                                    text = result.breed.rarity.label,
                                    fontFamily = BungeeFontFamily,
                                    fontSize = 9.5.sp,
                                    color = TwilightBase,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            if (result.pityTriggered.isNotBlank()) {
                                Surface(color = HypeGold, shape = RoundedCornerShape(50)) {
                                    Text(
                                        text = result.pityTriggered,
                                        fontFamily = BungeeFontFamily,
                                        fontSize = 9.sp,
                                        color = TwilightBase,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Surface(
                                color = when {
                                    result.upgradedStar -> ArenaGold
                                    result.isDuplicate -> TwilightSurfaceHigh
                                    else -> FiestaEmerald
                                },
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = when {
                                        result.upgradedStar -> "★${result.newStarLevel} UP! +${result.bonusCoins}"
                                        result.isDuplicate -> "MAX +${result.bonusCoins}"
                                        else -> "NEW!"
                                    },
                                    fontFamily = ChakraPetchFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.5.sp,
                                    color = if (result.isDuplicate && !result.upgradedStar) ArenaGold else TwilightBase,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = result.breed.name.uppercase() + " " + "★".repeat(result.newStarLevel),
                            fontFamily = BungeeFontFamily,
                            fontSize = 23.sp,
                            color = Color.White
                        )
                        Text(
                            text = "${result.breed.title} • $accessoryLabel",
                            fontFamily = RubikFontFamily,
                            fontSize = 12.sp,
                            color = rarityColor
                        )

                        if (hasEl) {
                            Spacer(modifier = Modifier.height(7.dp))
                            Surface(
                                color = result.element.uiColor.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.5.dp, result.element.uiColor, RoundedCornerShape(10.dp))
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = result.element.blessingTitle.uppercase(),
                                            fontFamily = BungeeFontFamily,
                                            fontSize = 10.5.sp,
                                            color = result.element.uiColor
                                        )
                                        if (result.upgradedElement) {
                                            Surface(color = result.element.uiColor, shape = RoundedCornerShape(4.dp)) {
                                                Text(
                                                    text = if (result.isDuplicate) "UPGRADED!" else "BLESSED!",
                                                    fontFamily = ChakraPetchFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 7.5.sp,
                                                    color = TwilightBase,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = result.element.bonusText,
                                        fontFamily = ChakraPetchFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.5.sp,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "SPD ${result.breed.speedRating}/5  •  PWR ${result.breed.powerRating}/5  •  STA ${result.breed.staminaRating}/5",
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = TextSecondary
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onEquipNow,
                                colors = ButtonDefaults.buttonColors(containerColor = rarityColor, contentColor = TwilightBase),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("hatch_equip_button")
                            ) {
                                Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("EQUIP", fontFamily = BungeeFontFamily, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("hatch_continue_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("OK", fontFamily = BungeeFontFamily, fontSize = 12.sp, color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}
