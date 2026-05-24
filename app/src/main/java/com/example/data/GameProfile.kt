package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "game_profile")
data class GameProfile(
    @PrimaryKey val id: Int = 1,
    val coins: Int = 0,
    val highScore: Int = 0,
    val lifetimeKills: Int = 0,
    val runCount: Int = 0,
    val unlockedChassis: String = "soldier",
    val purchasedMarketUpgrades: String = "",
    val volume: Float = 0.8f,
    val crtOpacity: Float = 0.08f,
    val particlesEnabled: Boolean = true,
    val damageNumbersEnabled: Boolean = true,
    val screenShakeEnabled: Boolean = true
) {
    fun isChassisUnlocked(chassisId: String): Boolean {
        // Soldier is always unlocked by default
        if (chassisId == "soldier" || chassisId == "none") return true
        return unlockedChassis.split(",").contains(chassisId)
    }

    fun isMarketUpgradePurchased(upgradeId: String): Boolean {
        return purchasedMarketUpgrades.split(",").contains(upgradeId)
    }
}
