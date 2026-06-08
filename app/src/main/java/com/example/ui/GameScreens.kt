package com.example.ui

import androidx.compose.animation.*
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.*
import com.example.data.*
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun MainGameScreen(viewModel: GameViewModel) {
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle(initialValue = UserProfile())
    val highScores by viewModel.highScores.collectAsStateWithLifecycle(initialValue = emptyList())
    val currentGameState = viewModel.gameState

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        // Universal Sky Parallax Backdrop
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawSkyBackdrop(viewModel.activeWeather, viewModel.flashIntensity, viewModel.gameTime)
        }

        // Animated Screen Segments based on GameState
        AnimatedContent(
            targetState = currentGameState,
            transitionSpec = {
                slideInVertically { height -> height } + fadeIn() with
                slideOutVertically { height -> -height } + fadeOut()
            },
            label = "ScreenState"
        ) { state ->
            when (state) {
                GameState.MENU -> MainGameMenu(viewModel, userProfile)
                GameState.PLAYING -> ActiveGameplayView(viewModel, userProfile)
                GameState.GAMEOVER -> GameOverView(viewModel)
                GameState.SHOP -> ShopView(viewModel, userProfile)
                GameState.HIGHSCORES -> HighScoresView(viewModel, highScores)
                GameState.SETTINGS -> SettingsView(viewModel, userProfile)
            }
        }
    }
}

// ----------------------------------------------------
// SKY PARALLAX BACKDROP RENDERER
// ----------------------------------------------------
fun DrawScope.drawSkyBackdrop(weather: WeatherConfig, flashIntensity: Float, gameTime: Float) {
    val width = size.width
    val height = size.height

    // 1. Draw solid atmosphere gradients
    val basePurple = Color(0xFF130E26)
    val horizonColor = when {
        flashIntensity > 0.1f -> Color.White.copy(alpha = flashIntensity)
        else -> weather.horizonColorSky
    }

    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(weather.primaryColorSky, horizonColor, basePurple)
        ),
        size = size
    )

    // Cosmic energy lines in the sky (Aurora bands)
    if (weather.type == Weather.AURORA) {
        val path = Path()
        path.moveTo(0f, height * 0.1f)
        for (x in 0..width.toInt() step 50) {
            val waveY = height * 0.12f + sin((x * 0.005f) + gameTime * 0.5f) * 60f
            path.lineTo(x.toFloat(), waveY)
        }
        path.lineTo(width, height * 0.28f)
        path.lineTo(0f, height * 0.28f)
        path.close()

        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0x7710B981), Color(0x00FF8C00))
            )
        )
    }

    // 2. Clear sun/moon disc
    if (weather.type == Weather.CLEAR) {
        drawCircle(
            color = Color(0xFFFFB03A),
            radius = 90f,
            center = Offset(width * 0.78f, height * 0.18f),
            alpha = 0.85f
        )
        drawCircle(
            color = Color(0x3FFFFFE0),
            radius = 130f,
            center = Offset(width * 0.78f, height * 0.18f)
        )
    } else if (weather.type == Weather.STORM) {
        // Draw stormy red eclipse sun
        drawCircle(
            color = Color(0xFF7E22CE),
            radius = 60f,
            center = Offset(width * 0.2f, height * 0.15f),
            alpha = 0.5f
        )
    }

    // 3. Draw ambient ground smog below tracks (clouds layer bottom)
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, Color(0xCC121212), Color(0xFF121212)),
            startY = height * 0.5f,
            endY = height
        ),
        size = size
    )
}

