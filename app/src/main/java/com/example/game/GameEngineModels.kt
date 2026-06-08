package com.example.game

import androidx.compose.ui.graphics.Color

enum class PlatformType {
    ISLAND,    // Grassy sky rock
    SHIP,      // Wooden floating galleon/airship deck
    BRIDGE     // Magical neon translucent energy pathway
}

enum class ObstacleType {
    HURDLE,        // Low golden spike hurdle (Must jump over)
    OVERHEAD_BAR,  // High ropes / rigging hurdle (Must shift/duck under)
    ENERGY_MINE    // Floating thunder core (Flickers, hit triggers blast)
}

enum class Weather {
    CLEAR,
    STORM,
    FOG,
    AURORA
}

data class PlatformSegment(
    val id: Int,
    val type: PlatformType,
    val lane: Int, // -1: Left, 0: Center, 1: Right
    var zStart: Float,
    var zEnd: Float,
    val yElevation: Float = 0f, // Flying height difference
    val isMoving: Boolean = false,
    var currentXShift: Float = 0f, // Dynamic left-right shift
    var movingDirection: Int = 1, // 1 or -1
    val colorHueOffset: Float = 0f
)

data class Obstacle(
    val id: Int,
    val type: ObstacleType,
    val lane: Int,
    var z: Float,
    val yElevation: Float = 0f,
    var isHit: Boolean = false
)

data class Coin(
    val id: Int,
    val lane: Int,
    var z: Float,
    val yElevation: Float = 0f,
    var isCollected: Boolean = false,
    val isPremium: Boolean = false
)

data class SkyCloud(
    var x: Float,
    var y: Float,
    var z: Float,
    val size: Float,
    val alpha: Float,
    val speed: Float
)

data class StarParticle(
    var x: Float,
    var y: Float,
    var z: Float,
    val speed: Float
)

data class WeatherConfig(
    val type: Weather,
    val name: String,
    val primaryColorSky: Color,
    val horizonColorSky: Color,
    val windDriftX: Float, // Pushes player slightly horizontally
    val speedMultiplier: Float, // Weather alters velocity challenge
    val lowVisibility: Boolean, // Restricts Z view distance
    val audioModifier: Float,
    val details: String
)

data class RunnerSkin(
    val name: String,
    val cost: Int,
    val primaryColor: Color,
    val accentColor: Color,
    val description: String,
    val speedBonus: Float = 0f,
    val shieldCooldownBonus: Float = 0f
)

object WeatherPresets {
    val Clear = WeatherConfig(
        type = Weather.CLEAR,
        name = "Sunny Celestial",
        primaryColorSky = Color(0xFF0F172A), // Midnight core
        horizonColorSky = Color(0xFF0284C7), // Sky blue flare
        windDriftX = 0.0f,
        speedMultiplier = 1.0f,
        lowVisibility = false,
        audioModifier = 1.0f,
        details = "Clear high altitude winds. Perfect sprint conditions."
    )

    val Storm = WeatherConfig(
        type = Weather.STORM,
        name = "Thunder Cyclone",
        primaryColorSky = Color(0xFF090D1A), // Dark storm
        horizonColorSky = Color(0xFF311042), // Purple ozone
        windDriftX = 0.45f, // Wind drags player left/right !
        speedMultiplier = 1.25f, // Fast obstacles!
        lowVisibility = false,
        audioModifier = 0.8f,
        details = "CYCLONE DRIFT active! Lightning flashes will crack open pathways."
    )

    val Fog = WeatherConfig(
        type = Weather.FOG,
        name = "Mystic Nimbus",
        primaryColorSky = Color(0xFF1E293B),
        horizonColorSky = Color(0xFF64748B), // Slate nimbus
        windDriftX = 0.0f,
        speedMultiplier = 0.85f, // Slightly slower due to sight limits
        lowVisibility = true, // Hide islands beyond Z=35!
        audioModifier = 1.2f,
        details = "High altitude fog restricts distance visibility. Stay alert!"
    )

    val Aurora = WeatherConfig(
        type = Weather.AURORA,
        name = "Solar Aurora",
        primaryColorSky = Color(0xFF02001A),
        horizonColorSky = Color(0xFF10B981), // Glowing Emerald
        windDriftX = -0.15f,
        speedMultiplier = 1.1f,
        lowVisibility = false,
        audioModifier = 2.0f, // Double cosmic energy
        details = "COSMIC LUMINENCE: Dual Coin multiplier active! Drifting solar dust."
    )
}

object SkinsList {
    val skins = listOf(
        RunnerSkin(
            name = "Sky Pilot",
            cost = 0,
            primaryColor = Color(0xFF0284C7), // Azure Blue
            accentColor = Color(0xFF38BDF8),
            description = "Standard gravity-harnessing sky wing suit. Sturdy and reliable."
        ),
        RunnerSkin(
            name = "Solar Voyager",
            cost = 150,
            primaryColor = Color(0xFFF59E0B), // Solar Gold
            accentColor = Color(0xFFFCD34D),
            description = "Heat shielded cosmic voyager. +5% speed multiplier during storms."
        ),
        RunnerSkin(
            name = "Astral Knight",
            cost = 400,
            primaryColor = Color(0xFF8B5CF6), // Royal Purple
            accentColor = Color(0xFFC084FC),
            description = "Encased in astral crystals. Generates a pulse bubble shield with faster recharge."
        ),
        RunnerSkin(
            name = "Cloud Dancer",
            cost = 800,
            primaryColor = Color(0xFF10B981), // Emerald Teal
            accentColor = Color(0xFF34D399),
            description = "Ethereal wind harnesser. Decreases the weather wind-drift effect by 50%."
        )
    )
}
