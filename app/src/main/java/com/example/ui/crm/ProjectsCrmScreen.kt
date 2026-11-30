package com.example.ui.crm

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SolarPower
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ProjectStage
import com.example.data.model.SolarProject
import com.example.data.model.UiState
import com.example.domain.SolarEngine
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.HelioCyan
import com.example.ui.theme.PanelOutline
import com.example.ui.theme.ShadeCrimson
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarGoldBright
import com.example.ui.theme.YieldEmerald
import com.example.viewmodel.HelioGridViewModel

@Composable
fun ProjectsCrmScreen(
    viewModel: HelioGridViewModel,
    userEmail: String?,
    onOpenInStudio: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val projectsState by viewModel.projectsState.collectAsStateWithLifecycle()
    var selectedStageFilter by remember { mutableStateOf<ProjectStage?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var projectToDelete by remember { mutableStateOf<SolarProject?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header with Account & Sign Out
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Solar CRM & Projects",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = userEmail ?: "Cloud Synced Workspace",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = {
                        viewModel.startNewBlankProject()
                        onOpenInStudio()
                    },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("new_project_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "New Project", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New")
                }
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.size(48.dp).testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "Sign Out",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Search Box
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search client, project or city...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("crm_search_input")
        )

        // Stage Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedStageFilter == null,
                onClick = { selectedStageFilter = null },
                label = { Text("All Stages") }
            )
            ProjectStage.entries.forEach { st ->
                FilterChip(
                    selected = selectedStageFilter == st,
                    onClick = { selectedStageFilter = if (selectedStageFilter == st) null else st },
                    label = { Text(st.label) }
                )
            }
        }

        when (val state = projectsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = SolarAmber)
                }
            }
            is UiState.Error -> {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
            is UiState.Success -> {
                val allProjects = state.data
                val totalKw = allProjects.sumOf { it.estimatedKw }
                val totalValueInr = allProjects.sumOf { it.estimatedKw * 1000.0 * it.costPerWattInr }

                // Pipeline KPI Summary
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CrmStatBox("PROJECTS", "${allProjects.size}", HelioCyan, Modifier.weight(1f))
                    CrmStatBox("PIPELINE kW", "${String.format("%.1f", totalKw)} kWp", SolarGoldBright, Modifier.weight(1f))
                    CrmStatBox("EST. VALUE", SolarEngine.formatInr(totalValueInr), YieldEmerald, Modifier.weight(1f))
                }

                val filtered = allProjects.filter { p ->
                    val matchesStage = selectedStageFilter == null || p.parsedStage() == selectedStageFilter
                    val q = searchQuery.trim()
                    val matchesQuery = q.isBlank() ||
                        p.projectName.contains(q, ignoreCase = true) ||
                        p.clientName.contains(q, ignoreCase = true) ||
                        p.cityName.contains(q, ignoreCase = true)
                    matchesStage && matchesQuery
                }

                if (filtered.isEmpty()) {
                    Surface(
                        color = SlateSurface,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, PanelOutline.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.SolarPower,
                                contentDescription = "No projects yet",
                                tint = SolarAmber,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (allProjects.isEmpty()) "No Cloud Projects Yet" else "No Matching Projects",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Design a rooftop in Studio 3D and tap Save to track leads, proposals & installations here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(filtered, key = { it.id }) { project ->
                            ProjectCrmCard(
                                project = project,
                                onOpenInStudio = {
                                    viewModel.loadProjectIntoStudio(project)
                                    onOpenInStudio()
                                },
                                onAdvanceStage = { nextStage ->
                                    viewModel.updateStage(project.id, nextStage)
                                },
                                onDelete = { projectToDelete = project }
                            )
                        }
                    }
                }
            }
        }
    }

    val deleting = projectToDelete
    if (deleting != null) {
        AlertDialog(
            onDismissRequest = { projectToDelete = null },
            title = { Text("Delete Solar Project?") },
            text = { Text("Remove '${deleting.projectName}' permanently from your cloud CRM?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteProject(deleting.id)
                        projectToDelete = null
                    }
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { projectToDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ProjectCrmCard(
    project: SolarProject,
    onOpenInStudio: () -> Unit,
    onAdvanceStage: (ProjectStage) -> Unit,
    onDelete: () -> Unit
) {
    val stage = project.parsedStage()
    val stageColor = when (stage) {
        ProjectStage.LEAD -> HelioCyan
        ProjectStage.SURVEY -> SolarGoldBright
        ProjectStage.PROPOSAL -> SolarAmber
        ProjectStage.WON -> YieldEmerald
        ProjectStage.INSTALLED -> YieldEmerald
    }

    Surface(
        color = SlateSurface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, PanelOutline.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenInStudio)
            .testTag("crm_project_card_${project.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = project.projectName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${project.clientName} • ${project.cityName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = stageColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = stage.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = stageColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "${String.format("%.2f", project.estimatedKw)} kWp",
                    style = MaterialTheme.typography.labelLarge,
                    color = SolarGoldBright,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${project.panelCount} Panels",
                    style = MaterialTheme.typography.labelMedium,
                    color = HelioCyan
                )
                Text(
                    text = "Shade ${String.format("%.1f", project.shadingLossPct)}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val nextStage = ProjectStage.entries.getOrNull(stage.ordinal + 1)
                    if (nextStage != null) {
                        Surface(
                            color = DeepObsidian,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .border(1.dp, PanelOutline, RoundedCornerShape(8.dp))
                                .clickable { onAdvanceStage(nextStage) }
                        ) {
                            Text(
                                text = "Move → ${nextStage.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = YieldEmerald,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }

                    Surface(
                        color = SolarAmber.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.clickable(onClick = onOpenInStudio)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open in 3D Studio", tint = SolarGoldBright, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Open 3D", style = MaterialTheme.typography.labelSmall, color = SolarGoldBright)
                        }
                    }
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete Project", tint = ShadeCrimson, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun CrmStatBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        color = SlateSurface,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.border(1.dp, PanelOutline.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleSmall, color = color, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}
