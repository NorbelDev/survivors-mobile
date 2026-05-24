package com.example.game

import kotlin.math.sqrt

data class Vector2D(var x: Float = 0f, var y: Float = 0f) {
    fun length(): Float = sqrt(x * x + y * y)
    
    fun normalize(): Vector2D {
        val len = length()
        return if (len > 0f) {
            Vector2D(x / len, y / len)
        } else {
            Vector2D(0f, 0f)
        }
    }
}

data class UpgradeItem(
    val id: String,
    val name: String,
    val desc: String,
    val type: String, // Greed, Utility, Weapon, Ghost, Gambler
    val rarity: String, // Common, Rare, Legendary
    val cost: Int = 100,
    var currentLevel: Int = 0,
    val maxLevel: Int = 5
)

data class ChassisClass(
    val id: String,
    val name: String,
    val desc: String,
    val icon: String,
    val cost: Int, // Coins to unlock
    val baseHp: Float,
    val baseSpeed: Float,
    val baseDamage: Float,
    val specialDesc: String
) {
    companion object {
        val ALL_CLASSES = listOf(
            ChassisClass("soldier", "SOLDIER", "The standard infantry standard issue frame.", "🛰️", 0, 100f, 5.0f, 15f, "Standard blast cannons"),
            ChassisClass("interceptor", "INTERCEPTOR", "Ultra-fast agile strike craft.", "⚡", 200, 75f, 7.0f, 12f, "High attack speed, fast reloading"),
            ChassisClass("paladin", "PALADIN", "Heavy armored defensive vanguard.", "🛡️", 400, 150f, 3.8f, 18f, "Starts with automatic custom shield energy"),
            ChassisClass("reaper", "REAPER", "Berserker siphon-feed combat hull.", "💀", 600, 80f, 5.5f, 25f, "Deals double dmg when HP is below 30%"),
            ChassisClass("goldfinder", "GOLDFINDER", "Greed system exploratory frame.", "💰", 300, 90f, 4.8f, 10f, "Earns double gold drops during missions"),
            ChassisClass("tesla", "TESLA", "Direct electric induction combat platform.", "🌀", 500, 100f, 4.5f, 14f, "Emits automatic static shocks to nearest target"),
            ChassisClass("demolitionist", "DEMO-UNIT", "Unstable heavy cluster ordinance platform.", "💣", 550, 120f, 4.0f, 22f, "Leaves a chain-triggered explosive mine weekly"),
            ChassisClass("voidwalker", "VOIDWALKER", "Phase space distortion prototype.", "🌌", 800, 95f, 5.2f, 16f, "Dashing generates a mini vortex pulling enemies")
        )
    }
}

sealed class EnemyType {
    object Standard : EnemyType()
    object Fast : EnemyType()
    object Tank : EnemyType()
    object Boss : EnemyType()
    object OmegaBoss : EnemyType()
}

data class Enemy(
    var id: Long,
    var x: Float,
    var y: Float,
    var hp: Float,
    var maxHp: Float,
    var speed: Float,
    var radius: Float,
    val type: EnemyType,
    val color: Int, // Hex integer color code
    var pulse: Float = 0f,
    var bulletCooldown: Int = 0
)

data class Projectile(
    var x: Float,
    var y: Float,
    val dx: Float,
    val dy: Float,
    val radius: Float,
    val damage: Float,
    val isEnemy: Boolean,
    val color: Int,
    var lifetime: Int = 120, // Frames
    val isCluster: Boolean = false,
    val pierceCount: Int = 1,
    var currentPierce: Int = 0
)

data class Gem(
    var x: Float,
    var y: Float,
    val xpValue: Int,
    val isCoin: Boolean = false,
    val coinValue: Int = 0,
    var isAttracted: Boolean = false
)

data class Particle(
    var x: Float,
    var y: Float,
    var dx: Float,
    var dy: Float,
    var color: Int,
    var radius: Float,
    var alpha: Float = 1.0f,
    val decay: Float = 0.03f,
    val labelText: String? = null // For damage numbers or level up letters
)

data class Mine(
    var x: Float,
    var y: Float,
    val radius: Float = 25f,
    var triggerTimer: Int = 0,
    val damage: Float = 60f
)

data class DashTrail(
    val x: Float,
    val y: Float,
    val radius: Float,
    var alpha: Float = 0.7f
)
