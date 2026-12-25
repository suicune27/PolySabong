package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowDown
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowUp
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsMma
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.UltimateType
import com.example.ui.theme.ArenaGold
import com.example.ui.theme.BungeeFontFamily
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.FiestaOrange
import com.example.ui.theme.FiestaViolet
import com.example.ui.theme.HypeGold
import com.example.ui.theme.HypeMagenta
import com.example.ui.theme.RoosterCrimson
import com.example.ui.theme.TwilightGlass
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun ArcadeControls(
    kickReady: Boolean,
    dashReadyRatio: Float,
    guardReadyRatio: Float,
    shurikenReadyRatio: Float,
    diveReadyRatio: Float,
    jumpsLeft: Int,
    hypePercent: Float,
    ultimate: UltimateType = UltimateType.BLAZING_FLURRY,
    controlsScale: Float = 1.0f,
    joyOffsetX: Float = 0f,
    joyOffsetY: Float = 0f,
    skillsOffsetX: Float = 0f,
    skillsOffsetY: Float = 0f,
    editMode: Boolean = false,
    onUpdateJoyOffset: (Float, Float) -> Unit = { _, _ -> },
    onUpdateSkillsOffset: (Float, Float) -> Unit = { _, _ -> },
    onUpdateScale: (Float) -> Unit = {},
    onResetLayout: () -> Unit = {},
    onDoneEdit: () -> Unit = {},
    onMove: (Float, Float) -> Unit,
    onJump: () -> Unit,
    onPeck: () -> Unit,
    onDash: () -> Unit,
    onGuard: () -> Unit,
    onShuriken: () -> Unit,
    onDive: () -> Unit,
    onKick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val curJoyX by rememberUpdatedState(joyOffsetX)
    val curJoyY by rememberUpdatedState(joyOffsetY)
    val curSkillsX by rememberUpdatedState(skillsOffsetX)
    val curSkillsY by rememberUpdatedState(skillsOffsetY)
    val clampedScale = controlsScale.coerceIn(0.75f, 1.30f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        // Left Thumb: Compact Landscape Virtual Joystick (draggable & scalable)
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset { IntOffset(curJoyX.roundToInt(), curJoyY.roundToInt()) }
                .graphicsLayer {
                    scaleX = clampedScale
                    scaleY = clampedScale
                    transformOrigin = TransformOrigin(0f, 1f)
                }
        ) {
            VirtualJoystick(
                size = 114.dp,
                onMove = if (editMode) ({ _, _ -> }) else onMove,
                modifier = Modifier.testTag("virtual_joystick")
            )
            if (editMode) {
                DragHandleOverlay(
                    label = "MOVE",
                    testTag = "drag_joystick_handle",
                    onDrag = { dx, dy ->
                        onUpdateJoyOffset(
                            (curJoyX + dx).coerceIn(-60f, 260f),
                            (curJoyY + dy).coerceIn(-220f, 60f)
                        )
                    },
                    modifier = Modifier.matchParentSize()
                )
            }
        }

        // Right Thumb: 6-Skill Ergonomic Landscape Arcade Cluster (draggable & scalable)
        val pulse = rememberInfiniteTransition(label = "kick_pulse")
        val kickScale by pulse.animateFloat(
            initialValue = 1f,
            targetValue = 1.09f,
            animationSpec = infiniteRepeatable(
                tween(360, easing = FastOutSlowInEasing),
                RepeatMode.Reverse
            ),
            label = "kick_scale"
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset { IntOffset(curSkillsX.roundToInt(), curSkillsY.roundToInt()) }
                .graphicsLayer {
                    scaleX = clampedScale
                    scaleY = clampedScale
                    transformOrigin = TransformOrigin(1f, 1f)
                }
        ) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Upper Row: STAR (Shuriken) | DIVE (Meteor Dive) | ULTIMATE (Breed Signature!)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    ArcadeActionButton(
                        label = "STAR",
                        icon = Icons.Rounded.AutoAwesome,
                        size = 56.dp,
                        gradient = Brush.radialGradient(
                            listOf(
                                FiestaViolet.copy(alpha = 0.60f + shurikenReadyRatio * 0.38f),
                                Color(0xCC3B135C)
                            )
                        ),
                        borderColor = if (shurikenReadyRatio >= 0.99f) Color(0xFFE08BFF) else Color.White.copy(alpha = 0.28f),
                        readyRatio = shurikenReadyRatio,
                        enabled = !editMode && shurikenReadyRatio >= 0.95f,
                        contentDesc = "Feather Shuriken projectile",
                        testTag = "btn_feather_shuriken",
                        onPress = onShuriken
                    )

                    ArcadeActionButton(
                        label = "DIVE",
                        icon = Icons.Rounded.KeyboardDoubleArrowDown,
                        size = 58.dp,
                        gradient = Brush.radialGradient(
                            listOf(
                                FiestaOrange.copy(alpha = 0.58f + diveReadyRatio * 0.40f),
                                Color(0xCC7A2200)
                            )
                        ),
                        borderColor = if (diveReadyRatio >= 0.99f) ArenaGold else Color.White.copy(alpha = 0.28f),
                        readyRatio = diveReadyRatio,
                        enabled = !editMode && diveReadyRatio >= 0.95f,
                        contentDesc = "Meteor Dive ground slam",
                        testTag = "btn_meteor_dive",
                        onPress = onDive
                    )

                    ArcadeActionButton(
                        label = if (kickReady) ultimate.shortLabel else "${hypePercent.toInt()}%",
                        icon = Icons.Rounded.Bolt,
                        size = 64.dp,
                        gradient = if (kickReady) {
                            Brush.radialGradient(listOf(ultimate.uiColor, HypeMagenta))
                        } else {
                            Brush.radialGradient(listOf(Color(0x993A265C), Color(0xBB1F1336)))
                        },
                        borderColor = if (kickReady) ultimate.uiColor else Color.White.copy(alpha = 0.35f),
                        readyRatio = (hypePercent / 100f).coerceIn(0f, 1f),
                        enabled = !editMode && kickReady,
                        contentDesc = "${ultimate.callout} signature ultimate",
                        testTag = "btn_kungfu_kick",
                        onPress = onKick,
                        modifier = Modifier.scale(if (kickReady && !editMode) kickScale else 1f)
                    )
                }

                // Lower Row: SUB | JUMP/FLIP | DASH | PECK
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    ArcadeActionButton(
                        label = "SUB",
                        icon = Icons.Rounded.Shield,
                        size = 52.dp,
                        gradient = Brush.radialGradient(
                            listOf(
                                Color(0xFF43B0FF).copy(alpha = 0.55f + guardReadyRatio * 0.40f),
                                Color(0xCC0D3966)
                            )
                        ),
                        borderColor = if (guardReadyRatio >= 0.99f) Color(0xFF8CD5FF) else Color.White.copy(alpha = 0.28f),
                        readyRatio = guardReadyRatio,
                        enabled = !editMode && guardReadyRatio >= 0.95f,
                        contentDesc = "Substitution parry guard",
                        testTag = "btn_guard_parry",
                        onPress = onGuard,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )

                    ArcadeActionButton(
                        label = if (jumpsLeft >= 2) "JUMP" else if (jumpsLeft == 1) "FLIP" else "AIR",
                        icon = Icons.Rounded.KeyboardDoubleArrowUp,
                        size = 56.dp,
                        gradient = Brush.radialGradient(
                            listOf(
                                Color(0xFF22E58B).copy(alpha = if (jumpsLeft > 0) 0.94f else 0.35f),
                                Color(0xCC0A4D38)
                            )
                        ),
                        borderColor = if (jumpsLeft > 0) Color(0xFF8CFFD2) else Color.White.copy(alpha = 0.28f),
                        readyRatio = (jumpsLeft / 2f).coerceIn(0f, 1f),
                        enabled = !editMode && jumpsLeft > 0,
                        contentDesc = "Ninja parkour jump and double jump flip",
                        testTag = "btn_ninja_jump",
                        onPress = onJump,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )

                    ArcadeActionButton(
                        label = "DASH",
                        icon = Icons.Rounded.FastForward,
                        size = 56.dp,
                        gradient = Brush.radialGradient(
                            listOf(
                                CyberCyan.copy(alpha = 0.55f + dashReadyRatio * 0.40f),
                                Color(0xCC005270)
                            )
                        ),
                        borderColor = if (dashReadyRatio >= 0.99f) CyberCyan else Color.White.copy(alpha = 0.28f),
                        readyRatio = dashReadyRatio,
                        enabled = !editMode && dashReadyRatio >= 0.95f,
                        contentDesc = "Wing air-dash dodge",
                        testTag = "btn_wing_dash",
                        onPress = onDash,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )

                    ArcadeActionButton(
                        label = "PECK",
                        icon = Icons.Rounded.SportsMma,
                        size = 72.dp,
                        gradient = Brush.radialGradient(listOf(Color(0xFFFF5C47), RoosterCrimson)),
                        borderColor = ArenaGold,
                        readyRatio = 1f,
                        enabled = !editMode,
                        contentDesc = "Peck strike attack",
                        testTag = "btn_peck_strike",
                        onPress = onPeck
                    )
                }
            }

            if (editMode) {
                DragHandleOverlay(
                    label = "SKILLS",
                    testTag = "drag_skills_handle",
                    onDrag = { dx, dy ->
                        onUpdateSkillsOffset(
                            (curSkillsX + dx).coerceIn(-260f, 60f),
                            (curSkillsY + dy).coerceIn(-220f, 60f)
                        )
                    },
                    modifier = Modifier.matchParentSize()
                )
            }
        }

        // Sleek floating control layout editor pill bar when editMode is active
        if (editMode) {
            Surface(
                color = TwilightGlass,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp)
                    .border(1.5.dp, CyberCyan, RoundedCornerShape(16.dp))
                    .testTag("controls_edit_bar")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "DRAG • ${(clampedScale * 100).roundToInt()}%",
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = CyberCyan
                    )
                    Slider(
                        value = clampedScale,
                        onValueChange = onUpdateScale,
                        valueRange = 0.75f..1.30f,
                        colors = SliderDefaults.colors(
                            thumbColor = ArenaGold,
                            activeTrackColor = CyberCyan,
                            inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier
                            .width(120.dp)
                            .testTag("controls_scale_slider")
                    )
                    TextButton(
                        onClick = onResetLayout,
                        colors = ButtonDefaults.textButtonColors(contentColor = ArenaGold),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("controls_reset_button")
                    ) {
                        Text(
                            text = "RESET",
                            fontFamily = BungeeFontFamily,
                            fontSize = 11.sp
                        )
                    }
                    TextButton(
                        onClick = onDoneEdit,
                        colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF22E58B)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("controls_done_button")
                    ) {
                        Text(
                            text = "DONE",
                            fontFamily = BungeeFontFamily,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DragHandleOverlay(
    label: String,
    testTag: String,
    onDrag: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnDrag by rememberUpdatedState(onDrag)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(CyberCyan.copy(alpha = 0.16f))
            .border(2.dp, CyberCyan, RoundedCornerShape(22.dp))
            .testTag(testTag)
            .semantics {
                contentDescription = "Drag to reposition $label controls"
                role = Role.Button
            }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    currentOnDrag(dragAmount.x, dragAmount.y)
                }
            }
    ) {
        Surface(
            color = TwilightGlass,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.border(1.dp, CyberCyan, RoundedCornerShape(10.dp))
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.OpenWith,
                    contentDescription = null,
                    tint = CyberCyan,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    fontFamily = BungeeFontFamily,
                    fontSize = 10.sp,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun VirtualJoystick(
    size: Dp,
    onMove: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .size(size)
            .semantics {
                contentDescription = "Movement joystick"
                role = Role.Button
            }
            .pointerInput(Unit) {
                val maxRadius = (size.toPx() * 0.36f)
                detectDragGestures(
                    onDragStart = { startPos ->
                        val center = Offset(size.toPx() / 2f, size.toPx() / 2f)
                        val delta = startPos - center
                        val dist = hypot(delta.x, delta.y).coerceAtLeast(0.001f)
                        val clamped = if (dist > maxRadius) delta * (maxRadius / dist) else delta
                        knobOffset = clamped
                        onMove(clamped.x / maxRadius, clamped.y / maxRadius)
                    },
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val next = knobOffset + dragAmount
                        val dist = hypot(next.x, next.y).coerceAtLeast(0.001f)
                        val clamped = if (dist > maxRadius) next * (maxRadius / dist) else next
                        knobOffset = clamped
                        onMove(clamped.x / maxRadius, clamped.y / maxRadius)
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val outerR = this.size.minDimension / 2f - 4f
            drawCircle(
                color = Color(0x66180E2B),
                radius = outerR,
                center = center
            )
            drawCircle(
                color = ArenaGold.copy(alpha = 0.65f),
                radius = outerR,
                center = center,
                style = Stroke(width = 3.5f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.16f),
                radius = outerR * 0.42f,
                center = center,
                style = Stroke(width = 2f)
            )
            val knobPos = center + knobOffset
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ArenaGold, Color(0xFFE67E00)),
                    center = knobPos - Offset(6f, 6f),
                    radius = outerR * 0.5f
                ),
                radius = outerR * 0.36f,
                center = knobPos
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.9f),
                radius = outerR * 0.36f,
                center = knobPos,
                style = Stroke(width = 3f)
            )
        }
    }
}

