package com.example.ui.engineering

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ElectricalServices
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ElectricalDesign
import com.example.domain.SolarEngine
import com.example.ui.theme.CadGridLine
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.HelioCyan
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.PanelOutline
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarGoldBright
import com.example.ui.theme.YieldEmerald
import com.example.viewmodel.HelioGridViewModel
import kotlin.math.roundToInt

@Composable
fun EngineeringScreen(
    viewModel: HelioGridViewModel,
    modifier: Modifier = Modifier
) {
    val bundle by viewModel.studioBundle.collectAsStateWithLifecycle()
    val config = bundle.config
    val sim = bundle.simulation
    val elec = bundle.electrical

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Electrical Engineering & SLD",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Auto-engineered Single Line Diagram, MPPT stringing, IEC cable sizing & itemized BOM for ${config.projectName}.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Single Line Diagram (SLD) Interactive Schematic Card
        Surface(
            color = DeepObsidian,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, PanelOutline, RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.ElectricalServices, contentDescription = "SLD", tint = HelioCyan, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Single Line Diagram (SLD)", style = MaterialTheme.typography.titleMedium)
                    }
                    Surface(
                        color = YieldEmerald.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = elec.phaseType,
                            style = MaterialTheme.typography.labelSmall,
                            color = YieldEmerald,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                SingleLineDiagramCanvas(
                    dcKw = sim.systemDcKw,
                    electrical = elec,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MidnightVoid)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SldLegendPill("DC Bus (${elec.stringVmpV.roundToInt()}V)", SolarAmber)
                    SldLegendPill("AC Bus (${if (elec.inverterRatingKw <= 5.0) "230V" else "415V"})", HelioCyan)
                    SldLegendPill("${elec.earthingPits}× Earth + LA", YieldEmerald)
                }
            }
        }

        // Stringing & Inverter Telemetry Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            EngMetricCard(
                title = "INVERTER RATING",
                main = "${String.format("%.1f", elec.inverterRatingKw)} kW",
                detail = "DC:AC ${String.format("%.2f", elec.dcAcRatio)} • ${elec.mpptCount} MPPT",
                accent = SolarAmber,
                modifier = Modifier.weight(1f)
            )
            EngMetricCard(
                title = "ARRAY STRINGING",
                main = "${elec.stringCount} × ${elec.panelsPerString}",
                detail = "Cold Voc ${elec.stringVocColdV.roundToInt()}V • Imp ${String.format("%.1f", elec.stringCurrentA)}A",
                accent = HelioCyan,
                modifier = Modifier.weight(1f)
            )
        }

        // Cable Sizing & Voltage Drop Card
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Cable, contentDescription = "Cable Sizing", tint = SolarGoldBright, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("AC / DC Wire Sizing & Voltage Drop", style = MaterialTheme.typography.titleMedium)
                }

                WireSpecRow(
                    label = "DC Solar Cable",
                    spec = elec.dcCableSpec,
                    vDropPct = elec.dcVoltageDropPct,
                    limitPct = 1.5
                )
                HorizontalDivider(color = PanelOutline.copy(alpha = 0.4f))
                WireSpecRow(
                    label = "AC Output Cable",
                    spec = elec.acCableSpec,
                    vDropPct = elec.acVoltageDropPct,
                    limitPct = 2.0
                )
                if (elec.batteryKwh > 0.0) {
                    HorizontalDivider(color = PanelOutline.copy(alpha = 0.4f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Hybrid LiFePO4 Bank", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "${String.format("%.1f", elec.batteryKwh)} kWh (48V BMS)",
                            style = MaterialTheme.typography.labelMedium,
                            color = YieldEmerald
                        )
                    }
                }
            }
        }

        // Bill of Materials (BOM) Table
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
                        Icon(Icons.Default.Inventory2, contentDescription = "BOM", tint = YieldEmerald, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Bill of Materials (BOM)", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "${elec.bomItems.size} Items",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                elec.bomItems.forEachIndexed { idx, item ->
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.category,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = item.specification,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Qty: ${item.quantity}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HelioCyan
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = SolarEngine.formatInr(item.estimatedCostInr),
                                style = MaterialTheme.typography.labelLarge,
                                color = SolarGoldBright,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    if (idx < elec.bomItems.lastIndex) {
                        HorizontalDivider(color = PanelOutline.copy(alpha = 0.35f))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun SingleLineDiagramCanvas(
    dcKw: Double,
    electrical: ElectricalDesign,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.padding(10.dp)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val busY = h * 0.42f

            // Subtle engineering grid
            val step = 28f
            var gx = 0f
            while (gx < w) {
                drawLine(CadGridLine.copy(alpha = 0.25f), Offset(gx, 0f), Offset(gx, h), 1f)
                gx += step
            }
            var gy = 0f
            while (gy < h) {
                drawLine(CadGridLine.copy(alpha = 0.25f), Offset(0f, gy), Offset(w, gy), 1f)
                gy += step
            }

            // 5 schematic node centers across width
            val xs = listOf(w * 0.11f, w * 0.30f, w * 0.50f, w * 0.70f, w * 0.89f)
            val boxW = w * 0.15f
            val boxH = 54f

            // DC Lines (PV -> DCDB -> Inverter)
            drawLine(SolarAmber, Offset(xs[0] + boxW / 2, busY), Offset(xs[1] - boxW / 2, busY), strokeWidth = 3.5f)
            drawLine(SolarAmber, Offset(xs[1] + boxW / 2, busY), Offset(xs[2] - boxW / 2, busY), strokeWidth = 3.5f)

            // AC Lines (Inverter -> ACDB -> Net Meter/Grid)
            drawLine(HelioCyan, Offset(xs[2] + boxW / 2, busY), Offset(xs[3] - boxW / 2, busY), strokeWidth = 3.5f)
            drawLine(HelioCyan, Offset(xs[3] + boxW / 2, busY), Offset(xs[4] - boxW / 2, busY), strokeWidth = 3.5f)

            // Earthing dashed green bus below
            val earthY = h * 0.82f
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
            drawLine(YieldEmerald, Offset(xs[0], earthY), Offset(xs[3], earthY), strokeWidth = 2f, pathEffect = dashEffect)
            listOf(xs[0], xs[1], xs[2], xs[3]).forEach { ex ->
                drawLine(YieldEmerald, Offset(ex, busY + boxH / 2), Offset(ex, earthY), strokeWidth = 1.6f, pathEffect = dashEffect)
                // Ground symbol
                drawLine(YieldEmerald, Offset(ex - 9f, earthY + 6f), Offset(ex + 9f, earthY + 6f), strokeWidth = 2f)
                drawLine(YieldEmerald, Offset(ex - 5f, earthY + 11f), Offset(ex + 5f, earthY + 11f), strokeWidth = 2f)
            }

            // Draw Node Blocks
            val nodeColors = listOf(SolarAmber, SolarAmber, HelioCyan, HelioCyan, YieldEmerald)
            xs.forEachIndexed { i, cx ->
                val rectTopLeft = Offset(cx - boxW / 2, busY - boxH / 2)
                drawRoundRect(
                    color = DeepObsidian,
                    topLeft = rectTopLeft,
                    size = Size(boxW, boxH),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                drawRoundRect(
                    color = nodeColors[i],
                    topLeft = rectTopLeft,
                    size = Size(boxW, boxH),
                    cornerRadius = CornerRadius(10f, 10f),
                    style = Stroke(width = 2.2f)
                )
            }
        }

        // Crisp Compose labels aligned over the 5 SLD blocks
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center)
                .padding(bottom = 26.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            SldNodeLabel("PV ARRAY", "${String.format("%.1f", dcKw)}kW", SolarGoldBright)
            SldNodeLabel("DCDB", "SPD+MCB", SolarGoldBright)
            SldNodeLabel("INVERTER", "${String.format("%.1f", electrical.inverterRatingKw)}kW", HelioCyan)
            SldNodeLabel("ACDB", "RCBO", HelioCyan)
            SldNodeLabel("NET MTR", "GRID", YieldEmerald)
        }
    }
}

@Composable
private fun SldNodeLabel(title: String, sub: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold)
        Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun SldLegendPill(text: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Bolt, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(3.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun EngMetricCard(
    title: String,
    main: String,
    detail: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SlateSurface,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.border(1.dp, PanelOutline.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            Text(main, style = MaterialTheme.typography.headlineMedium, color = accent, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun WireSpecRow(
    label: String,
    spec: String,
    vDropPct: Double,
    limitPct: Double
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            Text(spec, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "Voltage drop check",
                tint = if (vDropPct <= limitPct) YieldEmerald else SolarAmber,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "ΔV ${String.format("%.2f", vDropPct)}%",
                style = MaterialTheme.typography.labelMedium,
                color = if (vDropPct <= limitPct) YieldEmerald else SolarAmber
            )
        }
    }
}
