package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.assets.DroneSkin
import com.example.game.assets.DroneSkinCatalog
import com.example.game.assets.WorldId
import com.example.game.data.AchievementStatus
import com.example.game.data.DroneUpgrades
import com.example.game.data.EffectiveDroneStats
import com.example.game.data.GearItem
import com.example.game.data.GearLoadout
import com.example.game.data.GearRarity
import com.example.game.data.GearSlot
import com.example.game.data.PilotLevelInfo
import com.example.game.data.ProgressSnapshot
import com.example.game.data.RpgCatalog
import com.example.game.data.SkillBranch
import com.example.game.data.SkillNode
import com.example.game.data.UpgradeType
import com.example.game.render3d.DronePreview3DView
import com.example.ui.theme.BerryCoral
import com.example.ui.theme.BerryCoralDeep
import com.example.ui.theme.CreamHighlight
import com.example.ui.theme.CreamPanel
import com.example.ui.theme.CreamShadow
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.InkEspresso
import com.example.ui.theme.InkEspressoSoft
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SageGreenDeep
import com.example.ui.theme.SkyTeal
import com.example.ui.theme.SkyTealDeep
import com.example.ui.theme.SunbeamGold
import com.example.ui.theme.SunbeamGoldDeep
import com.example.ui.theme.TangerineDeep
import com.example.ui.theme.TangerinePop

@Composable
fun GarageScreen(
    progress: ProgressSnapshot,
    onBuyUpgrade: (UpgradeType) -> Unit,
    onBuyOrEquipSkin: (String) -> Unit,
    onBuyOrSelectScenery: (WorldId) -> Unit,
    onUnlockSkill: (String) -> Unit,
    onEquipGear: (String) -> Unit,
    onClaimAchievement: (String) -> Unit,
    onBack: () -> Unit,
    initialTab: Int = 0,
    modifier: Modifier = Modifier,
) {
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 5)) } // 0=Upgrades, 1=Skills, 2=Gear, 3=Drone Shop, 4=Scenery, 5=Badges
    BackHandler(onBack = onBack)

    val pilot = progress.pilotLevelInfo
    val stats = progress.effectiveStats

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF3C37D)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            // Slim header: Back + STORE title + Coins balance
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CartoonIconButton(
                        onClick = onBack,
                        fillColor = CreamPanel,
                        shadowColor = CreamShadow,
                        modifier = Modifier.testTag("garage_back_button"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = InkEspresso,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    CartoonTitleText(
                        text = stringResource(R.string.garage_title),
                        fontSize = 26.sp,
                        color = CreamHighlight,
                        shadowColor = InkEspresso,
                        offsetY = 3.dp,
                    )
                }

                CartoonChip(fillColor = SunbeamGold, shadowColor = SunbeamGoldDeep) {
                    Icon(Icons.Rounded.MonetizationOn, null, tint = InkEspresso, modifier = Modifier.size(18.dp))
                    Text(
                        text = formatCoins(progress.coins),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = InkEspresso,
                    )
                }
            }

            // Full-width visible tab bar — all 6 tabs always visible with zero hidden scrolling
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                GarageTabChip(
                    label = stringResource(R.string.garage_tab_skins),
                    selected = activeTab == 3,
                    onClick = { activeTab = 3 },
                    tag = "garage_tab_skins",
                    modifier = Modifier.weight(1f),
                )
                GarageTabChip(
                    label = stringResource(R.string.garage_tab_scenery),
                    selected = activeTab == 4,
                    onClick = { activeTab = 4 },
                    tag = "garage_tab_scenery",
                    modifier = Modifier.weight(1f),
                )
                GarageTabChip(
                    label = stringResource(R.string.garage_tab_upgrades),
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    tag = "garage_tab_upgrades",
                    modifier = Modifier.weight(1f),
                )
                GarageTabChip(
                    label = stringResource(R.string.garage_tab_skills),
                    selected = activeTab == 1,
                    badgeText = if (pilot.skillPointsAvailable > 0) "${pilot.skillPointsAvailable}" else null,
                    onClick = { activeTab = 1 },
                    tag = "garage_tab_skills",
                    modifier = Modifier.weight(1f),
                )
                GarageTabChip(
                    label = stringResource(R.string.garage_tab_gear),
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    tag = "garage_tab_gear",
                    modifier = Modifier.weight(1f),
                )
                GarageTabChip(
                    label = stringResource(R.string.garage_tab_badges),
                    selected = activeTab == 5,
                    badgeText = if (progress.claimableAchievementsCount > 0) "${progress.claimableAchievementsCount}" else null,
                    onClick = { activeTab = 5 },
                    tag = "garage_tab_badges",
                    modifier = Modifier.weight(1f),
                )
            }

            when (activeTab) {
                0 -> UpgradesContent(
                    upgrades = progress.upgrades,
                    stats = stats,
                    coins = progress.coins,
                    onBuyUpgrade = onBuyUpgrade,
                )
                1 -> SkillsStoreContent(
                    pilot = pilot,
                    unlockedIds = progress.unlockedSkillIds,
                    coins = progress.coins,
                    onUnlockSkill = onUnlockSkill,
                )
                2 -> GearContent(
                    ownedIds = progress.ownedGearIds,
                    loadout = progress.equippedLoadout,
                    stats = stats,
                    onEquipGear = onEquipGear,
                )
                3 -> SkinsContent(
                    ownedIds = progress.ownedSkinIds,
                    selectedId = progress.selectedSkinId,
                    coins = progress.coins,
                    onBuyOrEquip = onBuyOrEquipSkin,
                )
                4 -> SceneryStoreContent(
                    ownedWorlds = progress.ownedSceneryWorlds,
                    selectedScenery = progress.selectedScenery,
                    coins = progress.coins,
                    onBuyOrSelect = onBuyOrSelectScenery,
                )
                else -> AchievementsStoreContent(
                    achievements = progress.achievements,
                    onClaim = onClaimAchievement,
                )
            }
        }
    }
}

