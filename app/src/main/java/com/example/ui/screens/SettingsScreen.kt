package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BgMusicTrack
import com.example.data.model.StudioSettings
import com.example.data.model.SubtitleLanguage
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ViralCrimson
import kotlin.math.roundToLong

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: StudioSettings,
    userEmail: String,
    userName: String,
    onSaveSettings: (StudioSettings) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var draft by remember { mutableStateOf(settings) }
    LaunchedEffect(settings) {
        draft = settings
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBase),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Export & Studio Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )

            // Export Specification Card (MP4 • 1080x1920 • 9:16 • H.264 • AAC • 30 FPS)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = ObsidianCard),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.HighQuality,
                            contentDescription = null,
                            tint = ViralCrimson
                        )
                        Text(
                            text = "Video Export Specification",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SpecPill("Format", "MP4")
                        SpecPill("Aspect Ratio", "9:16 Vertical")
                        SpecPill("Video Codec", "H.264 AVC")
                        SpecPill("Audio Codec", "AAC Stereo/Mono")
                    }

                    Text(
                        text = "Output Resolution",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("1080x1920" to "1080×1920 (Full HD)", "720x1280" to "720×1280 (Fast)").forEach { (value, label) ->
                            FilterChip(
                                selected = draft.resolution == value,
                                onClick = { draft = draft.copy(resolution = value) },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ViralCrimson,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    Text(
                        text = "Frame Rate",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(30L to "30 FPS (Standard)", 60L to "60 FPS (Smooth)").forEach { (fps, label) ->
                            FilterChip(
                                selected = draft.fps == fps,
                                onClick = { draft = draft.copy(fps = fps) },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricViolet,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }

            // Studio Defaults & Branding
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = ObsidianCard),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Default Batch & Branding",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Default Batch Size", style = MaterialTheme.typography.titleSmall, color = Color.White)
                            Text("${draft.defaultClipCount} clips", style = MaterialTheme.typography.labelMedium, color = ViralCrimson)
                        }
                        Slider(
                            value = draft.defaultClipCount.toFloat(),
                            onValueChange = { draft = draft.copy(defaultClipCount = it.roundToLong().coerceIn(20L, 30L)) },
                            valueRange = 20f..30f,
                            steps = 9,
                            colors = SliderDefaults.colors(thumbColor = ViralCrimson, activeTrackColor = ViralCrimson)
                        )
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Default Clip Duration", style = MaterialTheme.typography.titleSmall, color = Color.White)
                            Text("${draft.defaultClipDurationSeconds}s", style = MaterialTheme.typography.labelMedium, color = CyanPulse)
                        }
                        Slider(
                            value = draft.defaultClipDurationSeconds.toFloat(),
                            onValueChange = { draft = draft.copy(defaultClipDurationSeconds = it.roundToLong().coerceIn(15L, 60L)) },
                            valueRange = 15f..60f,
                            colors = SliderDefaults.colors(thumbColor = CyanPulse, activeTrackColor = CyanPulse)
                        )
                    }

                    Text("Default Subtitle Language", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SubtitleLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = SubtitleLanguage.fromRaw(draft.defaultSubtitleLanguage) == lang,
                                onClick = { draft = draft.copy(defaultSubtitleLanguage = lang.name) },
                                label = { Text(lang.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricViolet,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = draft.defaultWatermark,
                        onValueChange = { draft = draft.copy(defaultWatermark = it.take(60)) },
                        label = { Text("Global Branding Watermark") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricViolet,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = ObsidianElevated,
                            unfocusedContainerColor = ObsidianElevated
                        )
                    )

                    Text("Default Background Music", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BgMusicTrack.entries.forEach { track ->
                            FilterChip(
                                selected = BgMusicTrack.fromRaw(draft.defaultBgMusic) == track,
                                onClick = { draft = draft.copy(defaultBgMusic = track.name) },
                                label = { Text(track.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ViralCrimson,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    SettingsSwitchRow(
                        label = "Auto Face & Speaker Tracking",
                        checked = draft.autoFaceTracking,
                        onCheckedChange = { draft = draft.copy(autoFaceTracking = it) }
                    )
                    SettingsSwitchRow(
                        label = "Auto Remove Silence",
                        checked = draft.autoRemoveSilence,
                        onCheckedChange = { draft = draft.copy(autoRemoveSilence = it) }
                    )
                    SettingsSwitchRow(
                        label = "Auto Dynamic Zoom Effects",
                        checked = draft.autoZoom,
                        onCheckedChange = { draft = draft.copy(autoZoom = it) }
                    )

                    Button(
                        onClick = { onSaveSettings(draft) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_settings_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = ViralCrimson)
                    ) {
                        Icon(imageVector = Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save Studio Preferences", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Account Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = ObsidianCard),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(ElectricViolet.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = "Signed in creator",
                                tint = ElectricViolet
                            )
                        }
                        Column {
                            Text(
                                text = userName.ifBlank { "Creator Account" },
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                text = userEmail.ifBlank { "Google Sign-In Connected" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onSignOut,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_sign_out),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SpecPill(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = ObsidianElevated,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text = value, style = MaterialTheme.typography.labelMedium, color = NeonEmerald, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.titleSmall, color = Color.White)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBase,
                checkedTrackColor = NeonEmerald
            )
        )
    }
}
