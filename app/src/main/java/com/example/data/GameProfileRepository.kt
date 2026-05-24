package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GameProfileRepository(private val dao: GameProfileDao) {
    val profileFlow: Flow<GameProfile> = dao.getProfileFlow().map { it ?: GameProfile() }

    suspend fun getProfile(): GameProfile {
        return dao.getProfileDirect() ?: GameProfile()
    }

    suspend fun updateProfile(profile: GameProfile) {
        dao.insertOrUpdate(profile)
    }

    suspend fun addCoins(amount: Int) {
        val current = getProfile()
        dao.insertOrUpdate(current.copy(coins = current.coins + amount))
    }

    suspend fun spendCoins(amount: Int): Boolean {
        val current = getProfile()
        if (current.coins >= amount) {
            dao.insertOrUpdate(current.copy(coins = current.coins - amount))
            return true
        }
        return false
    }

    suspend fun saveScoreAndKills(newScore: Int, newKills: Int) {
        val current = getProfile()
        val nextHighScore = maxOf(current.highScore, newScore)
        val nextKills = current.lifetimeKills + newKills
        val nextRuns = current.runCount + 1
        dao.insertOrUpdate(
            current.copy(
                highScore = nextHighScore,
                lifetimeKills = nextKills,
                runCount = nextRuns
            )
        )
    }

    suspend fun unlockChassis(chassisId: String) {
        val current = getProfile()
        val unlockedList = current.unlockedChassis.split(",").toMutableSet()
        if (unlockedList.add(chassisId)) {
            dao.insertOrUpdate(current.copy(unlockedChassis = unlockedList.joinToString(",")))
        }
    }

    suspend fun purchaseMarketUpgrade(upgradeId: String, cost: Int): Boolean {
        val current = getProfile()
        if (current.coins >= cost) {
            val purchasedList = current.purchasedMarketUpgrades.split(",").toMutableSet()
            if (purchasedList.add(upgradeId)) {
                dao.insertOrUpdate(
                    current.copy(
                        coins = current.coins - cost,
                        purchasedMarketUpgrades = purchasedList.joinToString(",")
                    )
                )
                return true
            }
        }
        return false
    }

    suspend fun updateSettings(
        volume: Float,
        crtOpacity: Float,
        particlesEnabled: Boolean,
        damageNumbersEnabled: Boolean,
        screenShakeEnabled: Boolean
    ) {
        val current = getProfile()
        dao.insertOrUpdate(
            current.copy(
                volume = volume,
                crtOpacity = crtOpacity,
                particlesEnabled = particlesEnabled,
                damageNumbersEnabled = damageNumbersEnabled,
                screenShakeEnabled = screenShakeEnabled
            )
        )
    }
}
