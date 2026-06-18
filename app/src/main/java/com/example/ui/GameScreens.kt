package com.example.ui

import android.graphics.PointF
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.MatchRecord
import com.example.data.PlayerProfile
import com.example.game.*
import kotlinx.coroutines.launch
import kotlin.math.*

// Palette for Fire Battle Royale
val BrassGold = Color(0xFFFFB300)
val DarkTactical = Color(0xFF13171B)
val MilitaryGreen = Color(0xFF1B2F21)
val SafeBlue = Color(0xFF00C4FF)
val BloodRed = Color(0xFFE50914)
val AlertOrange = Color(0xFFFF4500)

@Composable
fun GameMainScreen(viewModel: GameViewModel) {
    val screenState by viewModel.screenState.collectAsState()
    val playerProfile by viewModel.playerProfile.collectAsState()
    val matchRecords by viewModel.matchRecords.collectAsState()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = DarkTactical
    ) {
        AnimatedContent(
            targetState = screenState,
            transitionSpec = {
                fadeIn(animationSpec = tween(300)) togetherWith fadeOut(animationSpec = tween(300))
            },
            label = "ScreenTransition"
        ) { state ->
            when (state) {
                ScreenState.LOBBY -> GameLobbyView(viewModel, playerProfile)
                ScreenState.PLANE_PATH -> PlanePathView(viewModel)
                ScreenState.PLAYING -> BattleArenaView(viewModel)
                ScreenState.RESULTS -> MatchResultsView(viewModel)
                ScreenState.SHOP -> FireShopView(viewModel, playerProfile)
                ScreenState.STATS_VIEW -> StatsHistoryView(viewModel, playerProfile, matchRecords)
            }
        }
    }
}

