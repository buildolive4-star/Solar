package com.example.ui.crm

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.SolarProject
import com.example.data.model.UiState
import com.example.ui.theme.AlertRed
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
import com.example.ui.theme.SolarOrange
import com.example.ui.theme.SolarWarmSoft
import com.example.viewmodel.HelioGridViewModel
import kotlin.math.roundToInt

@Composable
fun ProjectsCrmScreen(
    viewModel: HelioGridViewModel,
    onOpenInStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val projectsState by viewModel.projectsState.collectAsStateWithLifecycle()
    var searchQuery by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DaylightBackground)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Saved Designs", style = MaterialTheme.typography.headlineSmall, color = InkDark)
                Text(
                    text = "Stored safely on this device",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
            }
            Button(
                onClick = {
                    viewModel.startNewBlankProject()
                    onOpenInStudio()
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SolarOrange,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("new_project_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("New Design", fontWeight = FontWeight.SemiBold)
            }
        }

        // Search
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search saved designs or customers...", color = InkMuted) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = InkMuted) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("crm_search_input")
        )

        when (val state = projectsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = SolarOrange)
                }
            }

            is UiState.Error -> {
                Card(
                    colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
                    border = BorderStroke(1.dp, CrispDivider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(state.message, color = AlertRed, modifier = Modifier.padding(16.dp))
                }
            }

            is UiState.Success -> {
                val filtered = remember(state.data, searchQuery) {
                    val q = searchQuery.trim().lowercase()
                    if (q.isEmpty()) state.data else state.data.filter { p ->
                        p.projectName.lowercase().contains(q) ||
                            p.clientName.lowercase().contains(q) ||
                            p.cityName.lowercase().contains(q)
                    }
                }

                if (filtered.isEmpty()) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
                        border = BorderStroke(1.dp, CrispDivider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (state.data.isEmpty()) "No Saved Designs Yet" else "No Matching Designs",
                                style = MaterialTheme.typography.titleMedium,
                                color = InkDark
                            )
                            Text(
                                text = "Tap Save in the 3D Design tab to store any rooftop design here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.id }) { project ->
                            SavedProjectCard(
                                project = project,
                                onOpenIn3D = {
                                    viewModel.loadProjectIntoStudio(project)
                                    onOpenInStudio()
                                },
                                onDelete = { viewModel.deleteProject(project.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedProjectCard(
    project: SolarProject,
    onOpenIn3D: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
        border = BorderStroke(1.dp, CrispDivider),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("project_card_${project.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(project.projectName, style = MaterialTheme.typography.titleMedium, color = InkDark)
                    Text(
                        text = "${project.clientName} • ${project.cityName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
                Surface(shape = RoundedCornerShape(10.dp), color = SolarWarmSoft) {
                    Text(
                        text = "${String.format("%.1f", project.estimatedKw)} kW",
                        style = MaterialTheme.typography.labelLarge,
                        color = SolarOrange,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(shape = RoundedCornerShape(8.dp), color = SkyBlueSoft) {
                    Text(
                        text = "${project.panelCount} Panels",
                        style = MaterialTheme.typography.labelMedium,
                        color = SkyBluePrimary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(shape = RoundedCornerShape(8.dp), color = SoftCloudSurface) {
                    Text(
                        text = "${project.roofLengthM.roundToInt()}m × ${project.roofWidthM.roundToInt()}m",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkBody,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(shape = RoundedCornerShape(8.dp), color = SavingsGreenSoft) {
                    Text(
                        text = project.parsedCategory().label,
                        style = MaterialTheme.typography.labelMedium,
                        color = SavingsGreen,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onOpenIn3D,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SolarOrange, contentColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("open_project_${project.id}")
                ) {
                    Icon(Icons.Filled.ViewInAr, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open in 3D", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_project_${project.id}")
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete design", tint = InkMuted)
                }
            }
        }
    }
}