// ----------------------------------------------------
// SCREEN 1: MAIN MENU VIEW
// ----------------------------------------------------
@Composable
fun MainGameMenu(viewModel: GameViewModel, profile: UserProfile) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top profile bar matching Elegant Dark design perfectly
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFD0BCFF)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = profile.selectedSkin.take(2).uppercase(),
                        color = Color(0xFF381E72),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
                Column {
                    Text(
                        text = "LEVEL 42",
                        color = Color(0xFFCAC4D0),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Sky Runner",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .background(Color(0xFF2B2930), RoundedCornerShape(20.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "${profile.totalCoins}",
                    color = Color(0xFFD0BCFF),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .rotate(45f)
                        .background(Color(0xFFD0BCFF), RoundedCornerShape(2.dp))
                )
            }
        }

        // Title branding logo
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 12.dp)
        ) {
            Text(
                text = "SKY DASH",
                fontSize = 46.sp,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Black,
                color = Color.White,
                letterSpacing = 5.sp,
                modifier = Modifier.shadow(8.dp)
            )
            Text(
                text = "CELESTIAL PLATFORM RUNNER",
                color = Color(0xFFD0BCFF),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        // Character Showcase Glider Card inside an Elegant Dark panel
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f) // expand fluidly to fill space elegantly
                .heightIn(min = 180.dp, max = 260.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xFF1D1B20))
                .border(1.dp, Color(0xFF49454F), RoundedCornerShape(28.dp))
                .drawBehind {
                    // Accent glowing gradient directly over the premium card surface
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFD0BCFF).copy(alpha = 0.2f), Color.Transparent),
                            center = Offset(size.width / 2, 0f),
                            radius = size.width * 0.75f
                        ),
                        radius = size.width * 0.75f,
                        center = Offset(size.width / 2, 0f)
                    )
                }
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            // Absolute overlay badge in the card top left corner
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .background(Color(0xCC311111), RoundedCornerShape(12.dp))
                    .border(1.dp, Color(0xFF8C1D18), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(Color(0xFFFFB4AB), CircleShape)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "STORM RISING",
                    color = Color(0xFFFFB4AB),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                val skinConfig = SkinsList.skins.firstOrNull { it.name == profile.selectedSkin } ?: SkinsList.skins.first()
                val center = Offset(size.width / 2, size.height / 2 + sin(System.currentTimeMillis() * 0.003f) * 12f)
                
                // Draw a beautiful preview of the selected celestial glider
                drawGliderSprite(skinConfig.primaryColor, skinConfig.accentColor, center, scale = 1.6f, rollAngle = 0f)
                
                // Draw floating dust around glider
                for (i in 0..4) {
                    val angle = (System.currentTimeMillis() * 0.001f + i * 1.2f).toFloat()
                    drawCircle(
                        color = skinConfig.accentColor.copy(alpha = 0.5f),
                        radius = 4f,
                        center = center + Offset(cos(angle) * 80f, sin(angle) * 24f)
                    )
                }
            }

            // High-contrast region/island tags at card's bottom center
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = profile.selectedSkin.uppercase(),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "Celestial Glider Unit",
                    color = Color(0xFFCAC4D0),
                    fontSize = 11.sp
                )
            }
        }

        // Navigation controls panel in Elegant dark colors
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Button(
                onClick = { viewModel.setGameStateMode(GameState.PLAYING) },
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .height(58.dp)
                    .testTag("launch_race_btn"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFD0BCFF),
                    contentColor = Color(0xFF381E72)
                ),
                shape = RoundedCornerShape(16.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "START RUN",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF381E72),
                        letterSpacing = 2.sp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        Icons.Filled.PlayArrow,
                        contentDescription = "Start",
                        tint = Color(0xFF381E72),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(0.9f),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = { viewModel.setGameStateMode(GameState.SHOP) },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("open_shop_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1D1B20)),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFF49454F))
                ) {
                    Icon(Icons.Filled.ShoppingCart, contentDescription = "Shop", tint = Color(0xFFD0BCFF), modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("STORE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFCAC4D0), letterSpacing = 0.5.sp)
                }

                Button(
                    onClick = { viewModel.setGameStateMode(GameState.HIGHSCORES) },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("open_high_scores_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1D1B20)),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFF49454F))
                ) {
                    Icon(Icons.Filled.List, contentDescription = "High Scores", tint = Color(0xFFD0BCFF), modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("HISTORY", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFCAC4D0), letterSpacing = 0.5.sp)
                }
            }

            Button(
                onClick = { viewModel.setGameStateMode(GameState.SETTINGS) },
                modifier = Modifier
                    .fillMaxWidth(0.5f)
                    .height(44.dp)
                    .testTag("open_settings_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = Color(0xFFCAC4D0), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("SETTINGS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFCAC4D0), letterSpacing = 0.5.sp)
            }
        }
    }
}

