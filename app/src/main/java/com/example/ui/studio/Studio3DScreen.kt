package com.example.ui.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import com.example.data.model.RoofObstacle
import com.example.data.model.RoofType
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.HelioCyan
import com.example.ui.theme.PanelOutline
import com.example.ui.theme.ShadeCrimson
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarGoldBright
import com.example.ui.theme.YieldEmerald
import com.example.viewmodel.HelioGridViewModel
import kotlin.math.roundToInt

private val monthLabels = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

@Composable
fun Studio3DScreen(
    viewModel: HelioGridViewModel,
    modifier: Modifier = Modifier
) {
    val bundle by viewModel.studioBundle.collectAsStateWithLifecycle()
    val sunAnimating by viewModel.sunAnimating.collectAsStateWithLifecycle()
    val selectedObstacleId by viewModel.selectedObstacleId.collectAsStateWithLifecycle()
    val savingProject by viewModel.savingProject.collectAsStateWithLifecycle()

    val config = bundle.config
    val sim = bundle.simulation

    var is3DMode by remember { mutableStateOf(true) }
    var yawDeg by remember { mutableFloatStateOf(-32f) }
    var pitchDeg by remember { mutableFloatStateOf(46f) }
    var zoomScale by remember { mutableFloatStateOf(1.0f) }
    var activeControlTab by remember { mutableIntStateOf(0) } // 0=Roof, 1=Panels, 2=Obstacles
    var showSaveDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Row with Active Project & Cloud Save
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = config.projectName,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${config.cityName} • ${config.roofType.label} • ${config.clientName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = { showSaveDialog = true },
                enabled = !savingProject,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier.testTag("save_project_button")
            ) {
                if (savingProject) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Icon(Icons.Default.CloudUpload, contentDescription = "Save to Cloud", modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save")
            }
        }

        // Live KPI Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StudioKpiBadge(
                label = "CAPACITY",
                value = "${String.format("%.2f", sim.systemDcKw)} kWp",
                accent = SolarAmber,
                modifier = Modifier.weight(1f)
            )
            StudioKpiBadge(
                label = "PANELS",
                value = "${sim.totalPanels} Nos",
                accent = HelioCyan,
                modifier = Modifier.weight(1f)
            )
            StudioKpiBadge(
                label = "SHADE LOSS",
                value = "${String.format("%.1f", sim.annualShadingLossPct)}%",
                accent = if (sim.annualShadingLossPct > 8.0) ShadeCrimson else YieldEmerald,
                modifier = Modifier.weight(1f)
            )
            StudioKpiBadge(
                label = "PITCH",
                value = "${String.format("%.1f", sim.interRowPitchM)} m",
                accent = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
        }

        // Interactive 3D / 2D Rooftop CAD Viewport
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, PanelOutline, RoundedCornerShape(20.dp))
        ) {
            SolarRoof3DCanvas(
                config = config,
                simulation = sim,
                is3DMode = is3DMode,
                yawDeg = yawDeg,
                pitchDeg = pitchDeg,
                zoomScale = zoomScale,
                selectedObstacleId = selectedObstacleId,
                onOrbitDrag = { dYaw, dPitch ->
                    yawDeg = (yawDeg + dYaw) % 360f
                    pitchDeg = (pitchDeg + dPitch).coerceIn(18f, 82f)
                }
            )

            // Top-right 3D/2D & Zoom Controls
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.End
            ) {
                Surface(
                    color = DeepObsidian.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .border(1.dp, PanelOutline, RoundedCornerShape(12.dp))
                        .clickable { is3DMode = !is3DMode }
                        .testTag("toggle_3d_2d_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.ViewInAr,
                            contentDescription = "Toggle 3D or 2D View",
                            tint = if (is3DMode) SolarGoldBright else HelioCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (is3DMode) "3D ISO" else "2D PLAN",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    MiniCanvasAction(
                        icon = Icons.Default.ZoomIn,
                        contentDescription = "Zoom In",
                        onClick = { zoomScale = (zoomScale + 0.15f).coerceAtMost(1.8f) }
                    )
                    MiniCanvasAction(
                        icon = Icons.Default.ZoomOut,
                        contentDescription = "Zoom Out",
                        onClick = { zoomScale = (zoomScale - 0.15f).coerceAtLeast(0.6f) }
                    )
                    MiniCanvasAction(
                        icon = Icons.Default.Refresh,
                        contentDescription = "Reset Camera",
                        onClick = {
                            yawDeg = -32f
                            pitchDeg = 46f
                            zoomScale = 1.0f
                        }
                    )
                }
            }

            // Bottom-left hint & Auto-Optimize button
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = DeepObsidian.copy(alpha = 0.82f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = if (is3DMode) "Drag to Orbit 3D • ${sim.shadedPanels} Shaded" else "2D Plan View • ${sim.shadedPanels} Shaded",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Surface(
                    color = if (config.excludeShadedMode) YieldEmerald.copy(alpha = 0.25f) else SolarAmber.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .border(
                            1.dp,
                            if (config.excludeShadedMode) YieldEmerald else SolarAmber,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { viewModel.toggleExcludeShadedMode() }
                        .testTag("auto_optimize_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoFixHigh,
                            contentDescription = "Auto Optimize Shading",
                            tint = if (config.excludeShadedMode) YieldEmerald else SolarGoldBright,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (config.excludeShadedMode) "Shade-Free ON" else "Auto-Optimize",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Sun Path & Shading Simulator Card
        Surface(
            color = SlateSurface,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, PanelOutline.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.WbSunny,
                            contentDescription = "Sun Simulation",
                            tint = SolarGoldBright,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Sun Path & Shadow Simulator",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${formatHour(config.sunHour)} • Alt ${sim.sunPosition.altitudeDeg.roundToInt()}° • Az ${sim.sunPosition.azimuthDeg.roundToInt()}°",
                                style = MaterialTheme.typography.labelSmall,
                                color = SolarGoldBright
                            )
                        }
                    }

                    IconButton(
                        onClick = { viewModel.toggleSunAnimation() },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(SolarAmber.copy(alpha = 0.18f))
                            .testTag("sun_play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (sunAnimating) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (sunAnimating) "Pause Sun Sweep" else "Play Sun Sweep",
                            tint = SolarGoldBright
                        )
                    }
                }

                Slider(
                    value = config.sunHour.toFloat(),
                    onValueChange = { hr ->
                        viewModel.stopSunAnimation()
                        viewModel.updateDesign { it.copy(sunHour = hr.toDouble()) }
                    },
                    valueRange = 6.5f..17.5f,
                    colors = SliderDefaults.colors(
                        thumbColor = SolarGoldBright,
                        activeTrackColor = SolarAmber
                    ),
                    modifier = Modifier.testTag("sun_hour_slider")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(monthLabels.indices.toList()) { idx ->
                        val monthNum = idx + 1
                        val selected = config.sunMonth == monthNum
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.updateDesign { it.copy(sunMonth = monthNum) } },
                            label = { Text(monthLabels[idx], style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SolarAmber.copy(alpha = 0.24f),
                                selectedLabelColor = SolarGoldBright
                            )
                        )
                    }
                }
            }
        }

        // Studio Control Panel Switcher (Roof & City | Panels & Tilt | 3D Obstacles)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Roof & City", "Panels & Tilt", "Obstacles (${config.obstacles.size})").forEachIndexed { idx, label ->
                val selected = activeControlTab == idx
                Surface(
                    color = if (selected) SolarAmber.copy(alpha = 0.2f) else SlateSurface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .border(
                            1.dp,
                            if (selected) SolarAmber else PanelOutline.copy(alpha = 0.6f),
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { activeControlTab = idx }
                        .testTag("studio_subtab_$idx")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) SolarGoldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Active Control Panel Card
        Surface(
            color = SlateSurface,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, PanelOutline.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (activeControlTab) {
                    0 -> RoofAndCityControls(viewModel = viewModel)
                    1 -> PanelAndTiltControls(viewModel = viewModel)
                    2 -> ObstaclesControls(
                        viewModel = viewModel,
                        obstacles = config.obstacles,
                        selectedId = selectedObstacleId
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showSaveDialog) {
        SaveProjectDialog(
            initialProjectName = config.projectName,
            initialClientName = config.clientName,
            initialPhone = config.clientPhone,
            initialNotes = config.notes,
            isUpdate = !config.activeProjectId.isNullOrBlank(),
            onDismiss = { showSaveDialog = false },
            onConfirm = { pName, cName, phone, stage, notes ->
                viewModel.saveActiveProject(pName, cName, phone, stage, notes)
                showSaveDialog = false
            }
        )
    }
}

@Composable
private fun RoofAndCityControls(viewModel: HelioGridViewModel) {
    val bundle by viewModel.studioBundle.collectAsStateWithLifecycle()
    val config = bundle.config

    Text("Indian City (Latitude & Irradiance)", style = MaterialTheme.typography.titleSmall)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        IndiaCities.all.forEach { city ->
            FilterChip(
                selected = config.cityName == city.name,
                onClick = { viewModel.selectCity(city.name) },
                label = { Text(city.name) }
            )
        }
    }

    Text("Roof Structure Type", style = MaterialTheme.typography.titleSmall)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        RoofType.entries.forEach { type ->
            FilterChip(
                selected = config.roofType == type,
                onClick = { viewModel.updateDesign { it.copy(roofType = type) } },
                label = { Text(type.label, maxLines = 1) }
            )
        }
    }

    LabeledSlider(
        label = "Roof Length (E-W)",
        valueText = "${String.format("%.1f", config.roofLengthM)} m",
        value = config.roofLengthM.toFloat(),
        range = 5f..40f,
        onChange = { v -> viewModel.updateDesign { it.copy(roofLengthM = v.toDouble()) } }
    )
    LabeledSlider(
        label = "Roof Width (N-S)",
        valueText = "${String.format("%.1f", config.roofWidthM)} m",
        value = config.roofWidthM.toFloat(),
        range = 5f..35f,
        onChange = { v -> viewModel.updateDesign { it.copy(roofWidthM = v.toDouble()) } }
    )
    if (config.roofType == RoofType.FLAT_RCC) {
        LabeledSlider(
            label = "Parapet Wall Height",
            valueText = "${String.format("%.1f", config.parapetHeightM)} m",
            value = config.parapetHeightM.toFloat(),
            range = 0f..2.2f,
            onChange = { v -> viewModel.updateDesign { it.copy(parapetHeightM = v.toDouble()) } }
        )
    }
}