@Composable
private fun GarageTabChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
) {
    val fill = if (selected) TangerinePop else CreamPanel
    val lip = if (selected) TangerineDeep else CreamShadow
    val textColor = if (selected) CreamHighlight else InkEspresso

    CartoonButton(
        onClick = onClick,
        fillColor = fill,
        shadowColor = lip,
        cornerRadius = 13.dp,
        lipHeight = 4.dp,
        borderWidth = 2.2.dp,
        contentPaddingHorizontal = 4.dp,
        modifier = modifier
            .height(48.dp)
            .testTag(tag),
    ) {
        Text(
            text = label,
            fontFamily = FredokaFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (badgeText != null) {
            Spacer(Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(SunbeamGold)
                    .border(1.8.dp, InkEspresso, CircleShape)
                    .padding(horizontal = 5.dp, vertical = 1.dp),
            ) {
                Text(
                    text = badgeText,
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = InkEspresso,
                )
            }
        }
    }
}

@Composable
private fun UpgradesContent(
    upgrades: DroneUpgrades,
    stats: EffectiveDroneStats,
    coins: Int,
    onBuyUpgrade: (UpgradeType) -> Unit,
) {
    val rofBonusPct = (((1f / stats.fireIntervalScale) - 1f) * 100f).toInt().coerceAtLeast(0)
    val agiBonusPct = ((stats.agilityScale - 1f) * 100f).toInt().coerceAtLeast(0)
    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        UpgradeCard(
            title = "ARMOUR",
            subtitle = "Max Hull HP",
            statText = "${stats.maxHp} HP",
            level = upgrades.armourLevel,
            icon = Icons.Rounded.Shield,
            accent = SageGreen,
            accentDeep = SageGreenDeep,
            coins = coins,
            onBuy = { onBuyUpgrade(UpgradeType.ARMOUR) },
            modifier = Modifier.weight(1f),
            tag = "buy_upgrade_armour",
        )
        UpgradeCard(
            title = "DAMAGE",
            subtitle = "Bolt Power",
            statText = "${stats.boltDamage} DMG",
            level = upgrades.firepowerLevel,
            icon = Icons.Rounded.LocalFireDepartment,
            accent = TangerinePop,
            accentDeep = TangerineDeep,
            coins = coins,
            onBuy = { onBuyUpgrade(UpgradeType.FIREPOWER) },
            modifier = Modifier.weight(1f),
            tag = "buy_upgrade_firepower",
        )
        UpgradeCard(
            title = "FIRE RATE",
            subtitle = "Blaster Speed",
            statText = "+$rofBonusPct% ROF",
            level = upgrades.fireRateLevel,
            icon = Icons.Rounded.Timer,
            accent = BerryCoral,
            accentDeep = BerryCoralDeep,
            coins = coins,
            onBuy = { onBuyUpgrade(UpgradeType.FIRE_RATE) },
            modifier = Modifier.weight(1f),
            tag = "buy_upgrade_firerate",
        )
        UpgradeCard(
            title = "BOOST",
            subtitle = "Dur / Cooldown",
            statText = "${"%.1f".format(stats.boostDuration)}s/${"%.1f".format(stats.boostCooldown)}s",
            level = upgrades.boostLevel,
            icon = Icons.Rounded.Bolt,
            accent = SkyTeal,
            accentDeep = SkyTealDeep,
            coins = coins,
            onBuy = { onBuyUpgrade(UpgradeType.BOOST) },
            modifier = Modifier.weight(1f),
            tag = "buy_upgrade_boost",
        )
        UpgradeCard(
            title = "HANDLING",
            subtitle = "Turn & Drift",
            statText = "+$agiBonusPct% AGI",
            level = upgrades.handlingLevel,
            icon = Icons.Rounded.Tune,
            accent = SunbeamGold,
            accentDeep = SunbeamGoldDeep,
            coins = coins,
            onBuy = { onBuyUpgrade(UpgradeType.HANDLING) },
            modifier = Modifier.weight(1f),
            tag = "buy_upgrade_handling",
        )
    }
}

