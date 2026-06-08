package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SkyRunnerRepository(private val dao: SkyRunnerDao) {
    val topScores: Flow<List<HighScore>> = dao.getTopScores(10)
    val userProfile: Flow<UserProfile> = dao.getUserProfile().map { it ?: UserProfile() }

    suspend fun addHighScore(score: HighScore) {
        dao.insertHighScore(score)
    }

    suspend fun saveProfile(profile: UserProfile) {
        dao.saveUserProfile(profile)
    }

    suspend fun addRunResults(coinsEarned: Int, finalScore: Int) {
        dao.updateCoinsAndHighscore(coinsEarned, finalScore)
    }
}
