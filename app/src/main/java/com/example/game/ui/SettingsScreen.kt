package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.data.GameSettings
import com.example.ui.theme.CanyonBorder
import com.example.ui.theme.CanyonSurface
import com.example.ui.theme.CanyonVoid
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SolarAmber

@Composable
fun SettingsScreen(
    settings: GameSettings,
    onUpdateSettings: (GameSettings) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CanyonVoid),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = CanyonSurface,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(min = 380.dp, max = 520.dp)
                .padding(16.dp)
                .border(1.2.dp, CanyonBorder, RoundedCornerShape(18.dp)),
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 24.dp, vertical = 16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    IconButton(
                        onClick = onBack,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = CanyonVoid.copy(alpha = 0.6f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        modifier = Modifier
                            .border(1.dp, CanyonBorder, RoundedCornerShape(10.dp))
                            .testTag("settings_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.action_back))
                    }
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                SettingToggleRow(
                    label = stringResource(R.string.setting_sfx),
                    checked = settings.sfxEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(sfxEnabled = it)) },
                    tag = "setting_sfx_switch",
                )
                SettingToggleRow(
                    label = stringResource(R.string.setting_music),
                    checked = settings.musicEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(musicEnabled = it)) },
                    tag = "setting_music_switch",
                )
                SettingToggleRow(
                    label = stringResource(R.string.setting_vibration),
                    checked = settings.vibrationEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(vibrationEnabled = it)) },
                    tag = "setting_vibration_switch",
                )
                SettingToggleRow(
                    label = "Atmospheric Fog",
                    checked = settings.dynamicFogEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(dynamicFogEnabled = it)) },
                    tag = "setting_fog_switch",
                )

                OptionSelectorRow(
                    label = "Control Mode",
                    options = com.example.game.model.ControlMode.entries.map { it.label },
                    selectedIndex = settings.controlMode.ordinal,
                    onSelect = { idx ->
                        onUpdateSettings(settings.copy(controlMode = com.example.game.model.ControlMode.entries[idx]))
                    },
                    tagPrefix = "setting_control",
                )
                OptionSelectorRow(
                    label = "Default Camera",
                    options = com.example.game.model.CameraMode.entries.map { it.label },
                    selectedIndex = settings.defaultCameraMode.ordinal,
                    onSelect = { idx ->
                        onUpdateSettings(settings.copy(defaultCameraMode = com.example.game.model.CameraMode.entries[idx]))
                    },
                    tagPrefix = "setting_camera",
                )
                OptionSelectorRow(
                    label = "3D Graphics Quality",
                    options = com.example.game.model.GraphicsQuality.entries.map { it.label },
                    selectedIndex = settings.graphicsQuality.ordinal,
                    onSelect = { idx ->
                        onUpdateSettings(settings.copy(graphicsQuality = com.example.game.model.GraphicsQuality.entries[idx]))
                    },
                    tagPrefix = "setting_quality",
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.setting_sensitivity),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${"%.2f".format(settings.steeringSensitivity)}x",
                            style = MaterialTheme.typography.labelLarge,
                            color = SolarAmber,
                        )
                    }
                    Slider(
                        value = settings.steeringSensitivity,
                        onValueChange = { onUpdateSettings(settings.copy(steeringSensitivity = it)) },
                        valueRange = 0.7f..2.2f,
                        colors = SliderDefaults.colors(
                            thumbColor = SolarAmber,
                            activeTrackColor = SkyCyan,
                        ),
                        modifier = Modifier.testTag("setting_sensitivity_slider"),
                    )
                }
            }
        }
    }
}

@Composable
private fun OptionSelectorRow(
    label: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    tagPrefix: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            options.forEachIndexed { idx, title ->
                val selected = idx == selectedIndex
                CartoonButton(
                    onClick = { onSelect(idx) },
                    fillColor = if (selected) SolarAmber else CanyonVoid,
                    shadowColor = if (selected) com.example.ui.theme.SunbeamGoldDeep else com.example.ui.theme.InkEspresso,
                    cornerRadius = 10.dp,
                    lipHeight = 3.dp,
                    borderWidth = 2.dp,
                    contentPaddingHorizontal = 6.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("${tagPrefix}_$idx"),
                ) {
                    Text(
                        text = title,
                        fontSize = androidx.compose.ui.unit.TextUnit(10.5f, androidx.compose.ui.unit.TextUnitType.Sp),
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        color = if (selected) CanyonVoid else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = CanyonVoid,
                checkedTrackColor = SolarAmber,
            ),
            modifier = Modifier.testTag(tag),
        )
    }
}
