package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import com.example.data.GameProfile
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioSynth
import com.example.game.*
import kotlin.math.*

// Retro Orbitron styling values
val OrbitronFontFamily = FontFamily.SansSerif // Standard clean fallback SansSerif matches the aesthetic
val NeonBlue = Color(0xFF3498DB)
val NeonGold = Color(0xFFF1C40F)
val NeonRed = Color(0xFFE74C3C)
val DeepDarkBlack = Color(0xFF020204)
val TechCardBg = Color(0xFF0F0F19)
val ScanlineGray = Color(0x15FFFFFF)

@Composable
fun MainGameScreen(viewModel: GameViewModel) {
    val profile by viewModel.profileFlow.collectAsState()

    // Central CRT effect overlay
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepDarkBlack)
            .drawWithScanlines(profile.crtOpacity)
    ) {
        when (viewModel.currentScreen) {
            "tab-main", "tab-market", "tab-logs" -> StartScreenLayout(viewModel, profile)
            "playing", "upgrading", "playstyle", "gameover" -> ActiveGameLayout(viewModel, profile)
        }
    }
}

// Custom Modifier to draw scanlines matching retrospective CRT CSS effects
fun Modifier.drawWithScanlines(opacity: Float): Modifier = this.drawBehind {
    val size = this.size
    val scanlineHeight = 4.dp.toPx()
    val lines = (size.height / scanlineHeight).toInt()
    
    // Low transparency scan lines overlay
    for (i in 0 until lines step 2) {
        drawRect(
            color = Color.Black.copy(alpha = opacity),
            topLeft = Offset(0f, i * scanlineHeight),
            size = Size(size.width, scanlineHeight)
        )
    }
}

// --- START NAVIGATION SUB-TABS LAYOUTS ---
@Composable
fun StartScreenLayout(viewModel: GameViewModel, profile: GameProfile) {
    Row(modifier = Modifier.fillMaxSize()) {
        // Left Side Navigation drawer
        SidebarNavigation(viewModel, profile)

        // Right side Tab Page displays
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .weight(1f)
                .background(Color(0xFF030306))
                .padding(24.dp)
        ) {
            when (viewModel.currentScreen) {
                "tab-main" -> TabMainView(viewModel, profile)
                "tab-market" -> TabMarketView(viewModel, profile)
                "tab-logs" -> TabLogsView(viewModel)
            }
        }
    }
}