@Composable
private fun PanelAndTiltControls(viewModel: HelioGridViewModel) {
    val bundle by viewModel.studioBundle.collectAsStateWithLifecycle()
    val config = bundle.config

    Text("PV Module Technology & Rating", style = MaterialTheme.typography.titleSmall)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PanelCatalog.modules.forEach { mod ->
            FilterChip(
                selected = config.panelWattageW == mod.wattageW,
                onClick = { viewModel.updateDesign { it.copy(panelWattageW = mod.wattageW) } },
                label = { Text("${mod.wattageW}W ${mod.technology}") }
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text("Portrait Orientation", style = MaterialTheme.typography.titleSmall)
            Text(
                text = if (config.portraitOrientation) "Vertical mounting (standard RCC)" else "Landscape mounting (wind-reduced)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = config.portraitOrientation,
            onCheckedChange = { portrait -> viewModel.updateDesign { it.copy(portraitOrientation = portrait) } }
        )
    }

    LabeledSlider(
        label = "Module Tilt Angle",
        valueText = "${config.tiltDeg.roundToInt()}°",
        value = config.tiltDeg.toFloat(),
        range = 5f..45f,
        onChange = { v -> viewModel.updateDesign { it.copy(tiltDeg = v.toDouble()) } }
    )
    LabeledSlider(
        label = "Array Azimuth (180° = South)",
        valueText = "${config.azimuthDeg.roundToInt()}°",
        value = config.azimuthDeg.toFloat(),
        range = 90f..270f,
        onChange = { v -> viewModel.updateDesign { it.copy(azimuthDeg = v.toDouble()) } }
    )
}

@Composable
private fun ObstaclesControls(
    viewModel: HelioGridViewModel,
    obstacles: List<RoofObstacle>,
    selectedId: String?
) {
    Text("Add 3D Roof Obstacle", style = MaterialTheme.typography.titleSmall)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ObstacleType.entries.forEach { type ->
            OutlinedButton(
                onClick = { viewModel.addObstacle(type) },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("add_obstacle_${type.name.lowercase()}")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add ${type.label}", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(type.label, style = MaterialTheme.typography.labelMedium)
            }
        }
    }

    if (obstacles.isEmpty()) {
        Text(
            text = "No rooftop obstacles added. Tap any obstacle above to simulate real shadows.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    } else {
        obstacles.forEach { obs ->
            val isSelected = obs.id == selectedId
            Surface(
                color = if (isSelected) ElevatedSlate else DeepObsidian,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (isSelected) SolarAmber else PanelOutline.copy(alpha = 0.5f),
                        RoundedCornerShape(12.dp)
                    )
                    .clickable { viewModel.selectObstacle(if (isSelected) null else obs.id) }
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(obs.label, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "H: ${String.format("%.1f", obs.heightM)}m • Size: ${String.format("%.1f", obs.widthM)}×${String.format("%.1f", obs.depthM)}m",
                                style = MaterialTheme.typography.labelSmall,
                                color = HelioCyan
                            )
                        }
                        IconButton(
                            onClick = { viewModel.removeObstacle(obs.id) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove Obstacle", tint = ShadeCrimson)
                        }
                    }

                    if (isSelected) {
                        LabeledSlider(
                            label = "Position X (East-West)",
                            valueText = "${(obs.xNorm * 100).roundToInt()}%",
                            value = obs.xNorm.toFloat(),
                            range = 0.1f..0.9f,
                            onChange = { v -> viewModel.updateObstacle(obs.id) { it.copy(xNorm = v.toDouble()) } }
                        )
                        LabeledSlider(
                            label = "Position Y (North-South)",
                            valueText = "${(obs.yNorm * 100).roundToInt()}%",
                            value = obs.yNorm.toFloat(),
                            range = 0.1f..0.9f,
                            onChange = { v -> viewModel.updateObstacle(obs.id) { it.copy(yNorm = v.toDouble()) } }
                        )
                        LabeledSlider(
                            label = "Obstacle Height",
                            valueText = "${String.format("%.1f", obs.heightM)} m",
                            value = obs.heightM.toFloat(),
                            range = 0.8f..6.0f,
                            onChange = { v -> viewModel.updateObstacle(obs.id) { it.copy(heightM = v.toDouble()) } }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SaveProjectDialog(
    initialProjectName: String,
    initialClientName: String,
    initialPhone: String,
    initialNotes: String,
    isUpdate: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, ProjectStage, String) -> Unit
) {
    var projectName by remember { mutableStateOf(initialProjectName) }
    var clientName by remember { mutableStateOf(initialClientName) }
    var phone by remember { mutableStateOf(initialPhone) }
    var notes by remember { mutableStateOf(initialNotes) }
    var stage by remember { mutableStateOf(ProjectStage.SURVEY) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isUpdate) "Update Cloud Project" else "Save Design to Cloud CRM") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = projectName,
                    onValueChange = { projectName = it.take(120) },
                    label = { Text("Project Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("save_project_name_input")
                )
                OutlinedTextField(
                    value = clientName,
                    onValueChange = { clientName = it.take(100) },
                    label = { Text("Client Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("save_client_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.take(30) },
                    label = { Text("Client Phone (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Pipeline Stage", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ProjectStage.entries.forEach { st ->
                        FilterChip(
                            selected = stage == st,
                            onClick = { stage = st },
                            label = { Text(st.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(500) },
                    label = { Text("Site Notes") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(projectName, clientName, phone, stage, notes) },
                modifier = Modifier.testTag("confirm_save_project_button")
            ) {
                Text(if (isUpdate) "Update" else "Save Project")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun StudioKpiBadge(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SlateSurface,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.border(1.dp, PanelOutline.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MiniCanvasAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Surface(
        color = DeepObsidian.copy(alpha = 0.86f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .size(38.dp)
            .border(1.dp, PanelOutline, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = SolarGoldBright)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = HelioCyan,
                activeTrackColor = HelioCyan
            )
        )
    }
}

private fun formatHour(hour: Double): String {
    val h = hour.toInt()
    val m = ((hour - h) * 60).roundToInt()
    val suffix = if (h >= 12) "PM" else "AM"
    val h12 = when {
        h == 0 -> 12
        h > 12 -> h - 12
        else -> h
    }
    return String.format("%d:%02d %s", h12, m, suffix)
}