// 1. GAME LOBBY
@Composable
fun GameLobbyView(viewModel: GameViewModel, profile: PlayerProfile?) {
    val safeProfile = profile ?: PlayerProfile()
    
    Box(modifier = Modifier.fillMaxSize()) {
        // Hero Background
        Image(
            painter = painterResource(id = R.drawable.img_lobby_bg_1781793512358),
            contentDescription = "Lobby Banner",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Gradient Vignette overlay for gritty dark aesthetic
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            DarkTactical.copy(alpha = 0.82f),
                            DarkTactical
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .statusBarsPadding()
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header: Game Title and User Currency
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "FIRE",
                        fontSize = 42.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        color = AlertOrange,
                        modifier = Modifier.testTag("app_logo")
                    )
                    Text(
                        text = "BATTLE ROYALE ARENA",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }

                // BP Wallet Display
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.6f))
                        .border(1.dp, BrassGold, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "BP Gold Icon",
                        tint = BrassGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${safeProfile.bp} BP",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Middle: Character Preview & Profile Stats Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left character avatar rendering based on suit equipped in shop
                Box(
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    // Aesthetic backdrop element
                    Box(
                        modifier = Modifier
                            .size(160.dp)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(AlertOrange.copy(alpha = 0.4f), Color.Transparent)
                                )
                            )
                    )

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        // Drawing simple beautiful 2D tactical avatar matching the character
                        Box(
                            modifier = Modifier
                                .size(110.dp)
                                .clip(CircleShape)
                                .background(
                                    when (safeProfile.equippedSuit) {
                                        "Tactical Ghillie Suit" -> Color(0xFF2C5E3B)
                                        "Golden Champion Jacket" -> BrassGold
                                        "Shadow Assassin Cloak" -> Color(0xFF1C1324)
                                        else -> Color(0xFF455A64) // Standard Uniform
                                    }
                                )
                                .border(2.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "🔥",
                                fontSize = 52.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = safeProfile.username,
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Suit: ${safeProfile.equippedSuit}",
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Gun: ${safeProfile.equippedWeaponSkin}",
                            color = BrassGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Right Profile level, tier badges
                Column(
                    modifier = Modifier
                        .weight(0.55f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = "PLAYER COMMANDER",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // Rank Points Display & Tier Label
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(AlertOrange.copy(alpha = 0.2f))
                                .border(1.dp, AlertOrange, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Rank Icon",
                                tint = AlertOrange,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = safeProfile.getRankName(),
                                color = BrassGold,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "${safeProfile.rankPoints} Rank Points",
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 11.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Player Level Progress Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "LEVEL ${safeProfile.level}",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        val xpNeeded = safeProfile.level * 200
                        Text(
                            text = "${safeProfile.xp}/$xpNeeded XP",
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 11.sp
                        )
                    }
                    
                    val xpProgress = safeProfile.xp.toFloat() / (safeProfile.level * 200)
                    LinearProgressIndicator(
                        progress = { xpProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .height(6.dp)
                            .clip(CircleShape),
                        color = AlertOrange,
                        trackColor = Color.White.copy(alpha = 0.1f)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Mini Stats Overview
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Played", color = Color.Gray, fontSize = 10.sp)
                            Text("${safeProfile.matchesPlayed}", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                        Column {
                            Text("Kills", color = Color.Gray, fontSize = 10.sp)
                            Text("${safeProfile.kills}", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                        Column {
                            Text("Wins", color = Color.Gray, fontSize = 10.sp)
                            Text("${safeProfile.wins}", color = BrassGold, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Bottom Actions Rows: Shop, start game, match history
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Battle shop
                Button(
                    onClick = { viewModel.screenState.value = ScreenState.SHOP },
                    modifier = Modifier
                        .weight(0.4f)
                        .height(56.dp)
                        .testTag("shop_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
                ) {
                    Icon(imageVector = Icons.Default.ShoppingCart, contentDescription = "Shop", tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("SHOP", color = Color.White, fontWeight = FontWeight.Bold)
                }

                // START BATTLE!
                Button(
                    onClick = { viewModel.startMatch() },
                    modifier = Modifier
                        .weight(0.8f)
                        .height(56.dp)
                        .testTag("start_match_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = AlertOrange),
                    shape = RoundedCornerShape(12.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
                ) {
                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = "Start", tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "START SOLO MATCH",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace
                    )
                }

                // Statistics
                Button(
                    onClick = { viewModel.screenState.value = ScreenState.STATS_VIEW },
                    modifier = Modifier
                        .weight(0.4f)
                        .height(56.dp)
                        .testTag("stats_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
                ) {
                    Icon(imageVector = Icons.Default.DateRange, contentDescription = "Records", tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("RECORDS", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// 2. PLANE PATH / DROP PHASE VIEW
@Composable
fun PlanePathView(viewModel: GameViewModel) {
    val tickTrigger by viewModel.gameTickTrigger.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        // Drop Plane high altitude landscape
        Image(
            painter = painterResource(id = R.drawable.img_landing_bg_1781793556025),
            contentDescription = "Plane flight drop banner",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Backdrop dark grid overlay representing topography radar
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
        )

        // Simulated airplane positioning
        val planeXRatio = (viewModel.engine.planeX) / viewModel.engine.mapSize
        val config = LocalConfiguration.current
        val screenWidthPx = config.screenWidthDp * 2.5f

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .statusBarsPadding()
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // HUD Status bar
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.72f)),
                border = BorderStroke(1.dp, AlertOrange.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .padding(14.dp)
                        .fillMaxWidth(0.9f),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("FLIGHT NO: FIRE-BR100", color = Color.Gray, fontSize = 10.sp)
                        Text("C-130 HERCULES PLANE", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }

                    // Simulated ticker for player counts
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Person, contentDescription = "Players", tint = AlertOrange)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${viewModel.engine.getAlivePlayersCount()} ALIVE",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }

            // Radar/Map graphic simulation inside a container
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.6f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.6f))
                    .border(2.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                    .drawBehind {
                        // Drawing flight path lines across radar
                        drawLine(
                            color = AlertOrange,
                            start = Offset(0f, size.height / 2),
                            end = Offset(size.width, size.height / 2),
                            strokeWidth = 3f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 10f), 0f)
                        )

                        // Draw moving plane node
                        val curX = planeXRatio * size.width
                        drawCircle(
                            color = AlertOrange,
                            radius = 16f,
                            center = Offset(curX, size.height / 2)
                        )
                        // Outer radar signal pulse rings
                        drawCircle(
                            color = AlertOrange.copy(alpha = 0.3f),
                            radius = 35f,
                            center = Offset(curX, size.height / 2),
                            style = Stroke(3f)
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "RADAR TRACKING PLANE ROUTE...",
                    color = Color.White.copy(alpha = 0.4f),
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.sp
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Select when to EJECT into the island battlefield zone!",
                    color = Color.White,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )

                // Large pulsing EJECT button!
                Button(
                    onClick = { viewModel.ejectParachuting() },
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .height(64.dp)
                        .testTag("eject_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = AlertOrange),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(imageVector = Icons.Default.KeyboardArrowDown, contentDescription = "Eject", tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "EJECT / PARACHUTE 🪂",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.sp
                    )
                }
            }
        }
    }
}

// Helper class for perspective depth sorted objects under Painter's Algorithm
class DrawItem3D(
    val depth: Float,
    val drawBlock: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit
) : Comparable<DrawItem3D> {
    override fun compareTo(other: DrawItem3D): Int {
        return other.depth.compareTo(this.depth)
    }
}

// 3. COMBAT ARENA (CANVAS BASED 2D SHOOTER)
@Composable
fun BattleArenaView(viewModel: GameViewModel) {
    val tickTrigger by viewModel.gameTickTrigger.collectAsState()
    val isMatchFinished by viewModel.isMatchFinished.collectAsState()
    val scope = rememberCoroutineScope()

    // Screen dimensions
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp
    val screenHeight = configuration.screenHeightDp.dp

    // In-Memory Virtual joystick handle offsets
    val joystickOuterRadius = 60f // logical pixels
    var joystickHandleOffset by remember { mutableStateOf(Offset.Zero) }
    var is3DMode by remember { mutableStateOf(true) }

    val engine = viewModel.engine
    val player = engine.players[0] ?: GamePlayer(0, "Player", 1000f, 1000f)

    // Keyboard controls support states
    val focusRequester = remember { FocusRequester() }
    var isWPressed by remember { mutableStateOf(false) }
    var isAPressed by remember { mutableStateOf(false) }
    var isSPressed by remember { mutableStateOf(false) }
    var isDPressed by remember { mutableStateOf(false) }
    var isUpPressed by remember { mutableStateOf(false) }
    var isLeftPressed by remember { mutableStateOf(false) }
    var isDownPressed by remember { mutableStateOf(false) }
    var isRightPressed by remember { mutableStateOf(false) }

    val keyboardDx = (if (isDPressed || isRightPressed) 1f else 0f) - (if (isAPressed || isLeftPressed) 1f else 0f)
    val keyboardDy = (if (isSPressed || isDownPressed) 1f else 0f) - (if (isWPressed || isUpPressed) 1f else 0f)

    LaunchedEffect(isWPressed, isAPressed, isSPressed, isDPressed, isUpPressed, isLeftPressed, isDownPressed, isRightPressed, joystickHandleOffset) {
        val len = hypot(keyboardDx, keyboardDy)
        val (normDx, normDy) = if (len > 0f) {
            Pair(keyboardDx / len, keyboardDy / len)
        } else {
            Pair(0f, 0f)
        }

        val joystickLen = hypot(joystickHandleOffset.x, joystickHandleOffset.y)
        val (finalDx, finalDy) = if (len > 0f) {
            Pair(normDx, normDy)
        } else if (joystickLen > 0f) {
            Pair(joystickHandleOffset.x / joystickOuterRadius, joystickHandleOffset.y / joystickOuterRadius)
        } else {
            Pair(0f, 0f)
        }

        viewModel.handleMoveJoystick(finalDx, finalDy)
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                focusRequester.requestFocus()
            }
            .onKeyEvent { keyEvent ->
                val isDown = keyEvent.type == KeyEventType.KeyDown
                var processed = true
                when (keyEvent.key) {
                    Key.W -> isWPressed = isDown
                    Key.A -> isAPressed = isDown
                    Key.S -> isSPressed = isDown
                    Key.D -> isDPressed = isDown
                    Key.DirectionUp -> isUpPressed = isDown
                    Key.DirectionLeft -> isLeftPressed = isDown
                    Key.DirectionDown -> isDownPressed = isDown
                    Key.DirectionRight -> isRightPressed = isDown
                    Key.Spacebar -> {
                        if (isDown) {
                            viewModel.triggerFireWeapon()
                        }
                    }
                    Key.R -> {
                        if (isDown) {
                            viewModel.triggerReload()
                        }
                    }
                    Key.F -> {
                        if (isDown) {
                            viewModel.triggerLoot()
                        }
                    }
                    else -> {
                        processed = false
                    }
                }
                processed
            }
    ) {
        // 2D/3D Tactical Battlefield Canvas Rendering
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .background(if (is3DMode) Color(0xFF0C131E) else Color(0xFF162516)) // Dark interstellar slate vs classic grass base
        ) {
            // Draw ticks trigger keeps canvas synchronized to 50ms engine heartbeats
            val heartbeat = tickTrigger

            // Center of screen
            val centerScreenX = size.width / 2f
            val centerScreenY = size.height / 2f

            if (is3DMode) {
                // --- 3D TACTICAL FRONTLINE CAMERA PROJECTION ---
                val camDistance = 140f
                val camHeight = 110f
                val pitch = 0.38f
                val focalLength = 800f
                
                val camX = player.x - cos(player.angle) * camDistance
                val camY = player.y - sin(player.angle) * camDistance
                val camZ = camHeight

                val horizonY = (centerScreenY - tan(pitch) * focalLength).coerceIn(size.height * 0.12f, size.height * 0.45f)

                // Draw sky dome
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF070B12), Color(0xFF131F32))
                    ),
                    topLeft = Offset.Zero,
                    size = Size(size.width, horizonY)
                )

                // Draw dirt ground
                drawRect(
                    color = Color(0xFF121B12), // Dark slate grass
                    topLeft = Offset(0f, horizonY),
                    size = Size(size.width, size.height - horizonY)
                )

                // Mathematically sound line projection with near-plane camera depth clipping
                fun drawProjectedLine(
                    wx1: Float, wy1: Float, wz1: Float,
                    wx2: Float, wy2: Float, wz2: Float,
                    color: Color,
                    strokeWidth: Float
                ) {
                    val dx1 = wx1 - camX
                    val dy1 = wy1 - camY
                    val dz1 = wz1 - camZ

                    val depth1 = dx1 * cos(player.angle) + dy1 * sin(player.angle)
                    val horiz1 = -dx1 * sin(player.angle) + dy1 * cos(player.angle)

                    val dx2 = wx2 - camX
                    val dy2 = wy2 - camY
                    val dz2 = wz2 - camZ

                    val depth2 = dx2 * cos(player.angle) + dy2 * sin(player.angle)
                    val horiz2 = -dx2 * sin(player.angle) + dy2 * cos(player.angle)

                    val minDepth = 15f
                    var t1 = 0f
                    var t2 = 1f

                    if (depth1 < minDepth && depth2 < minDepth) return // fully behind camera

                    if (depth1 < minDepth) {
                        t1 = (minDepth - depth1) / (depth2 - depth1)
                    } else if (depth2 < minDepth) {
                        t2 = (minDepth - depth1) / (depth2 - depth1)
                    }

                    val cDepth1 = depth1 + t1 * (depth2 - depth1)
                    val cHoriz1 = horiz1 + t1 * (horiz2 - horiz1)
                    val cDz1 = dz1 + t1 * (dz2 - dz1)

                    val cDepth2 = depth1 + t2 * (depth2 - depth1)
                    val cHoriz2 = horiz1 + t2 * (horiz2 - horiz1)
                    val cDz2 = dz1 + t2 * (dz2 - dz1)

                    val rd1 = cDepth1 * cos(pitch) - cDz1 * sin(pitch)
                    val rh1 = cDepth1 * sin(pitch) + cDz1 * cos(pitch)

                    val rd2 = cDepth2 * cos(pitch) - cDz2 * sin(pitch)
                    val rh2 = cDepth2 * sin(pitch) + cDz2 * cos(pitch)

                    if (rd1 <= 5f || rd2 <= 5f) return

                    val sx1 = centerScreenX + (cHoriz1 / rd1) * focalLength
                    val sy1 = centerScreenY - (rh1 / rd1) * focalLength

                    val sx2 = centerScreenX + (cHoriz2 / rd2) * focalLength
                    val sy2 = centerScreenY - (rh2 / rd2) * focalLength

                    drawLine(color, Offset(sx1, sy1), Offset(sx2, sy2), strokeWidth)
                }

                // Coordinates mapper
                fun project3D(wx: Float, wy: Float, wz: Float): PointF? {
                    val dx = wx - camX
                    val dy = wy - camY
                    val dz = wz - camZ

                    val depth = dx * cos(player.angle) + dy * sin(player.angle)
                    val horiz = -dx * sin(player.angle) + dy * cos(player.angle)

                    if (depth <= 10f) return null

                    val rotatedDepth = depth * cos(pitch) - dz * sin(pitch)
                    val rotatedHeight = depth * sin(pitch) + dz * cos(pitch)

                    if (rotatedDepth <= 10f) return null

                    val sx = centerScreenX + (horiz / rotatedDepth) * focalLength
                    val sy = centerScreenY - (rotatedHeight / rotatedDepth) * focalLength

                    if (sx.isNaN() || sy.isNaN()) return null
                    return PointF(sx, sy)
                }

                val mapSize = engine.mapSize

                // Draw Arena Boundaries
                drawProjectedLine(0f, 0f, 0f, mapSize, 0f, 0f, Color.White.copy(alpha = 0.5f), 3f)
                drawProjectedLine(mapSize, 0f, 0f, mapSize, mapSize, 0f, Color.White.copy(alpha = 0.5f), 3f)
                drawProjectedLine(mapSize, mapSize, 0f, 0f, mapSize, 0f, Color.White.copy(alpha = 0.5f), 3f)
                drawProjectedLine(0f, mapSize, 0f, 0f, 0f, 0f, Color.White.copy(alpha = 0.5f), 3f)

                // Map Grid
                val gridSpacing = 400f
                var currX = 0f
                while (currX <= mapSize) {
                    drawProjectedLine(currX, 0f, 0f, currX, mapSize, 0f, Color.White.copy(alpha = 0.08f), 1f)
                    currX += gridSpacing
                }
                var currY = 0f
                while (currY <= mapSize) {
                    drawProjectedLine(0f, currY, 0f, mapSize, currY, 0f, Color.White.copy(alpha = 0.08f), 1f)
                    currY += gridSpacing
                }

                // Playzone ellipses
                fun draw3DZoneCircular(centerX: Float, centerY: Float, radius: Float, color: Color, strokeWidth: Float, isDashed: Boolean) {
                    val segments = 24
                    val step = (2 * PI / segments)
                    for (i in 1..segments) {
                        val angle1 = (i - 1) * step
                        val angle2 = i * step
                        val wx1 = centerX + cos(angle1).toFloat() * radius
                        val wy1 = centerY + sin(angle1).toFloat() * radius
                        val wx2 = centerX + cos(angle2).toFloat() * radius
                        val wy2 = centerY + sin(angle2).toFloat() * radius
                        if (isDashed && i % 2 == 0) continue
                        drawProjectedLine(wx1, wy1, 0f, wx2, wy2, 0f, color, strokeWidth)
                    }
                }

                val targetZone = engine.zone
                // White Safe Zone Boundary
                draw3DZoneCircular(targetZone.centerX, targetZone.centerY, targetZone.currentRadius, Color.White, 3f, true)
                // Radioactive Blue Circle Wall
                draw3DZoneCircular(targetZone.centerX, targetZone.centerY, targetZone.currentRadius, SafeBlue, 6f, false)

                // Projectiles Tracers (Double-pass glowing cyber tracer beam style)
                engine.projectiles.forEach { bullet ->
                    val bx1 = bullet.x - bullet.dx * 22f
                    val by1 = bullet.y - bullet.dy * 22f
                    // Outer glow tracer shell on height 18f (chest/gun muzzle)
                    drawProjectedLine(bx1, by1, 18f, bullet.x, bullet.y, 18f, bullet.color.copy(alpha = 0.35f), 7f)
                    // Inner bright white high-intensity tracer core
                    drawProjectedLine(bx1, by1, 18f, bullet.x, bullet.y, 18f, Color.White, 2.5f)
                }

                // Painter list
                val drawList = java.util.ArrayList<DrawItem3D>()

                // Decal splatters
                engine.decals.forEach { d ->
                    val dx = d.x - camX
                    val dy = d.y - camY
                    val depth = dx * cos(player.angle) + dy * sin(player.angle)
                    if (depth > 12f) {
                        val rd = depth * cos(pitch) - (-camZ) * sin(pitch)
                        if (rd > 10f) {
                            val pDecal = project3D(d.x, d.y, 0f)
                            if (pDecal != null) {
                                val sRadius = (d.size / rd) * focalLength
                                if (sRadius > 0.5f) {
                                    drawList.add(DrawItem3D(rd) {
                                        drawCircle(
                                            color = d.color.copy(alpha = d.alpha),
                                            radius = sRadius,
                                            center = Offset(pDecal.x, pDecal.y)
                                        )
                                    })
                                }
                            }
                        }
                    }
                }

                // Loot Drop units
                engine.lootItems.forEach { loot ->
                    val dx = loot.x - camX
                    val dy = loot.y - camY
                    val depth = dx * cos(player.angle) + dy * sin(player.angle)
                    if (depth > 12f) {
                        val rd = depth * cos(pitch) - (-camZ) * sin(pitch)
                        if (rd > 10f) {
                            val pLoot = project3D(loot.x, loot.y, 0f)
                            if (pLoot != null) {
                                drawList.add(DrawItem3D(rd) {
                                    val rGlow = (22f / rd) * focalLength
                                    drawCircle(
                                        color = loot.color.copy(alpha = 0.22f),
                                        radius = rGlow,
                                        center = Offset(pLoot.x, pLoot.y)
                                    )
                                    val boxSize = (14f / rd) * focalLength
                                    drawRect(
                                        color = loot.color,
                                        topLeft = Offset(pLoot.x - boxSize / 2f, pLoot.y - boxSize / 2f),
                                        size = Size(boxSize, boxSize),
                                        style = Stroke((3f * focalLength / rd).coerceIn(1.5f, 5f))
                                    )
                                    
                                    if (rd < 650f) {
                                        val textPaint = android.graphics.Paint().apply {
                                            color = android.graphics.Color.WHITE
                                            textSize = (20f * focalLength / rd).coerceIn(8f, 13f)
                                            textAlign = android.graphics.Paint.Align.CENTER
                                            isFakeBoldText = true
                                        }
                                        drawContext.canvas.nativeCanvas.drawText(
                                            loot.name,
                                            pLoot.x,
                                            pLoot.y - (10f / rd * focalLength),
                                            textPaint
                                        )
                                    }
                                })
                            }
                        }
                    }
                }

                // Defensive structures
                engine.structures.forEach { struct ->
                    val cx = struct.x
                    val cy = struct.y
                    val r = struct.radius

                    when (struct.type) {
                        StructureType.TREE -> {
                            val pBottom = project3D(cx, cy, 0f)
                            val pTop = project3D(cx, cy, 50f)
                            val sDepth = ((cx - camX) * cos(player.angle) + (cy - camY) * sin(player.angle))
                            if (pBottom != null && pTop != null && sDepth > 12f) {
                                val rd = sDepth * cos(pitch) - (-camZ) * sin(pitch)
                                drawList.add(DrawItem3D(rd) {
                                    val trunkWidth = (8f / rd) * focalLength
                                    drawLine(
                                        color = Color(0xFF5C4033),
                                        start = Offset(pBottom.x, pBottom.y),
                                        end = Offset(pTop.x, pTop.y),
                                        strokeWidth = trunkWidth
                                    )
                                    val pCanopyLow = project3D(cx, cy, 55f) ?: pTop
                                    val pCanopyHigh = project3D(cx, cy, 85f) ?: pTop
                                    val rOuter = (r / rd) * focalLength
                                    val rInner = (r * 0.7f / rd) * focalLength
                                    drawCircle(
                                        color = Color(0xFF2E5A1C).copy(alpha = 0.85f),
                                        radius = rOuter,
                                        center = Offset(pCanopyLow.x, pCanopyLow.y)
                                    )
                                    drawCircle(
                                        color = Color(0xFF3E8E30).copy(alpha = 0.72f),
                                        radius = rInner,
                                        center = Offset(pCanopyHigh.x, pCanopyHigh.y)
                                    )
                                })
                            }
                        }
                        StructureType.ROCK -> {
                            val pBottom = project3D(cx, cy, 0f)
                            val pMid = project3D(cx, cy, 15f)
                            val sDepth = ((cx - camX) * cos(player.angle) + (cy - camY) * sin(player.angle))
                            if (pBottom != null && sDepth > 12f) {
                                val rd = sDepth * cos(pitch) - (-camZ) * sin(pitch)
                                drawList.add(DrawItem3D(rd) {
                                    val rOuter = (r / rd) * focalLength
                                    val rInner = ((r - 4f) / rd) * focalLength
                                    drawCircle(
                                        color = Color(0xFF6D7B8D),
                                        radius = rOuter,
                                        center = Offset(pBottom.x, pBottom.y)
                                    )
                                    if (pMid != null) {
                                        drawCircle(
                                            color = Color(0xFF4C5664),
                                            radius = rInner,
                                            center = Offset(pMid.x, pMid.y)
                                        )
                                    }
                                })
                            }
                        }
                        StructureType.CRATE -> {
                            val h = 24f
                            val sDepth = ((cx - camX) * cos(player.angle) + (cy - camY) * sin(player.angle))
                            if (sDepth > 12f) {
                                val rd = sDepth * cos(pitch) - (-camZ) * sin(pitch)
                                drawList.add(DrawItem3D(rd) {
                                    val xMin = cx - r
                                    val xMax = cx + r
                                    val yMin = cy - r
                                    val yMax = cy + r
                                    
                                    drawProjectedLine(xMin, yMin, 0f, xMax, yMin, 0f, AlertOrange, 2f)
                                    drawProjectedLine(xMax, yMin, 0f, xMax, yMax, 0f, AlertOrange, 2f)
                                    drawProjectedLine(xMax, yMax, 0f, xMin, yMax, 0f, AlertOrange, 2f)
                                    drawProjectedLine(xMin, yMax, 0f, xMin, yMin, 0f, AlertOrange, 2f)
                                    
                                    drawProjectedLine(xMin, yMin, h, xMax, yMin, h, AlertOrange, 2f)
                                    drawProjectedLine(xMax, yMin, h, xMax, yMax, h, AlertOrange, 2f)
                                    drawProjectedLine(xMax, yMax, h, xMin, yMax, h, AlertOrange, 2f)
                                    drawProjectedLine(xMin, yMax, h, xMin, yMin, h, AlertOrange, 2f)
                                    
                                    drawProjectedLine(xMin, yMin, 0f, xMin, yMin, h, AlertOrange, 2f)
                                    drawProjectedLine(xMax, yMin, 0f, xMax, yMin, h, AlertOrange, 2f)
                                    drawProjectedLine(xMax, yMax, 0f, xMax, yMax, h, AlertOrange, 2f)
                                    drawProjectedLine(xMin, yMax, 0f, xMin, yMax, h, AlertOrange, 2f)
                                })
                            }
                        }
                        StructureType.BUNKER -> {
                            val h = 42f
                            val sDepth = ((cx - camX) * cos(player.angle) + (cy - camY) * sin(player.angle))
                            if (sDepth > 12f) {
                                val rd = sDepth * cos(pitch) - (-camZ) * sin(pitch)
                                drawList.add(DrawItem3D(rd) {
                                    val pBot = project3D(cx, cy, 0f)
                                    val pMid = project3D(cx, cy, h/2f)
                                    val pTop = project3D(cx, cy, h)
                                    
                                    if (pBot != null) {
                                        val rBot = (r / rd) * focalLength
                                        drawCircle(
                                            color = Color.DarkGray,
                                            radius = rBot,
                                            center = Offset(pBot.x, pBot.y)
                                        )
                                        if (pMid != null) {
                                            val rMid = ((r - 8f) / rd) * focalLength
                                            drawCircle(
                                                color = Color.Gray,
                                                radius = rMid,
                                                center = Offset(pMid.x, pMid.y)
                                            )
                                        }
                                        if (pTop != null) {
                                            val rTop = ((r - 16f) / rd) * focalLength
                                            drawCircle(
                                                color = Color(0xFF333333),
                                                radius = rTop,
                                                center = Offset(pTop.x, pTop.y)
                                            )
                                        }
                                    }
                                })
                            }
                        }
                    }
                }

                // Players in 3D perspective space
                engine.players.values.forEach { p ->
                    if (p.isDead) return@forEach
                    val sDepth = ((p.x - camX) * cos(player.angle) + (p.y - camY) * sin(player.angle))
                    if (sDepth > 12f) {
                        val rd = sDepth * cos(pitch) - (-camZ) * sin(pitch)
                        if (rd > 10f) {
                            drawList.add(DrawItem3D(rd) {
                                val baseHeight = if (p.isParachuting) 130f else 0f
                                val pFoot = project3D(p.x, p.y, baseHeight)
                                val pHead = project3D(p.x, p.y, baseHeight + 35f)
                                
                                if (pFoot != null && pHead != null) {
                                    if (p.isParachuting) {
                                        val pParaLeft = project3D(p.x - 22f, p.y, baseHeight + 65f)
                                        val pParaRight = project3D(p.x + 22f, p.y, baseHeight + 65f)
                                        val pParaTopLeft = project3D(p.x - 26f, p.y, baseHeight + 75f)
                                        
                                        if (pParaLeft != null && pParaRight != null && pParaTopLeft != null) {
                                            drawLine(Color.White.copy(alpha = 0.45f), Offset(pParaLeft.x, pParaLeft.y), Offset(pFoot.x, pFoot.y), 1.5f)
                                            drawLine(Color.White.copy(alpha = 0.45f), Offset(pParaRight.x, pParaRight.y), Offset(pFoot.x, pFoot.y), 1.5f)
                                            val pWidth = (52f / rd) * focalLength
                                            val pHeight = (15f / rd) * focalLength
                                            drawOval(
                                                color = Color.White.copy(alpha = 0.85f),
                                                topLeft = Offset(pParaTopLeft.x, pParaTopLeft.y),
                                                size = Size(pWidth, pHeight)
                                            )
                                        }
                                    }

                                    val capColor = if (p.id == 0) Color(0xFF33FF57) else Color(0xFFFF3333)
                                    val bodyColor = if (p.id == 0) Color(0xFF239E45) else Color(0xFFB12020)
                                    val backpackColor = Color(0xFF1E2835)
                                    val armorColor = Color(0xFF425166)

                                    // 1. PROJECTED 3D LEGS
                                    val pLegL = project3D(p.x + cos(p.angle + PI.toFloat()/2f) * 6f, p.y + sin(p.angle + PI.toFloat()/2f) * 6f, baseHeight)
                                    val pLegR = project3D(p.x + cos(p.angle - PI.toFloat()/2f) * 6f, p.y + sin(p.angle - PI.toFloat()/2f) * 6f, baseHeight)
                                    val pHipL = project3D(p.x + cos(p.angle + PI.toFloat()/2f) * 8f, p.y + sin(p.angle + PI.toFloat()/2f) * 8f, baseHeight + 11f)
                                    val pHipR = project3D(p.x + cos(p.angle - PI.toFloat()/2f) * 8f, p.y + sin(p.angle - PI.toFloat()/2f) * 8f, baseHeight + 11f)

                                    if (pLegL != null && pHipL != null) {
                                        drawLine(Color.DarkGray, Offset(pLegL.x, pLegL.y), Offset(pHipL.x, pHipL.y), (6f * focalLength / rd).coerceIn(2f, 10f))
                                    }
                                    if (pLegR != null && pHipR != null) {
                                        drawLine(Color.DarkGray, Offset(pLegR.x, pLegR.y), Offset(pHipR.x, pHipR.y), (6f * focalLength / rd).coerceIn(2f, 10f))
                                    }

                                    // 2. PROJECTED 3D TORSO (Shaded Polyhedron with Straps)
                                    val pShoulderL = project3D(p.x + cos(p.angle + PI.toFloat()/2f) * 11f, p.y + sin(p.angle + PI.toFloat()/2f) * 11f, baseHeight + 25f)
                                    val pShoulderR = project3D(p.x + cos(p.angle - PI.toFloat()/2f) * 11f, p.y + sin(p.angle - PI.toFloat()/2f) * 11f, baseHeight + 25f)

                                    if (pHipL != null && pHipR != null && pShoulderL != null && pShoulderR != null) {
                                        val torsoPath = androidx.compose.ui.graphics.Path().apply {
                                            moveTo(pHipL.x, pHipL.y)
                                            lineTo(pHipR.x, pHipR.y)
                                            lineTo(pShoulderR.x, pShoulderR.y)
                                            lineTo(pShoulderL.x, pShoulderL.y)
                                            close()
                                        }
                                        drawPath(path = torsoPath, color = bodyColor)

                                        // Harness Straps crossing the chest for detail
                                        val lineThick = (3f * focalLength / rd).coerceIn(1f, 4f)
                                        drawLine(armorColor, Offset(pHipL.x, pHipL.y), Offset(pShoulderR.x, pShoulderR.y), lineThick)
                                        drawLine(armorColor, Offset(pHipR.x, pHipR.y), Offset(pShoulderL.x, pShoulderL.y), lineThick)
                                    } else {
                                        // Fallback boundary circle
                                        val pBodyWidth = (16f / rd) * focalLength
                                        drawCircle(color = capColor, radius = pBodyWidth, center = Offset(pFoot.x, pFoot.y))
                                    }

                                    // 3. PROJECTED 3D BACKPACK (Tactical rear container box)
                                    val pBackpackL = project3D(p.x - cos(p.angle)*8f + cos(p.angle + PI.toFloat()/2f)*7f, p.y - sin(p.angle)*8f + sin(p.angle + PI.toFloat()/2f)*7f, baseHeight + 22f)
                                    val pBackpackR = project3D(p.x - cos(p.angle)*8f + cos(p.angle - PI.toFloat()/2f)*7f, p.y - sin(p.angle)*8f + sin(p.angle - PI.toFloat()/2f)*7f, baseHeight + 22f)
                                    val pBackpackLowL = project3D(p.x - cos(p.angle)*8f + cos(p.angle + PI.toFloat()/2f)*7f, p.y - sin(p.angle)*8f + sin(p.angle + PI.toFloat()/2f)*7f, baseHeight + 12f)
                                    val pBackpackLowR = project3D(p.x - cos(p.angle)*8f + cos(p.angle - PI.toFloat()/2f)*7f, p.y - sin(p.angle)*8f + sin(p.angle - PI.toFloat()/2f)*7f, baseHeight + 12f)

                                    if (pBackpackL != null && pBackpackR != null && pBackpackLowL != null && pBackpackLowR != null) {
                                        val bpPath = androidx.compose.ui.graphics.Path().apply {
                                            moveTo(pBackpackLowL.x, pBackpackLowL.y)
                                            lineTo(pBackpackLowR.x, pBackpackLowR.y)
                                            lineTo(pBackpackR.x, pBackpackR.y)
                                            lineTo(pBackpackL.x, pBackpackL.y)
                                            close()
                                        }
                                        drawPath(path = bpPath, color = backpackColor)
                                        drawPath(path = bpPath, color = Color.Black, style = Stroke((2f * focalLength / rd).coerceIn(0.8f, 3f)))
                                    }

                                    // 4. WEAPON & ARTICULATED 3D ARMS HOLDING STANCE
                                    val barrelLength = 22f
                                    val bx = p.x + cos(p.angle) * barrelLength
                                    val by = p.y + sin(p.angle) * barrelLength
                                    val pGunS = project3D(p.x + cos(p.angle) * 7f, p.y + sin(p.angle) * 7f, baseHeight + 18f)
                                    val pGunE = project3D(bx, by, baseHeight + 18f)
                                    val pGrip = project3D(p.x + cos(p.angle) * 11f, p.y + sin(p.angle) * 11f, baseHeight + 18f)

                                    if (pGunS != null && pGunE != null) {
                                        // Glowing muzzle flash particle effect when weapon is fired
                                        if (System.currentTimeMillis() - p.lastShotTime < 75L) {
                                            val flashRadius = (16f / rd) * focalLength
                                            drawCircle(
                                                color = Color(0xFFFF9800), // Fire Orange glow
                                                radius = flashRadius,
                                                center = Offset(pGunE.x, pGunE.y)
                                            )
                                            drawCircle(
                                                color = Color(0xFFFFEB3B), // Hot yellow core
                                                radius = flashRadius * 0.58f,
                                                center = Offset(pGunE.x, pGunE.y)
                                            )
                                            // Spark line
                                            val pSpark = project3D(bx + cos(p.angle) * 12f, by + sin(p.angle) * 12f, baseHeight + 18f)
                                            if (pSpark != null) {
                                                drawLine(
                                                    color = Color(0xFFFFCC00),
                                                    start = Offset(pGunE.x, pGunE.y),
                                                    end = Offset(pSpark.x, pSpark.y),
                                                    strokeWidth = 3f
                                                 )
                                            }
                                        }
                                        // Solid rifle barrel
                                        drawLine(
                                            color = Color.Black,
                                            start = Offset(pGunS.x, pGunS.y),
                                            end = Offset(pGunE.x, pGunE.y),
                                            strokeWidth = (5f * focalLength / rd).coerceIn(2.5f, 7f)
                                        )
                                        // Mini iron sight tip
                                        val pSight = project3D(bx, by, baseHeight + 20f)
                                        if (pSight != null) {
                                            drawLine(Color.Red, Offset(pGunE.x, pGunE.y), Offset(pSight.x, pSight.y), 2f)
                                        }

                                        // Left Arm - Shoulder to weapon main grip
                                        if (pShoulderL != null && pGrip != null) {
                                            drawLine(
                                                color = bodyColor,
                                                start = Offset(pShoulderL.x, pShoulderL.y),
                                                end = Offset(pGrip.x, pGrip.y),
                                                strokeWidth = (4f * focalLength / rd).coerceIn(1.5f, 5f)
                                            )
                                        }
                                        // Right Arm - Shoulder to weapon front guide track
                                        if (pShoulderR != null) {
                                            drawLine(
                                                color = bodyColor,
                                                start = Offset(pShoulderR.x, pShoulderR.y),
                                                end = Offset(pGunS.x, pGunS.y),
                                                strokeWidth = (4f * focalLength / rd).coerceIn(1.5f, 5f)
                                            )
                                        }
                                    }

                                    // 5. HELMET AND GLOWING GLASS VISOR (Tactical Sphere & High-tech HUD shield)
                                    val pHeadRadius = (11f / rd) * focalLength
                                    drawCircle(
                                        color = Color.DarkGray,
                                        radius = pHeadRadius,
                                        center = Offset(pHead.x, pHead.y)
                                    )
                                    // Colored crown insignia stripe
                                    drawCircle(
                                        color = capColor.copy(alpha = 0.6f),
                                        radius = pHeadRadius * 0.72f,
                                        center = Offset(pHead.x, pHead.y),
                                        style = Stroke((2f * focalLength / rd).coerceIn(1f, 3f))
                                    )

                                    // Visor points
                                    val pVisorL = project3D(p.x + cos(p.angle) * 7f + cos(p.angle + PI.toFloat()/3f) * 5f, p.y + sin(p.angle) * 7f + sin(p.angle + PI.toFloat()/3f) * 5f, baseHeight + 35f)
                                    val pVisorR = project3D(p.x + cos(p.angle) * 7f + cos(p.angle - PI.toFloat()/3f) * 5f, p.y + sin(p.angle) * 7f + sin(p.angle - PI.toFloat()/3f) * 5f, baseHeight + 35f)

                                    if (pVisorL != null && pVisorR != null) {
                                        drawLine(
                                            color = Color(0xFF00E5FF), // Cyber Cyan Visor line
                                            start = Offset(pVisorL.x, pVisorL.y),
                                            end = Offset(pVisorR.x, pVisorR.y),
                                            strokeWidth = (3.5f * focalLength / rd).coerceIn(1.5f, 5f)
                                        )
                                    }

                                    val hpWidth = (40f / rd) * focalLength
                                    if (hpWidth > 2f) {
                                        val hpPercent = p.hp / 100f
                                        val barY = pHead.y - (12f / rd * focalLength)
                                        drawRect(
                                            color = Color.Red,
                                            topLeft = Offset(pHead.x - hpWidth / 2f, barY),
                                            size = Size(hpWidth, (4f / rd * focalLength).coerceIn(1f, 4f))
                                        )
                                        drawRect(
                                            color = Color.Green,
                                            topLeft = Offset(pHead.x - hpWidth / 2f, barY),
                                            size = Size(hpWidth * hpPercent, (4f / rd * focalLength).coerceIn(1f, 4f))
                                        )
                                        if (p.shield > 0) {
                                            val shieldPercent = p.shield / 100f
                                            drawRect(
                                                color = SafeBlue,
                                                topLeft = Offset(pHead.x - hpWidth / 2f, barY + (6f / rd * focalLength).coerceIn(2f, 6f)),
                                                size = Size(hpWidth * shieldPercent, (2f / rd * focalLength).coerceIn(1f, 3f))
                                            )
                                        }

                                        if (rd < 700f) {
                                            val labelString = if (p.id == 0) "Sardar (YOU)" else p.name
                                            val pNamePaint = android.graphics.Paint().apply {
                                                color = if (p.id == 0) android.graphics.Color.WHITE else android.graphics.Color.RED
                                                textSize = (18f * focalLength / rd).coerceIn(8f, 12f)
                                                textAlign = android.graphics.Paint.Align.CENTER
                                                isFakeBoldText = true
                                            }
                                            drawContext.canvas.nativeCanvas.drawText(
                                                labelString,
                                                pHead.x,
                                                pHead.y - (22f / rd * focalLength),
                                                pNamePaint
                                            )
                                        }
                                    }
                                }
                            })
                        }
                    }
                }

                // Render back-to-front sorted draw requests
                drawList.sorted().forEach { item ->
                    item.drawBlock(this)
                }

            } else {
                // --- 2D CLASSIC STRATEGIC VIEW ---
                val worldToScreenOffsetX = centerScreenX - player.x
                val worldToScreenOffsetY = centerScreenY - player.y

                val borderLeft = worldToScreenOffsetX
                val borderTop = worldToScreenOffsetY
                val borderRight = worldToScreenOffsetX + engine.mapSize
                val borderBottom = worldToScreenOffsetY + engine.mapSize

                drawRect(
                    color = Color(0xFF1B2B1B),
                    topLeft = Offset(borderLeft, borderTop),
                    size = Size(engine.mapSize, engine.mapSize)
                )

                val gridSize = 200f
                var currX = 0f
                while (currX <= engine.mapSize) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.04f),
                        start = Offset(borderLeft + currX, borderTop),
                        end = Offset(borderLeft + currX, borderBottom),
                        strokeWidth = 2f
                    )
                    currX += gridSize
                }
                var currY = 0f
                while (currY <= engine.mapSize) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.04f),
                        start = Offset(borderLeft, borderTop + currY),
                        end = Offset(borderRight, borderTop + currY),
                        strokeWidth = 2f
                    )
                    currY += gridSize
                }

                engine.lootItems.forEach { loot ->
                    val lootScreenX = loot.x + worldToScreenOffsetX
                    val lootScreenY = loot.y + worldToScreenOffsetY
                    if (lootScreenX in -100f..size.width + 100f && lootScreenY in -100f..size.height + 100f) {
                        drawCircle(
                            color = loot.color.copy(alpha = 0.2f),
                            radius = 20f,
                            center = Offset(lootScreenX, lootScreenY)
                        )
                        drawCircle(
                            color = loot.color,
                            radius = 4f,
                            center = Offset(lootScreenX, lootScreenY)
                        )
                        drawRect(
                            color = loot.color.copy(alpha = 0.7f),
                            topLeft = Offset(lootScreenX - 8f, lootScreenY - 8f),
                            size = Size(16f, 16f),
                            style = Stroke(2f)
                        )
                    }
                }

                engine.structures.forEach { struct ->
                    val structX = struct.x + worldToScreenOffsetX
                    val structY = struct.y + worldToScreenOffsetY
                    if (structX in -200f..size.width + 200f && structY in -200f..size.height + 200f) {
                        when (struct.type) {
                            StructureType.BUNKER -> {
                                drawCircle(
                                    color = Color.DarkGray,
                                    radius = struct.radius,
                                    center = Offset(structX, structY)
                                )
                                drawCircle(
                                    color = Color.Gray,
                                    radius = struct.radius - 8f,
                                    center = Offset(structX, structY)
                                )
                                drawCircle(
                                    color = Color(0xFF333333),
                                    radius = struct.radius - 16f,
                                    center = Offset(structX, structY)
                                )
                            }
                            StructureType.ROCK -> {
                                drawCircle(
                                    color = Color(0xFF6D7B8D),
                                    radius = struct.radius,
                                    center = Offset(structX, structY)
                                )
                                drawCircle(
                                    color = Color(0xFF4C5664),
                                    radius = struct.radius - 4f,
                                    center = Offset(structX, structY)
                                )
                            }
                            StructureType.TREE -> {
                                drawCircle(
                                    color = Color(0xFF5C4033),
                                    radius = 6f,
                                    center = Offset(structX, structY)
                                )
                                drawCircle(
                                    color = Color(0xFF2E5A1C).copy(alpha = 0.82f),
                                    radius = struct.radius,
                                    center = Offset(structX, structY)
                                )
                                drawCircle(
                                    color = Color(0xFF3E8E30).copy(alpha = 0.7f),
                                    radius = struct.radius * 0.7f,
                                    center = Offset(structX, structY)
                                )
                            }
                            StructureType.CRATE -> {
                                drawRect(
                                    color = AlertOrange,
                                    topLeft = Offset(structX - struct.radius, structY - struct.radius),
                                    size = Size(struct.radius * 2f, struct.radius * 2f)
                                )
                            }
                        }
                    }
                }

                engine.players.values.forEach { p ->
                    if (p.isDead) return@forEach
                    val pScreenX = p.x + worldToScreenOffsetX
                    val pScreenY = p.y + worldToScreenOffsetY
                    if (pScreenX in -100f..size.width + 100f && pScreenY in -100f..size.height + 100f) {
                        if (p.isParachuting) {
                            drawOval(
                                color = Color.White.copy(alpha = 0.8f),
                                topLeft = Offset(pScreenX - 30f, pScreenY - 35f),
                                size = Size(60f, 18f)
                            )
                            drawLine(
                                color = Color.White.copy(alpha = 0.4f),
                                start = Offset(pScreenX - 25f, pScreenY - 26f),
                                end = Offset(pScreenX, pScreenY),
                                strokeWidth = 2f
                            )
                            drawLine(
                                color = Color.White.copy(alpha = 0.4f),
                                start = Offset(pScreenX + 25f, pScreenY - 26f),
                                end = Offset(pScreenX, pScreenY),
                                strokeWidth = 2f
                            )
                        }

                        val barrelLength = 26f
                        val bx = pScreenX + cos(p.angle) * barrelLength
                        val by = pScreenY + sin(p.angle) * barrelLength
                        drawLine(
                            color = Color.Black,
                            start = Offset(pScreenX, pScreenY),
                            end = Offset(bx, by),
                            strokeWidth = 6f
                        )

                        val capColor = if (p.id == 0) Color(0xFF33FF57) else Color(0xFFFF3333)
                        drawCircle(
                            color = capColor,
                            radius = 16f,
                            center = Offset(pScreenX, pScreenY)
                        )
                        drawCircle(
                            color = Color.DarkGray,
                            radius = 11f,
                            center = Offset(pScreenX, pScreenY)
                        )

                        val hpWidth = 40f
                        val hpPercent = p.hp / 100f
                        val barY = pScreenY - 24f
                        drawRect(
                            color = Color.Red,
                            topLeft = Offset(pScreenX - hpWidth / 2f, barY),
                            size = Size(hpWidth, 4f)
                        )
                        drawRect(
                            color = Color.Green,
                            topLeft = Offset(pScreenX - hpWidth / 2f, barY),
                            size = Size(hpWidth * hpPercent, 4f)
                        )
                        if (p.shield > 0) {
                            val shieldPercent = p.shield / 100f
                            drawRect(
                                color = SafeBlue,
                                topLeft = Offset(pScreenX - hpWidth / 2f, barY + 5f),
                                size = Size(hpWidth * shieldPercent, 2f)
                            )
                        }
                    }
                }

                engine.projectiles.forEach { bullet ->
                    val bScreenX = bullet.x + worldToScreenOffsetX
                    val bScreenY = bullet.y + worldToScreenOffsetY
                    if (bScreenX in 0f..size.width && bScreenY in 0f..size.height) {
                        drawLine(
                            color = bullet.color,
                            start = Offset(bScreenX - bullet.dx * 16f, bScreenY - bullet.dy * 16f),
                            end = Offset(bScreenX, bScreenY),
                            strokeWidth = 3f
                        )
                    }
                }

                engine.decals.forEach { d ->
                    val dScreenX = d.x + worldToScreenOffsetX
                    val dScreenY = d.y + worldToScreenOffsetY
                    if (dScreenX in 0f..size.width && dScreenY in 0f..size.height) {
                        drawCircle(
                            color = d.color.copy(alpha = d.alpha),
                            radius = d.size,
                            center = Offset(dScreenX, dScreenY)
                        )
                    }
                }

                val zoneScreenCenterX = engine.zone.centerX + worldToScreenOffsetX
                val zoneScreenCenterY = engine.zone.centerY + worldToScreenOffsetY

                drawCircle(
                    color = Color.White,
                    radius = engine.zone.currentRadius,
                    center = Offset(zoneScreenCenterX, zoneScreenCenterY),
                    style = Stroke(
                        width = 4f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 15f), 0f)
                    )
                )
                drawCircle(
                    color = SafeBlue.copy(alpha = 0.5f),
                    radius = engine.zone.currentRadius,
                    center = Offset(zoneScreenCenterX, zoneScreenCenterY),
                    style = Stroke(width = 8f)
                )
                drawCircle(
                    color = SafeBlue,
                    radius = engine.zone.currentRadius,
                    center = Offset(zoneScreenCenterX, zoneScreenCenterY),
                    style = Stroke(width = 2f)
                )
            }
        }

        // Screen vignette blood damage pulsing indicator if health is low or player outside playzone
        val isLowHealth = player.hp < 40
        val isOutsidePlayzone = hypot(player.x - engine.zone.centerX, player.y - engine.zone.centerY) > engine.zone.currentRadius
        
        if (isLowHealth || isOutsidePlayzone) {
            val pulseColorState = rememberInfiniteTransition(label = "PulsingVignette")
            val pulseAlpha by pulseColorState.animateFloat(
                initialValue = 0.1f,
                targetValue = 0.42f,
                animationSpec = infiniteRepeatable(
                    animation = tween(800, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "vAlpha"
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(
                        16.dp, 
                        if (isOutsidePlayzone) SafeBlue.copy(alpha = pulseAlpha) else BloodRed.copy(alpha = pulseAlpha)
                    )
            )
        }

        // --- MOBILE HUD GRAPHICS LAYOUTS ---
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
                .statusBarsPadding()
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // HUD Top-Bar: Statistics coordinates, zone timers, and kill feeds
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Game counters
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.75f)),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Warning, contentDescription = "Alive", tint = BrassGold, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "🔥 ALIVE: ${engine.getAlivePlayersCount()}",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Kills", tint = BloodRed, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "💀 KILLS: ${player.kills}",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Playzone timer tracker
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (engine.zone.state == ZoneState.SHRINKING) BloodRed.copy(alpha = 0.8f) else Color.Black.copy(alpha = 0.72f)
                    ),
                    border = BorderStroke(1.dp, SafeBlue.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (engine.zone.state == ZoneState.SHRINKING) "ZONE SHRINKING!" else "SAFE ZONE SHRINK:",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (engine.zone.state == ZoneState.SHRINKING) "!! RUN !!" else "${engine.zone.timeLeft}s",
                            color = if (engine.zone.state == ZoneState.SHRINKING) Color.Yellow else SafeBlue,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                // Simple mini Map Compass alignment helper and keyboard controls card
                Column(horizontalAlignment = Alignment.End) {
                    // Segmented Selector for 3D vs 2D camera perspectives
                    Card(
                        modifier = Modifier.padding(bottom = 6.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.85f)),
                        border = BorderStroke(1.dp, SafeBlue.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { is3DMode = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (is3DMode) SafeBlue else Color.Transparent,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .height(28.dp)
                                    .testTag("toggle_3d_mode")
                            ) {
                                Text("3D VR 🚀", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Button(
                                onClick = { is3DMode = false },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (!is3DMode) SafeBlue else Color.Transparent,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .height(28.dp)
                                    .testTag("toggle_2d_mode")
                            ) {
                                Text("2D Map", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.75f))
                    ) {
                        Text(
                            text = "COMPASS 🧭\nN: 0°  E: 90°",
                            color = Color.LightGray,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.82f)),
                        border = BorderStroke(1.dp, SafeBlue.copy(alpha = 0.4f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Keys",
                                tint = SafeBlue,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "WASD/Arrows: Move | SPACE: Shoot | R: Reload | F: Loot",
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // HUD Middle-Right Row: Kill Feed dynamic ticks
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp),
                contentAlignment = Alignment.TopStart
            ) {
                LazyColumn(
                    modifier = Modifier
                        .width(260.dp)
                        .background(Color.Transparent)
                ) {
                    items(engine.killFeed, key = { it.timestamp + it.victim.hashCode() }) { entry ->
                        // Styled logs: "Sardar killed Bot with M416"
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    when {
                                        entry.killer == "SYSTEM" -> Color.Black.copy(alpha = 0.6f)
                                        entry.isKillerPlayer -> AlertOrange.copy(alpha = 0.18f)
                                        entry.isVictimPlayer -> BloodRed.copy(alpha = 0.22f)
                                        else -> Color.Black.copy(alpha = 0.42f)
                                    }
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            if (entry.killer == "SYSTEM") {
                                // System diagnostic news feed
                                Text(
                                    text = entry.victim,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = entry.killer,
                                        color = if (entry.isKillerPlayer) AlertOrange else Color.Yellow,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                    Text("🔫", fontSize = 10.sp)
                                    Text(
                                        text = entry.victim,
                                        color = if (entry.isVictimPlayer) Color.Red else Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "(${entry.weapon})",
                                        color = BrassGold,
                                        fontSize = 9.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // HUD Bottom-Bar: Controls dashboard, virtual joysticks and active combat decks
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                // --- LEFT: INTERACTIVE FLUID VIRTUAL JOYSTICK ---
                Box(
                    modifier = Modifier
                        .size(130.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.42f))
                        .border(2.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { },
                                onDragEnd = {
                                    // Reset offset position and cancel movement on joystick handle release
                                    joystickHandleOffset = Offset.Zero
                                    viewModel.handleMoveJoystick(0f, 0f)
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val newOffset = joystickHandleOffset + dragAmount
                                    val dragDist = hypot(newOffset.x, newOffset.y)

                                    if (dragDist < joystickOuterRadius) {
                                        joystickHandleOffset = newOffset
                                    } else {
                                        // Constrain to maximum bounds
                                        val angle = atan2(newOffset.y, newOffset.x)
                                        joystickHandleOffset = Offset(
                                            x = cos(angle) * joystickOuterRadius,
                                            y = sin(angle) * joystickOuterRadius
                                        )
                                    }

                                    // Normalize movement vectors between -1f and 1f
                                    val ndx = joystickHandleOffset.x / joystickOuterRadius
                                    val ndy = joystickHandleOffset.y / joystickOuterRadius
                                    viewModel.handleMoveJoystick(ndx, ndy)
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // Inner trackpad reference
                    Box(
                        modifier = Modifier
                            .size(35.dp)
                            .offset {
                                IntOffset(
                                    x = joystickHandleOffset.x.roundToInt(),
                                    y = joystickHandleOffset.y.roundToInt()
                                )
                            }
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(AlertOrange, AlertOrange.copy(alpha = 0.6f))
                                )
                            )
                            .border(1.dp, Color.White, CircleShape)
                    )
                }

                // --- CENTER: TACTICAL HEALTH & SHIELD HUD OVERLAY ---
                val isCritical = player.hp < 35
                val infiniteTransitionHUD = rememberInfiniteTransition(label = "hudBorderPulsing")
                val hudBorderAlpha by infiniteTransitionHUD.animateFloat(
                    initialValue = 0.3f,
                    targetValue = 1.0f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(650, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "borderAlpha"
                )

                val hpProgress = (player.hp.toFloat() / 100f).coerceIn(0f, 1f)
                val shieldProgress = (player.shield.toFloat() / 100f).coerceIn(0f, 1f)

                Card(
                    modifier = Modifier
                        .width(210.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .testTag("player_health_hud")
                        .border(
                            width = if (isCritical) 2.dp else 1.dp,
                            color = if (isCritical) BloodRed.copy(alpha = hudBorderAlpha) else Color.White.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(12.dp)
                        ),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isCritical) Color(0xFF2C0F11).copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.8f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        // Tactical status readout (Header)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Favorite,
                                    contentDescription = "Vitals",
                                    tint = if (isCritical) Color.Red else Color(0xFF00FF87),
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isCritical) "WARNING: SYSTEM LOW" else "VITAL SIGNS",
                                    color = if (isCritical) Color.Yellow else Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            // Live badge indicator
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (isCritical) BloodRed else Color(0xFF1E2835))
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "LIVE",
                                    color = Color.White,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // HP Section
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "HP",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("player_health_label")
                                )
                                Text(
                                    text = "${player.hp}/100",
                                    color = if (isCritical) Color.Red else Color.Green,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            LinearProgressIndicator(
                                progress = { hpProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape),
                                color = when {
                                    isCritical -> BloodRed
                                    player.hp < 70 -> AlertOrange
                                    else -> Color(0xFF00FF87)
                                },
                                trackColor = Color.White.copy(alpha = 0.12f)
                            )
                        }

                        // Shield Armor Section
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ARMOR SHIELD",
                                    color = SafeBlue,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("player_shield_label")
                                )
                                Text(
                                    text = "${player.shield}/100",
                                    color = SafeBlue,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            LinearProgressIndicator(
                                progress = { shieldProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(CircleShape),
                                color = SafeBlue,
                                trackColor = Color.White.copy(alpha = 0.12f)
                            )
                        }

                        // Healing timer integration
                        if (engine.healTimer > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFFE65100).copy(alpha = 0.3f))
                                    .padding(vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "MEDKIT: ${String.format("%.1f", engine.healTimer)}s remaining",
                                    color = Color.Yellow,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }

                // --- RIGHT: ACTIVE COMBAT AND MEDICAL PANEL VIEWS ---
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. Proximity Loot Button (Displays dynamically when standing close to loot box)
                    val standingOnLoot = engine.lootItems.any { hypot(it.x - player.x, it.y - player.y) < 40f }
                    if (standingOnLoot) {
                        val closestLoot = engine.lootItems.minByOrNull { hypot(it.x - player.x, it.y - player.y) }
                        Button(
                            onClick = { viewModel.triggerLoot() },
                            colors = ButtonDefaults.buttonColors(containerColor = BrassGold),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(44.dp)
                                .testTag("loot_action_button")
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = "Loot Item", tint = Color.Black)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "TAKE: ${closestLoot?.name}",
                                color = Color.Black,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    // 2. Medical healing fast-use tray
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // First Aid Button
                        SmallHealKitButton(
                            label = "FirstAid",
                            count = engine.firstAidCount,
                            emoji = "🎒",
                            color = Color(0xFF33FF63)
                        ) {
                            viewModel.triggerMedicalUnit(LootType.FIRST_AID)
                        }
                        
                        // Med Kit Button
                        SmallHealKitButton(
                            label = "MedKit",
                            count = engine.medKitCount,
                            emoji = "➕",
                            color = Color(0xFF33FFB0)
                        ) {
                            viewModel.triggerMedicalUnit(LootType.MED_KIT)
                        }

                        // Boost Energy Drink button
                        SmallHealKitButton(
                            label = "Drink",
                            count = engine.drinkCount,
                            emoji = "🥫",
                            color = Color(0xFF339FFF)
                        ) {
                            viewModel.triggerMedicalUnit(LootType.DRINK)
                        }
                    }

                    // 3. Fire Actions, Weapon details and Reload Button
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Reload Action Button
                        Button(
                            onClick = { viewModel.triggerReload() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray),
                            shape = CircleShape,
                            modifier = Modifier
                                .size(52.dp)
                                .testTag("reload_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Reload",
                                tint = Color.White
                            )
                        }

                        // Massive Orange SHOOT button!
                        Button(
                            onClick = { viewModel.triggerFireWeapon() },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = AlertOrange),
                            modifier = Modifier
                                .size(72.dp)
                                .border(2.dp, Color.White, CircleShape)
                                .testTag("shoot_button")
                        ) {
                            Text(
                                text = "FIRE",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    // Active Weapon Status Plate Card
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.8f)),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                        modifier = Modifier.width(160.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = player.currentGun.name,
                                color = BrassGold,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${player.ammoInClip} / ${player.totalAmmo}",
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = player.currentGun.ammoType,
                                    color = Color.Gray,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // --- IMMERSIVE HIGH-TECH GAME END NOTIFICATION OVERLAY ---
        if (isMatchFinished) {
            val finalRank = viewModel.finalPlacement
            val isWin = finalRank == 1
            
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.85f))
                    .testTag("game_over_notification"),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .padding(16.dp)
                        .border(
                            width = 2.dp,
                            color = if (isWin) Color(0xFFFFD700) else Color(0xFFFF3333),
                            shape = RoundedCornerShape(16.dp)
                        ),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1216).copy(alpha = 0.95f))
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Icon / Badge Header
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(if (isWin) Color(0xFFFFD700).copy(alpha = 0.15f) else Color(0xFFFF3333).copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isWin) Icons.Default.Warning else Icons.Default.Close,
                                contentDescription = if (isWin) "Victory" else "Defeated",
                                tint = if (isWin) Color(0xFFFFD700) else Color(0xFFFF3333),
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        // Status Readouts
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "MATCH CONCLUDED",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Gray,
                                letterSpacing = 2.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isWin) "🏆 TACTICAL VICTORY 🏆" else "☠️ OPERATIONAL DEFEAT",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isWin) Color(0xFFFFD700) else Color(0xFFFF3333),
                                textAlign = TextAlign.Center
                            )
                        }

                        // Performance telemetry grid
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White.copy(alpha = 0.03f), RoundedCornerShape(12.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "TACTICAL SUMMARY",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = SafeBlue,
                                letterSpacing = 1.sp,
                                fontFamily = FontFamily.Monospace
                            )

                            // Grid Rows
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("PLACEMENT", color = Color.LightGray, fontSize = 11.sp)
                                Text(
                                    text = "#$finalRank / 100",
                                    color = if (isWin) Color(0xFFFFD700) else Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.testTag("match_end_placement")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("ELIMINATIONS", color = Color.LightGray, fontSize = 11.sp)
                                Text(
                                    text = "${player.kills} Kills",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("DAMAGE DISTRIBUTED", color = Color.LightGray, fontSize = 11.sp)
                                Text(
                                    text = "${player.damageDealt} HP",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }

                            // Match rewards
                            Divider(color = Color.White.copy(alpha = 0.08f))
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("REWARD BONUS", color = Color.LightGray, fontSize = 11.sp)
                                Text(
                                    text = "+${viewModel.bpGained} BP",
                                    color = Color(0xFFFFBC00),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        // CTA Action buttons
                        Button(
                            onClick = { viewModel.proceedToResults() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isWin) Color(0xFFFFD700) else Color(0xFFFF3333),
                                contentColor = Color.Black
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("proceed_results_button")
                        ) {
                            Text(
                                text = "SECURE EARNINGS & PROCEED",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SmallHealKitButton(
    label: String,
    count: Int,
    emoji: String,
    color: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Black.copy(alpha = 0.72f))
            .border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(emoji, fontSize = 14.sp)
            Text(
                text = "$count x",
                color = color,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// 4. MATCH FINISHED EVALUATION (VICTORY / ELIMINATION DETAILS)
@Composable
fun MatchResultsView(viewModel: GameViewModel) {
    val scorePlacement = viewModel.finalPlacement
    val isWinner = scorePlacement == 1

    Box(modifier = Modifier.fillMaxSize()) {
        // High fidelity battle image background
        Image(
            painter = painterResource(
                id = if (isWinner) R.drawable.img_victory_bg_1781793533286 else R.drawable.img_lobby_bg_1781793512358
            ),
            contentDescription = "Match Result splash",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Gradient dark mask overlays
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            DarkTactical.copy(alpha = 0.85f),
                            DarkTactical
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .statusBarsPadding()
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            // Triumph Header
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (isWinner) {
                    Text(
                        text = "🏆 WINNER WINNER 🏆",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = BrassGold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "CHICKEN DINNER!",
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.Yellow,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.Center
                    )
                } else {
                    Text(
                        text = "☠️ ELIMINATED ☠️",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Better luck next time!",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                // Big Placement text
                Text(
                    text = "#$scorePlacement / 100",
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Black,
                    color = if (isWinner) BrassGold else Color.White,
                    fontFamily = FontFamily.Monospace
                )
            }

            // Middle Statistics Breakdown Deck
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.8f)),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .padding(vertical = 10.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "TACTICAL PERFORMANCE LOG",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Kills icon", tint = BloodRed, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Total Opponents Eliminated", color = Color.White, fontSize = 13.sp)
                        }
                        Text("${viewModel.finalKills} Kills", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Warning, contentDescription = "Dmg", tint = AlertOrange, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Damage Hits Dealt", color = Color.White, fontSize = 13.sp)
                        }
                        Text("${viewModel.finalDamage} DMG", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }

                    Divider(color = Color.White.copy(alpha = 0.1f))

                    // Rewards gains
                    Text(
                        text = "REWARDS RECEIVED",
                        color = BrassGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Battle Points (BP)", color = Color.LightGray, fontSize = 13.sp)
                        Text("+ ${viewModel.bpGained} BP", color = BrassGold, fontWeight = FontWeight.Black, fontSize = 15.sp)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("XP Acquired", color = Color.LightGray, fontSize = 13.sp)
                        Text("+ ${viewModel.xpEarned} XP", color = Color(0xFF33FF57), fontWeight = FontWeight.Black, fontSize = 15.sp)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Matchmaking Rank Points Update", color = Color.LightGray, fontSize = 13.sp)
                        val pointsSymbol = if (viewModel.rpChangeVal >= 0) "+" else ""
                        Text(
                            text = "$pointsSymbol${viewModel.rpChangeVal} RP",
                            color = if (viewModel.rpChangeVal >= 0) SafeBlue else BloodRed,
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp
                        )
                    }
                }
            }

            // Bottom Continue
            Button(
                onClick = { viewModel.exitMatchToLobby() },
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .height(56.dp)
                    .testTag("results_return_lobby_button"),
                colors = ButtonDefaults.buttonColors(containerColor = AlertOrange),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "RETURN TO LOBBY",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    color = Color.White
                )
            }
        }
    }
}

// 5. THE FIRE BATTLE SHOP (BP PURCHASING PLATFORM)
@Composable
fun FireShopView(viewModel: GameViewModel, profile: PlayerProfile?) {
    val safeProfile = profile ?: PlayerProfile()
    val scope = rememberCoroutineScope()
    
    // Parse unlocked list
    val unlockedList = remember(safeProfile.unlockedSkinsJson) {
        safeProfile.unlockedSkinsJson
            .removePrefix("[")
            .removeSuffix("]")
            .split(",")
            .map { it.trim().trim('"') }
            .filter { it.isNotEmpty() }
    }

    // List of store items
    val weaponSkins = listOf(
        ShopItem("Royal Gold M416", 1200, "Weapon Skin", true),
        ShopItem("Crimson Flame AKM", 600, "Weapon Skin", true),
        ShopItem("Cosmic Neon Groza", 1800, "Weapon Skin", true),
        ShopItem("Viper AWM Sniper", 2500, "Weapon Skin", true)
    )

    val apparelSkins = listOf(
        ShopItem("Tactical Ghillie Suit", 800, "Outfit Suit", false),
        ShopItem("Golden Champion Jacket", 1500, "Outfit Suit", false),
        ShopItem("Shadow Assassin Cloak", 3000, "Outfit Suit", false)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // TOPBAR
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { viewModel.screenState.value = ScreenState.LOBBY },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
            ) {
                Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
            }

            Text("FIRE TACTICAL STORE", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.4f))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Icon(imageVector = Icons.Default.Star, contentDescription = "BP", tint = BrassGold, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("${safeProfile.bp} BP", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Grid contents containing customized cosmetics cards
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "🔥 WEAPON SKINS",
                    color = BrassGold,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }

            items(weaponSkins) { item ->
                ShopItemRow(item, unlockedList, safeProfile, viewModel)
            }

            item {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "🪖 SPECIAL OPERATIONS APPAREL",
                    color = BrassGold,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }

            items(apparelSkins) { item ->
                ShopItemRow(item, unlockedList, safeProfile, viewModel)
            }
        }
    }
}

