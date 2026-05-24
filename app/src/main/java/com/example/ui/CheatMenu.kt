package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioSynth
import com.example.game.GameViewModel

@Composable
fun ModMenuLayout(viewModel: GameViewModel) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedInjectUpgradeId by remember { mutableStateOf("laser_cannon") }

    val upgradesToInject = listOf(
        Pair("laser_cannon", "Laser Cannon [Orbital Fire]"),
        Pair("plasma_shield", "Plasma Shield [Barrier]"),
        Pair("kinetic_dash", "Kinetic Dash [Explodes]"),
        Pair("static_shock", "Electro Static [Tesla Shocks]"),
        Pair("nanite_repair", "Nanite Repair [Hp Regen]"),
        Pair("magnet_siphon", "Magnetic Siphon [Pull Radius]"),
        Pair("triple_shell", "Triple Shell [Angle Fire]"),
        Pair("piercing_rounds", "Piercing Rounds [Pierce Hostiles]"),
        Pair("rage_catalyst", "Rage Catalyst [Double Fire Speed]")
    ).filter { it.second.lowercase().contains(searchQuery.lowercase()) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF020204))
            .padding(24.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header row with back icon selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SYSTEM OVERRIDE // DEVEL MOD MENU",
                    color = NeonRed,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic
                )

                Text(
                    "✕",
                    color = Color.Gray,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clickable {
                            viewModel.currentScreen = "playing"
                            AudioSynth.playClick()
                        }
                        .padding(8.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Left Panel: Global overrides
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(TechCardBg)
                        .border(1.dp, NeonRed.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "GLOBAL OVERRIDES & CHEATS",
                        color = NeonRed,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )

                    CheatRowToggle("GOD MODE INITIATED", viewModel.isGodMode) {
                        viewModel.toggleChefGodMode()
                    }

                    CheatRowToggle("REMOVE COOLDOWN RESTRAINTS", viewModel.isNoCooldowns) {
                        viewModel.toggleChefCooldowns()
                    }

                    CheatRowToggle("ENERGY CORE INF AMMO", viewModel.isInfiniteAmmo) {
                        viewModel.toggleChefInfiniteAmmo()
                    }

                    CheatRunButton("INSTANT SECTOR LEVEL BOOST") {
                        viewModel.instantChefLevelUp()
                    }

                    CheatRunButton("ADD 10,000 POCKET CREDITS") {
                        viewModel.chefAdd10kCoins()
                    }

                    CheatRunButton("BYPASS UNLOCKS FOR CLASSES") {
                        viewModel.chefUnlockAllClasses()
                    }

                    CheatRunButton("INITIATE ELITE BOSS ATTACK WAVE") {
                        viewModel.chefSpawnBossNow()
                    }
                }

                // Right Panel: Upgrade Injectors search list
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(TechCardBg)
                        .border(1.dp, NeonRed.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                        .padding(16.dp)
                ) {
                    Text(
                        "UPGRADE INJECTOR CONDUIT",
                        color = NeonRed,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Injector search
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("FILTER MODIFICATIONS DETECTORS...", fontSize = 10.sp, color = Color.Gray) },
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp, color = Color.White),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonRed,
                            unfocusedBorderColor = Color.Gray
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, Color.Gray.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                            .background(Color.Black.copy(alpha = 0.5f))
                    ) {
                        items(upgradesToInject) { item ->
                            val isSelected = selectedInjectUpgradeId == item.first
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (isSelected) NeonRed.copy(alpha = 0.15f) else Color.Transparent)
                                    .clickable { selectedInjectUpgradeId = item.first }
                                    .padding(vertical = 10.dp, horizontal = 12.dp)
                            ) {
                                Text(
                                    item.second,
                                    color = if (isSelected) NeonRed else Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            viewModel.chefInjectUpgrade(selectedInjectUpgradeId)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonRed),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "INJECT CORE MODIFICATION",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CheatRowToggle(lbl: String, active: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(Color.Black.copy(alpha = 0.3f))
            .border(1.dp, Color.Gray.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
            .clickable { onClick() }
            .padding(vertical = 8.dp, horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(lbl, color = Color.LightGray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Box(
            modifier = Modifier
                .background(if (active) NeonRed else Color.DarkGray, RoundedCornerShape(3.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                if (active) "ACTIVE" else "OFF",
                color = Color.White,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}

@Composable
fun CheatRunButton(lbl: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(Color.Black.copy(alpha = 0.3f))
            .border(1.dp, Color.Gray.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
            .clickable {
                onClick()
                AudioSynth.playUpgrade()
            }
            .padding(vertical = 10.dp, horizontal = 12.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(lbl, color = NeonRed, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}
