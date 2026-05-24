package com.example.game

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioSynth
import com.example.data.AppDatabase
import com.example.data.GameProfile
import com.example.data.GameProfileRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import java.util.Random
import kotlin.math.*

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: GameProfileRepository
    val profileFlow: StateFlow<GameProfile>

    init {
        val db = AppDatabase.getDatabase(application)
        repository = GameProfileRepository(db.gameProfileDao())
        profileFlow = repository.profileFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = GameProfile()
        )
        // Setup initial sound config volume when game profile loaded
        viewModelScope.launch {
            profileFlow.collect { profile ->
                AudioSynth.setVolume(profile.volume)
            }
        }
    }

    // --- GAME SCREEN STATES ---
    // tab-main, tab-market, tab-logs, playing, upgrading, playstyle, inventory, gameover, modmenu
    var currentScreen by mutableStateOf("tab-main")
    var selectedChassisId by mutableStateOf("soldier")
    var sidebarOpen by mutableStateOf(true)
    var showSettingsMenu by mutableStateOf(false)

    // --- DIALOGUE SYSTEM STATE ---
    var dialogueSpeaker by mutableStateOf("SYSTEM")
    var dialogueTextList by mutableStateOf(listOf("PREPARING Tactical Matrix..."))
    var dialogueTextIndex by mutableStateOf(0)
    var isDialogueVisible by mutableStateOf(false)
    var skipTutorialBtnVisible by mutableStateOf(false)

    // --- ACTIVE RUN STATE ---
    var score by mutableStateOf(0)
    var kills by mutableStateOf(0)
    var currentLvl by mutableStateOf(1)
    var currentXp by mutableStateOf(0)
    var nextXpNeed by mutableStateOf(100)
    var playerHp by mutableStateOf(100f)
    var playerMaxHp by mutableStateOf(100f)
    var playerShield by mutableStateOf(0f)
    var playerMaxShield by mutableStateOf(0f)
    var playerRage by mutableStateOf(0f)
    var isRageActive by mutableStateOf(false)
    var ammoCount by mutableStateOf(6)
    var maxAmmoCount by mutableStateOf(6)
    var isReloading by mutableStateOf(false)
    var playstylePathName by mutableStateOf("HUMAN")
    var playstylePathIcon by mutableStateOf("⚡")
    var playstyleActivated by mutableStateOf(false)

    // Upgrade list active in the run (passive & active)
    var runUpgradeList = mutableStateOf<List<UpgradeItem>>(emptyList())
    var currentUpgradeChoices = mutableStateOf<List<UpgradeItem>>(emptyList())

    // Coordinates
    var playerX by mutableStateOf(0f)
    var playerY by mutableStateOf(0f)
    var worldWidth = 3000f
    var worldHeight = 3000f

    // Camera coordinate interpolation
    var cameraX by mutableStateOf(0f)
    var cameraY by mutableStateOf(0f)
    var cameraShakeIntensity by mutableStateOf(0f)

    // Game loop variables
    var enemies = mutableListOf<Enemy>()
    var projectiles = mutableListOf<Projectile>()
    var gems = mutableListOf<Gem>()
    var particles = mutableListOf<Particle>()
    var mines = mutableListOf<Mine>()
    var dashTrails = mutableListOf<DashTrail>()
    
    // Star fields parallax stars
    var starList = mutableListOf<Vector2D>()

    // Interactive Mentor steps
    var isTutorialActive = false
    var tutorialStep = 0
    var mentorX = 0f
    var mentorY = 0f
    var mentorActive = false
    var mentorPulse = 0f
    var totalDistanceMoved = 0f
    private var lastObservedX = 0f
    private var lastObservedY = 0f

    // Control directions from joystick
    private var inputDirectionX = 0f
    private var inputDirectionY = 0f
    private var reloadTimer = 0f
    private var weaponFireTimer = 0f
    private var dashCooldownTimer = 0f
    private var staticShockTimer = 0f
    private var mineLayTimer = 0f

    // Cheats / Mod menu values
    var isGodMode by mutableStateOf(false)
    var isNoCooldowns by mutableStateOf(false)
    var isInfiniteAmmo by mutableStateOf(false)
    var showModMenuButton by mutableStateOf(false)

    // Game logic constants
    private val rand = Random()
    private var gameLoopJob: Job? = null

    init {
        // Generate pre-set stars for parallax background
        for (i in 0..120) {
            starList.add(Vector2D((rand.nextFloat() - 0.5f) * worldWidth, (rand.nextFloat() - 0.5f) * worldHeight))
        }
    }

    // --- INTERACTIVE DIALOGUE / TUTORIAL ACTIONS ---
    fun say(speaker: String, lines: List<String>, clearOthers: Boolean = true) {
        dialogueSpeaker = speaker
        dialogueTextList = if (clearOthers) lines else dialogueTextList + lines
        dialogueTextIndex = 0
        isDialogueVisible = true
    }

    fun nextDialogueStep() {
        if (dialogueTextIndex < dialogueTextList.size - 1) {
            dialogueTextIndex++
            AudioSynth.playClick()
        } else {
            isDialogueVisible = false
            AudioSynth.playClick()
            if (isTutorialActive) {
                // Advance the manual tutorial based on user reading dialogue
                if (tutorialStep == 0) {
                    tutorialStep = 1
                    say("MENTOR", listOf("Try sliding around the screen. Feel the weight of this chassis unit...", "Movement is critical to survive incoming fire."))
                    mentorActive = true
                    mentorX = playerX + 150f
                    mentorY = playerY - 100f
                    totalDistanceMoved = 0f
                    lastObservedX = playerX
                    lastObservedY = playerY
                } else if (tutorialStep == 2) {
                    tutorialStep = 3
                    say("MENTOR", listOf("Splendid! Data cores allow for in-mission upgrades.", "Observe the data cores appearing in the vicinity. Collect them to absorb vital matrix levels."))
                    // Spawn data cores around player
                    for (i in 0..4) {
                        gems.add(Gem(
                            x = playerX + (rand.nextFloat() - 0.5f) * 200f,
                            y = playerY + (rand.nextFloat() - 0.5f) * 200f,
                            xpValue = 25
                        ))
                    }
                } else if (tutorialStep == 4) {
                    tutorialStep = 5
                    say("MENTOR", listOf("Never forget: Death is merely a refinement cycle.", "Engaging space sector tactical grid. Begin first mission. Stay focused."))
                } else if (tutorialStep == 5) {
                    // Turn tutorial inactive and fully spawn waves
                    isTutorialActive = false
                    skipTutorialBtnVisible = false
                    mentorActive = false
                    AudioSynth.playUpgrade()
                }
            }
        }
    }

    fun skipTutorial() {
        isTutorialActive = false
        skipTutorialBtnVisible = false
        mentorActive = false
        isDialogueVisible = false
        say("SYSTEM", listOf("TUTORIAL CORE BYPASSED. COMBAT MODE ENGAGED."))
        AudioSynth.playUpgrade()
    }

    fun changeSettings(
        volume: Float, 
        crtOpacity: Float, 
        particlesEnabled: Boolean, 
        damageNumbersEnabled: Boolean, 
        screenShakeEnabled: Boolean
    ) {
        viewModelScope.launch {
            repository.updateSettings(
                volume,
                crtOpacity,
                particlesEnabled,
                damageNumbersEnabled,
                screenShakeEnabled
            )
            AudioSynth.setVolume(volume)
        }
    }

    // --- GAME METRICS & RUN MANAGEMENT ---
    fun selectChassis(id: String) {
        selectedChassisId = id
        AudioSynth.playClick()
    }

    fun launchMission() {
        val currentProfile = profileFlow.value
        val chassis = ChassisClass.ALL_CLASSES.find { it.id == selectedChassisId } ?: ChassisClass.ALL_CLASSES[0]

        // Reset game stats
        score = 0
        kills = 0
        currentLvl = 1
        currentXp = 0
        nextXpNeed = 100
        playerHp = chassis.baseHp
        playerMaxHp = chassis.baseHp
        playerShield = if (chassis.id == "paladin") 40f else 0f
        playerMaxShield = if (chassis.id == "paladin") 40f else 0f
        playerRage = 0f
        isRageActive = false
        ammoCount = 6
        maxAmmoCount = 6
        isReloading = false
        playstylePathName = "HUMAN"
        playstylePathIcon = "⚡"
        playstyleActivated = false

        playerX = 0f
        playerY = 0f
        cameraX = 0f
        cameraY = 0f

        enemies.clear()
        projectiles.clear()
        gems.clear()
        particles.clear()
        mines.clear()
        dashTrails.clear()

        // Core starting weapon fusions inside run
        runUpgradeList.value = listOf(
            UpgradeItem("bullet_dmg", "Plasma Core", "Enhances standard blaster power output", "Weapon", "Common", currentLevel = 1, maxLevel = 5),
            UpgradeItem("fire_rate", "Cycle Inductor", "Speeds up standard cannon trigger cyclic rate", "Weapon", "Common", currentLevel = 1, maxLevel = 5)
        )

        // Inject Pre-run Black Market active fusions
        applyBlackMarketFusions(currentProfile)

        // Determine if first run (runCount == 0) -> Tutorial active
        if (currentProfile.runCount == 0 && selectedChassisId == "soldier") {
            isTutorialActive = true
            tutorialStep = 0
            skipTutorialBtnVisible = true
            say("MENTOR", listOf(
                "Welcome to the loop, Pilot.",
                "This mechanical shell is your interface. To survive, you must navigate carefully..."
            ))
        } else {
            isTutorialActive = false
            skipTutorialBtnVisible = false
            mentorActive = false
            say("MENTOR", listOf("Mission initiated. Stay secure and maintain spatial awareness. Combat active."))
        }

        currentScreen = "playing"
        AudioSynth.playUpgrade()
        startGameLoop()
    }

    private fun applyBlackMarketFusions(profile: GameProfile) {
        val upgrades = runUpgradeList.value.toMutableList()
        if (profile.isMarketUpgradePurchased("gold_touch")) {
            upgrades.add(UpgradeItem("gold_touch", "Golden Touch", "Market fusion trigger", "Greed", "Rare", currentLevel = 1))
        }
        if (profile.isMarketUpgradePurchased("midas_pressure")) {
            upgrades.add(UpgradeItem("midas_pressure", "Midas Pressure", "Market fusion trigger", "Greed", "Rare", currentLevel = 1))
        }
        if (profile.isMarketUpgradePurchased("loaded_dice")) {
            upgrades.add(UpgradeItem("loaded_dice", "Loaded Dice", "Increases rare probability card draws", "Gambler", "Rare", currentLevel = 1))
        }
        if (profile.isMarketUpgradePurchased("glass_cannon_shop")) {
            playerHp /= 2f
            playerMaxHp /= 2f
            upgrades.add(UpgradeItem("glass_cannon_shop", "Glass Cannon", "50% more dmg / 50% less Max HP", "Gambler", "Rare", currentLevel = 1))
        }
        if (profile.isMarketUpgradePurchased("phase_shift_shop")) {
            upgrades.add(UpgradeItem("phase_shift_shop", "Phase Shift", "Dash invulnerability shift duration booster", "Ghost", "Rare", currentLevel = 1))
        }
        if (profile.isMarketUpgradePurchased("static_trail_shop")) {
            upgrades.add(UpgradeItem("static_trail_shop", "Static Trail", "Electric residue generator while cruising", "Ghost", "Rare", currentLevel = 1))
        }
        if (profile.isMarketUpgradePurchased("bounty_hunter")) {
            upgrades.add(UpgradeItem("bounty_hunter", "Bounty Hunter", "Points multiplier system activator", "Utility", "Rare", currentLevel = 1))
        }
        runUpgradeList.value = upgrades
    }

    // --- COIN & ACCESS UNLOCK ECONOMY ---
    fun unlockChassisClass(chassisId: String, cost: Int) {
        viewModelScope.launch {
            if (repository.spendCoins(cost)) {
                repository.unlockChassis(chassisId)
                AudioSynth.playUpgrade()
            } else {
                AudioSynth.playHit()
            }
        }
    }

    fun purchaseBlackMarketItem(upgradeId: String, cost: Int) {
        viewModelScope.launch {
            if (repository.purchaseMarketUpgrade(upgradeId, cost)) {
                AudioSynth.playUpgrade()
            } else {
                AudioSynth.playHit()
            }
        }
    }

    // --- CHEATS (MOD MENU) ---
    fun toggleChefGodMode() {
        isGodMode = !isGodMode
        AudioSynth.playUpgrade()
    }

    fun toggleChefCooldowns() {
        isNoCooldowns = !isNoCooldowns
        AudioSynth.playUpgrade()
    }

    fun toggleChefInfiniteAmmo() {
        isInfiniteAmmo = !isInfiniteAmmo
        AudioSynth.playUpgrade()
    }

    fun instantChefLevelUp() {
        gainXp(nextXpNeed - currentXp)
    }

    fun chefAdd10kCoins() {
        viewModelScope.launch {
            repository.addCoins(10000)
            AudioSynth.playUpgrade()
        }
    }

    fun chefUnlockAllClasses() {
        viewModelScope.launch {
            ChassisClass.ALL_CLASSES.forEach {
                repository.unlockChassis(it.id)
            }
            AudioSynth.playUpgrade()
        }
    }

    fun chefSpawnBossNow() {
        spawnBoss()
    }

    fun chefInjectUpgrade(upgradeId: String) {
        val existing = runUpgradeList.value.find { it.id == upgradeId }
        val upgrades = runUpgradeList.value.toMutableList()
        if (existing != null) {
            existing.currentLevel = (existing.currentLevel + 1).coerceAtMost(existing.maxLevel)
        } else {
            val templates = listOf(
                UpgradeItem("laser_cannon", "Laser Cannon", "Automatic cyclic blasters targeting threats", "Weapon", "Common"),
                UpgradeItem("plasma_shield", "Plasma Shield", "Regenerative space matrix grid", "Defense", "Rare"),
                UpgradeItem("kinetic_dash", "Kinetic Dash", "Dashing inflicts damage along movement path", "Ghost", "Common"),
                UpgradeItem("static_shock", "Electro Static", "Shocks close hostile targets", "Weapon", "Common"),
                UpgradeItem("nanite_repair", "Nanite Repair", "Hp recovery nanites module", "Defense", "Common"),
                UpgradeItem("magnet_siphon", "Magnetic Siphon", "Extended core energy draw ranges", "Utility", "Common"),
                UpgradeItem("triple_shell", "Triple Shell", "Increases firing projectiles simultaneously", "Weapon", "Rare"),
                UpgradeItem("piercing_rounds", "Piercing Rounds", "Projectiles slice through hostiles", "Weapon", "Common"),
                UpgradeItem("rage_catalyst", "Rage Catalyst", "Siphon hostiles vital energy to activate double fire speed state", "Weapon", "Legendary")
            )
            val selected = templates.find { it.id == upgradeId } ?: UpgradeItem(upgradeId, upgradeId, "Custom modification injection code", "Weapon", "Rare")
            selected.currentLevel = 1
            upgrades.add(selected)
        }
        runUpgradeList.value = upgrades
        AudioSynth.playUpgrade()
    }

    // --- CONTROLS ACTION IMPLEMENTATION ---
    fun updateInputs(dx: Float, dy: Float) {
        inputDirectionX = dx
        inputDirectionY = dy
    }

    fun triggerReload() {
        if (!isReloading && ammoCount < maxAmmoCount) {
            isReloading = true
            reloadTimer = getReloadTime()
            AudioSynth.playClick()
        }
    }

    fun triggerDash() {
        if (dashCooldownTimer <= 0f) {
            // Trigger 120f dash thrust velocity
            val movementLength = sqrt(inputDirectionX * inputDirectionX + inputDirectionY * inputDirectionY)
            var dashDx = inputDirectionX
            var dashDy = inputDirectionY
            if (movementLength == 0f) {
                dashDx = 0f
                dashDy = -1f // Default forward
            } else {
                dashDx /= movementLength
                dashDy /= movementLength
            }

            val dashPower = 18f
            playerX = (playerX + dashDx * dashPower * 14f).coerceIn(-worldWidth / 2, worldWidth / 2)
            playerY = (playerY + dashDy * dashPower * 14f).coerceIn(-worldHeight / 2, worldHeight / 2)

            // Spawn Trails
            for (i in 0..6) {
                dashTrails.add(DashTrail(playerGridX() - dashDx * i * 18f, playerGridY() - dashDy * i * 18f, 20f))
            }

            // Phase Shift invulnerability check
            val hasPhaseShift = runUpgradeList.value.any { it.id == "phase_shift_shop" }
            if (hasPhaseShift) {
                playerShield = (playerShield + 20f).coerceAtMost(playerMaxHp + 50f)
            }

            // Kinetic Dash damage checks
            val kineticDash = runUpgradeList.value.find { it.id == "kinetic_dash" }
            if (kineticDash != null) {
                val dmg = 30f * kineticDash.currentLevel
                for (en in enemies.toList()) {
                    val dist = distance(playerX, playerY, en.x, en.y)
                    if (dist < en.radius + 150f) {
                        damageEnemy(en, dmg)
                    }
                }
            }

            // Voidwalker vortex trigger
            if (selectedChassisId == "voidwalker") {
                // Instantly drag all enemies close or apply area black holes
                for (en in enemies.toList()) {
                    val dist = distance(playerX, playerY, en.x, en.y)
                    if (dist < 400f) {
                        en.x += (playerX - en.x) * 0.45f
                        en.y += (playerY - en.y) * 0.45f
                    }
                }
                spawnGlowRing(playerX, playerY, 150f, 0xFF3498DB.toInt())
            }

            dashCooldownTimer = if (isNoCooldowns) 5f else 120f // 2 seconds
            AudioSynth.playLaser()
        }
    }

    // --- GAME ENGINE UPGRADE MENU CHOICES ---
    fun showUpgradeMenuOptions() {
        val pool = mutableListOf(
            UpgradeItem("laser_cannon", "Laser Cannon", "Automatic cyclic blasters targeting threats", "Weapon", "Common"),
            UpgradeItem("plasma_shield", "Plasma Shield", "Regenerative space matrix energy shield", "Defense", "Rare"),
            UpgradeItem("kinetic_dash", "Kinetic Dash", "Dashing inflicts damage along movement paths", "Ghost", "Common"),
            UpgradeItem("static_shock", "Electro Static", "Shocks closest hostile targets automatically", "Weapon", "Common"),
            UpgradeItem("nanite_repair", "Nanite Repair", "HP recovery nanite systems module", "Defense", "Common"),
            UpgradeItem("magnet_siphon", "Magnetic Siphon", "Extended energy magnet draw range", "Utility", "Common"),
            UpgradeItem("triple_shell", "Triple Shell", "Increases blasters bullet spread simultaneous firing", "Weapon", "Rare"),
            UpgradeItem("piercing_rounds", "Piercing Rounds", "Blasters project piercing rounds through targets", "Weapon", "Common"),
            UpgradeItem("rage_catalyst", "Rage Catalyst", "Siphon hostile energy to reach overcharged firing rates", "Weapon", "Legendary")
        )

        // Select 3 random choices keeping level status
        pool.shuffle()
        val finalChoices = mutableListOf<UpgradeItem>()
        for (item in pool) {
            val existing = runUpgradeList.value.find { it.id == item.id }
            if (existing != null) {
                if (existing.currentLevel < existing.maxLevel) {
                    finalChoices.add(item.copy(currentLevel = existing.currentLevel + 1))
                }
            } else {
                finalChoices.add(item.copy(currentLevel = 1))
            }
            if (finalChoices.size >= 3) break
        }

        // Fast fallback if pool drained
        while (finalChoices.size < 3) {
            finalChoices.add(UpgradeItem("bullet_dmg", "Weapon Booster", "Increases default firing impact power", "Weapon", "Common", currentLevel = 1))
        }

        currentUpgradeChoices.value = finalChoices
        currentScreen = "upgrading"
    }

    fun chooseUpgrade(upgrade: UpgradeItem) {
        val currentList = runUpgradeList.value.toMutableList()
        val index = currentList.indexOfFirst { it.id == upgrade.id }
        if (index != -1) {
            currentList[index] = currentList[index].copy(currentLevel = upgrade.currentLevel)
        } else {
            currentList.add(upgrade)
        }

        // Apply instant upgrade attributes
        if (upgrade.id == "plasma_shield") {
            playerMaxShield = upgrade.currentLevel * 30f
            playerShield = playerMaxShield
        }

        runUpgradeList.value = currentList
        currentScreen = "playing"
        AudioSynth.playUpgrade()
    }

    // --- GAME ENGINE PLAYSTYLE PICKER (HUMAN / CYBORG) ---
    private fun triggerPlaystyleSelection() {
        currentScreen = "playstyle"
        AudioSynth.playUpgrade()
    }

    fun choosePlaystylePath(name: String, icon: String) {
        playstylePathName = name
        playstylePathIcon = icon
        playstyleActivated = true
        currentScreen = "playing"
        AudioSynth.playUpgrade()
    }

    fun skipPlaystylePicker() {
        playstylePathName = "STANDARD"
        playstylePathIcon = "⚡"
        playstyleActivated = true
        currentScreen = "playing"
        AudioSynth.playUpgrade()
    }

    // --- MAIN CORE TICK GAME LOOP ---
    private fun startGameLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = viewModelScope.launch(Dispatchers.Default) {
            while (isActive) {
                if (currentScreen == "playing") {
                    updatePhysicsAndLogic()
                    delay(16) // Approx 60 FPS
                } else {
                    delay(100) // Sleep idle while menus are open
                }
            }
        }
    }

    private fun updatePhysicsAndLogic() {
        val profile = profileFlow.value
        val chassis = ChassisClass.ALL_CLASSES.find { it.id == selectedChassisId } ?: ChassisClass.ALL_CLASSES[0]

        // --- INTERACTIVE TUTORIAL LOGIC DETECTORS ---
        if (isTutorialActive) {
            if (tutorialStep == 1) {
                // Monitor movement distance
                val moved = distance(playerX, playerY, lastObservedX, lastObservedY)
                totalDistanceMoved += moved
                lastObservedX = playerX
                lastObservedY = playerY
                if (totalDistanceMoved >= 450f) {
                    tutorialStep = 2
                    say("MENTOR", listOf("Fantastic. You're handling the controls perfectly.", "Now review the bottom UI: Health, Level metrics, Kills, and current weapon reload slots."))
                }
            } else if (tutorialStep == 3) {
                // Monitor gem collection
                if (gems.isEmpty()) {
                    tutorialStep = 4
                    say("MENTOR", listOf("Superb collect rhythm!", "Ready weapons systems. Launch tactical matrix grid completely."))
                }
            }
        }

        // Dynamic sound volume Sync
        AudioSynth.setVolume(profile.volume)

        // 1. Move Player in bounds
        var speedMod = chassis.baseSpeed
        if (selectedChassisId == "interceptor") speedMod *= 1.25f
        if (isRageActive) speedMod *= 1.4f

        playerX = (playerX + inputDirectionX * speedMod).coerceIn(-worldWidth / 2, worldWidth / 2)
        playerY = (playerY + inputDirectionY * speedMod).coerceIn(-worldHeight / 2, worldHeight / 2)

        // Static Trail Black market upgrade
        val hasStaticTrail = runUpgradeList.value.any { it.id == "static_trail_shop" }
        if (hasStaticTrail && (inputDirectionX != 0f || inputDirectionY != 0f) && rand.nextInt(5) == 0) {
            particles.add(Particle(playerX + (rand.nextFloat() - 0.5f) * 15f, playerY + (rand.nextFloat() - 0.5f) * 15f, 0f, 0f, 0xFF3498DB.toInt(), 5f, alpha = 0.8f, decay = 0.05f))
        }

        // Screen Shake interpolation decay
        if (cameraShakeIntensity > 0f) {
            cameraShakeIntensity -= 0.2f
        }

        // Camera smoothly interpolation following player
        cameraX += (playerX - cameraX) * 0.1f
        cameraY += (playerY - cameraY) * 0.1f

        // Cooldown Timers
        if (dashCooldownTimer > 0f) dashCooldownTimer -= 1f
        if (staticShockTimer > 0f) staticShockTimer -= 1f
        if (mineLayTimer > 0f) mineLayTimer -= 1f

        // 2. Weapons standard Ammo & Firing logic
        if (isReloading) {
            reloadTimer -= 1f
            if (reloadTimer <= 0f) {
                ammoCount = maxAmmoCount
                isReloading = false
            }
        } else {
            weaponFireTimer -= 1f
            if (weaponFireTimer <= 0f && !isTutorialActive) {
                // Auto shoot at nearest enemy or movement vector direction
                val target = findNearestEnemy()
                if (target != null && ammoCount > 0) {
                    val dx = target.x - playerX
                    val dy = target.y - playerY
                    val len = sqrt(dx * dx + dy * dy)
                    if (len < 600f) {
                        fireLaserBullets(dx / len, dy / len)
                        if (!isInfiniteAmmo) {
                            ammoCount--
                        }
                        weaponFireTimer = getFireRateTime()
                        if (ammoCount <= 0) {
                            triggerReload()
                        }
                    }
                }
            }
        }

        // 3. Passive Upgrades ticks (Laser, Static Shock, Mine, Nanite)
        tickPassiveUpgrades()

        // 4. Update Projectiles
        val projectilesCopy = projectiles.toList()
        projectiles.clear()
        for (pro in projectilesCopy) {
            pro.x += pro.dx * 8f
            pro.y += pro.dy * 8f
            pro.lifetime--
            
            var keep = pro.lifetime > 0
            if (keep) {
                // Intersection with boundaries
                if (abs(pro.x) > worldWidth / 2 || abs(pro.y) > worldHeight / 2) {
                    keep = false
                }
            }

            if (keep) {
                if (pro.isEnemy) {
                    // Check hitting player
                    val dist = distance(pro.x, pro.y, playerX, playerY)
                    if (dist < pro.radius + 18f) {
                        damagePlayer(pro.damage)
                        keep = false
                    }
                } else {
                    // Check hitting enemies
                    for (en in enemies.toList()) {
                        val dist = distance(pro.x, pro.y, en.x, en.y)
                        if (dist < pro.radius + en.radius) {
                            damageEnemy(en, pro.damage)
                            pro.currentPierce++
                            if (pro.currentPierce >= pro.pierceCount) {
                                keep = false
                                break
                            }
                        }
                    }
                }
            }

            if (keep) {
                projectiles.add(pro)
            }
        }

        // 5. Update Mines
        val minesCopy = mines.toList()
        mines.clear()
        for (mn in minesCopy) {
            var exploded = false
            for (en in enemies.toList()) {
                val dist = distance(mn.x, mn.y, en.x, en.y)
                if (dist < mn.radius + en.radius) {
                    exploded = true
                    break
                }
            }

            if (exploded) {
                AudioSynth.playExplosion()
                triggerScreenShake(7f)
                spawnExplosionParticles(mn.x, mn.y, 0xFFE74C3C.toInt())
                // Damage area
                for (en in enemies.toList()) {
                    val d = distance(mn.x, mn.y, en.x, en.y)
                    if (d < 180f) {
                        damageEnemy(en, mn.damage)
                    }
                }
            } else {
                mines.add(mn)
            }
        }

        // 6. Spawn Enemy waves randomly (if tutorial is inactive)
        if (!isTutorialActive && enemies.size < 30 + currentLvl * 3 && rand.nextInt(50) == 0) {
            spawnRandomEnemy()
        }

        // 7. Update Enemies
        val enemiesCopy = enemies.toList()
        enemies.clear()
        for (en in enemiesCopy) {
            en.pulse += 0.05f
            
            // AI Movement tracking player position
            val dx = playerX - en.x
            val dy = playerY - en.y
            val dist = sqrt(dx * dx + dy * dy)
            
            if (dist > 0.1f) {
                en.x += (dx / dist) * en.speed
                en.y += (dy / dist) * en.speed
            }

            // Target collision hitting player
            if (dist < en.radius + 20f) {
                damagePlayer(if (en.type == EnemyType.Boss) 2f else 0.5f)
                // Bounce back
                en.x -= (dx / dist) * 15f
                en.y -= (dy / dist) * 15f
            }

            // Boss projectile firing ticks
            if (en.type == EnemyType.Boss || en.type == EnemyType.OmegaBoss) {
                en.bulletCooldown--
                if (en.bulletCooldown <= 0) {
                    // Fire 8 projectiles in a beautiful circular pattern
                    for (i in 0..7) {
                        val angle = (i * Math.PI / 4).toFloat()
                        projectiles.add(Projectile(
                            x = en.x,
                            y = en.y,
                            dx = cos(angle),
                            dy = sin(angle),
                            radius = 12f,
                            damage = 25f,
                            isEnemy = true,
                            color = 0xFFE67E22.toInt()
                        ))
                    }
                    en.bulletCooldown = 150 // reload frames
                }
            }

            enemies.add(en)
        }

        // 8. Update XP Gems / Magnetic drawing
        val gemsCopy = gems.toList()
        gems.clear()
        
        // Dynamic attraction range based on system upgrades
        var attrRange = 140f
        val siphon = runUpgradeList.value.find { it.id == "magnet_siphon" }
        if (siphon != null) {
            attrRange += siphon.currentLevel * 60f
        }
        if (selectedChassisId == "goldfinder") {
            attrRange += 100f // Greed ship extra pull range
        }

        for (gem in gemsCopy) {
            val dist = distance(gem.x, gem.y, playerX, playerY)
            if (dist < attrRange) {
                gem.isAttracted = true
            }

            if (gem.isAttracted) {
                // Magnetic siphoning vectors
                val dx = playerX - gem.x
                val dy = playerY - gem.y
                val length = sqrt(dx * dx + dy * dy)
                if (length > 5f) {
                    gem.x += (dx / length) * 8f
                    gem.y += (dy / length) * 8f
                }
            }

            // Collect gem
            if (dist < 26f) {
                if (gem.isCoin) {
                    gainCoinsAndPoints(gem.coinValue)
                } else {
                    gainXp(gem.xpValue)
                }
                AudioSynth.playClick()
            } else {
                gems.add(gem)
            }
        }

        // 9. Update Trail arrays and particle lists
        val trailsCopy = dashTrails.toList()
        dashTrails.clear()
        for (tr in trailsCopy) {
            tr.alpha -= 0.05f
            if (tr.alpha > 0f) {
                dashTrails.add(tr)
            }
        }

        val particlesCopy = particles.toList()
        particles.clear()
        for (pa in particlesCopy) {
            pa.x += pa.dx
            pa.y += pa.dy
            pa.alpha -= pa.decay
            if (pa.alpha > 0f) {
                particles.add(pa)
            }
        }
    }

    private fun tickPassiveUpgrades() {
        val chassis = ChassisClass.ALL_CLASSES.find { it.id == selectedChassisId } ?: ChassisClass.ALL_CLASSES[0]

        // 1. Double static shocks triggers
        val staticShock = runUpgradeList.value.find { it.id == "static_shock" }
        val teslaShip = selectedChassisId == "tesla"
        if (staticShock != null || teslaShip) {
            if (staticShockTimer <= 0f) {
                val targets = enemies.filter { distance(playerX, playerY, it.x, it.y) < 250f }
                if (targets.isNotEmpty()) {
                    val limit = if (staticShock != null) staticShock.currentLevel * 2 else 2
                    targets.take(limit).forEach { target ->
                        damageEnemy(target, 20f + (staticShock?.currentLevel ?: 0) * 10f)
                        spawnShockBeam(playerX, playerY, target.x, target.y)
                    }
                    staticShockTimer = if (isNoCooldowns) 10f else 60f
                }
            }
        }

        // 2. Laser Cannon auto orbital fire rate controller
        val orbitBlaster = runUpgradeList.value.find { it.id == "laser_cannon" }
        if (orbitBlaster != null) {
            if (staticShockTimer % 20 == 0f) {
                val target = findNearestEnemy()
                if (target != null) {
                    val dx = target.x - playerX
                    val dy = target.y - playerY
                    val len = sqrt(dx * dx + dy * dy)
                    if (len < 400f) {
                        projectiles.add(Projectile(
                            x = playerX,
                            y = playerY,
                            dx = dx / len,
                            dy = dy / len,
                            radius = 8f,
                            damage = 10f * orbitBlaster.currentLevel,
                            isEnemy = false,
                            color = 0xFF9B59B6.toInt()
                        ))
                        AudioSynth.playLaser()
                    }
                }
            }
        }

        // 3. Nanite passive repair health regeneration module
        val naniteRepair = runUpgradeList.value.find { it.id == "nanite_repair" }
        if (naniteRepair != null && (staticShockTimer % 120 == 0f)) {
            playerHp = (playerHp + naniteRepair.currentLevel * 0.5f).coerceAtMost(playerMaxHp)
        }

        // 4. Plasma Shield charging system
        val shieldMod = runUpgradeList.value.find { it.id == "plasma_shield" }
        if (shieldMod != null) {
            playerMaxShield = shieldMod.currentLevel * 30f
            if (staticShockTimer % 80 == 0f) {
                playerShield = (playerShield + 2f).coerceAtMost(playerMaxShield)
            }
        }

        // 5. Demo-Unit Weekly Mine layers
        val isDemolitionist = selectedChassisId == "demolitionist"
        if (isDemolitionist) {
            if (mineLayTimer <= 0f) {
                mines.add(Mine(playerX, playerY, radius = 30f, damage = 75f))
                mineLayTimer = if (isNoCooldowns) 15f else 180f // Every 3 seconds
            }
        }
    }

    // --- GAME EVENT ACTIONS ---
    private fun fireLaserBullets(dx: Float, dy: Float) {
        val chassis = ChassisClass.ALL_CLASSES.find { it.id == selectedChassisId } ?: ChassisClass.ALL_CLASSES[0]
        
        // Multi blasters spread and piercings
        val tripleShell = runUpgradeList.value.find { it.id == "triple_shell" }
        val piercing = runUpgradeList.value.find { it.id == "piercing_rounds" }
        val bulletDmgModule = runUpgradeList.value.find { it.id == "bullet_dmg" }

        val pierceCountMax = (piercing?.currentLevel ?: 0) + 1
        var damageOutput = chassis.baseDamage + (bulletDmgModule?.currentLevel ?: 0) * 5f
        if (isRageActive) damageOutput *= 1.5f

        val bulletColor = if (isRageActive) 0xFFE67E22.toInt() else 0xFF3498DB.toInt()

        // 1. Central firing projectile
        projectiles.add(Projectile(
            x = playerX,
            y = playerY,
            dx = dx,
            dy = dy,
            radius = 10f,
            damage = damageOutput,
            isEnemy = false,
            color = bulletColor,
            pierceCount = pierceCountMax
        ))

        // 2. Triple bullet side angles firing project
        if (tripleShell != null) {
            val angleSpread = 0.2f
            val cosS = cos(angleSpread)
            val sinS = sin(angleSpread)
            
            // Firing bullet left
            projectiles.add(Projectile(
                x = playerX,
                y = playerY,
                dx = dx * cosS - dy * sinS,
                dy = dx * sinS + dy * cosS,
                radius = 10f,
                damage = damageOutput * 0.8f,
                isEnemy = false,
                color = bulletColor,
                pierceCount = pierceCountMax
            ))

            // Firing bullet right
            projectiles.add(Projectile(
                x = playerX,
                y = playerY,
                dx = dx * cosS + dy * sinS,
                dy = -dx * sinS + dy * cosS,
                radius = 10f,
                damage = damageOutput * 0.8f,
                isEnemy = false,
                color = bulletColor,
                pierceCount = pierceCountMax
            ))
        }

        AudioSynth.playLaser()
    }

    private fun damagePlayer(dmg: Float) {
        if (isGodMode || currentScreen != "playing") return

        // Dynamic shield absorptions first
        if (playerShield > 0f) {
            playerShield -= dmg
            if (playerShield < 0f) {
                playerHp += playerShield // subtract negative shield spilled
                playerShield = 0f
            }
        } else {
            playerHp -= dmg
        }

        triggerScreenShake(4f)
        AudioSynth.playHit()

        // Death matrix checkers
        if (playerHp <= 0f) {
            playerHp = 0f
            terminateRun()
        }
    }

    private fun damageEnemy(enemy: Enemy, dmg: Float) {
        val finalDmg = if (selectedChassisId == "reaper" && (playerHp / playerMaxHp) < 0.3f) dmg * 2f else dmg
        enemy.hp -= finalDmg

        // Show standard fading Damage text particles
        if (profileFlow.value.damageNumbersEnabled) {
            particles.add(Particle(
                x = enemy.x + (rand.nextFloat() - 0.5f) * 10f,
                y = enemy.y - 12f,
                dx = (rand.nextFloat() - 0.5f) * 2f,
                dy = -1f - rand.nextFloat() * 1.5f,
                color = if (enemy.type == EnemyType.Boss) 0xFFF1C40F.toInt() else 0xFFFFFFFF.toInt(),
                radius = 12f,
                alpha = 1.0f,
                decay = 0.04f,
                labelText = finalDmg.toInt().toString()
            ))
        }

        // Spawn hit visual dust
        particles.add(Particle(
            x = enemy.x,
            y = enemy.y,
            dx = (rand.nextFloat() - 0.5f) * 4f,
            dy = (rand.nextFloat() - 0.5f) * 4f,
            color = enemy.color,
            radius = 3f,
            alpha = 0.7f,
            decay = 0.08f
        ))

        // Death trigger
        if (enemy.hp <= 0f) {
            enemies.remove(enemy)
            kills++

            // Siphon vital energy for Reaper ship or Overdrive Catalyst
            val catalyst = runUpgradeList.value.find { it.id == "rage_catalyst" }
            if (catalyst != null) {
                playerRage = (playerRage + 3f).coerceAtMost(100f)
                if (playerRage >= 100f && !isRageActive) {
                    isRageActive = true
                    viewModelScope.launch {
                        delay(5000) // 5 seconds overdrive state
                        isRageActive = false
                        playerRage = 0f
                    }
                }
            }

            // High Score points multipliers Black market
            val hasBountyHunter = runUpgradeList.value.any { it.id == "bounty_hunter" }
            val rewardScore = if (hasBountyHunter) 40 else 20
            score += rewardScore

            // Standard XP Gems droplets
            val spawnRateXp = if (selectedChassisId == "goldfinder") 2 else 1
            for (i in 0 until spawnRateXp) {
                gems.add(Gem(
                    x = enemy.x + (rand.nextFloat() - 0.5f) * 10f,
                    y = enemy.y + (rand.nextFloat() - 0.5f) * 10f,
                    xpValue = if (enemy.type == EnemyType.Boss) 150 else 15
                ))
            }

            // Drop Golden coin droplet triggers
            val goldTouchChance = runUpgradeList.value.any { it.id == "gold_touch" }
            val dropCoin = (selectedChassisId == "goldfinder" && rand.nextInt(3) == 0) || (goldTouchChance && rand.nextInt(5) == 0)
            if (dropCoin) {
                gems.add(Gem(
                    x = enemy.x,
                    y = enemy.y,
                    xpValue = 0,
                    isCoin = true,
                    coinValue = if (selectedChassisId == "goldfinder") 8 else 4
                ))
            }

            // Boss defeated rewards check
            if (enemy.type == EnemyType.Boss || enemy.type == EnemyType.OmegaBoss) {
                score += 1000
                // Massive cash droplet box drops
                gems.add(Gem(enemy.x, enemy.y, xpValue = 0, isCoin = true, coinValue = 150))
                AudioSynth.playUpgrade()
            }
        }
    }

    private fun gainXp(amount: Int) {
        currentXp += amount
        if (currentXp >= nextXpNeed) {
            currentXp -= nextXpNeed
            currentLvl++
            nextXpNeed = (nextXpNeed * 1.25f).toInt()

            AudioSynth.playUpgrade()
            triggerScreenShake(6f)

            // Playstyle choice prompt overlay weekly checks
            if (currentLvl == 4 && !playstyleActivated) {
                triggerPlaystyleSelection()
            } else {
                showUpgradeMenuOptions()
            }
        }
    }

    private fun gainCoinsAndPoints(value: Int) {
        viewModelScope.launch {
            repository.addCoins(value)
        }
    }

    private fun terminateRun() {
        viewModelScope.launch {
            // Save local stats persistency in SQLite DB
            repository.saveScoreAndKills(score, kills)
            currentScreen = "gameover"
            AudioSynth.playExplosion()
        }
    }

    // --- ENEMY INTRINSIC GENERATORS ---
    private fun spawnRandomEnemy() {
        // Build position randomly on perimeter outside camera bounds
        val angle = rand.nextFloat() * 2.0 * Math.PI
        val spawnRadius = 400f + rand.nextFloat() * 200f
        val spawnX = playerX + cos(angle).toFloat() * spawnRadius
        val spawnY = playerY + sin(angle).toFloat() * spawnRadius

        // Wave metrics ratios based on current Level trigger
        val enemyLvlSelector = rand.nextInt(100)
        val enemy: Enemy

        if (currentLvl >= 10 && rand.nextInt(180) == 0) {
            // Spawn Boss!
            spawnBoss()
            return
        }

        if (enemyLvlSelector < 60 - currentLvl) {
            // Standard Enemy grunts
            enemy = Enemy(
                id = rand.nextLong(),
                x = spawnX,
                y = spawnY,
                hp = 25f + currentLvl * 4f,
                maxHp = 25f + currentLvl * 4f,
                speed = 2.0f + rand.nextFloat() * 0.5f,
                radius = 16f,
                type = EnemyType.Standard,
                color = 0xFFE74C3C.toInt()
            )
        } else if (enemyLvlSelector < 90 - currentLvl) {
            // Fast Scouts
            enemy = Enemy(
                id = rand.nextLong(),
                x = spawnX,
                y = spawnY,
                hp = 15f + currentLvl * 2f,
                maxHp = 15f + currentLvl * 2f,
                speed = 3.6f + rand.nextFloat() * 0.8f,
                radius = 12f,
                type = EnemyType.Fast,
                color = 0xFFF1C40F.toInt()
            )
        } else {
            // Tanks Hostiles
            enemy = Enemy(
                id = rand.nextLong(),
                x = spawnX,
                y = spawnY,
                hp = 60f + currentLvl * 10f,
                maxHp = 60f + currentLvl * 10f,
                speed = 1.2f,
                radius = 24f,
                type = EnemyType.Tank,
                color = 0xFF2ECC71.toInt()
            )
        }

        enemies.add(enemy)
    }

    private fun spawnBoss() {
        val angle = rand.nextFloat() * 2.0 * Math.PI
        val spawnRadius = 500f
        val spawnX = playerX + cos(angle).toFloat() * spawnRadius
        val spawnY = playerY + sin(angle).toFloat() * spawnRadius

        enemies.add(Enemy(
            id = rand.nextLong(),
            x = spawnX,
            y = spawnY,
            hp = 300f + currentLvl * 40f,
            maxHp = 300f + currentLvl * 40f,
            speed = 1.6f,
            radius = 36f,
            type = EnemyType.Boss,
            color = 0xFF9B59B6.toInt()
        ))
        AudioSynth.playUpgrade()
        triggerScreenShake(8f)
    }

    // --- HELPER GEOMETRICAL CALCULATORS ---
    private fun distance(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x2 - x1
        val dy = y2 - y1
        return sqrt(dx * dx + dy * dy)
    }

    private fun findNearestEnemy(): Enemy? {
        var closest: Enemy? = null
        var recordDist = Float.MAX_VALUE
        for (e in enemies) {
            val d = distance(playerX, playerY, e.x, e.y)
            if (d < recordDist) {
                recordDist = d
                closest = e
            }
        }
        return closest
    }

    fun triggerScreenShake(intensity: Float) {
        if (profileFlow.value.screenShakeEnabled) {
            cameraShakeIntensity = intensity.coerceAtLeast(cameraShakeIntensity)
        }
    }

    // Weapons speed & rates values
    private fun getFireRateTime(): Float {
        val inductor = runUpgradeList.value.find { it.id == "fire_rate" }
        var baseRate = 25f // frames
        if (selectedChassisId == "interceptor") baseRate = 18f
        if (isRageActive) baseRate *= 0.5f

        val reduction = (inductor?.currentLevel ?: 0) * 2.5f
        return (baseRate - reduction).coerceAtLeast(8f)
    }

    private fun getReloadTime(): Float {
        var baseReload = 90f // 1.5 seconds
        if (selectedChassisId == "interceptor") baseReload = 50f
        return baseReload
    }

    // Particle Burst generators
    private fun spawnExplosionParticles(cx: Float, cy: Float, colorInt: Int) {
        for (i in 0..15) {
            val angle = rand.nextDouble() * 2.0 * Math.PI
            val speedPower = 3f + rand.nextFloat() * 4f
            particles.add(Particle(
                x = cx,
                y = cy,
                dx = (cos(angle) * speedPower).toFloat(),
                dy = (sin(angle) * speedPower).toFloat(),
                color = colorInt,
                radius = 3f + rand.nextFloat() * 4f,
                alpha = 1.0f,
                decay = 0.03f
            ))
        }
    }

    private fun spawnGlowRing(cx: Float, cy: Float, rMax: Float, colorInt: Int) {
        for (i in 0..12) {
            val angle = (i * Math.PI / 6).toFloat()
            particles.add(Particle(
                x = cx + cos(angle) * 15f,
                y = cy + sin(angle) * 15f,
                dx = cos(angle) * 3f,
                dy = sin(angle) * 3f,
                color = colorInt,
                radius = 5f,
                alpha = 0.8f,
                decay = 0.04f
            ))
        }
    }

    private fun spawnShockBeam(x1: Float, y1: Float, x2: Float, y2: Float) {
        // Draw lightning beam particles
        val segments = 5
        val dx = (x2 - x1) / segments
        val dy = (y2 - y1) / segments
        for (i in 0..segments) {
            val sx = x1 + dx * i + (rand.nextFloat() - 0.5f) * 12f
            val sy = y1 + dy * i + (rand.nextFloat() - 0.5f) * 12f
            particles.add(Particle(
                x = sx,
                y = sy,
                dx = 0f,
                dy = 0f,
                color = 0xFF3498DB.toInt(),
                radius = 3f,
                alpha = 1.0f,
                decay = 0.1f
            ))
        }
        AudioSynth.playHit()
    }

    // Helper coordinate generators for CRT Canvas layouts
    fun playerGridX(): Float = playerX
    fun playerGridY(): Float = playerY
}