// ----------------------------------------------------
// ACTIVE GAMEPLAY CANVAS SCREEN
// ----------------------------------------------------
@Composable
fun ActiveGameplayView(viewModel: GameViewModel, profile: UserProfile) {
    val activeSkin = SkinsList.skins.firstOrNull { it.name == profile.selectedSkin } ?: SkinsList.skins.first()
    
    // Drag/Swipe Gesture Capturer for touch devices
    var dragAmountX by remember { mutableStateOf(0f) }
    var dragAmountY by remember { mutableStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = {
                        dragAmountX = 0f
                        dragAmountY = 0f
                    },
                    onDragEnd = {
                        val absX = dragAmountX.absoluteValue
                        val absY = dragAmountY.absoluteValue
                        if (absX > absY && absX > 55f) {
                            if (dragAmountX > 0) viewModel.handleMoveRight() else viewModel.handleMoveLeft()
                        } else if (absY > absX && absY > 55f) {
                            if (dragAmountY > 0) viewModel.handleSlideAction() else viewModel.handleJumpAction()
                        }
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dragAmountX += dragAmount.x
                        dragAmountY += dragAmount.y
                    }
                )
            }
    ) {
        // High fps Gaming Sky Canvas
        Canvas(
            modifier = Modifier
                .fillMaxSize()
        ) {
            val width = size.width
            val height = size.height

            // Calculate adaptive perspective matrices
            val hY = height * 0.35f // Horizon vertical position
            val fLength = height * 0.75f // Focal Length (how steep they shrink)
            val camDist = 3.6f // Camera Z Offset

            // 1. Draw Background Space dust Stars & Clouds
            for (star in viewModel.stars) {
                val screenPos = project3D(star.x, star.y, star.z, width, hY, fLength, camDist)
                if (screenPos.x in 0f..width && screenPos.y in 0f..height) {
                    val sizePt = (1.5f * (fLength / (star.z + camDist))).coerceIn(1f, 5f)
                    drawCircle(Color.White.copy(alpha = (1f - star.z / 100f).coerceIn(0.1f, 0.9f)), radius = sizePt, center = screenPos)
                }
            }

            for (cloud in viewModel.clouds) {
                val screenPos = project3D(cloud.x, cloud.y, cloud.z, width, hY, fLength, camDist)
                val cScale = fLength / (cloud.z + camDist)
                val sizeW = cloud.size * cScale
                val sizeH = (cloud.size * 0.45f) * cScale
                if (screenPos.x > -sizeW && screenPos.x < width + sizeW && screenPos.y > -sizeH && screenPos.y < height + sizeH) {
                    drawOval(
                        color = Color.White.copy(alpha = cloud.alpha * (1f - cloud.z / 95f).coerceIn(0f, 1f)),
                        topLeft = screenPos - Offset(sizeW / 2, sizeH / 2),
                        size = Size(sizeW, sizeH)
                    )
                }
            }

            // Storm mode: Rain streaks zooming horizontally due to high wind drift
            if (viewModel.activeWeather.type == Weather.STORM) {
                val linesCount = 14
                for (i in 0 until linesCount) {
                    val rX = (Math.random().toFloat() * width)
                    val rY = (Math.random().toFloat() * height * 0.6f) + height * 0.2f
                    drawLine(
                        color = Color(0x4438BDF8),
                        start = Offset(rX, rY),
                        end = Offset(rX + viewModel.activeWeather.windDriftX * 450f, rY + 80f),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }

            // 2. DRAW FLOATING 3D PATH ISLANDS, SHIPS AND BRIDGES
            val groundYWorld = 1.35f
            for (p in viewModel.platforms) {
                // Outer perspective bounding paths
                val xWorld = if (p.isMoving) p.currentXShift else p.lane * 2.2f
                val halfWidth = if (p.type == PlatformType.SHIP) 1.25f else if (p.type == PlatformType.BRIDGE) 0.65f else 0.95f
                val platformY = groundYWorld + p.yElevation

                val backL = project3D(xWorld - halfWidth, platformY, p.zEnd, width, hY, fLength, camDist)
                val backR = project3D(xWorld + halfWidth, platformY, p.zEnd, width, hY, fLength, camDist)
                val frontR = project3D(xWorld + halfWidth, platformY, p.zStart, width, hY, fLength, camDist)
                val frontL = project3D(xWorld - halfWidth, platformY, p.zStart, width, hY, fLength, camDist)

                // Skip drawing if completely out of bounds behind camera
                if (frontL.y < hY && backL.y < hY) continue

                // Color schemes based on types
                val (surfaceBrush, borderPen, wallColor) = when (p.type) {
                    PlatformType.ISLAND -> {
                        val grassGrad = Brush.verticalGradient(listOf(Color(0xFF15803D), Color(0xFF166534)))
                        Triple(grassGrad, Color(0xFF86EFAC), Color(0xFF78350F)) // Top Grass finish, Earthy brown sides
                    }
                    PlatformType.SHIP -> {
                        val shipWood = Brush.verticalGradient(listOf(Color(0xFF7C2D12), Color(0xFF451A03)))
                        Triple(shipWood, Color(0xFFF59E0B), Color(0xFF1E293B)) // Rich copper mahogany decks
                    }
                    PlatformType.BRIDGE -> {
                        val neonEnergy = Brush.verticalGradient(listOf(Color(0x99A855F7), Color(0x336366F1)))
                        Triple(neonEnergy, Color(0xFFD8B4FE), Color(0xFFC084FC).copy(alpha = 0.5f))
                    }
                }

                // A. Draw extruded 3D Bottom side walls of floating isles (depth factor!)
                val sideExtrusion = 0.55f // meters thick
                val frontBotR = project3D(xWorld + halfWidth, platformY + sideExtrusion, p.zStart, width, hY, fLength, camDist)
                val frontBotL = project3D(xWorld - halfWidth, platformY + sideExtrusion, p.zStart, width, hY, fLength, camDist)

                val bottomWallPath = Path().apply {
                    moveTo(frontL.x, frontL.y)
                    lineTo(frontR.x, frontR.y)
                    lineTo(frontBotR.x, frontBotR.y)
                    lineTo(frontBotL.x, frontBotL.y)
                    close()
                }
                drawPath(path = bottomWallPath, color = wallColor)

                // For islands: Add some hanging lush vines or anchors to visually support "floating in sky"
                if (p.type == PlatformType.ISLAND) {
                    val vineL = (frontBotL.x + frontBotR.x)/2
                    val vineT1 = frontBotL.y
                    drawLine(
                        color = Color(0xAA15803D),
                        start = Offset(vineL - 30f, vineT1),
                        end = Offset(vineL - 30f, vineT1 + 45f),
                        strokeWidth = 2.dp.toPx()
                    )
                    drawLine(
                        color = Color(0xAA166534),
                        start = Offset(vineL + 30f, vineT1),
                        end = Offset(vineL + 30f, vineT1 + 60f),
                        strokeWidth = 3.dp.toPx()
                    )
                } else if (p.type == PlatformType.SHIP) {
                    // Draw copper air thrusters under ship decks
                    val engineCenterX = (frontBotL.x + frontBotR.x) / 2
                    val engineCenterY = frontBotR.y + 12f
                    drawCircle(
                        color = Color(0xFFEA580C),
                        radius = (14f * (fLength / (p.zStart + camDist))).coerceIn(4f, 40f),
                        center = Offset(engineCenterX, engineCenterY)
                    )
                    drawCircle(
                        color = Color(0xFFFACC15),
                        radius = (7f * (fLength / (p.zStart + camDist))).coerceIn(2f, 20f),
                        center = Offset(engineCenterX, engineCenterY)
                    )
                }

                // B. Draw Top Platform surface
                val topSurfacePath = Path().apply {
                    moveTo(backL.x, backL.y)
                    lineTo(backR.x, backR.y)
                    lineTo(frontR.x, frontR.y)
                    lineTo(frontL.x, frontL.y)
                    close()
                }
                drawPath(path = topSurfacePath, brush = surfaceBrush)

                // Neon borders for Magical bridges
                if (p.type == PlatformType.BRIDGE) {
                    drawPath(
                        path = topSurfacePath,
                        color = borderPen,
                        style = Stroke(width = 3.dp.toPx())
                    )
                } else {
                    drawLine(
                        color = borderPen,
                        start = frontL,
                        end = frontR,
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }

            // 3. DRAW COINS & CRYPTOCURRENCY ORBS IN 3D
            for (coin in viewModel.coins) {
                if (coin.isCollected) continue
                val coinXWorld = coin.lane * 2.2f
                val coinYWorld = groundYWorld - coin.yElevation - 0.4f // Suspended floating height
                val screenPos = project3D(coinXWorld, coinYWorld, coin.z, width, hY, fLength, camDist)

                if (screenPos.y > hY) {
                    // Shrink size based on distance Z
                    val cScale = fLength / (coin.z + camDist)
                    val radius = (12f * cScale).coerceIn(2f, 45f)
                    val glowRadius = radius * 1.5f

                    // Cosmic aura for gold coins
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color(0xAAFEF08A), Color.Transparent)),
                        radius = glowRadius,
                        center = screenPos
                    )
                    drawCircle(
                        color = Color(0xFFFFD700),
                        radius = radius,
                        center = screenPos
                    )
                    // Inner star marking
                    drawCircle(
                        color = Color.White,
                        radius = radius * 0.45f,
                        center = screenPos
                    )
                }
            }

            // 4. DRAW DANGEROUS SPEED OBSTACLES (Thorn traps, rigging bars, spike mines)
            for (obs in viewModel.obstacles) {
                if (obs.isHit) continue
                val obsXWorld = obs.lane * 2.2f
                
                // Height offsets
                val obsYWorld = when (obs.type) {
                    ObstacleType.HURDLE -> groundYWorld - 0.2f // low ground barrier
                    ObstacleType.OVERHEAD_BAR -> groundYWorld - 1.45f // high rigging bar
                    ObstacleType.ENERGY_MINE -> groundYWorld - 1.0f // floating lightning mine
                }

                val screenPos = project3D(obsXWorld, obsYWorld, obs.z, width, hY, fLength, camDist)
                val scale = fLength / (obs.z + camDist)

                if (screenPos.y > hY) {
                    when (obs.type) {
                        ObstacleType.HURDLE -> {
                            val w = (45f * scale).coerceIn(10f, 200f)
                            val h = (28f * scale).coerceIn(5f, 130f)
                            // Draw horizontal barrier beams
                            drawRoundRect(
                                color = Color(0xFFDC2626),
                                topLeft = Offset(screenPos.x - w / 2, screenPos.y - h),
                                size = Size(w, h),
                                cornerRadius = CornerRadius(10f, 10f)
                            )
                            // Warning black stripes
                            drawRect(
                                color = Color(0xFFFACC15),
                                topLeft = Offset(screenPos.x - w / 4, screenPos.y - h),
                                size = Size(w / 8, h)
                            )
                        }
                        ObstacleType.OVERHEAD_BAR -> {
                            val w = (100f * scale).coerceIn(20f, 400f)
                            val thickness = (12f * scale).coerceIn(3f, 50f)
                            // Draw horizontal floating bar spanning lanes
                            drawRect(
                                color = Color(0xFFEA580C),
                                topLeft = Offset(screenPos.x - w / 2, screenPos.y),
                                size = Size(w, thickness)
                            )
                            // Left-Right hanging ropes
                            drawLine(
                                Color(0xFF78350F),
                                start = Offset(screenPos.x - w/2 + 10f, screenPos.y),
                                end = Offset(screenPos.x - w/2 + 10f, screenPos.y - 120f),
                                strokeWidth = 3f * scale
                            )
                            drawLine(
                                Color(0xFF78350F),
                                start = Offset(screenPos.x + w/2 - 10f, screenPos.y),
                                end = Offset(screenPos.x + w/2 - 10f, screenPos.y - 120f),
                                strokeWidth = 3f * scale
                            )
                        }
                        ObstacleType.ENERGY_MINE -> {
                            // Spinning spike storm-cloud mines
                            val radius = (18f * scale).coerceIn(4f, 80f)
                            drawCircle(
                                brush = Brush.radialGradient(listOf(Color(0xCCEF4444), Color.Transparent)),
                                radius = radius * 1.8f,
                                center = screenPos
                            )
                            drawCircle(
                                color = Color(0xFFEF4444),
                                radius = radius,
                                center = screenPos
                            )
                            // Inner core spark
                            drawCircle(
                                color = Color.White,
                                radius = radius * 0.4f,
                                center = screenPos
                            )
                        }
                    }
                }
            }

            // 5. DRAW THE PLAYER CLOUD GLIDER CRAFT & SHADOW CASTING
            drawPlayerGliderAndShadow(
                viewModel = viewModel,
                activeSkin = activeSkin,
                width = width,
                height = height,
                hY = hY,
                fLength = fLength,
                camDist = camDist,
                groundYW = groundYWorld
            )
        }

        // ----------------------------------------------------
        // HUD GLASS OVERLAY CONTROL (Multiplier, Shield timer, Distance)
        // ----------------------------------------------------
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xE61D1B20))
                    .border(1.dp, Color(0xFF49454F), RoundedCornerShape(18.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Distance Sprint Progress Card
                Column {
                    Text("DISTANCE", fontSize = 10.sp, color = Color(0xFFCAC4D0), fontWeight = FontWeight.Black)
                    Text(
                        "${viewModel.currentDistance.toInt()}m",
                        fontSize = 18.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Black
                    )
                }

                // Currency Accumulations
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .rotate(45f)
                            .background(Color(0xFFD0BCFF), RoundedCornerShape(2.dp))
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "${viewModel.currentCoins}",
                        fontSize = 20.sp,
                        color = Color(0xFFD0BCFF),
                        fontWeight = FontWeight.Black
                    )
                    if (viewModel.activeWeather.type == Weather.AURORA) {
                        Text("x2", fontSize = 11.sp, color = Color(0xFFFFB4AB), fontWeight = FontWeight.Bold)
                    }
                }

                // Defensive Shield Indicator Cooldown Bubble
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("SHIELD", fontSize = 10.sp, color = Color(0xFFCAC4D0), fontWeight = FontWeight.Black)
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (viewModel.isShieldActive) Color(0xFFD0BCFF) else Color(0x3D49454F)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (viewModel.isShieldActive) {
                            Icon(Icons.Filled.Check, contentDescription = "Ready", tint = Color(0xFF381E72), modifier = Modifier.size(16.dp))
                        } else {
                            CircularProgressIndicator(
                                progress = { viewModel.shieldRechargeProgress },
                                modifier = Modifier.size(28.dp),
                                color = Color(0xFFD0BCFF),
                                strokeWidth = 2.5.dp,
                                trackColor = Color(0x1F49454F),
                            )
                        }
                    }
                }
            }
        }

        // Action Trigger HUD Alerts (Lightning and Wind shift sirens!)
        if (viewModel.weatherAlertTimer > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 105.dp)
                    .align(Alignment.TopCenter),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xCC311111)),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF8C1D18)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Warning, contentDescription = "Alarm", tint = Color(0xFFFFB4AB), modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "WEATHER WARNING: SPRINTING INTO ${viewModel.nextWeatherName.uppercase()}!",
                            color = Color(0xFFFFB4AB),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Active Storm Horizontal warning tags
        if (viewModel.activeWeather.type == Weather.STORM) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 150.dp)
                    .align(Alignment.TopCenter),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "CYCLONE DRIFT WARNING: SIDESWIPE GUSTS DETECTED!",
                    color = Color(0xFFFFB4AB),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier
                        .background(Color(0xCC311111), RoundedCornerShape(4.dp))
                        .border(1.dp, Color(0xFF8C1D18), RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        // ----------------------------------------------------
        // DIRECT CONTROLLER BUTTONS PAD OVERLAY (For Emulator clicking!)
        // ----------------------------------------------------
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .align(Alignment.BottomCenter)
        ) {
            // Display controls styled in Elegant Dark
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Lateral movement (Swiping Left & Right)
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Button(
                        onClick = { viewModel.handleMoveLeft() },
                        modifier = Modifier
                            .size(62.dp)
                            .testTag("kb_left_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xE61D1B20),
                            contentColor = Color(0xFFD0BCFF)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, Color(0xFF49454F))
                    ) {
                        Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "Move Left", tint = Color(0xFFD0BCFF), modifier = Modifier.size(36.dp))
                    }

                    Button(
                        onClick = { viewModel.handleMoveRight() },
                        modifier = Modifier
                            .size(62.dp)
                            .testTag("kb_right_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xE61D1B20),
                            contentColor = Color(0xFFD0BCFF)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, Color(0xFF49454F))
                    ) {
                        Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "Move Right", tint = Color(0xFFD0BCFF), modifier = Modifier.size(36.dp))
                    }
                }

                // Vertical Actions (Jumping & Sliding/Ducking)
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Button(
                        onClick = { viewModel.handleSlideAction() },
                        modifier = Modifier
                            .size(62.dp)
                            .testTag("kb_slide_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xE61D1B20),
                            contentColor = Color(0xFFFFB4AB)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, Color(0xFF49454F))
                    ) {
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Duck Slide", tint = Color(0xFFFFB4AB), modifier = Modifier.size(36.dp))
                    }

                    Button(
                        onClick = { viewModel.handleJumpAction() },
                        modifier = Modifier
                            .size(62.dp)
                            .testTag("kb_jump_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xE61D1B20),
                            contentColor = Color(0xFFD0BCFF)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, Color(0xFFD0BCFF))
                    ) {
                        Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Jump Over", tint = Color(0xFFD0BCFF), modifier = Modifier.size(36.dp))
                    }
                }
            }
        }
    }
}

