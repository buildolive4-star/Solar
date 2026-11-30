package com.example.ui.estimate

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.CompanyProfile
import com.example.data.model.PlantCategory
import com.example.domain.ProposalPdfGenerator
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
fun EstimateScreen(
    viewModel: HelioGridViewModel,
    modifier: Modifier = Modifier
) {
    val bundle by viewModel.studioBundle.collectAsStateWithLifecycle()
    val company by viewModel.companyProfile.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val config = bundle.config
    val sim = bundle.simulation
    val elec = bundle.electrical
    val fin = bundle.financial

    var showCompanyDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DaylightBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Company Branding Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Cost & Savings", style = MaterialTheme.typography.headlineSmall, color = InkDark)
                Text(
                    text = "${String.format("%.1f", sim.systemDcKw)} kW Plant • ${sim.totalPanels} Panels • ${config.cityName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
            }
            OutlinedButton(
                onClick = { showCompanyDialog = true },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CrispDivider),
                modifier = Modifier.testTag("edit_company_button")
            ) {
                Icon(Icons.Filled.Business, contentDescription = null, tint = InkBody, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Company", color = InkDark, style = MaterialTheme.typography.labelMedium)
            }
        }

        // Plant Type Chips: Home / Business / Hybrid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PlantCategory.entries.forEach { cat ->
                FilterChip(
                    selected = config.category == cat,
                    onClick = { viewModel.updateDesign { it.copy(category = cat) } },
                    label = { Text(cat.label, fontWeight = FontWeight.SemiBold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SolarWarmSoft,
                        selectedLabelColor = SolarOrange
                    ),
                    modifier = Modifier.testTag("category_${cat.name}")
                )
            }
        }

        // Hero Net Cost & Savings Summary Card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
            border = BorderStroke(1.dp, CrispDivider),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Price Breakdown", style = MaterialTheme.typography.titleMedium, color = InkDark)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SavingsGreenSoft
                    ) {
                        Text(
                            text = "Payback ${String.format("%.1f", fin.paybackYears)} Yrs",
                            style = MaterialTheme.typography.labelMedium,
                            color = SavingsGreen,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }

                PriceLine("Total System Cost", SolarEngine.formatInr(fin.grossSystemCostInr), InkDark)
                PriceLine(
                    fin.benefitLabel,
                    "- ${SolarEngine.formatInr(fin.subsidyOrTaxBenefitInr)}",
                    SavingsGreen
                )
                HorizontalDivider(color = CrispDivider)

                // Final Net Cost Highlight
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SolarWarmSoft,
                    border = BorderStroke(1.dp, SolarOrangeBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Final Net Cost", style = MaterialTheme.typography.titleSmall, color = InkDark)
                            Text("After subsidy / tax benefit", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        }
                        Text(
                            text = SolarEngine.formatInr(fin.netInvestmentInr),
                            style = MaterialTheme.typography.headlineSmall,
                            color = SolarOrange,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // 3 Savings Highlights
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HighlightPill(
                        icon = Icons.Filled.Savings,
                        title = "Monthly Save",
                        value = SolarEngine.formatInr(fin.monthlyAvgSavingsInr),
                        tint = SavingsGreen,
                        bg = SavingsGreenSoft,
                        modifier = Modifier.weight(1f)
                    )
                    HighlightPill(
                        icon = Icons.Filled.Bolt,
                        title = "25-Yr Savings",
                        value = SolarEngine.formatInr(fin.lifetime25YrSavingsInr),
                        tint = SkyBluePrimary,
                        bg = SkyBlueSoft,
                        modifier = Modifier.weight(1f)
                    )
                    HighlightPill(
                        icon = Icons.Filled.Eco,
                        title = "Trees Saved",
                        value = "${fin.equivalentTreesPlanted}",
                        tint = SavingsGreen,
                        bg = SavingsGreenSoft,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Primary 1-Tap PDF Proposal Button
        Button(
            onClick = {
                val res = ProposalPdfGenerator.generateAndShareProposal(
                    context = context,
                    config = config,
                    sim = sim,
                    electrical = elec,
                    finance = fin,
                    company = company
                )
                res.fold(
                    onSuccess = { viewModel.postBanner("PDF Proposal ready to share") },
                    onFailure = { viewModel.postBanner(it.localizedMessage ?: "PDF export failed") }
                )
            },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SolarOrange,
                contentColor = Color.White
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("export_pdf_button")
        ) {
            Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Download / Share PDF Quote",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        // Simple Rate Adjustments Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
            border = BorderStroke(1.dp, CrispDivider),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Adjust Rates", style = MaterialTheme.typography.titleSmall, color = InkDark)
                RateSliderRow(
                    label = "Electricity Unit Rate",
                    valueText = "₹${String.format("%.1f", config.tariffInrPerKwh)} / unit",
                    value = config.tariffInrPerKwh.toFloat(),
                    range = 4.0f..16.0f,
                    onChange = { v -> viewModel.updateDesign { it.copy(tariffInrPerKwh = v.toDouble()) } },
                    tag = "tariff_slider"
                )
                RateSliderRow(
                    label = "Solar Installation Rate",
                    valueText = "₹${config.costPerWattInr.roundToInt()} / Watt",
                    value = config.costPerWattInr.toFloat(),
                    range = 35.0f..85.0f,
                    onChange = { v -> viewModel.updateDesign { it.copy(costPerWattInr = v.toDouble()) } },
                    tag = "cost_per_watt_slider"
                )
            }
        }

        // Simple 12-Month Electricity Generation Chart
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
            border = BorderStroke(1.dp, CrispDivider),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Monthly Units Generated", style = MaterialTheme.typography.titleSmall, color = InkDark)
                    Text(
                        text = "${fin.monthlyAvgGenerationKwh.roundToInt()} units/mo avg",
                        style = MaterialTheme.typography.labelMedium,
                        color = SkyBluePrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                val maxKwh = (fin.monthlyBreakdown.maxOfOrNull { it.kwh } ?: 1.0).coerceAtLeast(1.0)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(124.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    fin.monthlyBreakdown.forEach { m ->
                        val frac = (m.kwh / maxKwh).toFloat().coerceIn(0.10f, 1.0f)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.76f)
                                    .fillMaxHeight(frac * 0.80f)
                                    .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                    .background(SolarAmber)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = m.monthShort.take(1),
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted
                            )
                        }
                    }
                }
            }
        }

        // Simplified Included Equipment Summary
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
            border = BorderStroke(1.dp, CrispDivider),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("What's Included", style = MaterialTheme.typography.titleSmall, color = InkDark)
                Text(
                    text = "Inverter: ${String.format("%.1f", elec.inverterRatingKw)} kW (${elec.phaseType}) • ${elec.stringCount} String(s)",
                    style = MaterialTheme.typography.bodySmall,
                    color = SkyBluePrimary,
                    fontWeight = FontWeight.SemiBold
                )
                HorizontalDivider(color = CrispDivider)
                elec.bomItems.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = SavingsGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(item.category, style = MaterialTheme.typography.bodyMedium, color = InkDark, fontWeight = FontWeight.Medium)
                                Text(
                                    text = item.quantity,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Text(
                            text = SolarEngine.formatInr(item.estimatedCostInr),
                            style = MaterialTheme.typography.labelLarge,
                            color = InkDark,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }

    if (showCompanyDialog) {
        CompanyDetailsDialog(
            profile = company,
            onDismiss = { showCompanyDialog = false },
            onSave = { name, phone, email, city ->
                viewModel.saveCompanyBranding(
                    companyName = name,
                    phone = phone,
                    email = email,
                    city = city,
                    defaultTariff = config.tariffInrPerKwh,
                    defaultCostPerWatt = config.costPerWattInr
                )
                showCompanyDialog = false
            }
        )
    }
}

@Composable
private fun PriceLine(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = InkBody)
        Text(value, style = MaterialTheme.typography.titleSmall, color = valueColor, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun HighlightPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    value: String,
    tint: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Text(title, style = MaterialTheme.typography.labelSmall, color = InkMuted, maxLines = 1)
            Text(value, style = MaterialTheme.typography.titleSmall, color = InkDark, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private fun RateSliderRow(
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
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = InkBody)
            Text(valueText, style = MaterialTheme.typography.labelLarge, color = SolarOrange, fontWeight = FontWeight.Bold)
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
fun CompanyDetailsDialog(
    profile: CompanyProfile,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(profile.companyName) }
    var phone by remember { mutableStateOf(profile.installerPhone) }
    var email by remember { mutableStateOf(profile.installerEmail) }
    var city by remember { mutableStateOf(profile.city) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhiteSurface,
        title = { Text("Your Company Details", color = InkDark) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Printed on your PDF solar quotes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Company Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone / WhatsApp") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text("City") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, phone, email, city) },
                colors = ButtonDefaults.buttonColors(containerColor = SolarOrange, contentColor = Color.White)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = InkMuted)
            }
        }
    )
}