@Composable
private fun UpgradeCard(
    title: String,
    subtitle: String,
    statText: String,
    level: Int,
    icon: ImageVector,
    accent: Color,
    accentDeep: Color,
    coins: Int,
    onBuy: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    val nextCost = DroneUpgrades.nextCost(level)
    val canAfford = nextCost != null && coins >= nextCost

    CartoonPanel(
        fillColor = CreamPanel,
        shadowColor = CreamShadow,
        cornerRadius = 18.dp,
        lipHeight = 5.dp,
        modifier = modifier.height(216.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accent)
                    .border(2.5.dp, InkEspresso, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = CreamHighlight, modifier = Modifier.size(23.dp))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    title,
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = InkEspresso,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    subtitle,
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    color = InkEspressoSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    statText,
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = accentDeep,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (pip in 1..DroneUpgrades.MAX_LEVEL) {
                    Box(
                        modifier = Modifier
                            .width(16.dp)
                            .height(9.dp)
                            .clip(CircleShape)
                            .background(if (pip <= level) accent else CreamShadow)
                            .border(1.8.dp, InkEspresso, CircleShape),
                    )
                }
            }
            CartoonButton(
                onClick = onBuy,
                enabled = canAfford,
                fillColor = if (nextCost == null) SageGreen else SunbeamGold,
                shadowColor = if (nextCost == null) SageGreenDeep else SunbeamGoldDeep,
                cornerRadius = 13.dp,
                lipHeight = 4.dp,
                borderWidth = 2.2.dp,
                contentPaddingHorizontal = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag(tag),
            ) {
                if (nextCost == null) {
                    Text(stringResource(R.string.action_maxed), fontFamily = FredokaFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = InkEspresso)
                } else {
                    Icon(Icons.Rounded.MonetizationOn, null, tint = InkEspresso, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = formatCoins(nextCost),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = InkEspresso,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun SkillsContent(
    pilot: PilotLevelInfo,
    unlockedIds: Set<String>,
    onUnlockSkill: (String) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Pilot Level & XP progress bar strip
        CartoonPanel(
            fillColor = CreamPanel,
            shadowColor = CreamShadow,
            cornerRadius = 14.dp,
            lipHeight = 4.dp,
            borderWidth = 2.5.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.pilot_level_fmt, pilot.level),
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = SkyTealDeep,
                )
                CartoonProgressBar(
                    fraction = pilot.fraction,
                    fillColor = SkyTeal,
                    height = 11.dp,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.pilot_xp_fmt, pilot.xpIntoLevel, pilot.xpForNextLevel),
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = InkEspressoSoft,
                )
                CartoonChip(
                    fillColor = if (pilot.skillPointsAvailable > 0) SunbeamGold else CreamShadow,
                    shadowColor = if (pilot.skillPointsAvailable > 0) SunbeamGoldDeep else InkEspressoSoft,
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = InkEspresso, modifier = Modifier.size(15.dp))
                    Text(
                        text = stringResource(R.string.skill_points_fmt, pilot.skillPointsAvailable),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = InkEspresso,
                    )
                }
            }
        }

        // 3 Skill Tree branches side by side
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            for (branch in SkillBranch.entries) {
                val (accent, accentDeep, icon) = when (branch) {
                    SkillBranch.STRIKER -> Triple(TangerinePop, TangerineDeep, Icons.Rounded.LocalFireDepartment)
                    SkillBranch.GUARDIAN -> Triple(SageGreen, SageGreenDeep, Icons.Rounded.Shield)
                    SkillBranch.ACE -> Triple(SkyTeal, SkyTealDeep, Icons.Rounded.Speed)
                }
                val nodes = RpgCatalog.SKILL_TREE.filter { it.branch == branch }.sortedBy { it.tier }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 4.dp),
                    ) {
                        Icon(icon, null, tint = accentDeep, modifier = Modifier.size(18.dp))
                        Text(
                            text = branch.label.uppercase(),
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = InkEspresso,
                        )
                    }
                    nodes.forEachIndexed { idx, node ->
                        SkillNodeCard(
                            node = node,
                            unlocked = node.id in unlockedIds,
                            prereqMet = node.prerequisiteId == null || node.prerequisiteId in unlockedIds,
                            hasSp = pilot.skillPointsAvailable > 0,
                            accent = accent,
                            accentDeep = accentDeep,
                            onUnlock = { onUnlockSkill(node.id) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SkillNodeCard(
    node: SkillNode,
    unlocked: Boolean,
    prereqMet: Boolean,
    hasSp: Boolean,
    accent: Color,
    accentDeep: Color,
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val canUnlock = !unlocked && prereqMet && hasSp
    val fill = when {
        unlocked -> accent.copy(alpha = 0.25f)
        prereqMet -> CreamPanel
        else -> CreamShadow.copy(alpha = 0.72f)
    }

    CartoonPanel(
        fillColor = fill,
        shadowColor = if (unlocked) accentDeep else CreamShadow,
        cornerRadius = 14.dp,
        lipHeight = 3.dp,
        borderWidth = 2.2.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "T${node.tier} · ${node.name}",
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = InkEspresso,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = node.effectText,
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    color = InkEspressoSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(6.dp))
            when {
                unlocked -> Icon(Icons.Rounded.Check, null, tint = accentDeep, modifier = Modifier.size(22.dp))
                !prereqMet -> Icon(Icons.Rounded.Lock, null, tint = InkEspressoSoft.copy(alpha = 0.65f), modifier = Modifier.size(18.dp))
                else -> CartoonButton(
                    onClick = onUnlock,
                    enabled = canUnlock,
                    fillColor = SunbeamGold,
                    shadowColor = SunbeamGoldDeep,
                    cornerRadius = 10.dp,
                    lipHeight = 3.dp,
                    borderWidth = 2.dp,
                    contentPaddingHorizontal = 10.dp,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("skill_unlock_${node.id}"),
                ) {
                    Text(
                        text = stringResource(R.string.action_unlock),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = InkEspresso,
                    )
                }
            }
        }
    }
}

@Composable
private fun GearContent(
    ownedIds: Set<String>,
    loadout: GearLoadout,
    stats: EffectiveDroneStats,
    onEquipGear: (String) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Active total stats summary bar
        CartoonPanel(
            fillColor = CreamPanel,
            shadowColor = CreamShadow,
            cornerRadius = 14.dp,
            lipHeight = 3.dp,
            borderWidth = 2.5.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatPill("HP", "${stats.maxHp}", SageGreenDeep)
                StatPill("DMG", "${stats.boltDamage}", TangerineDeep)
                StatPill("BOOST", "${"%.1f".format(stats.boostDuration)}s", SkyTealDeep)
                StatPill("XP", "${(stats.xpMultiplier * 100).toInt()}%", SunbeamGoldDeep)
                StatPill("COINS", "${(stats.coinMultiplier * 100).toInt()}%", SunbeamGoldDeep)
            }
        }

        // 3 columns: Weapons / Wings / Cores
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            for (slot in GearSlot.entries) {
                val items = RpgCatalog.gearForSlot(slot)
                val equippedId = loadout.idFor(slot)
                val slotIcon = when (slot) {
                    GearSlot.WEAPON -> Icons.Rounded.LocalFireDepartment
                    GearSlot.WINGS -> Icons.Rounded.Bolt
                    GearSlot.CORE -> Icons.Rounded.Memory
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 4.dp),
                    ) {
                        Icon(slotIcon, null, tint = InkEspresso, modifier = Modifier.size(17.dp))
                        Text(
                            text = slot.label.uppercase(),
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = InkEspresso,
                        )
                    }
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(bottom = 8.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(items, key = { it.id }) { item ->
                            GearItemCard(
                                item = item,
                                owned = item.id in ownedIds,
                                equipped = item.id == equippedId,
                                onEquip = { onEquipGear(item.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPill(label: String, value: String, color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontFamily = FredokaFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = InkEspressoSoft)
        Text(value, fontFamily = FredokaFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = color)
    }
}

@Composable
private fun GearItemCard(
    item: GearItem,
    owned: Boolean,
    equipped: Boolean,
    onEquip: () -> Unit,
) {
    val rarityColor = when (item.rarity) {
        GearRarity.COMMON -> CreamShadow
        GearRarity.RARE -> SkyTeal
        GearRarity.EPIC -> BerryCoral
    }
    val rarityDeep = when (item.rarity) {
        GearRarity.COMMON -> InkEspressoSoft
        GearRarity.RARE -> SkyTealDeep
        GearRarity.EPIC -> BerryCoralDeep
    }

    CartoonPanel(
        fillColor = if (equipped) SageGreen.copy(alpha = 0.25f) else if (owned) CreamPanel else CreamShadow.copy(alpha = 0.6f),
        shadowColor = if (equipped) SageGreenDeep else rarityDeep,
        cornerRadius = 13.dp,
        lipHeight = 3.dp,
        borderWidth = 2.2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("gear_card_${item.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(rarityColor)
                            .border(1.5.dp, InkEspresso, CircleShape)
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    ) {
                        Text(
                            text = item.rarity.label.uppercase(),
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.sp,
                            color = if (item.rarity == GearRarity.COMMON) InkEspresso else CreamHighlight,
                        )
                    }
                    Text(
                        text = item.name,
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = InkEspresso,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = item.statLine,
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    color = InkEspressoSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(6.dp))
            when {
                equipped -> Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(SageGreen)
                        .border(2.dp, InkEspresso, RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Rounded.Check, null, tint = InkEspresso, modifier = Modifier.size(16.dp))
                }
                owned -> CartoonButton(
                    onClick = onEquip,
                    fillColor = SkyTeal,
                    shadowColor = SkyTealDeep,
                    cornerRadius = 10.dp,
                    lipHeight = 3.dp,
                    borderWidth = 2.dp,
                    contentPaddingHorizontal = 8.dp,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("gear_equip_${item.id}"),
                ) {
                    Text(
                        text = stringResource(R.string.action_equip),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = CreamHighlight,
                    )
                }
                else -> Icon(Icons.Rounded.Lock, null, tint = InkEspressoSoft.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun SkinsContent(
    ownedIds: Set<String>,
    selectedId: String,
    coins: Int,
    onBuyOrEquip: (String) -> Unit,
) {
    val activeSkin = remember(selectedId) { DroneSkinCatalog.getById(selectedId) }
    val tierColor = when (activeSkin.tierLabel) {
        "APEX" -> BerryCoral
        "MK-V" -> SageGreen
        "MK-IV" -> SkyTeal
        "MK-III" -> TangerinePop
        "MK-II" -> SunbeamGold
        else -> CreamShadow
    }
    val tierTextColor = if (activeSkin.tierLabel == "MK-I" || activeSkin.tierLabel == "MK-II") InkEspresso else CreamHighlight

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Single interactive 3D Showroom Turntable (avoids creating 6 simultaneous EGL contexts)
        CartoonPanel(
            fillColor = Color(0xFF17202C),
            shadowColor = InkEspresso,
            cornerRadius = 18.dp,
            lipHeight = 5.dp,
            borderWidth = 2.6.dp,
            modifier = Modifier
                .width(230.dp)
                .fillMaxHeight()
                .testTag("garage_3d_turntable"),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                DronePreview3DView(
                    skin = activeSkin,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(CircleShape)
                        .background(tierColor)
                        .border(1.8.dp, InkEspresso, CircleShape)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = activeSkin.tierLabel,
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = tierTextColor,
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(CircleShape)
                        .background(InkEspresso.copy(alpha = 0.72f))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "DRAG TO SPIN",
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        color = CreamHighlight,
                    )
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(InkEspresso.copy(alpha = 0.65f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = activeSkin.name,
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = CreamHighlight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = activeSkin.tagline,
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp,
                        color = SunbeamGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 180.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 8.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        ) {
            items(DroneSkinCatalog.ALL_SKINS, key = { it.id }) { skin ->
                SkinCard(
                    skin = skin,
                    owned = skin.id in ownedIds,
                    equipped = skin.id == selectedId,
                    coins = coins,
                    onAction = { onBuyOrEquip(skin.id) },
                )
            }
        }
    }
}

@Composable
private fun SkinCard(
    skin: DroneSkin,
    owned: Boolean,
    equipped: Boolean,
    coins: Int,
    onAction: () -> Unit,
) {
    val canBuy = owned || coins >= skin.costCoins
    val rofPct = (((1f / skin.fireIntervalScale) - 1f) * 100f).toInt().coerceAtLeast(0)
    val agiPct = ((skin.agilityScale - 1f) * 100f).toInt().coerceAtLeast(0)
    val tierColor = when (skin.tierLabel) {
        "APEX" -> BerryCoral
        "MK-V" -> SageGreen
        "MK-IV" -> SkyTeal
        "MK-III" -> TangerinePop
        "MK-II" -> SunbeamGold
        else -> CreamShadow
    }
    val tierTextColor = if (skin.tierLabel == "MK-I" || skin.tierLabel == "MK-II") InkEspresso else CreamHighlight

    CartoonPanel(
        fillColor = if (equipped) SageGreen.copy(alpha = 0.25f) else CreamPanel,
        shadowColor = if (equipped) SageGreenDeep else CreamShadow,
        cornerRadius = 16.dp,
        lipHeight = 4.dp,
        modifier = Modifier
            .height(218.dp)
            .testTag("skin_card_${skin.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CreamHighlight)
                    .border(2.dp, CreamShadow, RoundedCornerShape(12.dp)),
            ) {
                DronePreviewCanvas(
                    skin = skin,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .clip(CircleShape)
                        .background(tierColor)
                        .border(1.8.dp, InkEspresso, CircleShape)
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = skin.tierLabel,
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        color = tierTextColor,
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(
                    skin.name,
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = InkEspresso,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    skin.tagline,
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    color = InkEspressoSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    DroneStatTag(
                        text = if (skin.hpBonus > 0) "+${skin.hpBonus} HP" else "BASE HP",
                        tint = SageGreenDeep,
                        modifier = Modifier.weight(1f),
                    )
                    DroneStatTag(
                        text = if (skin.damageBonus > 0) "+${skin.damageBonus} DMG" else "BASE DMG",
                        tint = TangerineDeep,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    DroneStatTag(
                        text = if (rofPct > 0) "+$rofPct% ROF" else "BASE ROF",
                        tint = BerryCoralDeep,
                        modifier = Modifier.weight(1f),
                    )
                    DroneStatTag(
                        text = if (skin.boostDurationBonus > 0f) "+${"%.1f".format(skin.boostDurationBonus)}s · +$agiPct%" else "BASE BST",
                        tint = SkyTealDeep,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            CartoonButton(
                onClick = onAction,
                enabled = !equipped && canBuy,
                fillColor = when {
                    equipped -> SageGreen
                    owned -> SkyTeal
                    else -> SunbeamGold
                },
                shadowColor = when {
                    equipped -> SageGreenDeep
                    owned -> SkyTealDeep
                    else -> SunbeamGoldDeep
                },
                cornerRadius = 12.dp,
                lipHeight = 3.dp,
                borderWidth = 2.2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("skin_button_${skin.id}"),
            ) {
                when {
                    equipped -> {
                        Icon(Icons.Rounded.Check, null, tint = InkEspresso, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.action_equipped), fontFamily = FredokaFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = InkEspresso)
                    }
                    owned -> Text(stringResource(R.string.action_equip), fontFamily = FredokaFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = CreamHighlight)
                    else -> {
                        Icon(Icons.Rounded.MonetizationOn, null, tint = InkEspresso, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = formatCoins(skin.costCoins),
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            color = InkEspresso,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DroneStatTag(
    text: String,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(CreamHighlight)
            .border(1.4.dp, CreamShadow, RoundedCornerShape(7.dp))
            .padding(horizontal = 5.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontFamily = FredokaFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 9.5.sp,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AchievementsContent(
    achievements: List<AchievementStatus>,
    onClaim: (String) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 8.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("achievements_grid"),
    ) {
        items(achievements, key = { it.def.id }) { status ->
            AchievementBadgeCard(
                status = status,
                onClaim = { onClaim(status.def.id) },
            )
        }
    }
}

@Composable
private fun AchievementBadgeCard(
    status: AchievementStatus,
    onClaim: () -> Unit,
) {
    val def = status.def
    val cardFill = when {
        status.canClaim -> SunbeamGold.copy(alpha = 0.28f)
        status.claimed -> SageGreen.copy(alpha = 0.20f)
        else -> CreamPanel
    }
    val iconBg = when {
        status.canClaim -> SunbeamGold
        status.claimed -> SageGreen
        else -> CreamShadow
    }

    CartoonPanel(
        fillColor = cardFill,
        shadowColor = if (status.canClaim) SunbeamGoldDeep else if (status.claimed) SageGreenDeep else CreamShadow,
        cornerRadius = 15.dp,
        lipHeight = 4.dp,
        borderWidth = 2.4.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(iconBg)
                    .border(2.2.dp, InkEspresso, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (status.claimed) Icons.Rounded.Check else Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = InkEspresso,
                    modifier = Modifier.size(22.dp),
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = def.title,
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = InkEspresso,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = def.description,
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    color = InkEspressoSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CartoonProgressBar(
                        fraction = status.fraction,
                        fillColor = if (status.unlocked) SageGreen else SkyTeal,
                        height = 8.dp,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${status.current}/${def.target}",
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = InkEspressoSoft,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = "+${def.rewardCoins}c",
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = SunbeamGoldDeep,
                    )
                    Text(
                        text = "+${def.rewardXp} XP",
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = SkyTealDeep,
                    )
                }
            }

            when {
                status.canClaim -> CartoonButton(
                    onClick = onClaim,
                    fillColor = SunbeamGold,
                    shadowColor = SunbeamGoldDeep,
                    cornerRadius = 11.dp,
                    lipHeight = 3.dp,
                    borderWidth = 2.2.dp,
                    contentPaddingHorizontal = 10.dp,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("achievement_claim_${def.id}"),
                ) {
                    Text(
                        text = stringResource(R.string.action_claim),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = InkEspresso,
                    )
                }
                status.claimed -> Text(
                    text = stringResource(R.string.badges_done),
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = SageGreenDeep,
                )
                else -> Icon(
                    Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = InkEspressoSoft.copy(alpha = 0.6f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

