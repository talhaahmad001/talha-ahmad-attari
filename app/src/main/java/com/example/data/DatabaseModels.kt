package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "high_scores")
data class HighScore(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val playerName: String,
    val score: Int,
    val coinsCollected: Int,
    val runDistance: Int,
    val characterUsed: String,
    val weatherCondition: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: Int = 1, // Only 1 profile exists
    val totalCoins: Int = 100, // Starts with some free coins
    val premiumCoins: Int = 0,
    val highscore: Int = 0,
    val unlockedSkins: String = "Sky Pilot", // Comma-separated
    val selectedSkin: String = "Sky Pilot",
    val soundEnabled: Boolean = true,
    val controlButtonsEnabled: Boolean = true // Retro buttons + Swipes
)