// Draw the player glider inside current lane projection
fun DrawScope.drawPlayerGliderAndShadow(
    viewModel: GameViewModel,
    activeSkin: RunnerSkin,
    width: Float,
    height: Float,
    hY: Float,
    fLength: Float,
    camDist: Float,
    groundYW: Float
) {
    val zp = 1.5f // Player fixed visual distance

    // Player X positioning is mapped directly from playerVisualLanePosition
    val xp = viewModel.playerVisualLanePosition * 2.2f 
    
    // Jump positioning (subtracted since visual up goes towards horizon, meaning smaller Y-projected values!)
    val yp = if (viewModel.playerIsDead) {
        groundYW - viewModel.playerDeathY
    } else {
        groundYW - viewModel.playerJumpHeight
    }

    val finalScale = fLength / (zp + camDist)
    val centerS = project3D(xp, yp, zp, width, hY, fLength, camDist)

    // A. Draw Shadow oval ground projection (shrinks when glider jumps)
    if (!viewModel.playerIsDead) {
        val shadowWidth = (84f * finalScale / 120f).coerceIn(10f, 95f)
        val jumpPercentFactor = (1f - (viewModel.playerJumpHeight / 1.5f)).coerceIn(0.2f, 1f)
        val shadowCenter = project3D(xp, groundYW + 0.05f, zp, width, hY, fLength, camDist)
        
        drawOval(
            color = Color(0x77030712),
            topLeft = Offset(shadowCenter.x - (shadowWidth * jumpPercentFactor)/2, shadowCenter.y - 12f),
            size = Size(shadowWidth * jumpPercentFactor, 24f * jumpPercentFactor)
        )
    }

    // B. Aerodynamic Glide leaning calculations during sideways translation
    // Find rate of skew drift based on offsets
    val targetLaneX = viewModel.playerLane.toFloat()
    val driftDelta = playerLeaningRollAngle(targetLaneX, viewModel.playerVisualLanePosition)

    // Ducking height scale factors
    val isSliding = viewModel.playerSlideTimeLeft > 0f
    val visualYScale = if (isSliding) 0.5f else 1.0f

    // 2D Vector Sprited Glider drawing
    drawGliderSprite(
        primary = activeSkin.primaryColor,
        secondary = activeSkin.accentColor,
        center = centerS,
        scale = (finalScale / 140f).coerceIn(0.4f, 1.4f) * visualYScale,
        rollAngle = driftDelta
    )

    // Protective electromagnetic shield bubble sphere
    if (viewModel.isShieldActive && !viewModel.playerIsDead) {
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0x330284C7), Color(0x8838BDF8), Color.Transparent)),
            radius = (64f * finalScale / 140f),
            center = centerS
        )
        drawCircle(
            color = Color(0xFF38BDF8),
            radius = (54f * finalScale / 140f),
            center = centerS,
            style = Stroke(width = 3f)
        )
    }
}

