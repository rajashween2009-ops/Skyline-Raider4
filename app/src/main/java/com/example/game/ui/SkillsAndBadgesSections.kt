package com.example.game.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.data.AchievementCategory
import com.example.game.data.AchievementStatus
import com.example.game.data.PilotLevelInfo
import com.example.game.data.RpgCatalog
import com.example.game.data.SkillBranch
import com.example.game.data.SkillNode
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

/**
 * High-performance filterable LazyColumn browser for all 210 tiered pilot skills
 * (70 Striker, 70 Guardian, 70 Ace) with level-scaled coin costs.
 */
@Composable
internal fun SkillsStoreContent(
    pilot: PilotLevelInfo,
    unlockedIds: Set<String>,
    coins: Int,
    onUnlockSkill: (String) -> Unit,
) {
    var selectedBranch by remember { mutableStateOf<SkillBranch?>(SkillBranch.STRIKER) }
    val filteredNodes = remember(selectedBranch) {
        if (selectedBranch == null) {
            RpgCatalog.SKILL_TREE.sortedWith(compareBy({ it.tier }, { it.branch.ordinal }))
        } else {
            RpgCatalog.SKILL_TREE.filter { it.branch == selectedBranch }.sortedBy { it.tier }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Slim Pilot XP + Branch Filter bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CartoonChip(fillColor = CreamPanel, shadowColor = CreamShadow) {
                Text(
                    text = stringResource(R.string.pilot_level_fmt, pilot.level),
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = SkyTealDeep,
                )
                CartoonProgressBar(
                    fraction = pilot.fraction,
                    fillColor = SkyTeal,
                    height = 8.dp,
                    modifier = Modifier.width(44.dp),
                )
            }
            CartoonChip(
                fillColor = if (pilot.skillPointsAvailable > 0) SunbeamGold else CreamShadow,
                shadowColor = if (pilot.skillPointsAvailable > 0) SunbeamGoldDeep else InkEspressoSoft,
            ) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = InkEspresso, modifier = Modifier.size(13.dp))
                Text(
                    text = stringResource(R.string.skill_points_fmt, pilot.skillPointsAvailable),
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = InkEspresso,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
            ) {
                FilterPill(
                    label = "ALL (${RpgCatalog.SKILL_TREE.size})",
                    selected = selectedBranch == null,
                    accent = TangerinePop,
                    accentDeep = TangerineDeep,
                    onClick = { selectedBranch = null },
                )
                for (branch in SkillBranch.entries) {
                    val (accent, accentDeep) = when (branch) {
                        SkillBranch.STRIKER -> TangerinePop to TangerineDeep
                        SkillBranch.GUARDIAN -> SageGreen to SageGreenDeep
                        SkillBranch.ACE -> SkyTeal to SkyTealDeep
                    }
                    FilterPill(
                        label = "${branch.label.uppercase()} (${RpgCatalog.SKILLS_PER_BRANCH})",
                        selected = selectedBranch == branch,
                        accent = accent,
                        accentDeep = accentDeep,
                        onClick = { selectedBranch = branch },
                    )
                }
            }
            CartoonChip(fillColor = CreamPanel, shadowColor = CreamShadow) {
                Text(
                    text = "${unlockedIds.size}/${RpgCatalog.SKILL_TREE.size}",
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = InkEspresso,
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("skills_lazy_list"),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(bottom = 8.dp),
        ) {
            items(filteredNodes, key = { it.id }) { node ->
                val (accent, accentDeep, icon) = when (node.branch) {
                    SkillBranch.STRIKER -> Triple(TangerinePop, TangerineDeep, Icons.Rounded.LocalFireDepartment)
                    SkillBranch.GUARDIAN -> Triple(SageGreen, SageGreenDeep, Icons.Rounded.Shield)
                    SkillBranch.ACE -> Triple(SkyTeal, SkyTealDeep, Icons.Rounded.Speed)
                }
                SkillStoreRow(
                    node = node,
                    icon = icon,
                    unlocked = node.id in unlockedIds,
                    prereqMet = node.prerequisiteId == null || node.prerequisiteId in unlockedIds,
                    hasSp = pilot.skillPointsAvailable > 0,
                    coins = coins,
                    accent = accent,
                    accentDeep = accentDeep,
                    onUnlock = { onUnlockSkill(node.id) },
                )
            }
        }
    }
}

@Composable
private fun SkillStoreRow(
    node: SkillNode,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    unlocked: Boolean,
    prereqMet: Boolean,
    hasSp: Boolean,
    coins: Int,
    accent: Color,
    accentDeep: Color,
    onUnlock: () -> Unit,
) {
    val canAffordCoins = coins >= node.coinCost
    val canUnlock = !unlocked && prereqMet && hasSp && canAffordCoins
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
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (unlocked) accent else accent.copy(alpha = 0.75f))
                    .border(2.dp, InkEspresso, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = CreamHighlight, modifier = Modifier.size(19.dp))
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(InkEspresso)
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    ) {
                        Text(
                            text = "T${node.tier}",
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            color = SunbeamGold,
                        )
                    }
                    Text(
                        text = node.name,
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = InkEspresso,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "${node.branch.label} · ${node.effectText}",
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.5.sp,
                    color = InkEspressoSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            when {
                unlocked -> Icon(Icons.Rounded.Check, null, tint = accentDeep, modifier = Modifier.size(22.dp))
                !prereqMet -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (node.coinCost > 0) {
                        Text(
                            text = formatCoins(node.coinCost),
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = InkEspressoSoft,
                        )
                    }
                    Icon(Icons.Rounded.Lock, null, tint = InkEspressoSoft.copy(alpha = 0.65f), modifier = Modifier.size(18.dp))
                }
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
                    if (node.coinCost > 0) {
                        Icon(Icons.Rounded.MonetizationOn, null, tint = InkEspresso, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = formatCoins(node.coinCost),
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = InkEspresso,
                            maxLines = 1,
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.action_unlock),
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                            color = InkEspresso,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/**
 * High-performance filterable LazyVerticalGrid browser for all 300 escalating achievements.
 */
@Composable
internal fun AchievementsStoreContent(
    achievements: List<AchievementStatus>,
    onClaim: (String) -> Unit,
) {
    var selectedCategory by remember { mutableStateOf<AchievementCategory?>(null) }
    var showReadyOnly by remember { mutableStateOf(false) }

    val claimedCount = remember(achievements) { achievements.count { it.claimed } }
    val readyCount = remember(achievements) { achievements.count { it.canClaim } }
    val filtered = remember(achievements, selectedCategory, showReadyOnly) {
        achievements.filter { status ->
            (!showReadyOnly || status.canClaim) &&
                (selectedCategory == null || status.def.category == selectedCategory)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
            ) {
                FilterPill(
                    label = "ALL (${achievements.size})",
                    selected = !showReadyOnly && selectedCategory == null,
                    accent = TangerinePop,
                    accentDeep = TangerineDeep,
                    onClick = {
                        showReadyOnly = false
                        selectedCategory = null
                    },
                )
                FilterPill(
                    label = "READY ($readyCount)",
                    selected = showReadyOnly,
                    accent = SunbeamGold,
                    accentDeep = SunbeamGoldDeep,
                    darkText = true,
                    onClick = {
                        showReadyOnly = true
                        selectedCategory = null
                    },
                )
                for (cat in AchievementCategory.entries) {
                    FilterPill(
                        label = cat.label.uppercase(),
                        selected = !showReadyOnly && selectedCategory == cat,
                        accent = SkyTeal,
                        accentDeep = SkyTealDeep,
                        onClick = {
                            showReadyOnly = false
                            selectedCategory = cat
                        },
                    )
                }
            }
            CartoonChip(fillColor = CreamPanel, shadowColor = CreamShadow) {
                Icon(Icons.Rounded.EmojiEvents, null, tint = SunbeamGold, modifier = Modifier.size(15.dp))
                Text(
                    text = "$claimedCount/${achievements.size}",
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = InkEspresso,
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 8.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("achievements_grid"),
        ) {
            items(filtered, key = { it.def.id }) { status ->
                AchievementBadgeCardV2(
                    status = status,
                    onClaim = { onClaim(status.def.id) },
                )
            }
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    accent: Color,
    accentDeep: Color,
    darkText: Boolean = false,
    onClick: () -> Unit,
) {
    CartoonButton(
        onClick = onClick,
        fillColor = if (selected) accent else CreamPanel,
        shadowColor = if (selected) accentDeep else CreamShadow,
        cornerRadius = 11.dp,
        lipHeight = 3.dp,
        borderWidth = 2.dp,
        contentPaddingHorizontal = 9.dp,
        modifier = Modifier.height(48.dp),
    ) {
        Text(
            text = label,
            fontFamily = FredokaFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = if (selected && !darkText) CreamHighlight else InkEspresso,
            maxLines = 1,
        )
    }
}

@Composable
private fun AchievementBadgeCardV2(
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
        borderWidth = 2.2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(iconBg)
                    .border(2.dp, InkEspresso, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (status.claimed) Icons.Rounded.Check else Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = InkEspresso,
                    modifier = Modifier.size(20.dp),
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = def.title,
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = InkEspresso,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = def.description,
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 9.5.sp,
                    color = InkEspressoSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    CartoonProgressBar(
                        fraction = status.fraction,
                        fillColor = if (status.unlocked) SageGreen else SkyTeal,
                        height = 7.dp,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${status.current}/${def.target}",
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        color = InkEspressoSoft,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = "+${formatCoins(def.rewardCoins)}c",
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        color = SunbeamGoldDeep,
                    )
                    Text(
                        text = "+${formatCoins(def.rewardXp)} XP",
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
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
                    borderWidth = 2.dp,
                    contentPaddingHorizontal = 9.dp,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("achievement_claim_${def.id}"),
                ) {
                    Text(
                        text = stringResource(R.string.action_claim),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp,
                        color = InkEspresso,
                    )
                }
                status.claimed -> Text(
                    text = stringResource(R.string.badges_done),
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp,
                    color = SageGreenDeep,
                )
                else -> Icon(
                    Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = InkEspressoSoft.copy(alpha = 0.6f),
                    modifier = Modifier.size(17.dp),
                )
            }
        }
    }
}