@Composable
private fun ArcadeActionButton(
    label: String,
    icon: ImageVector,
    size: Dp,
    gradient: Brush,
    borderColor: Color,
    readyRatio: Float,
    enabled: Boolean,
    contentDesc: String,
    testTag: String,
    onPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }
    val clampedRatio = readyRatio.coerceIn(0f, 1f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .scale(if (pressed) 0.90f else 1f)
            .clip(CircleShape)
            .background(gradient)
            .border(
                width = if (enabled) 2.dp else 1.dp,
                color = borderColor.copy(alpha = if (enabled) 1f else 0.35f),
                shape = CircleShape
            )
            .testTag(testTag)
            .semantics {
                contentDescription = contentDesc
                role = Role.Button
            }
            .pointerInput(enabled) {
                detectTapGestures(
                    onPress = {
                        if (enabled) {
                            pressed = true
                            onPress()
                            tryAwaitRelease()
                            pressed = false
                        }
                    }
                )
            }
    ) {
        // Radial cooldown progress ring when recharging
        if (clampedRatio < 0.99f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val inset = 4.dp.toPx()
                drawArc(
                    color = borderColor,
                    startAngle = -90f,
                    sweepAngle = 360f * clampedRatio,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = Size(this.size.width - inset * 2f, this.size.height - inset * 2f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) Color.White else Color.White.copy(alpha = 0.48f),
                modifier = Modifier.size(size * 0.36f)
            )
            Text(
                text = label,
                fontFamily = if (label.length <= 5) BungeeFontFamily else ChakraPetchFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = when {
                    size >= 70.dp -> 11.sp
                    label.length >= 5 -> 8.5.sp
                    else -> 9.5.sp
                },
                color = if (enabled) Color.White else Color.White.copy(alpha = 0.62f),
                lineHeight = 10.sp
            )
        }
    }
}