// Aerodynamic lean angle calculations 
fun playerLeaningRollAngle(target: Float, current: Float): Float {
    val delta = target - current
    return (delta * -24f).coerceIn(-28f, 28f)
}

// 2D Vector Sprited Glider engine
fun DrawScope.drawGliderSprite(
    primary: Color,
    secondary: Color,
    center: Offset,
    scale: Float,
    rollAngle: Float
) {
    withTransform({
        rotate(rollAngle, pivot = center)
    }) {
        val wingSpan = 70f * scale
        val fuselageLength = 48f * scale

        // Fuselage triangle path
        val fusePath = Path().apply {
            moveTo(center.x, center.y - fuselageLength / 2) // Nose tip
            lineTo(center.x + 12f * scale, center.y + fuselageLength / 2)
            lineTo(center.x - 12f * scale, center.y + fuselageLength / 2)
            close()
        }
        drawPath(path = fusePath, color = primary)

        // Wing sweep deck
        val wingsPath = Path().apply {
            moveTo(center.x, center.y - 12f * scale)
            lineTo(center.x + wingSpan, center.y + 16f * scale) // Right wing
            lineTo(center.x + wingSpan - 10f * scale, center.y + 24f * scale)
            lineTo(center.x, center.y + 10f * scale)
            lineTo(center.x - wingSpan + 10f * scale, center.y + 24f * scale)
            lineTo(center.x - wingSpan, center.y + 16f * scale) // Left Wing
            close()
        }
        drawPath(path = wingsPath, color = secondary)

        // Jet engine ignition flames (flicker sizes!)
        val flameHeight = (18f + Math.random().toFloat() * 10f) * scale
        val leftEnginePos = Offset(center.x - 8f * scale, center.y + fuselageLength / 2)
        val rightEnginePos = Offset(center.x + 8f * scale, center.y + fuselageLength / 2)

        drawOval(
            brush = Brush.verticalGradient(listOf(Color(0xFFEA580C), Color(0x00FACC15))),
            topLeft = leftEnginePos - Offset(4f * scale, 0f),
            size = Size(8f * scale, flameHeight)
        )
        drawOval(
            brush = Brush.verticalGradient(listOf(Color(0xFFEA580C), Color(0x00FACC15))),
            topLeft = rightEnginePos - Offset(4f * scale, 0f),
            size = Size(8f * scale, flameHeight)
        )

        // Aero nose glass cockpit
        drawCircle(
            color = Color.White.copy(alpha = 0.8f),
            radius = 6f * scale,
            center = center - Offset(0f, fuselageLength / 4)
        )
    }
}