data class ShopItem(
    val name: String,
    val bpCost: Int,
    val category: String,
    val isWeapon: Boolean
)

@Composable
fun ShopItemRow(
    item: ShopItem,
    unlockedList: List<String>,
    profile: PlayerProfile,
    viewModel: GameViewModel
) {
    val isPurchased = unlockedList.contains(item.name)
    val isCurrentlyEquipped = if (item.isWeapon) {
        profile.equippedWeaponSkin == item.name
    } else {
        profile.equippedSuit == item.name
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.62f)),
        border = BorderStroke(1.dp, if (isCurrentlyEquipped) BrassGold else Color.White.copy(alpha = 0.1f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(item.name, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(item.category, color = Color.Gray, fontSize = 11.sp)
            }

            // Purchase/Equip Button
            if (isPurchased) {
                if (isCurrentlyEquipped) {
                    Button(
                        onClick = {},
                        enabled = false,
                        colors = ButtonDefaults.buttonColors(disabledContainerColor = MilitaryGreen),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("EQUIPPED", color = Color.Green, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = { viewModel.equipItem(item.name, item.isWeapon) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("EQUIP", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                // Buy option
                val canAfford = profile.bp >= item.bpCost
                Button(
                    onClick = { viewModel.purchaseItem(item.name, item.bpCost) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (canAfford) AlertOrange else Color.DarkGray.copy(alpha = 0.5f)
                    ),
                    shape = RoundedCornerShape(8.dp),
                    enabled = canAfford
                ) {
                    Icon(imageVector = Icons.Default.Star, contentDescription = "Gold Price", tint = BrassGold, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("${item.bpCost} BP", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// 6. STATISTICS RECORDS HISTORY
@Composable
fun StatsHistoryView(
    viewModel: GameViewModel,
    profile: PlayerProfile?,
    matchRecords: List<MatchRecord>
) {
    val safeProfile = profile ?: PlayerProfile()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // TOPBAR
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { viewModel.screenState.value = ScreenState.LOBBY },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
            ) {
                Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
            }

            Text("HISTORIC TACTICAL DOSSIER", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)

            IconButton(
                onClick = { viewModel.resetGameHistory() },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.Red.copy(alpha = 0.1f))
            ) {
                Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Grid counters metrics aggregations
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.65f)),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "AGGREGATED CAREER DETAILS",
                    color = BrassGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Matches", color = Color.Gray, fontSize = 11.sp)
                        Text("${safeProfile.matchesPlayed}", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
                    }
                    Column {
                        Text("Wins", color = Color.Gray, fontSize = 11.sp)
                        Text("${safeProfile.wins}", color = Color.Yellow, fontSize = 20.sp, fontWeight = FontWeight.Black)
                    }
                    Column {
                        Text("Kills", color = Color.Gray, fontSize = 11.sp)
                        Text("${safeProfile.kills}", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Damage", color = Color.Gray, fontSize = 11.sp)
                        Text("${safeProfile.damageDealt}", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                    Column {
                        Text("Top 10s", color = Color.Gray, fontSize = 11.sp)
                        Text("${safeProfile.top10Finishes}", color = SafeBlue, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                    Column {
                        val losses = (safeProfile.matchesPlayed - safeProfile.wins).coerceAtLeast(1)
                        val kd = safeProfile.kills.toFloat() / losses
                        Text("K/D Ratio", color = Color.Gray, fontSize = 11.sp)
                        Text(String.format("%.2f", kd), color = Color.Green, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "MATCH LOG HISTORY",
            color = Color.LightGray,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        // Vertical logs list
        if (matchRecords.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(imageVector = Icons.Default.Info, contentDescription = "Empty", tint = Color.Gray, modifier = Modifier.size(32.dp))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("No combat matches played yet! Initiate START MATCH.", color = Color.Gray, fontSize = 13.sp)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(matchRecords) { match ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.42f)),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(14.dp)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                val goldContrast = match.placement <= 10
                                Text(
                                    text = if (match.placement == 1) "🏆 Rank #1" else "Rank #${match.placement}",
                                    color = if (match.placement == 1) Color.Yellow else if (goldContrast) BrassGold else Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text("Damage: ${match.damage}", color = Color.Gray, fontSize = 11.sp)
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("💀 ${match.kills} Kkills", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text("+${match.bpGained} BP", color = BrassGold, fontSize = 11.sp)
                                }

                                val isRankIncrease = match.rankPointsChange >= 0
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            if (isRankIncrease) Color.Green.copy(alpha = 0.12f) else Color.Red.copy(alpha = 0.12f)
                                        )
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    val pointsSymbol = if (isRankIncrease) "+" else ""
                                    Text(
                                        text = "$pointsSymbol${match.rankPointsChange} RP",
                                        color = if (isRankIncrease) Color.Green else Color.Red,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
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
