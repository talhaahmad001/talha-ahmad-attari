package com.example.game

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.sin

enum class GameState {
    MENU,
    PLAYING,
    GAMEOVER,
    SHOP,
    HIGHSCORES,
    SETTINGS
}

class GameViewModel(
    application: Application,
    private val repository: SkyRunnerRepository
) : AndroidViewModel(application) {

    // Persistent States
    val highScores = repository.topScores
    val userProfile = repository.userProfile

    // Game Layout State
    var gameState by mutableStateOf(GameState.MENU)
        private set

    // Active Gameplay values
    var currentScore by mutableStateOf(0)
    var currentCoins by mutableStateOf(0)
    var currentDistance by mutableStateOf(0f)
    var runSpeed by mutableStateOf(16f) // units/sec
    var isShieldActive by mutableStateOf(false)
    var shieldRechargeProgress by mutableStateOf(1f) // 0 to 1

    var activeWeather by mutableStateOf(WeatherPresets.Clear)
    var weatherAlertTimer by mutableStateOf(0f) // If > 0, show alert
    var nextWeatherName by mutableStateOf("")

    // Camera and screen feedback
    var screenShakeAmount by mutableStateOf(0f)
    var flashIntensity by mutableStateOf(0f) // Lightning flash
    var gameTime by mutableStateOf(0f)

    // Player State
    var playerLane by mutableStateOf(0) // -1 (Left), 0 (Center), 1 (Right)
    var playerVisualLanePosition by mutableStateOf(0f) // Smooth lerp
    var playerJumpHeight by mutableStateOf(0f) // Y elevation (0 is ground)
    private var playerJumpVelocity = 0f
    var playerSlideTimeLeft by mutableStateOf(0f) // If > 0, sliding
    var playerIsDead by mutableStateOf(false)
    var playerDeathY by mutableStateOf(0f) // For falling animation
    var playerDeathReason by mutableStateOf("")

    // Entity pools
    val platforms = mutableStateListOf<PlatformSegment>()
    val obstacles = mutableStateListOf<Obstacle>()
    val coins = mutableStateListOf<Coin>()
    val clouds = mutableStateListOf<SkyCloud>()
    val stars = mutableStateListOf<StarParticle>()

    private var platformIdCounter = 0
    private var obstacleIdCounter = 0
    private var coinIdCounter = 0

    private val LANE_WIDTH = 2.2f
    private val GRAVITY = 19f
    private val JUMP_FORCE = 7.8f
    private val SLIDE_DURATION = 0.8f
    private val IMMUNITY_DURATION = 1.0f
    private var playerImmunityTimeLeft = 0f
    private var shieldCooldownTime = 12f // seconds

    private var gameLoopJob: Job? = null

    init {
        // Pre-create ambient clouds/stars in sky
        resetSkyElements()
        viewModelScope.launch {
            userProfile.collect { profile ->
                SoundEffects.isEnabled = profile.soundEnabled
            }
        }
    }

    private fun resetSkyElements() {
        clouds.clear()
        stars.clear()
        for (i in 0..12) {
            clouds.add(
                SkyCloud(
                    x = (Math.random().toFloat() * 40f) - 20f,
                    y = (Math.random().toFloat() * -12f) - 2f,
                    z = Math.random().toFloat() * 90f + 10f,
                    size = Math.random().toFloat() * 6f + 2f,
                    alpha = Math.random().toFloat() * 0.5f + 0.2f,
                    speed = Math.random().toFloat() * 2f + 1f
                )
            )
        }
        for (i in 0..60) {
            stars.add(
                StarParticle(
                    x = (Math.random().toFloat() * 30f) - 15f,
                    y = (Math.random().toFloat() * -15f) - 5f,
                    z = Math.random().toFloat() * 100f,
                    speed = Math.random().toFloat() * 4f + 2f
                )
            )
        }
    }

    fun setGameStateMode(state: GameState) {
        gameState = state
        SoundEffects.playClick()
        if (state == GameState.PLAYING) {
            startNewGameRun()
        } else {
            gameLoopJob?.cancel()
        }
    }

    fun handleJumpAction() {
        if (gameState != GameState.PLAYING || playerIsDead) return
        if (playerJumpHeight <= 0.01f && playerSlideTimeLeft <= 0f) {
            playerJumpVelocity = JUMP_FORCE
            playerJumpHeight = 0.05f
            SoundEffects.playJump()
        }
    }

    fun handleSlideAction() {
        if (gameState != GameState.PLAYING || playerIsDead) return
        if (playerJumpHeight <= 0.01f && playerSlideTimeLeft <= 0f) {
            playerSlideTimeLeft = SLIDE_DURATION
            SoundEffects.playSlide()
        }
    }

    fun handleMoveLeft() {
        if (gameState != GameState.PLAYING || playerIsDead) return
        if (playerLane > -1) {
            playerLane -= 1
            SoundEffects.playClick()
        }
    }

    fun handleMoveRight() {
        if (gameState != GameState.PLAYING || playerIsDead) return
        if (playerLane < 1) {
            playerLane += 1
            SoundEffects.playClick()
        }
    }

    private fun startNewGameRun() {
        gameLoopJob?.cancel()

        // Reset variables
        currentScore = 0
        currentCoins = 0
        currentDistance = 0f
        runSpeed = 16f
        isShieldActive = false
        shieldRechargeProgress = 1.0f
        activeWeather = WeatherPresets.Clear
        weatherAlertTimer = 0f
        gameTime = 0f

        playerLane = 0
        playerVisualLanePosition = 0f
        playerJumpHeight = 0f
        playerJumpVelocity = 0f
        playerSlideTimeLeft = 0f
        playerIsDead = false
        playerDeathY = 0f
        playerDeathReason = ""
        playerImmunityTimeLeft = 0f

        platformIdCounter = 0
        obstacleIdCounter = 0
        coinIdCounter = 0

        platforms.clear()
        obstacles.clear()
        coins.clear()
        resetSkyElements()

        // Generate starting runway (Z 0 to 40 is a continuous safe platform in center)
        platforms.add(
            PlatformSegment(
                id = platformIdCounter++,
                type = PlatformType.ISLAND,
                lane = 0,
                zStart = 0f,
                zEnd = 40f
            )
        )
        // Flanking platforms
        platforms.add(
            PlatformSegment(
                id = platformIdCounter++,
                type = PlatformType.ISLAND,
                lane = -1,
                zStart = 8f,
                zEnd = 30f
            )
        )
        platforms.add(
            PlatformSegment(
                id = platformIdCounter++,
                type = PlatformType.ISLAND,
                lane = 1,
                zStart = 8f,
                zEnd = 30f
            )
        )

        // Seed some coins early
        seedInitialGoldCoins()

        // Start High FPS Game Loop
        gameLoopJob = viewModelScope.launch {
            val dt = 0.016f // Fixed delta time for game tick consistency (~60fps standard)
            while (true) {
                val loopStartTime = System.currentTimeMillis()
                tickGameDynamics(dt)
                val elapsedTime = System.currentTimeMillis() - loopStartTime
                val delayTime = (16 - elapsedTime).coerceAtLeast(1)
                delay(delayTime)
            }
        }
    }

    private fun seedInitialGoldCoins() {
        // Place beautiful path of gold coins in the center and sides
        coins.add(Coin(coinIdCounter++, 0, 12f))
        coins.add(Coin(coinIdCounter++, 0, 15f))
        coins.add(Coin(coinIdCounter++, 0, 18f, yElevation = 0.8f))
        coins.add(Coin(coinIdCounter++, 1, 22f))
        coins.add(Coin(coinIdCounter++, -1, 24f))
    }

    private fun tickGameDynamics(dt: Float) {
        if (playerIsDead) {
            // Player death descent animation
            if (playerDeathReason.contains("fell", ignoreCase = true)) {
                playerDeathY -= 15f * dt
            } else {
                playerDeathY += 3f * dt
                screenShakeAmount = (1f - playerDeathY * 0.2f).coerceAtLeast(0f)
            }
            gameTime += dt

            if (gameTime >= 1.5f) {
                // Settle and score logging
                finishRunAndSave()
            }
            return
        }

        gameTime += dt

        // 1. Progress speed, distance & score
        currentDistance += runSpeed * dt
        runSpeed = (16f + currentDistance * 0.003f).coerceAtMost(35f) * activeWeather.speedMultiplier

        // Astral Knight Skin speed boost + other skin features could be read here
        viewModelScope.launch {
            userProfile.collect { profile ->
                if (profile.selectedSkin == "Solar Voyager" && activeWeather.type == Weather.STORM) {
                    runSpeed += 1.5f
                }
            }
        }

        // Score formulas: distance + collected coins * 50
        currentScore = (currentDistance * 0.6f).toInt() + (currentCoins * 50)

        // 2. Weather Engine
        weatherAlertTimer = (weatherAlertTimer - dt).coerceAtLeast(0f)
        val cyclePosition = (currentDistance.toInt() % 3600)
        val targetWeather = when {
            cyclePosition < 900 -> WeatherPresets.Clear
            cyclePosition < 1800 -> WeatherPresets.Storm
            cyclePosition < 2700 -> WeatherPresets.Fog
            else -> WeatherPresets.Aurora
        }

        if (activeWeather.type != targetWeather.type) {
            if (weatherAlertTimer <= 0f) {
                nextWeatherName = targetWeather.name
                weatherAlertTimer = 3.5f // Set visual overlay timer
            }
            if (currentDistance.toInt() % 900 in 0..100) {
                activeWeather = targetWeather
            }
        }

        // Lightning strikes randomly in Storm weather
        if (activeWeather.type == Weather.STORM) {
            flashIntensity = (flashIntensity - 6f * dt).coerceAtLeast(0f)
            if (activeWeather.type == Weather.STORM && Math.random() < 0.006) {
                flashIntensity = 0.85f
                screenShakeAmount = 0.6f
            }
        } else {
            flashIntensity = 0f
        }

        // Decaying screen shake and feedback
        screenShakeAmount = (screenShakeAmount - 3f * dt).coerceAtLeast(0f)
        playerImmunityTimeLeft = (playerImmunityTimeLeft - dt).coerceAtLeast(0f)

        // Passive shield recharge
        if (!isShieldActive) {
            shieldRechargeProgress = (shieldRechargeProgress + (dt / shieldCooldownTime)).coerceAtMost(1f)
            if (shieldRechargeProgress >= 1f) {
                isShieldActive = true
                SoundEffects.playUnlock()
            }
        }

        // 3. Wind Drift drift calculations (STORM triggers sideways drift!)
        var finalWindDrift = activeWeather.windDriftX
        if (activeWeather.type == Weather.STORM) {
            // Sinusoidal wind gust shifts left and right slightly
            finalWindDrift = activeWeather.windDriftX * sin(gameTime * 0.8f)
        }

        // Apply wind draft pushing player visually
        playerVisualLanePosition += finalWindDrift * dt
        // Interpolate core lane swerving
        val targetX = playerLane.toFloat()
        playerVisualLanePosition += (targetX - playerVisualLanePosition) * 11f * dt
        playerVisualLanePosition = playerVisualLanePosition.coerceIn(-1.5f, 1.5f)

        // 4. Jump Physics
        if (playerJumpHeight > 0f) {
            playerJumpHeight += playerJumpVelocity * dt
            playerJumpVelocity -= GRAVITY * dt
            if (playerJumpHeight <= 0f) {
                playerJumpHeight = 0f
                playerJumpVelocity = 0f
            }
        }

        // 5. Slide / Duck Countdown
        if (playerSlideTimeLeft > 0f) {
            playerSlideTimeLeft -= dt
        }

        // 6. Platform Movement & Recycling
        val platformSpeed = runSpeed
        for (i in platforms.indices.reversed()) {
            val p = platforms[i]
            p.zStart -= platformSpeed * dt
            p.zEnd -= platformSpeed * dt

            // Update moving platforms oscillating X offset
            if (p.isMoving) {
                p.currentXShift += p.movingDirection * 1.5f * dt
                if (p.currentXShift > 1.2f) {
                    p.currentXShift = 1.2f
                    p.movingDirection = -1
                } else if (p.currentXShift < -1.2f) {
                    p.currentXShift = -1.2f
                    p.movingDirection = 1
                }
            }

            // Recycle past platforms
            if (p.zEnd < -5f) {
                platforms.removeAt(i)
            }
        }

        // 7. Check Platform Grounding (Are we falling?)
        val playerZCollisionPoint = 1.5f // Player's critical grounding check
        var isGrounded = false
        var currentPlatformType = PlatformType.ISLAND

        for (p in platforms) {
            if (p.zStart <= playerZCollisionPoint && p.zEnd >= playerZCollisionPoint) {
                // If it's a moving platform in lane 0
                if (p.isMoving) {
                    // Match visual displacement in Lane terms
                    val platformVisualLaneCenter = p.currentXShift / LANE_WIDTH
                    val distanceToPlayer = Math.abs(playerVisualLanePosition - platformVisualLaneCenter)
                    if (distanceToPlayer < 0.45f) { // Landing window width
                        isGrounded = true
                        currentPlatformType = p.type
                        break
                    }
                } else {
                    // Static platform check
                    if (p.lane == playerLane) {
                        isGrounded = true
                        currentPlatformType = p.type
                        break
                    }
                }
            }
        }

        // If player is not grounded, and not high in mid-air -> PLUMMET!
        if (!isGrounded && playerJumpHeight < 0.35f) {
            triggerPlayerDeath("Fell off a broken floating island path into the cloud abyss!")
            return
        }

        // 8. Obstacles movement & collision
        for (i in obstacles.indices.reversed()) {
            val obs = obstacles[i]
            obs.z -= platformSpeed * dt

            // Collision check
            if (Math.abs(obs.z - playerZCollisionPoint) < 0.45f && obs.lane == playerLane && !obs.isHit) {
                // Check height factors
                val hitHurdle = obs.type == ObstacleType.HURDLE && playerJumpHeight < 0.5f
                val hitOverhead = obs.type == ObstacleType.OVERHEAD_BAR && playerSlideTimeLeft <= 0f
                val hitMine = obs.type == ObstacleType.ENERGY_MINE && playerJumpHeight < 1.1f

                if (hitHurdle || hitOverhead || hitMine) {
                    obs.isHit = true
                    if (playerImmunityTimeLeft <= 0f) {
                        if (isShieldActive) {
                            // Shield saves player
                            isShieldActive = false
                            shieldRechargeProgress = 0f
                            playerImmunityTimeLeft = IMMUNITY_DURATION
                            screenShakeAmount = 0.5f
                            SoundEffects.playUnlock() // Deflect chime
                        } else {
                            val msg = when (obs.type) {
                                ObstacleType.HURDLE -> "Crashed into sky-anchor barrier!"
                                ObstacleType.OVERHEAD_BAR -> "Smashed into high floating rigging!"
                                ObstacleType.ENERGY_MINE -> "Blown apart by storm-cloud core mine!"
                            }
                            triggerPlayerDeath(msg)
                            return
                        }
                    }
                }
            }

            if (obs.z < -5f) {
                obstacles.removeAt(i)
            }
        }

        // 9. Coins movement & collection
        val isDoubleCoins = activeWeather.type == Weather.AURORA
        for (i in coins.indices.reversed()) {
            val c = coins[i]
            c.z -= platformSpeed * dt

            // Collision Check
            if (Math.abs(c.z - playerZCollisionPoint) < 0.6f && c.lane == playerLane && !c.isCollected) {
                // Check vertical height intersection
                if (Math.abs(playerJumpHeight - c.yElevation) < 0.5f) {
                    c.isCollected = true
                    currentCoins += if (isDoubleCoins) 2 else 1
                    SoundEffects.playCoin()
                }
            }

            if (c.z < -5f) {
                coins.removeAt(i)
            }
        }

        // 10. Ambient Stars/Clouds drift background
        for (cloud in clouds) {
            cloud.z -= (platformSpeed * dt * 0.15f) + (cloud.speed * dt * 0.2f)
            if (cloud.z < 2f) {
                cloud.z = 95f
                cloud.x = (Math.random().toFloat() * 40f) - 20f
                cloud.y = (Math.random().toFloat() * -12f) - 2f
            }
        }
        for (star in stars) {
            star.z -= platformSpeed * dt * 0.08f + star.speed * dt * 0.1f
            if (star.z < 1f) {
                star.z = 100f
                star.x = (Math.random().toFloat() * 30f) - 15f
                star.y = (Math.random().toFloat() * -15f) - 5f
            }
        }

        // 11. Platform Generative Spawning Controller
        repopulateRunnerPathway()
    }

    private fun repopulateRunnerPathway() {
        // We want to keep platforms populated from current Z to at least Z = 80f
        val maxZ = platforms.maxOfOrNull { it.zEnd } ?: 0f
        if (maxZ < 85f) {
            // Generate some new platforms!
            val currentChunkZStart = maxZ

            // Design a logical sky path segment:
            // A chunk can represent a cohesive series of islands, ships, or magical bridges
            val length = (Math.random() * 16 + 14).toFloat() // 14 to 30 meters
            val zEnd = currentChunkZStart + length

            // Decide lane topologies (e.g. generate paths for lanes)
            val difficulty = currentDistance.toInt()
            val layoutChance = Math.random()

            when {
                // 1. Easy early path: Island spanning center and other lanes
                difficulty < 400 -> {
                    // Solid center island, random sides
                    platforms.add(PlatformSegment(platformIdCounter++, PlatformType.ISLAND, 0, currentChunkZStart, zEnd))
                    if (Math.random() > 0.4) {
                        platforms.add(PlatformSegment(platformIdCounter++, PlatformType.ISLAND, 1, currentChunkZStart, zEnd))
                    }
                    if (Math.random() > 0.4) {
                        platforms.add(PlatformSegment(platformIdCounter++, PlatformType.ISLAND, -1, currentChunkZStart, zEnd))
                    }
                    // Sprinkle simple coins
                    spawnCoinsAlongRun(currentChunkZStart, zEnd, 0)
                }

                // 2. Fragmented and Broken Paths
                layoutChance < 0.45 -> {
                    // Create gaps between floating islands!
                    // Preclude islands from some lanes, and place narrow magical bridges in other lanes
                    val selectedLaneToBuild = (-1..1).random()
                    val pType = if (Math.random() > 0.6) PlatformType.BRIDGE else PlatformType.ISLAND

                    // Draw a platform segment in the chosen lane
                    platforms.add(PlatformSegment(platformIdCounter++, pType, selectedLaneToBuild, currentChunkZStart, zEnd))

                    // Maybe provide a second alternate lane with a gap offset
                    val otherLane = (-1..1).filter { it != selectedLaneToBuild }.random()
                    // Gapped start
                    if (Math.random() > 0.5) {
                        platforms.add(PlatformSegment(platformIdCounter++, PlatformType.ISLAND, otherLane, currentChunkZStart + 5f, zEnd))
                    }

                    // Seed obstacles right in the path
                    spawnObstaclesAlongRun(currentChunkZStart, zEnd, selectedLaneToBuild)
                    spawnCoinsAlongRun(currentChunkZStart + 2f, zEnd - 2f, otherLane)
                }

                // 3. Flying Ships & Airship Havens
                layoutChance < 0.75 -> {
                    // Higher elevation platforms
                    platforms.add(
                        PlatformSegment(
                            id = platformIdCounter++,
                            type = PlatformType.SHIP,
                            lane = 0,
                            zStart = currentChunkZStart,
                            zEnd = zEnd,
                            yElevation = -0.5f // Elevated ship deck
                        )
                    )
                    // Sideway magical entry bridges joining it
                    if (Math.random() > 0.4) {
                        platforms.add(PlatformSegment(platformIdCounter++, PlatformType.BRIDGE, -1, currentChunkZStart, zEnd - 4f))
                    }
                    if (Math.random() > 0.4) {
                        platforms.add(PlatformSegment(platformIdCounter++, PlatformType.BRIDGE, 1, currentChunkZStart + 4f, zEnd))
                    }

                    // Spin obstacles and coin lanes
                    spawnCoinsAlongRun(currentChunkZStart, zEnd, 0, yElevation = -0.5f)
                    spawnObstaclesAlongRun(currentChunkZStart + 4f, zEnd - 4f, 0)
                }

                // 4. Moving platforms sliding between lanes (-1 to 1) !
                else -> {
                    platforms.add(
                        PlatformSegment(
                            id = platformIdCounter++,
                            type = PlatformType.ISLAND,
                            lane = 0, // Visual center
                            zStart = currentChunkZStart,
                            zEnd = zEnd,
                            isMoving = true,
                            movingDirection = if (Math.random() > 0.5) 1 else -1
                        )
                    )
                    // Flanking bridges for escape routes
                    platforms.add(PlatformSegment(platformIdCounter++, PlatformType.BRIDGE, -1, currentChunkZStart, zEnd))
                    platforms.add(PlatformSegment(platformIdCounter++, PlatformType.BRIDGE, 1, currentChunkZStart, zEnd))

                    spawnCoinsAlongRun(currentChunkZStart, zEnd, 0)
                }
            }
        }
    }

    private fun spawnObstaclesAlongRun(zStart: Float, zEnd: Float, lane: Int) {
        val count = if (Math.random() > 0.5) 1 else 2
        val length = zEnd - zStart
        if (length < 10f) return

        for (i in 0 until count) {
            val relativeZ = (Math.random() * (length - 6f) + 3f).toFloat()
            val finalZ = zStart + relativeZ

            // Decide obstacle types: Hurtles or overhead traps
            val obsType = when {
                Math.random() < 0.4 -> ObstacleType.HURDLE
                Math.random() < 0.8 -> ObstacleType.OVERHEAD_BAR
                else -> ObstacleType.ENERGY_MINE
            }

            obstacles.add(
                Obstacle(
                    id = obstacleIdCounter++,
                    type = obsType,
                    lane = lane,
                    z = finalZ
                )
            )
        }
    }

    private fun spawnCoinsAlongRun(zStart: Float, zEnd: Float, lane: Int, yElevation: Float = 0f) {
        val length = zEnd - zStart
        if (length < 12f) return
        val spacing = 3.0f
        val points = (length / spacing).toInt() - 2

        // Draw arches or straight lines of coins
        val isArch = Math.random() > 0.5
        for (i in 0 until points) {
            val zLoc = zStart + 3f + (i * spacing)
            var currentY = yElevation
            if (isArch) {
                // Sine shape curve for jumpers
                val fraction = i.toFloat() / (points - 1)
                currentY += sin(fraction * Math.PI.toFloat()) * 1.1f
            }
            coins.add(
                Coin(
                    id = coinIdCounter++,
                    lane = lane,
                    z = zLoc,
                    yElevation = currentY
                )
            )
        }
    }

    private fun triggerPlayerDeath(reason: String) {
        if (playerIsDead) return
        playerIsDead = true
        playerDeathReason = reason
        gameTime = 0f // Count death sequence time
        SoundEffects.playCrash()
    }

    private fun finishRunAndSave() {
        gameLoopJob?.cancel()

        // Sync with database
        val coinsEarned = currentCoins
        val score = currentScore
        val characterName = "Sky Pilot" // Add skin selector from ViewModel later

        viewModelScope.launch {
            // Log run results
            repository.addRunResults(coinsEarned, score)

            // Save High Score log entry
            val log = HighScore(
                playerName = "Sky Champion",
                score = score,
                coinsCollected = coinsEarned,
                runDistance = currentDistance.toInt(),
                characterUsed = characterName,
                weatherCondition = activeWeather.name
            )
            repository.addHighScore(log)

            // Transition state
            gameState = GameState.GAMEOVER
        }
    }

    // Shop operations
    fun buySkin(skin: RunnerSkin) {
        viewModelScope.launch {
            userProfile.collect { profile ->
                // First turn check, check current balance
                if (profile.totalCoins >= skin.cost && !profile.unlockedSkins.contains(skin.name)) {
                    val updatedSkins = "${profile.unlockedSkins},${skin.name}"
                    val updatedProfile = profile.copy(
                        totalCoins = profile.totalCoins - skin.cost,
                        unlockedSkins = updatedSkins,
                        selectedSkin = skin.name
                    )
                    repository.saveProfile(updatedProfile)
                    SoundEffects.playUnlock()
                }
                return@collect
            }
        }
    }

    fun selectSkin(skinName: String) {
        viewModelScope.launch {
            userProfile.collect { profile ->
                if (profile.unlockedSkins.contains(skinName)) {
                    val updatedProfile = profile.copy(selectedSkin = skinName)
                    repository.saveProfile(updatedProfile)
                    SoundEffects.playClick()
                }
                return@collect
            }
        }
    }

    fun toggleSettingsAudio(enabled: Boolean) {
        viewModelScope.launch {
            userProfile.collect { profile ->
                val updatedProfile = profile.copy(soundEnabled = enabled)
                repository.saveProfile(updatedProfile)
                SoundEffects.playClick()
                return@collect
            }
        }
    }

    fun toggleControlMode(enabled: Boolean) {
        viewModelScope.launch {
            userProfile.collect { profile ->
                val updatedProfile = profile.copy(controlButtonsEnabled = enabled)
                repository.saveProfile(updatedProfile)
                SoundEffects.playClick()
                return@collect
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        gameLoopJob?.cancel()
    }
}

class GameViewModelFactory(
    private val application: Application,
    private val repository: SkyRunnerRepository
) : ViewModelProvider.Factory {
    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(GameViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return GameViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
