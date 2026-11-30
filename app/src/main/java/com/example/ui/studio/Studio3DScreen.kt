package com.example.ui.studio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.IndiaCities
import com.example.data.model.ObstacleType
import com.example.data.model.PanelCatalog
import com.example.data.model.ProjectStage
import com.example.data.model.RoofType
import com.example.domain.SolarEngine
import com.example.ui.theme.CrispDivider
import com.example.ui.theme.DaylightBackground
import com.example.ui.theme.InkBody
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.SavingsGreen
import com.example.ui.theme.SavingsGreenSoft
import com.example.ui.theme.SkyBluePrimary
import com.example.ui.theme.SkyBlueSoft
import com.example.ui.theme.SoftCloudSurface
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarOrange
import com.example.ui.theme.SolarOrangeBorder
import com.example.ui.theme.SolarWarmSoft
import com.example.viewmodel.HelioGridViewModel
import kotlin.math.roundToInt

@Composable
fun Studio3DScreen(
    viewModel: HelioGridViewModel,
    modifier: Modifier = Modifier
) {
    val bundle by viewModel.studioBundle.collectAsStateWithLifecycle()
    val sunAnimating by viewModel.sunAnimating.collectAsStateWithLifecycle()
    val selectedObsId by viewModel.selectedObstacleId.collectAsStateWithLifecycle()
    val savingProject by viewModel.savingProject.collectAsStateWithLifecycle()

    val config = bundle.config
    val sim = bundle.simulation
    val fin = bundle.financial

    var cameraYaw by remember { mutableFloatStateOf(32f) }
    var cameraPitch by remember { mutableFloatStateOf(36f) }
    var zoomScale by remember { mutableFloatStateOf(1.06f) }
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Roof, 1 = Panels, 2 = Obstacles
    var showSaveDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DaylightBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Simple Clean Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = config.projectName,
                    style = MaterialTheme.typography.titleLarge,
                    color = InkDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${config.cityName} • ${config.roofType.label} (${config.roofLengthM.roundToInt()}m × ${config.roofWidthM.roundToInt()}m)",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = { showSaveDialog = true },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SolarOrange,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier.testTag("save_project_button")
            ) {
                Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save", fontWeight = FontWeight.SemiBold)
            }
        }

        // 3 Simple At-a-Glance Summary Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SimpleStatCard(
                label = "System Size",
                value = "${String.format("%.1f", sim.systemDcKw)} kW",
                accent = SolarOrange,
                bg = SolarWarmSoft,
                modifier = Modifier.weight(1f)
            )
            SimpleStatCard(
                label = "Solar Panels",
                value = "${sim.totalPanels} Nos",
                accent = SkyBluePrimary,
                bg = SkyBlueSoft,
                modifier = Modifier.weight(1f)
            )
            SimpleStatCard(
                label = "Monthly Save",
                value = SolarEngine.formatInr(fin.monthlyAvgSavingsInr),
                accent = SavingsGreen,
                bg = SavingsGreenSoft,
                modifier = Modifier.weight(1f)
            )
        }

        // Bright Architectural 3D Viewport Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
            border = BorderStroke(1.dp, CrispDivider),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(335.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                SolarRoof3DCanvas(
                    config = config,
                    simulation = sim,
                    cameraYawDeg = cameraYaw,
                    cameraPitchDeg = cameraPitch,
                    zoomScale = zoomScale,
                    selectedObstacleId = selectedObsId,
                    onOrbitDelta = { dyaw, dpitch ->
                        cameraYaw = (cameraYaw + dyaw) % 360f
                        cameraPitch = (cameraPitch + dpitch).coerceIn(16f, 88f)
                    },
                    modifier = Modifier.testTag("solar_3d_canvas")
                )

                // Top-Left 1-Tap Camera Presets
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CameraPill(
                        label = "Front 3D",
                        selected = cameraPitch in 26f..48f && cameraYaw in 10f..60f,
                        onClick = { cameraYaw = 32f; cameraPitch = 36f; zoomScale = 1.06f },
                        modifier = Modifier.testTag("camera_front_3d")
                    )
                    CameraPill(
                        label = "Side 3D",
                        selected = cameraYaw !in 10f..60f && cameraPitch < 75f,
                        onClick = { cameraYaw = -48f; cameraPitch = 34f; zoomScale = 1.04f },
                        modifier = Modifier.testTag("camera_side_3d")
                    )
                    CameraPill(
                        label = "Top 2D",
                        selected = cameraPitch >= 75f,
                        onClick = { cameraYaw = 0f; cameraPitch = 88f; zoomScale = 1.0f },
                        modifier = Modifier.testTag("camera_top_2d")
                    )
                }

                // Bottom-Left: Remove Shade Toggle + Drag Hint
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = { viewModel.toggleExcludeShadedMode() },
                        shape = RoundedCornerShape(20.dp),
                        color = if (config.excludeShadedMode) SolarOrange else PureWhiteSurface.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, if (config.excludeShadedMode) SolarOrange else CrispDivider),
                        modifier = Modifier.testTag("auto_optimize_shade_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.AutoAwesome,
                                contentDescription = "Hide shaded panels",
                                tint = if (config.excludeShadedMode) Color.White else SolarOrange,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (config.excludeShadedMode) "Shade Removed" else "Remove Shade (${sim.shadedPanels})",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (config.excludeShadedMode) Color.White else InkDark,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Bottom-Right: Zoom Controls
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = PureWhiteSurface.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, CrispDivider)
                    ) {
                        IconButton(
                            onClick = { zoomScale = (zoomScale - 0.14f).coerceIn(0.65f, 1.9f) },
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("zoom_out_button")
                        ) {
                            Icon(Icons.Filled.Remove, contentDescription = "Zoom out", tint = InkDark, modifier = Modifier.size(18.dp))
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = PureWhiteSurface.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, CrispDivider)
                    ) {
                        IconButton(
                            onClick = { zoomScale = (zoomScale + 0.14f).coerceIn(0.65f, 1.9f) },
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("zoom_in_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Zoom in", tint = InkDark, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Simple Sun Shadow Slider Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
            border = BorderStroke(1.dp, CrispDivider),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            onClick = { viewModel.toggleSunAnimation() },
                            shape = CircleShape,
                            color = SolarWarmSoft,
                            border = BorderStroke(1.dp, SolarOrangeBorder),
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("sun_play_pause_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (sunAnimating) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (sunAnimating) "Pause sun" else "Play sun shadow",
                                    tint = SolarOrange,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Sun Shadow • ${formatHour(config.sunHour)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = InkDark
                            )
                            Text(
                                text = "Drag to rotate 3D roof • Slide to test shadow",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (sim.instantShadingLossPct > 12.0) SolarWarmSoft else SavingsGreenSoft
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.WbSunny,
                                contentDescription = null,
                                tint = if (sim.instantShadingLossPct > 12.0) SolarOrange else SavingsGreen,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${String.format("%.0f", 100.0 - sim.instantShadingLossPct)}% Sun",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (sim.instantShadingLossPct > 12.0) SolarOrange else SavingsGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Slider(
                    value = config.sunHour.toFloat(),
                    onValueChange = { h -> viewModel.updateDesign { it.copy(sunHour = h.toDouble()) } },
                    valueRange = 7.0f..17.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = SolarOrange,
                        activeTrackColor = SolarAmber,
                        inactiveTrackColor = SoftCloudSurface
                    ),
                    modifier = Modifier.testTag("sun_hour_slider")
                )
            }
        }

        // 1-Tap Quick Rooftop Presets (Beginner Friendly!)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Quick Size:", style = MaterialTheme.typography.labelMedium, color = InkMuted)
            listOf(3, 5, 10, 20).forEach { kw ->
                Surface(
                    onClick = { viewModel.applyQuickSizePreset(kw) },
                    shape = RoundedCornerShape(10.dp),
                    color = PureWhiteSurface,
                    border = BorderStroke(1.dp, CrispDivider),
                    modifier = Modifier.testTag("preset_${kw}kw")
                ) {
                    Text(
                        text = "$kw kW",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkDark,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // Simple 3-Option Editor Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(SoftCloudSurface)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("Roof Size", "Panels", "Obstacles (${config.obstacles.size})").forEachIndexed { idx, label ->
                val selected = activeTab == idx
                Surface(
                    onClick = { activeTab = idx },
                    shape = RoundedCornerShape(9.dp),
                    color = if (selected) PureWhiteSurface else Color.Transparent,
                    shadowElevation = if (selected) 1.dp else 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("studio_tab_$idx")
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) SolarOrange else InkBody,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Editor Panel Content
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
            border = BorderStroke(1.dp, CrispDivider),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (activeTab) {
                    0 -> {
                        // Roof Type
                        Text("Roof Style", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RoofType.entries.forEach { rt ->
                                FilterChip(
                                    selected = config.roofType == rt,
                                    onClick = { viewModel.updateDesign { it.copy(roofType = rt) } },
                                    label = { Text(rt.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SolarWarmSoft,
                                        selectedLabelColor = SolarOrange
                                    ),
                                    modifier = Modifier.testTag("roof_type_${rt.name}")
                                )
                            }
                        }

                        // Simple Length & Width Sliders
                        CleanSliderRow(
                            label = "Roof Length",
                            valueText = "${config.roofLengthM.roundToInt()} m (${(config.roofLengthM * 3.28).roundToInt()} ft)",
                            value = config.roofLengthM.toFloat(),
                            range = 5f..30f,
                            onChange = { v -> viewModel.updateDesign { it.copy(roofLengthM = v.toDouble()) } },
                            tag = "roof_length_slider"
                        )
                        CleanSliderRow(
                            label = "Roof Width",
                            valueText = "${config.roofWidthM.roundToInt()} m (${(config.roofWidthM * 3.28).roundToInt()} ft)",
                            value = config.roofWidthM.toFloat(),
                            range = 4f..24f,
                            onChange = { v -> viewModel.updateDesign { it.copy(roofWidthM = v.toDouble()) } },
                            tag = "roof_width_slider"
                        )

                        // City Selector
                        Text("City", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(IndiaCities.all) { city ->
                                FilterChip(
                                    selected = config.cityName == city.name,
                                    onClick = { viewModel.selectCity(city.name) },
                                    label = { Text(city.name) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SkyBlueSoft,
                                        selectedLabelColor = SkyBluePrimary
                                    )
                                )
                            }
                        }
                    }

                    1 -> {
                        // Panel Wattage
                        Text("Panel Power", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(PanelCatalog.modules) { mod ->
                                FilterChip(
                                    selected = config.panelWattageW == mod.wattageW,
                                    onClick = { viewModel.updateDesign { it.copy(panelWattageW = mod.wattageW) } },
                                    label = { Text("${mod.wattageW}W") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SolarWarmSoft,
                                        selectedLabelColor = SolarOrange
                                    ),
                                    modifier = Modifier.testTag("panel_${mod.wattageW}w")
                                )
                            }
                        }

                        // Orientation
                        Text("Panel Layout", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = config.portraitOrientation,
                                onClick = { viewModel.updateDesign { it.copy(portraitOrientation = true) } },
                                label = { Text("Vertical (Portrait)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SkyBlueSoft,
                                    selectedLabelColor = SkyBluePrimary
                                )
                            )
                            FilterChip(
                                selected = !config.portraitOrientation,
                                onClick = { viewModel.updateDesign { it.copy(portraitOrientation = false) } },
                                label = { Text("Horizontal (Landscape)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SkyBlueSoft,
                                    selectedLabelColor = SkyBluePrimary
                                )
                            )
                        }

                        CleanSliderRow(
                            label = "Panel Tilt Angle",
                            valueText = "${config.tiltDeg.roundToInt()}°",
                            value = config.tiltDeg.toFloat(),
                            range = 5f..40f,
                            onChange = { v -> viewModel.updateDesign { it.copy(tiltDeg = v.toDouble()) } },
                            tag = "panel_tilt_slider"
                        )
                    }

                    else -> {
                        Text("Add Roof Obstacles", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ObstacleType.entries) { type ->
                                Surface(
                                    onClick = { viewModel.addObstacle(type) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = SolarWarmSoft,
                                    border = BorderStroke(1.dp, SolarOrangeBorder),
                                    modifier = Modifier.testTag("add_obstacle_${type.name}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = null, tint = SolarOrange, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(type.label, style = MaterialTheme.typography.labelMedium, color = InkDark)
                                    }
                                }
                            }
                        }

                        if (config.obstacles.isEmpty()) {
                            Text(
                                text = "No obstacles on roof — full area is open for solar panels.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                        } else {
                            config.obstacles.forEach { obs ->
                                val isSelected = obs.id == selectedObsId
                                Surface(
                                    onClick = { viewModel.selectObstacle(if (isSelected) null else obs.id) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) SolarWarmSoft else SoftCloudSurface,
                                    border = BorderStroke(1.dp, if (isSelected) SolarOrange else CrispDivider),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(obs.label, style = MaterialTheme.typography.titleSmall, color = InkDark)
                                                Text(
                                                    text = "Height ${String.format("%.1f", obs.heightM)}m • Tap to move",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = InkMuted
                                                )
                                            }
                                            IconButton(
                                                onClick = { viewModel.removeObstacle(obs.id) },
                                                modifier = Modifier.testTag("delete_obs_${obs.id}")
                                            ) {
                                                Icon(Icons.Filled.Delete, contentDescription = "Remove obstacle", tint = InkMuted)
                                            }
                                        }
                                        if (isSelected) {
                                            CleanSliderRow(
                                                label = "Move Left / Right",
                                                valueText = "${(obs.xNorm * 100).roundToInt()}%",
                                                value = obs.xNorm.toFloat(),
                                                range = 0.08f..0.92f,
                                                onChange = { v -> viewModel.updateObstacle(obs.id) { it.copy(xNorm = v.toDouble()) } },
                                                tag = "obs_x_slider"
                                            )
                                            CleanSliderRow(
                                                label = "Move Back / Front",
                                                valueText = "${(obs.yNorm * 100).roundToInt()}%",
                                                value = obs.yNorm.toFloat(),
                                                range = 0.08f..0.92f,
                                                onChange = { v -> viewModel.updateObstacle(obs.id) { it.copy(yNorm = v.toDouble()) } },
                                                tag = "obs_y_slider"
                                            )
                                            CleanSliderRow(
                                                label = "Height",
                                                valueText = "${String.format("%.1f", obs.heightM)} m",
                                                value = obs.heightM.toFloat(),
                                                range = 0.6f..6.0f,
                                                onChange = { v -> viewModel.updateObstacle(obs.id) { it.copy(heightM = v.toDouble()) } },
                                                tag = "obs_h_slider"
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }

    if (showSaveDialog) {
        SaveDesignDialog(
            initialProjectName = config.projectName,
            initialClientName = config.clientName,
            initialClientPhone = config.clientPhone,
            initialNotes = config.notes,
            saving = savingProject,
            onDismiss = { showSaveDialog = false },
            onSave = { pName, cName, cPhone, notes ->
                viewModel.saveActiveProject(pName, cName, cPhone, ProjectStage.LEAD, notes)
                showSaveDialog = false
            }
        )
    }
}

@Composable
private fun SimpleStatCard(
    label: String,
    value: String,
    accent: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = PureWhiteSurface,
        border = BorderStroke(1.dp, CrispDivider),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = InkMuted, maxLines = 1)
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(bg)
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CameraPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) InkDark else PureWhiteSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, if (selected) InkDark else CrispDivider),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) Color.White else InkDark,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun CleanSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
    tag: String
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = InkBody)
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
                color = SolarOrange,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = SolarOrange,
                activeTrackColor = SolarOrange,
                inactiveTrackColor = SoftCloudSurface
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun SaveDesignDialog(
    initialProjectName: String,
    initialClientName: String,
    initialClientPhone: String,
    initialNotes: String,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    var projectName by remember { mutableStateOf(initialProjectName) }
    var clientName by remember { mutableStateOf(initialClientName) }
    var clientPhone by remember { mutableStateOf(initialClientPhone) }
    var notes by remember { mutableStateOf(initialNotes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhiteSurface,
        title = { Text("Save Solar Design", color = InkDark) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = projectName,
                    onValueChange = { projectName = it },
                    label = { Text("Design Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("save_project_name_input")
                )
                OutlinedTextField(
                    value = clientName,
                    onValueChange = { clientName = it },
                    label = { Text("Customer Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("save_client_name_input")
                )
                OutlinedTextField(
                    value = clientPhone,
                    onValueChange = { clientPhone = it },
                    label = { Text("Mobile Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(projectName, clientName, clientPhone, notes) },
                enabled = !saving,
                colors = ButtonDefaults.buttonColors(containerColor = SolarOrange, contentColor = Color.White),
                modifier = Modifier.testTag("confirm_save_project_button")
            ) {
                Text(if (saving) "Saving..." else "Save Design")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = InkMuted)
            }
        }
    )
}

private fun formatHour(hour: Double): String {
    val h = hour.toInt()
    val m = ((hour - h) * 60).roundToInt()
    val ampm = if (h >= 12) "PM" else "AM"
    val h12 = when {
        h == 0 -> 12
        h > 12 -> h - 12
        else -> h
    }
    return String.format("%d:%02d %s", h12, m, ampm)
}