// ----------------------------------------------------
// SCREEN 3: GAME OVER RECAP
// ----------------------------------------------------
@Composable
fun GameOverView(viewModel: GameViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1D1B20)),
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(1.5.dp, Color(0xFF8C1D18)),
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .shadow(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Filled.Warning,
                    contentDescription = "Crashed",
                    tint = Color(0xFFFFB4AB),
                    modifier = Modifier.size(54.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "RUN TERMINATED",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFFFFB4AB),
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = viewModel.playerDeathReason,
                    color = Color(0xFFCAC4D0),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 16.sp
                )

                Divider(color = Color(0xFF49454F), modifier = Modifier.padding(vertical = 18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("FINAL SCORE", fontSize = 10.sp, color = Color(0xFFCAC4D0), fontWeight = FontWeight.Bold)
                        Text("${viewModel.currentScore}", fontSize = 22.sp, color = Color.White, fontWeight = FontWeight.Black)
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("COINS RECLAIMED", fontSize = 10.sp, color = Color(0xFFCAC4D0), fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .rotate(45f)
                                    .background(Color(0xFFD0BCFF), RoundedCornerShape(2.dp))
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("${viewModel.currentCoins}", fontSize = 22.sp, color = Color(0xFFD0BCFF), fontWeight = FontWeight.Black)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = { viewModel.setGameStateMode(GameState.PLAYING) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("respawn_run_btn"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFD0BCFF),
                        contentColor = Color(0xFF381E72)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = Color(0xFF381E72))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("RESPAWN AND SPRINT", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF381E72))
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = { viewModel.setGameStateMode(GameState.MENU) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("exit_to_menu_btn"),
                    border = BorderStroke(1.dp, Color(0xFF49454F)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("RETRACT TO MENU", color = Color(0xFFD0BCFF), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ----------------------------------------------------
// SCREEN 4: VEHICLE SHOP SKIN BOARD
// ----------------------------------------------------
@Composable
fun ShopView(viewModel: GameViewModel, profile: UserProfile) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Shop header row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { viewModel.setGameStateMode(GameState.MENU) },
                modifier = Modifier.testTag("shop_back_btn")
            ) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color(0xFFD0BCFF))
            }
            Text("ENERGY HANGAR", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color.White, letterSpacing = 1.sp)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .background(Color(0xFF2B2930), RoundedCornerShape(14.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .rotate(45f)
                        .background(Color(0xFFD0BCFF), RoundedCornerShape(1.dp))
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("${profile.totalCoins}", color = Color(0xFFD0BCFF), fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }

        Divider(color = Color(0xFF49454F), modifier = Modifier.padding(bottom = 16.dp))

        // Skin items listing
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(SkinsList.skins) { skin ->
                val isUnlocked = profile.unlockedSkins.contains(skin.name)
                val isSelected = profile.selectedSkin == skin.name

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) Color(0x22D0BCFF) else Color(0x991D1B20)
                    ),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) Color(0xFFD0BCFF) else Color(0xFF49454F)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = skin.name.uppercase(),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )

                            // Render tiny colored orb representation
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(skin.primaryColor)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(skin.accentColor)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = skin.description,
                            fontSize = 11.sp,
                            color = Color(0xFFCAC4D0),
                            lineHeight = 14.sp
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isUnlocked) {
                                Button(
                                    onClick = { viewModel.selectSkin(skin.name) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isSelected) Color(0x3310B981) else Color(0xFFD0BCFF),
                                        contentColor = if (isSelected) Color(0xFF34D399) else Color(0xFF381E72)
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(38.dp)
                                ) {
                                    Text(
                                        text = if (isSelected) "ACTIVE LOADOUT" else "EQUIP UNIT",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color(0xFF34D399) else Color(0xFF381E72)
                                    )
                                }
                            } else {
                                Button(
                                    onClick = { viewModel.buySkin(skin) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF2B2930),
                                        contentColor = Color(0xFFD0BCFF)
                                    ),
                                    border = BorderStroke(1.dp, Color(0xFF49454F)),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(38.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .rotate(45f)
                                            .background(Color(0xFFD0BCFF), RoundedCornerShape(1.dp))
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("UNLOCK - ${skin.cost} SP", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD0BCFF))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// SCREEN 5: LEADERBOARDS SCORES VIEW
// ----------------------------------------------------
@Composable
fun HighScoresView(viewModel: GameViewModel, scores: List<HighScore>) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { viewModel.setGameStateMode(GameState.MENU) },
                modifier = Modifier.testTag("scores_back_btn")
            ) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color(0xFFD0BCFF))
            }
            Text("HIGH SCORE BOARD", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color.White)
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .rotate(45f)
                    .background(Color(0xFFD0BCFF), RoundedCornerShape(2.dp))
            )
        }

        Divider(color = Color(0xFF49454F), modifier = Modifier.padding(vertical = 12.dp))

        if (scores.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No runs logged yet! Deploy into the sky to set records.",
                    color = Color(0xFFCAC4D0),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(scores.take(10)) { scoreItem ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1D1B20)),
                        border = BorderStroke(1.dp, Color(0xFF49454F)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = scoreItem.playerName,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "${scoreItem.runDistance}m distance under ${scoreItem.weatherCondition}",
                                    fontSize = 11.sp,
                                    color = Color(0xFFCAC4D0)
                                )
                            }
                            Text(
                                text = "${scoreItem.score} pts",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFFD0BCFF)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// SCREEN 6: SYSTEM SETTINGS OVERLAY