@Composable
fun SidebarNavigation(viewModel: GameViewModel, profile: GameProfile) {
    val sidebarWidth = if (viewModel.sidebarOpen) 220.dp else 70.dp

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(sidebarWidth)
            .background(Color(0xFF08080C))
            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(0.dp))
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Sidebar header logo block
        if (viewModel.sidebarOpen) {
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "SURVIVOR-S",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic,
                letterSpacing = (-1).sp
            )
            Text(
                text = "EXPLOSION v14.2",
                color = Color.Gray,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(top = 2.dp)
            )
            Spacer(modifier = Modifier.height(32.dp))
        } else {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "S-S",
                color = NeonBlue,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic
            )
            Spacer(modifier = Modifier.height(32.dp))
        }

        // Navigation tab selections
        SidebarTabButton(
            label = "MAIN MODULE",
            icon = "🛰️",
            isActive = viewModel.currentScreen == "tab-main",
            expanded = viewModel.sidebarOpen
        ) {
            viewModel.currentScreen = "tab-main"
            AudioSynth.playClick()
        }

        Spacer(modifier = Modifier.height(12.dp))

        SidebarTabButton(
            label = "BLACK MARKET",
            icon = "💰",
            isActive = viewModel.currentScreen == "tab-market",
            expanded = viewModel.sidebarOpen
        ) {
            viewModel.currentScreen = "tab-market"
            AudioSynth.playClick()
        }

        Spacer(modifier = Modifier.height(12.dp))

        SidebarTabButton(
            label = "UPDATE LOGS",
            icon = "📜",
            isActive = viewModel.currentScreen == "tab-logs",
            expanded = viewModel.sidebarOpen
        ) {
            viewModel.currentScreen = "tab-logs"
            AudioSynth.playClick()
        }

        Spacer(modifier = Modifier.weight(1f))

        // Persistent custom coin/credit status capsule
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0x1F00FF00))
                .border(1.dp, Color(0x3300FF00), RoundedCornerShape(6.dp))
                .padding(vertical = 10.dp, horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            if (viewModel.sidebarOpen) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("COSMIC BALANCE", color = Color(0xFF00FF00), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    Text("${profile.coins} c", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Black)
                }
            } else {
                Text("💰", color = Color(0xFF00FF00), fontSize = 16.sp)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Compact Sidebar Collapse button node
        IconButton(
            onClick = {
                viewModel.sidebarOpen = !viewModel.sidebarOpen
                AudioSynth.playClick()
            },
            modifier = Modifier
                .size(36.dp)
                .background(Color(0x1AFFFFFF), CircleShape)
        ) {
            Text(
                text = if (viewModel.sidebarOpen) "←" else "→",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun SidebarTabButton(
    label: String,
    icon: String,
    isActive: Boolean,
    expanded: Boolean,
    onClick: () -> Unit
) {
    val bgAlpha = if (isActive) 0.15f else 0.0f
    val borderAlpha = if (isActive) 0.3f else 0.0f
    val textColor = if (isActive) Color.White else Color.Gray

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White.copy(alpha = bgAlpha))
            .border(1.dp, Color.White.copy(alpha = borderAlpha), RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(12.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start
        ) {
            Text(icon, fontSize = 18.sp)
            if (expanded) {
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = label,
                    color = textColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
        }
    }
}

@Composable
fun TabMainView(viewModel: GameViewModel, profile: GameProfile) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "SURVIVOR-S",
            color = Color.White,
            fontSize = 42.sp,
            fontWeight = FontWeight.Black,
            fontStyle = FontStyle.Italic,
            letterSpacing = (-1).sp
        )
        Text(
            text = "DEEP SPACE CYCLES // EXPLOSION REFINEMENTS",
            color = NeonBlue,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Left block selectors
            Column(
                modifier = Modifier
                    .weight(1.3f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF0C0C14))
                    .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(8.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = "SELECT COMBAT CHASSIS CORE",
                    color = NeonBlue,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(ChassisClass.ALL_CLASSES) { chassis ->
                        val isUnlocked = profile.isChassisUnlocked(chassis.id)
                        val isSelected = viewModel.selectedChassisId == chassis.id

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (isSelected) Color(0x333498DB)
                                    else if (isUnlocked) Color(0xFF141420)
                                    else Color(0xFF0F0F19).copy(alpha = 0.5f)
                                )
                                .border(
                                    1.dp,
                                    if (isSelected) NeonBlue
                                    else Color(0x22FFFFFF),
                                    RoundedCornerShape(6.dp)
                                )
                                .clickable {
                                    if (isUnlocked) {
                                        viewModel.selectChassis(chassis.id)
                                    } else {
                                        // Auto trigger unlock if user has coins
                                        viewModel.unlockChassisClass(chassis.id, chassis.cost)
                                    }
                                }
                                .padding(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(chassis.icon, fontSize = 24.sp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        chassis.name,
                                        color = if (isSelected) NeonGold else Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                    Text(
                                        chassis.desc,
                                        color = Color.LightGray,
                                        fontSize = 9.sp,
                                        lineHeight = 11.sp
                                    )
                                    Text(
                                        "Ability: ${chassis.specialDesc}",
                                        color = NeonBlue,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                                if (!isUnlocked) {
                                    Box(
                                        modifier = Modifier
                                            .background(Color(0xFFF1C40F), RoundedCornerShape(4.dp))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            "${chassis.cost} c",
                                            color = Color.Black,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Right launch detail controls
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF0C0C14))
                        .border(1.dp, Color(0x1AFFFFFF), RoundedCornerShape(8.dp))
                        .padding(16.dp)
                ) {
                    Column {
                        Text(
                            "SYSTEM MATRIX STATS",
                            color = NeonGold,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        StatsRow("HIGH SCORE", profile.highScore.toString())
                        StatsRow("TOTAL KILLS", profile.lifetimeKills.toString())
                        StatsRow("MISSIONS LAUNCHED", profile.runCount.toString())
                    }
                }

                // Interactive Launch Mission controller button
                Button(
                    onClick = { viewModel.launchMission() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    shape = RoundedCornerShape(0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp)
                        .border(1.dp, NeonBlue, RoundedCornerShape(0.dp)),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(
                        text = "LAUNCH MISSION",
                        color = Color.Black,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 3.sp
                    )
                }
            }
        }
    }
}

@Composable
fun StatsRow(label: String, valStr: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Color.Gray, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Text(valStr, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
fun TabMarketView(viewModel: GameViewModel, profile: GameProfile) {
    val itemsPool = listOf(
        UpgradeItem("gold_touch", "GOLDEN TOUCH", "Slayed threats have a 25% chance of dropping rare high score cosmic coins.", "Greed", "Rare", cost = 500),
        UpgradeItem("midas_pressure", "MIDAS PRESSURE", "Fusing damage ratios to earn +1% blast power per 100 pocket coins.", "Greed", "Rare", cost = 500),
        UpgradeItem("loaded_dice", "LOADED DICE", "Tuning data receivers to get cleaner +15% Rare in-mission card selections.", "Gambler", "Rare", cost = 400),
        UpgradeItem("glass_cannon_shop", "GLASS CANNON", "Overclock plasma shells by 50% damage but restrict matrix integrity structures by half.", "Gambler", "Rare", cost = 300),
        UpgradeItem("phase_shift_shop", "PHASE SHIFT", "Booster node triggers: Kinetic dashing triggers instantaneous 20s shield energy.", "Ghost", "Rare", cost = 600),
        UpgradeItem("static_trail_shop", "STATIC TRAIL", "Releases high electric field particles dynamically along standard cruising traces.", "Ghost", "Rare", cost = 400),
        UpgradeItem("bounty_hunter", "BOUNTY HUNTER", "Recovers black box data values: Earn double score points on kills during missions.", "Utility", "Rare", cost = 600)
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "BLACK MARKET SYSTEM INJECTORS",
            color = NeonGold,
            fontSize = 16.sp,
            fontWeight = FontWeight.Black,
            fontStyle = FontStyle.Italic,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Text(
            text = "ACQUIRE PRE-RUN CORE MUTATIONS SECURED VIA EARNED COINS",
            color = Color.Gray,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(itemsPool) { item ->
                val isPurchased = profile.isMarketUpgradePurchased(item.id)

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(TechCardBg)
                        .border(
                            1.dp,
                            if (isPurchased) Color(0xFF00FF00).copy(alpha = 0.3f)
                            else Color(0x33FFFFFF),
                            RoundedCornerShape(8.dp)
                        )
                        .padding(14.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            item.type.uppercase(),
                            color = NeonGold,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            item.name,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            item.desc,
                            color = Color.LightGray,
                            fontSize = 9.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.height(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        if (isPurchased) {
                            Text(
                                "INTEGRATED",
                                color = Color(0xFF00FF00),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black
                            )
                        } else {
                            Button(
                                onClick = { viewModel.purchaseBlackMarketItem(item.id, item.cost) },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonGold),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "BUY: ${item.cost} c",
                                    color = Color.Black,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TabLogsView(viewModel: GameViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clickable {
                // Secret Developer trigger to unlock cheat menu
                viewModel.showModMenuButton = true
                AudioSynth.playUpgrade()
            }
    ) {
        Text(
            text = "SYSTEM UPDATE HISTORY LOGS",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Black,
            fontStyle = FontStyle.Italic,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item {
                LogNode(
                    version = "v14.2 // COMPOSE MOBILE RE-RELEASE",
                    title = "Modern Porting Integration Successful",
                    changes = listOf(
                        "Reconstructed HTML structure to Jetpack Compose single-canvas framework",
                        "Added responsive virtual analog joysticks for seamless handheld navigation",
                        "Programmed pure digital audio frequency code synthesis",
                        "Migrated pre-run black market and persistent profile saving to Room SQLite DB"
                    )
                )
            }
            item {
                LogNode(
                    version = "v14.0 // GOLD EDITION",
                    title = "Gameplay Evolution",
                    changes = listOf(
                        "Balanced standard space entity flight speeds and weapon cyclic rates",
                        "Integrated 8 fully customisable hull classifications",
                        "Introduced random playstyle selection prompts ("+ "Path picker" + ")"
                    )
                )
            }
        }
    }
}

@Composable
fun LogNode(version: String, title: String, changes: List<String>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0x333498DB), RoundedCornerShape(6.dp))
            .background(Color(0xFF09090E))
            .padding(14.dp)
    ) {
        Text(version, color = NeonBlue, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Text(title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(vertical = 4.dp))
        changes.forEach { change ->
            Text("• $change", color = Color.LightGray, fontSize = 9.sp, modifier = Modifier.padding(vertical = 2.dp))
        }
    }
}

// --- ACTIVE RUN GAME SURFACE LAYOUTS ---
@Composable
fun ActiveGameLayout(viewModel: GameViewModel, profile: GameProfile) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Starfield background canvas drawing panel
        GameCanvasRenderer(viewModel)

        // Standard HUD stats
        Box(modifier = Modifier.fillMaxSize()) {
            LeftHUDPanel(viewModel)
            RightHUDPanel(viewModel)
        }

        // Joystick overlay triggers
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.BottomStart
        ) {
            VirtualJoystick(onJoystickChanged = { dx, dy ->
                viewModel.updateInputs(dx, dy)
            })
        }

        // Active Dash controls triggers
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.BottomEnd
        ) {
            IconButton(
                onClick = { viewModel.triggerDash() },
                modifier = Modifier
                    .size(76.dp)
                    .background(Color(0x333498DB), CircleShape)
                    .border(2.dp, NeonBlue, CircleShape)
            ) {
                Text("DASH", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Black)
            }
        }

        // Floating dialogue narrations
        if (viewModel.isDialogueVisible) {
            DialogueBox(viewModel)
        }

        // Overlay dialog boxes
        AnimatedVisibility(
            visible = viewModel.currentScreen == "upgrading",
            enter = fadeIn(animationSpec = tween(300)) + scaleIn(),
            exit = fadeOut(animationSpec = tween(300)) + scaleOut()
        ) {
            UpgradeSelectionModal(viewModel)
        }

        AnimatedVisibility(
            visible = viewModel.currentScreen == "playstyle",
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut()
        ) {
            PlaystylePathModal(viewModel)
        }

        AnimatedVisibility(
            visible = viewModel.currentScreen == "gameover",
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            GameOverModal(viewModel)
        }

        if (viewModel.showSettingsMenu) {
            SettingsModal(viewModel, profile)
        }
    }
}

@Composable
fun LeftHUDPanel(viewModel: GameViewModel) {
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .wrapContentWidth()
            .padding(16.dp),
        contentAlignment = Alignment.TopStart
    ) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(TechCardBg.copy(alpha = 0.85f))
                .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(8.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Metrics line
            Column {
                Text("SCORE", color = Color.LightGray, fontSize = 8.sp)
                Text(
                    viewModel.score.toString().padStart(6, '0'),
                    color = NeonGold,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black
                )
            }

            // Stat Badges Row
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HudBadge("AMMO", "${viewModel.ammoCount} / ${viewModel.maxAmmoCount}", NeonBlue)
                HudBadge("KILLS", viewModel.kills.toString(), NeonRed)
            }

            // Status Progress Bars
            Text("INTEGRITY", color = Color.LightGray, fontSize = 8.sp)
            CompactProgressBar(value = viewModel.playerHp, maxVal = viewModel.playerMaxHp, color = NeonRed)

            if (viewModel.playerMaxShield > 0) {
                Text("MATRIX SHIELDS", color = Color.LightGray, fontSize = 8.sp)
                CompactProgressBar(value = viewModel.playerShield, maxVal = viewModel.playerMaxShield, color = NeonBlue)
            }

            if (viewModel.playerRage > 0 || viewModel.isRageActive) {
                Text("OVERCHARGE RAGE", color = Color.LightGray, fontSize = 8.sp)
                CompactProgressBar(
                    value = viewModel.playerRage,
                    maxVal = 100f,
                    color = if (viewModel.isRageActive) NeonGold else Color(0xFFE67E22)
                )
            }

            Text("SECTOR MATRICES - LVL ${viewModel.currentLvl}", color = Color.LightGray, fontSize = 8.sp)
            CompactProgressBar(value = viewModel.currentXp.toFloat(), maxVal = viewModel.nextXpNeed.toFloat(), color = Color(0xFF2ECC71))

            // Class Icon Indicator Badge
            if (viewModel.selectedChassisId != "none") {
                val cls = ChassisClass.ALL_CLASSES.find { it.id == viewModel.selectedChassisId }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(Color(0xFFE91E63).copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                        .border(1.dp, Color(0xFFE91E63).copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(viewModel.playstylePathIcon, fontSize = 10.sp)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        "${cls?.name ?: "SOLDIER"} // ${viewModel.playstylePathName}",
                        color = Color(0xFFE91E63),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun HudBadge(lbl: String, valStr: String, c: Color) {
    Row(
        modifier = Modifier
            .background(Color(0x1F9E9E9E), RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(lbl, color = c, fontSize = 8.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.width(6.dp))
        Text(valStr, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
fun CompactProgressBar(value: Float, maxVal: Float, color: Color) {
    val progress = if (maxVal > 0f) (value / maxVal).coerceIn(0f, 1f) else 0f
    Box(
        modifier = Modifier
            .width(130.dp)
            .height(5.dp)
            .background(Color(0x33FFFFFF), RoundedCornerShape(3.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress)
                .background(color, RoundedCornerShape(3.dp))
        )
    }
}

@Composable
fun RightHUDPanel(viewModel: GameViewModel) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        contentAlignment = Alignment.TopEnd
    ) {
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = {
                    viewModel.showSettingsMenu = true
                    AudioSynth.playClick()
                },
                modifier = Modifier
                    .size(42.dp)
                    .background(Color(0x1AFFFFFF), RoundedCornerShape(6.dp))
            ) {
                Text("⚙️", color = Color.White)
            }

            if (viewModel.showModMenuButton) {
                IconButton(
                    onClick = {
                        viewModel.currentScreen = "modmenu"
                        AudioSynth.playClick()
                    },
                    modifier = Modifier
                        .size(42.dp)
                        .background(Color(0x1AE74C3C), RoundedCornerShape(6.dp))
                        .border(1.dp, NeonRed, RoundedCornerShape(6.dp))
                ) {
                    Text("💀", color = NeonRed)
                }
            }
        }
    }
}

// Custom responsive Virtual Analog Joystick Composable
@Composable
fun VirtualJoystick(onJoystickChanged: (Float, Float) -> Unit) {
    val maxRadiusPx = with(LocalDensity.current) { 45.dp.toPx() }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = Modifier
            .size(100.dp)
            .background(Color(0x1AFFFFFF), CircleShape)
            .border(2.dp, Color(0x33FFFFFF), CircleShape)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        dragOffset = Offset.Zero
                        onJoystickChanged(0f, 0f)
                    },
                    onDragCancel = {
                        dragOffset = Offset.Zero
                        onJoystickChanged(0f, 0f)
                    }
                ) { change, dragAmount ->
                    change.consume()
                    val nextOffset = dragOffset + dragAmount
                    val dist = nextOffset.getDistance()
                    dragOffset = if (dist > maxRadiusPx) {
                        nextOffset * (maxRadiusPx / dist)
                    } else {
                        nextOffset
                    }
                    onJoystickChanged(dragOffset.x / maxRadiusPx, dragOffset.y / maxRadiusPx)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // Interactive Knob circle
        Box(
            modifier = Modifier
                .offset { IntOffset(dragOffset.x.toInt(), dragOffset.y.toInt()) }
                .size(44.dp)
                .background(Color(0x663498DB), CircleShape)
                .border(2.dp, NeonBlue, CircleShape)
        )
    }
}

// --- INTERACTIVE DIALOGUE NARRATOR OVERLAY ---
@Composable
fun DialogueBox(viewModel: GameViewModel) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 72.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .wrapContentHeight()
                .background(Color.Black.copy(alpha = 0.95f))
                .border(2.dp, NeonGold, RoundedCornerShape(6.dp))
                .padding(14.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    viewModel.dialogueSpeaker,
                    color = NeonGold,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    viewModel.dialogueTextList.getOrNull(viewModel.dialogueTextIndex) ?: "...",
                    color = Color.White,
                    fontSize = 11.sp,
                    lineHeight = 14.sp
                )
            }

            Button(
                onClick = { viewModel.nextDialogueStep() },
                colors = ButtonDefaults.buttonColors(containerColor = NeonGold),
                shape = RoundedCornerShape(4.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.height(28.dp)
            ) {
                Text("NEXT", color = Color.Black, fontSize = 8.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// --- STARFIELD GAME PHYSICS DRAWING ENGINE ---
@Composable
fun GameCanvasRenderer(viewModel: GameViewModel) {
    // Dynamic Ship animation rotations
    var rotationAngle by remember { mutableStateOf(0f) }

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF010103))
    ) {
        val width = size.width
        val height = size.height

        val camX = viewModel.cameraX
        val camY = viewModel.cameraY

        // Camera Screen Shake offsets
        val shake = viewModel.cameraShakeIntensity
        val shakeX = if (shake > 0) (Math.random() * shake * 2 - shake).toFloat() else 0f
        val shakeY = if (shake > 0) (Math.random() * shake * 2 - shake).toFloat() else 0f

        // Draw parallax Starfield backdrop
        for (star in viewModel.starList) {
            // Apply parallax scroll coefficients
            val sx = (star.x - camX * 0.3f + width / 2 + shakeX) % width
            val sy = (star.y - camY * 0.3f + height / 2 + shakeY) % height
            
            // Re-normalize dimensions
            val finalSx = if (sx < 0) sx + width else sx
            val finalSy = if (sy < 0) sy + height else sy

            drawCircle(Color.White.copy(alpha = 0.4f), 1.5f, Offset(finalSx, finalSy))
        }

        // Draw boundaries space grid limits
        val gridMinX = -viewModel.worldWidth / 2 - camX + width / 2 + shakeX
        val gridMaxX = viewModel.worldWidth / 2 - camX + width / 2 + shakeX
        val gridMinY = -viewModel.worldHeight / 2 - camY + height / 2 + shakeY
        val gridMaxY = viewModel.worldHeight / 2 - camY + height / 2 + shakeY

        // Render Red Warning Boundary Box lines
        drawRect(
            color = Color.Red.copy(alpha = 0.15f),
            topLeft = Offset(gridMinX, gridMinY),
            size = Size(gridMaxX - gridMinX, gridMaxY - gridMinY),
            style = Stroke(width = 4.dp.toPx())
        )

        // Draw interactive floating items (Gems, Coins)
        for (gem in viewModel.gems) {
            val gx = gem.x - camX + width / 2 + shakeX
            val gy = gem.y - camY + height / 2 + shakeY
            
            val scalePulse = 1f + sin(System.currentTimeMillis() * 0.01).toFloat() * 0.15f
            val drawColor = if (gem.isCoin) NeonGold else Color(0xFF2ECC71)
            drawCircle(drawColor, 6f * scalePulse, Offset(gx, gy))
            drawCircle(Color.White.copy(alpha = 0.6f), 2f, Offset(gx, gy))
        }

        // Draw player mines
        for (m in viewModel.mines) {
            val mx = m.x - camX + width / 2 + shakeX
            val my = m.y - camY + height / 2 + shakeY
            
            // Pulsing blue visual indicator
            val c = Color(0xFF3498DB).copy(alpha = 0.4f + sin(System.currentTimeMillis() * 0.02).toFloat() * 0.2f)
            drawCircle(c, m.radius, Offset(mx, my))
            drawCircle(NeonBlue, 8f, Offset(mx, my), style = Stroke(width = 2.dp.toPx()))
        }

        // Draw Dash Trails
        for (tr in viewModel.dashTrails) {
            val tx = tr.x - camX + width / 2 + shakeX
            val ty = tr.y - camY + height / 2 + shakeY
            drawCircle(Color.White.copy(alpha = tr.alpha), tr.radius, Offset(tx, ty))
        }

        // Draw Projectiles
        for (pro in viewModel.projectiles) {
            val px = pro.x - camX + width / 2 + shakeX
            val py = pro.y - camY + height / 2 + shakeY
            drawCircle(Color(pro.color), pro.radius, Offset(px, py))
            drawCircle(Color.White, pro.radius * 0.4f, Offset(px, py))
        }

        // Draw Enemies
        for (en in viewModel.enemies) {
            val ex = en.x - camX + width / 2 + shakeX
            val ey = en.y - camY + height / 2 + shakeY
            en.pulse += 0.03f
            val pulseR = en.radius + sin(en.pulse) * 2f

            drawCircle(Color(en.color).copy(alpha = 0.3f), pulseR + 4f, Offset(ex, ey))
            drawCircle(Color(en.color), pulseR, Offset(ex, ey))
            
            // Draw secondary details for target indicator
            if (en.type == EnemyType.Boss || en.type == EnemyType.OmegaBoss) {
                drawCircle(NeonGold, pulseR * 0.5f, Offset(ex, ey), style = Stroke(2.dp.toPx()))
            }
        }

        // Draw interactive Mentor sphere npc
        if (viewModel.mentorActive) {
            val mx = viewModel.mentorX - camX + width / 2 + shakeX
            val my = viewModel.mentorY - camY + height / 2 + shakeY
            viewModel.mentorPulse += 0.06f
            val sizeP = 20f + sin(viewModel.mentorPulse) * 3f

            drawCircle(Color.Gray.copy(alpha = 0.2f), sizeP + 10f, Offset(mx, my))
            drawCircle(Color.DarkGray, sizeP, Offset(mx, my))
            drawCircle(Color.Gray, sizeP * 0.6f, Offset(mx, my))
        }

        // Draw Exploding and floating numbers Particles
        for (p in viewModel.particles) {
            val px = p.x - camX + width / 2 + shakeX
            val py = p.y - camY + height / 2 + shakeY
            
            if (p.labelText != null) {
                // Render fading damage integers
                val paint = Paint().asFrameworkPaint().apply {
                    color = p.color
                    textSize = 42f
                    isAntiAlias = true
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                    alpha = (p.alpha * 255).toInt().coerceIn(0, 255)
                }
                drawContext.canvas.nativeCanvas.drawText(p.labelText, px, py, paint)
            } else {
                drawCircle(Color(p.color).copy(alpha = p.alpha), p.radius, Offset(px, py))
            }
        }

        // Draw Player Spaceship Vector
        val pXScreen = width / 2 + shakeX
        val pYScreen = height / 2 + shakeY

        drawCircle(NeonBlue.copy(alpha = 0.15f), 45f, Offset(pXScreen, pYScreen))

        val path = Path().apply {
            moveTo(pXScreen, pYScreen - 22f)
            lineTo(pXScreen - 16f, pYScreen + 16f)
            lineTo(pXScreen, pYScreen + 8f)
            lineTo(pXScreen + 16f, pYScreen + 16f)
            close()
        }
        drawPath(path, NeonBlue)
        drawPath(path, Color.White, style = Stroke(width = 1.dp.toPx()))
    }
}

// --- OVERLAYS MODAL DIALOGS ---
@Composable
fun UpgradeSelectionModal(viewModel: GameViewModel) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.95f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "SYSTEM UPGRADE MATRIX ACTIVE",
                color = NeonGold,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "SELECT CONCURRENT MODIFICATION FRAME",
                color = Color.Gray,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(28.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                viewModel.currentUpgradeChoices.value.forEach { choice ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(TechCardBg)
                            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(8.dp))
                            .clickable { viewModel.chooseUpgrade(choice) }
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxHeight(0.5f)
                        ) {
                            Text(
                                choice.type.uppercase(),
                                color = NeonGold,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                choice.name,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                choice.desc,
                                color = Color.LightGray,
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Box(
                                modifier = Modifier
                                    .background(NeonBlue, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    "LEVEL ${choice.currentLevel}",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PlaystylePathModal(viewModel: GameViewModel) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.95f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "CHOOSE YOUR COMBAT CORE PATH",
                color = Color(0xFFE91E63),
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic
            )
            Text(
                "THIS MUTATION IS PERMANENT FOR THE CONCURRENT MISSION",
                color = Color.Gray,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 4.dp)
            )
            Spacer(modifier = Modifier.height(24.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                PlaystyleCard(
                    title = "ORGANIC MANIFOLD",
                    desc = "Standard blaster damage ratio is boosted by 30%. Absorb health points regen naturally.",
                    icon = "⚡",
                    color = Color(0xFFE91E63),
                    onClick = { viewModel.choosePlaystylePath("ORGANIC", "⚡") }
                )

                PlaystyleCard(
                    title = "CYBERNETIC COIL",
                    desc = "Rapidly recharge shields and cycle ammunition at a high rate. Double magnetic ranges.",
                    icon = "🌀",
                    color = NeonBlue,
                    onClick = { viewModel.choosePlaystylePath("CYBERNETIC", "🌀") }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            TextButton(onClick = { viewModel.skipPlaystylePicker() }) {
                Text("SKIP PATH SELECTOR", color = Color.Gray, fontSize = 11.sp)
            }
        }
    }
}

@Composable
fun PlaystyleCard(title: String, desc: String, icon: String, color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(width = 240.dp, height = 200.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(TechCardBg)
            .border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(icon, fontSize = 32.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Text(title, color = color, fontSize = 14.sp, fontWeight = FontWeight.Black)
            Spacer(modifier = Modifier.height(6.dp))
            Text(desc, color = Color.LightGray, fontSize = 10.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun SettingsModal(viewModel: GameViewModel, profile: GameProfile) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(360.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(TechCardBg)
                .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(8.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "SYSTEM SETTINGS",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Volume Slide node
            Text("VOLUME AMPLIFICATION", color = Color.Gray, fontSize = 9.sp, modifier = Modifier.align(Alignment.Start))
            Slider(
                value = profile.volume,
                onValueChange = {
                    viewModel.changeSettings(
                        volume = it,
                        crtOpacity = profile.crtOpacity,
                        particlesEnabled = profile.particlesEnabled,
                        damageNumbersEnabled = profile.damageNumbersEnabled,
                        screenShakeEnabled = profile.screenShakeEnabled
                    )
                },
                colors = SliderDefaults.colors(thumbColor = NeonBlue, activeTrackColor = NeonBlue)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // CRT opacity controls
            Text("CRT DISPLAY SCALING", color = Color.Gray, fontSize = 9.sp, modifier = Modifier.align(Alignment.Start))
            Slider(
                value = profile.crtOpacity,
                onValueChange = {
                    viewModel.changeSettings(
                        volume = profile.volume,
                        crtOpacity = it,
                        particlesEnabled = profile.particlesEnabled,
                        damageNumbersEnabled = profile.damageNumbersEnabled,
                        screenShakeEnabled = profile.screenShakeEnabled
                    )
                },
                valueRange = 0f..0.25f,
                colors = SliderDefaults.colors(thumbColor = NeonBlue, activeTrackColor = NeonBlue)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Switches configurations
            SettingSwitchRow("PARTICLE IMPACT VISUALS", profile.particlesEnabled) {
                viewModel.changeSettings(profile.volume, profile.crtOpacity, it, profile.damageNumbersEnabled, profile.screenShakeEnabled)
            }

            SettingSwitchRow("DAMAGE INTEGERS FEEDBACK", profile.damageNumbersEnabled) {
                viewModel.changeSettings(profile.volume, profile.crtOpacity, profile.particlesEnabled, it, profile.screenShakeEnabled)
            }

            SettingSwitchRow("SHAKE INTENSITIES", profile.screenShakeEnabled) {
                viewModel.changeSettings(profile.volume, profile.crtOpacity, profile.particlesEnabled, profile.damageNumbersEnabled, it)
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = {
                        viewModel.showSettingsMenu = false
                        viewModel.currentScreen = "tab-main"
                        AudioSynth.playClick()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonRed),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("ABORT RUN", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        viewModel.showSettingsMenu = false
                        AudioSynth.playClick()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("RESUME", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun SettingSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color.LightGray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = NeonBlue, checkedTrackColor = NeonBlue.copy(alpha = 0.5f))
        )
    }
}

@Composable
fun GameOverModal(viewModel: GameViewModel) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.95f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "TACTICAL SYSTEM FAILURE",
                color = NeonRed,
                fontSize = 32.sp,
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "CHASSIS UNIT DESTROYED IN COMBAT SECTOR",
                color = Color.Gray,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(28.dp))

            Text("FINAL MISSION METRICS", color = NeonGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Text("SCORE: ${viewModel.score}", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black)
            Text("HOSTILES ELIMINATED: ${viewModel.kills}", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Black)
            Text("SECTOR MATRICES CLEARED: ${viewModel.currentLvl}", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = {
                    viewModel.currentScreen = "tab-main"
                    AudioSynth.playClick()
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonRed),
                shape = RoundedCornerShape(0.dp),
                modifier = Modifier
                    .width(240.dp)
                    .height(54.dp)
            ) {
                Text("REBOOT SYSTEM", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}
