package com.example.ui.proposal

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.CompanyProfile
import com.example.data.model.MonthlyGeneration
import com.example.data.model.PlantCategory
import com.example.domain.ProposalPdfGenerator
import com.example.domain.SolarEngine
import com.example.ui.studio.LabeledSlider
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.HelioCyan
import com.example.ui.theme.PanelOutline
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarGoldBright
import com.example.ui.theme.YieldEmerald
import com.example.viewmodel.HelioGridViewModel
import kotlin.math.roundToInt

@Composable
fun ProposalScreen(
    viewModel: HelioGridViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bundle by viewModel.studioBundle.collectAsStateWithLifecycle()
    val companyProfile by viewModel.companyProfile.collectAsStateWithLifecycle()
    val config = bundle.config
    val sim = bundle.simulation
    val elec = bundle.electrical
    val fin = bundle.financial

    var showBrandingDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "India ROI & PDF Proposal",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Branded as ${companyProfile.companyName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SolarGoldBright
                )
            }
            OutlinedButton(
                onClick = { showBrandingDialog = true },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("edit_branding_button")
            ) {
                Icon(Icons.Default.Business, contentDescription = "Company Branding", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Branding")
            }
        }

        // Primary PDF Generation CTA
        Button(
            onClick = {
                val res = ProposalPdfGenerator.generateAndShareProposal(
                    context = context,
                    config = config,
                    sim = sim,
                    electrical = elec,
                    finance = fin,
                    company = companyProfile
                )
                res.fold(
                    onSuccess = { viewModel.postBanner("2-Page Branded PDF Proposal ready to share!") },
                    onFailure = { viewModel.postBanner("PDF export error: ${it.localizedMessage}") }
                )
            },
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SolarAmber,
                contentColor = Color(0xFF1A1000)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("export_pdf_proposal_button")
        ) {
            Icon(Icons.Default.PictureAsPdf, contentDescription = "Export PDF", modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Generate & Share Branded PDF Proposal",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        // Plant Category Selector (Residential Subsidy / Commercial AD / Hybrid)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PlantCategory.entries.forEach { cat ->
                FilterChip(
                    selected = config.category == cat,
                    onClick = { viewModel.updateDesign { it.copy(category = cat) } },
                    label = { Text(cat.label, maxLines = 1) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Hero Financial Breakdown Card
        Surface(
            color = SlateSurface,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, SolarAmber.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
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
                    Column {
                        Text("NET CUSTOMER INVESTMENT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = SolarEngine.formatInr(fin.netInvestmentInr),
                            style = MaterialTheme.typography.displayLarge,
                            color = YieldEmerald
                        )
                    }
                    Surface(
                        color = YieldEmerald.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text("PAYBACK", style = MaterialTheme.typography.labelSmall, color = YieldEmerald)
                            Text(
                                text = "${String.format("%.1f", fin.paybackYears)} Yrs",
                                style = MaterialTheme.typography.titleLarge,
                                color = YieldEmerald,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                HorizontalDivider(color = PanelOutline.copy(alpha = 0.5f))

                FinanceRow("Gross System Cost", SolarEngine.formatInr(fin.grossSystemCostInr), MaterialTheme.colorScheme.onSurface)
                FinanceRow(fin.benefitLabel, "- ${SolarEngine.formatInr(fin.subsidyOrTaxBenefitInr)}", YieldEmerald)
                FinanceRow("Year-1 Bill Savings", "${SolarEngine.formatInr(fin.year1SavingsInr)} / yr (${SolarEngine.formatInr(fin.monthlyAvgSavingsInr)}/mo)", SolarGoldBright)
                FinanceRow("25-Year Total Savings", SolarEngine.formatInr(fin.lifetime25YrSavingsInr), HelioCyan)
                FinanceRow("25-Year Net Profit • IRR", "${SolarEngine.formatInr(fin.lifetime25YrNetProfitInr)} • ${String.format("%.1f", fin.irrPercent)}%", YieldEmerald)
            }
        }

        // 12-Month Generation Forecast Chart
        Surface(
            color = SlateSurface,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, PanelOutline.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = "Monthly Yield", tint = SolarGoldBright, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("12-Month Solar Yield (kWh)", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "${String.format("%,d", fin.annualGenerationKwh.roundToInt())} kWh/yr",
                        style = MaterialTheme.typography.labelMedium,
                        color = SolarGoldBright
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                MonthlyYieldBarChart(
                    data = fin.monthlyBreakdown,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                )
            }
        }

        // Tariff & Cost Sliders
        Surface(
            color = SlateSurface,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, PanelOutline.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Pricing & DISCOM Tariff Controls", style = MaterialTheme.typography.titleMedium)
                LabeledSlider(
                    label = "Customer Electricity Tariff",
                    valueText = "₹${String.format("%.1f", config.tariffInrPerKwh)} / kWh",
                    value = config.tariffInrPerKwh.toFloat(),
                    range = 4f..16f,
                    onChange = { v -> viewModel.updateDesign { it.copy(tariffInrPerKwh = v.toDouble()) } }
                )
                LabeledSlider(
                    label = "Turnkey EPC Price per Watt",
                    valueText = "₹${config.costPerWattInr.roundToInt()} / W",
                    value = config.costPerWattInr.toFloat(),
                    range = 34f..85f,
                    onChange = { v -> viewModel.updateDesign { it.copy(costPerWattInr = v.toDouble()) } }
                )
            }
        }

        // Environmental Impact Banner
        Surface(
            color = DeepObsidian,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, YieldEmerald.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Eco, contentDescription = "Carbon Offset", tint = YieldEmerald, modifier = Modifier.size(32.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "${String.format("%.1f", fin.co2OffsetTonnes25Yr)} Tonnes CO₂ Offset (25 Yrs)",
                        style = MaterialTheme.typography.titleSmall,
                        color = YieldEmerald,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Equivalent to planting ${fin.equivalentTreesPlanted} mature trees in ${config.cityName}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showBrandingDialog) {
        CompanyBrandingDialog(
            profile = companyProfile,
            onDismiss = { showBrandingDialog = false },
            onSave = { name, phone, email, city, tariff, costW ->
                viewModel.saveCompanyBranding(name, phone, email, city, tariff, costW)
                showBrandingDialog = false
            }
        )
    }
}

@Composable
private fun MonthlyYieldBarChart(
    data: List<MonthlyGeneration>,
    modifier: Modifier = Modifier
) {
    val maxVal = (data.maxOfOrNull { it.kwh } ?: 1.0).coerceAtLeast(1.0)
    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val slotW = size.width / data.size.coerceAtLeast(1)
            val barW = (slotW * 0.58f).coerceAtLeast(6f)
            data.forEachIndexed { idx, item ->
                val frac = (item.kwh / maxVal).toFloat().coerceIn(0.05f, 1f)
                val bh = size.height * frac
                val x = idx * slotW + (slotW - barW) / 2f
                val y = size.height - bh
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(SolarGoldBright, SolarAmber, Color(0xFFB45309))
                    ),
                    topLeft = Offset(x, y),
                    size = Size(barW, bh),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            data.forEach { m ->
                Text(
                    text = m.monthShort.take(1),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun FinanceRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelLarge, color = valueColor, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun CompanyBrandingDialog(
    profile: CompanyProfile,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Double, Double) -> Unit
) {
    var name by remember { mutableStateOf(profile.companyName) }
    var phone by remember { mutableStateOf(profile.installerPhone) }
    var email by remember { mutableStateOf(profile.installerEmail) }
    var city by remember { mutableStateOf(profile.city) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("EPC Company Proposal Branding") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(120) },
                    label = { Text("Company Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.take(30) },
                    label = { Text("Sales Phone") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it.take(120) },
                    label = { Text("Sales Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it.take(60) },
                    label = { Text("HQ City") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name,
                        phone,
                        email,
                        city,
                        profile.defaultTariff,
                        profile.defaultCostPerWatt
                    )
                },
                modifier = Modifier.testTag("save_branding_button")
            ) {
                Text("Save Branding")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