// ----------------------------------------------------
@Composable
fun SettingsView(viewModel: GameViewModel, profile: UserProfile) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { viewModel.setGameStateMode(GameState.MENU) },
                modifier = Modifier.testTag("settings_back_btn")
            ) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color(0xFFD0BCFF))
            }
            Text("COSMIC RIGGING", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color.White)
            Spacer(modifier = Modifier.width(36.dp))
        }

        Divider(color = Color(0xFF49454F), modifier = Modifier.padding(vertical = 12.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1D1B20)),
            border = BorderStroke(1.dp, Color(0xFF49454F)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                // Sound controller
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("SOUND ENGINE", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("Auditory chime synthesizers.", fontSize = 11.sp, color = Color(0xFFCAC4D0))
                    }
                    Switch(
                        checked = profile.soundEnabled,
                        onCheckedChange = { viewModel.toggleSettingsAudio(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF381E72),
                            checkedTrackColor = Color(0xFFD0BCFF),
                            uncheckedThumbColor = Color(0xFFCAC4D0),
                            uncheckedTrackColor = Color(0xFF2B2930)
                        )
                    )
                }

                Divider(color = Color(0xFF49454F), modifier = Modifier.padding(vertical = 16.dp))

                // Control description helper
                Text(
                    text = "CONTROLS GUIDE",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFFD0BCFF)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "1. TAP LEFT/RIGHT NEON ARROWS to skip lanes side-to-side.\n" +
                           "2. SWIPE LEFT/RIGHT on track canvas works as equivalent lane skipping.\n" +
                           "3. TAP JUMP (UP NEON ARROW) or swipe upward to hop across island gaps and dodge spike barriers.\n" +
                           "4. TAP DUCK (DOWN NEON ARROW) or swipe downward to slide under low hanging sails/rigging overlays.",
                    fontSize = 11.sp,
                    color = Color(0xFFCAC4D0),
                    lineHeight = 16.sp
                )
            }
        }
    }
}

// Projection helper for pseudo-3D perspective modeling
fun project3D(
    x: Float,
    y: Float,
    z: Float,
    screenWidth: Float,
    horizonY: Float,
    focalLength: Float,
    cameraDistance: Float
): Offset {
    val distanceZ = (z + cameraDistance).coerceAtLeast(0.1f)
    val scale = focalLength / distanceZ
    val screenX = (screenWidth / 2) + (x * scale)
    val screenY = horizonY + (y * scale)
    return Offset(screenX, screenY)
}
