package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SkyRunnerDao {
    @Query("SELECT * FROM high_scores ORDER BY score DESC LIMIT :limit")
    fun getTopScores(limit: Int): Flow<List<HighScore>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHighScore(score: HighScore)

    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    fun getUserProfile(): Flow<UserProfile?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveUserProfile(profile: UserProfile)

    @Query("UPDATE user_profile SET totalCoins = totalCoins + :earnedCoins, highscore = CASE WHEN :score > highscore THEN :score ELSE highscore END WHERE id = 1")
    suspend fun updateCoinsAndHighscore(earnedCoins: Int, score: Int)
}
