package com.example.domain

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.CompanyProfile
import com.example.data.model.ElectricalDesign
import com.example.data.model.FinancialAnalysis
import com.example.data.model.SolarSimulationResult
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt

object ProposalPdfGenerator {

    fun generateAndShareProposal(
        context: Context,
        config: StudioDesignConfig,
        sim: SolarSimulationResult,
        electrical: ElectricalDesign,
        finance: FinancialAnalysis,
        company: CompanyProfile
    ): Result<File> {
        return try {
            val pdf = PdfDocument()
            val pageWidth = 595 // A4 points (72 dpi)
            val pageHeight = 842

            // Page 1: Executive Summary, 2D Roof Layout Schematic, KPIs & Financial Breakdown
            val page1Info = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = pdf.startPage(page1Info)
            drawPage1(page1.canvas, pageWidth, pageHeight, config, sim, electrical, finance, company)
            pdf.finishPage(page1)

            // Page 2: Electrical Spec, Monthly Generation Profile & Itemized Bill of Materials
            val page2Info = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 2).create()
            val page2 = pdf.startPage(page2Info)
            drawPage2(page2.canvas, pageWidth, pageHeight, config, sim, electrical, finance, company)
            pdf.finishPage(page2)

            val outDir = File(context.cacheDir, "proposals").apply { mkdirs() }
            val safeName = config.projectName
                .replace(Regex("[^a-zA-Z0-9_-]"), "_")
                .take(40)
                .ifBlank { "Solar_Proposal" }
            val pdfFile = File(outDir, "${safeName}_Proposal.pdf")
            FileOutputStream(pdfFile).use { fos ->
                pdf.writeTo(fos)
            }
            pdf.close()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_SUBJECT,
                    "Solar Rooftop Proposal - ${config.projectName} (${String.format("%.2f", sim.systemDcKw)} kWp)"
                )
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Namaste ${config.clientName},\n\nPlease find attached your customized ${String.format("%.2f", sim.systemDcKw)} kWp Rooftop Solar Engineering & ROI Proposal prepared by ${company.companyName}."
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share Solar Proposal PDF"))
            Result.success(pdfFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun drawPage1(
        canvas: Canvas,
        w: Int,
        h: Int,
        config: StudioDesignConfig,
        sim: SolarSimulationResult,
        electrical: ElectricalDesign,
        finance: FinancialAnalysis,
        company: CompanyProfile
    ) {
        val navyDark = Color.parseColor("#0B132B")
        val slateCard = Color.parseColor("#F1F5F9")
        val amber = Color.parseColor("#D97706")
        val emerald = Color.parseColor("#059669")
        val textDark = Color.parseColor("#0F172A")
        val textMuted = Color.parseColor("#475569")

        val bgPaint = Paint().apply { color = Color.WHITE }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Top Header Banner
        val headerPaint = Paint().apply { color = navyDark }
        canvas.drawRect(0f, 0f, w.toFloat(), 116f, headerPaint)
        val accentStripe = Paint().apply { color = amber }
        canvas.drawRect(0f, 112f, w.toFloat(), 116f, accentStripe)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 11f
        }
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FBBF24")
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        canvas.drawText(company.companyName.ifBlank { "HelioGrid Solar EPC" }, 32f, 44f, titlePaint)
        canvas.drawText("SOLAR ROOFTOP 3D DESIGN & FINANCIAL PROPOSAL", 32f, 64f, badgePaint)
        val contactLine = listOf(company.city, company.installerPhone, company.installerEmail)
            .filter { it.isNotBlank() }
            .joinToString("  •  ")
        canvas.drawText(contactLine.ifBlank { "Turnkey Solar Engineering Studio" }, 32f, 88f, subtitlePaint)

        val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
        subtitlePaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("Date: $dateStr", w - 32f, 44f, subtitlePaint)
        canvas.drawText("${String.format("%.2f", sim.systemDcKw)} kWp ${config.category.label}", w - 32f, 64f, subtitlePaint)
        subtitlePaint.textAlign = Paint.Align.LEFT

        // Client Details Strip
        var y = 134f
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = slateCard }
        canvas.drawRoundRect(RectF(32f, y, w - 32f, y + 66f), 8f, 8f, cardPaint)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMuted
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textDark
            textSize = 12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        canvas.drawText("PREPARED FOR", 46f, y + 20f, labelPaint)
        canvas.drawText(config.clientName, 46f, y + 38f, valuePaint)
        canvas.drawText(config.clientPhone.ifBlank { config.cityName }, 46f, y + 54f, labelPaint)

        canvas.drawText("PROJECT & SITE", 230f, y + 20f, labelPaint)
        canvas.drawText(config.projectName.take(30), 230f, y + 38f, valuePaint)
        canvas.drawText("${config.cityName} • ${config.roofType.label} (${config.roofLengthM.roundToInt()}m × ${config.roofWidthM.roundToInt()}m)", 230f, y + 54f, labelPaint)

        // 4 KPI Cards
        y += 84f
        val kpis = listOf(
            Triple("SYSTEM CAPACITY", "${String.format("%.2f", sim.systemDcKw)} kWp", "${sim.totalPanels} × ${config.panelWattageW}W"),
            Triple("ANNUAL YIELD", "${String.format("%,d", finance.annualGenerationKwh.roundToInt())} kWh", "Shade loss ${String.format("%.1f", sim.annualShadingLossPct)}%"),
            Triple("NET INVESTMENT", SolarEngine.formatInr(finance.netInvestmentInr), "After ${finance.benefitLabel.take(16)}"),
            Triple("PAYBACK PERIOD", "${String.format("%.1f", finance.paybackYears)} Yrs", "IRR ~${String.format("%.1f", finance.irrPercent)}%")
        )
        val kpiW = (w - 64f - 24f) / 4f
        kpis.forEachIndexed { i, (title, mainVal, sub) ->
            val left = 32f + i * (kpiW + 8f)
            canvas.drawRoundRect(RectF(left, y, left + kpiW, y + 66f), 8f, 8f, cardPaint)
            canvas.drawText(title, left + 10f, y + 18f, labelPaint)
            val bigVal = Paint(valuePaint).apply {
                textSize = 14f
                color = if (i == 2 || i == 3) emerald else navyDark
            }
            canvas.drawText(mainVal, left + 10f, y + 39f, bigVal)
            canvas.drawText(sub, left + 10f, y + 55f, labelPaint)
        }

        // 2D Rooftop Engineering Layout Drawing
        y += 86f
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navyDark
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("ROOFTOP PV ARRAY & SHADING SCHEMATIC", 32f, y, sectionPaint)
        y += 10f

        val mapRect = RectF(32f, y, w - 32f, y + 230f)
        val mapBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F172A") }
        canvas.drawRoundRect(mapRect, 10f, 10f, mapBg)
        drawRoofSchematic(canvas, mapRect, config, sim)

        // Financial Summary Table
        y += 252f
        canvas.drawText("INDIA INVESTMENT, SUBSIDY & 25-YEAR ROI SUMMARY", 32f, y, sectionPaint)
        y += 14f

        val rows = listOf(
            "Gross Turnkey Plant Cost (${String.format("%.0f", config.costPerWattInr)} ₹/W)" to SolarEngine.formatInr(finance.grossSystemCostInr),
            finance.benefitLabel to "- ${SolarEngine.formatInr(finance.subsidyOrTaxBenefitInr)}",
            "Net Customer Investment" to SolarEngine.formatInr(finance.netInvestmentInr),
            "Estimated Year-1 Electricity Savings (@ ₹${String.format("%.1f", config.tariffInrPerKwh)}/kWh)" to "${SolarEngine.formatInr(finance.year1SavingsInr)} / yr",
            "25-Year Cumulative Bill Savings (4% Tariff Escalation)" to SolarEngine.formatInr(finance.lifetime25YrSavingsInr),
            "25-Year Net Profit & Environmental Impact" to "${SolarEngine.formatInr(finance.lifetime25YrNetProfitInr)}  •  ${String.format("%.1f", finance.co2OffsetTonnes25Yr)}t CO₂ (${finance.equivalentTreesPlanted} Trees)"
        )

        val rowText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textDark
            textSize = 10.5f
        }
        val rowVal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navyDark
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 1f
        }

        rows.forEachIndexed { idx, (k, v) ->
            if (idx == 2) {
                val hiPaint = Paint().apply { color = Color.parseColor("#ECFDF5") }
                canvas.drawRect(32f, y - 4f, w - 32f, y + 20f, hiPaint)
                rowVal.color = emerald
            } else {
                rowVal.color = navyDark
            }
            canvas.drawText(k, 40f, y + 12f, rowText)
            canvas.drawText(v, w - 40f, y + 12f, rowVal)
            canvas.drawLine(32f, y + 21f, w - 32f, y + 21f, linePaint)
            y += 26f
        }

        // Footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMuted
            textSize = 9f
        }
        canvas.drawText("Generated by HelioGrid Studio • Page 1 of 2", 32f, h - 22f, footerPaint)
    }

    private fun drawRoofSchematic(
        canvas: Canvas,
        bounds: RectF,
        config: StudioDesignConfig,
        sim: SolarSimulationResult
    ) {
        val pad = 26f
        val availW = bounds.width() - pad * 2
        val availH = bounds.height() - pad * 2
        val scale = min(availW / config.roofLengthM.toFloat(), availH / config.roofWidthM.toFloat())
        val roofPxW = config.roofLengthM.toFloat() * scale
        val roofPxH = config.roofWidthM.toFloat() * scale
        val ox = bounds.left + (bounds.width() - roofPxW) / 2f
        val oy = bounds.top + (bounds.height() - roofPxH) / 2f

        val roofFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1E293B") }
        val roofStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRect(ox, oy, ox + roofPxW, oy + roofPxH, roofFill)
        canvas.drawRect(ox, oy, ox + roofPxW, oy + roofPxH, roofStroke)

        // Shadows
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(120, 2, 6, 23)
            style = Paint.Style.FILL
        }
        sim.shadows.forEach { shadow ->
            if (shadow.polygon.size >= 3) {
                val path = Path()
                shadow.polygon.forEachIndexed { idx, pt ->
                    val px = ox + pt.x.toFloat().coerceIn(0f, config.roofLengthM.toFloat()) * scale
                    val py = oy + pt.y.toFloat().coerceIn(0f, config.roofWidthM.toFloat()) * scale
                    if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
                canvas.drawPath(path, shadowPaint)
            }
        }

        // Solar panels
        val panelFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1D4ED8") }
        val panelShadedFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#B91C1C") }
        val panelBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#93C5FD")
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        sim.panels.forEach { p ->
            val left = ox + (p.centerX - p.widthX / 2.0).toFloat() * scale
            val top = oy + (p.centerY - p.depthY / 2.0).toFloat() * scale
            val right = ox + (p.centerX + p.widthX / 2.0).toFloat() * scale
            val bottom = oy + (p.centerY + p.depthY / 2.0).toFloat() * scale
            canvas.drawRect(left, top, right, bottom, if (p.shaded) panelShadedFill else panelFill)
            canvas.drawRect(left, top, right, bottom, panelBorder)
        }

        // Obstacles
        val obsPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F59E0B") }
        config.obstacles.forEach { obs ->
            val cx = ox + (obs.xNorm * config.roofLengthM).toFloat() * scale
            val cy = oy + (obs.yNorm * config.roofWidthM).toFloat() * scale
            val hw = (obs.widthM / 2.0).toFloat() * scale
            val hd = (obs.depthM / 2.0).toFloat() * scale
            canvas.drawRect(cx - hw, cy - hd, cx + hw, cy + hd, obsPaint)
        }

        val legend = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 9f
        }
        canvas.drawText(
            "Azimuth: ${config.azimuthDeg.roundToInt()}° • Tilt: ${config.tiltDeg.roundToInt()}° • Panels: ${sim.totalPanels} (${sim.shadedPanels} shaded) • Pitch: ${String.format("%.2f", sim.interRowPitchM)}m",
            bounds.left + 12f,
            bounds.bottom - 8f,
            legend
        )
    }

    private fun drawPage2(
        canvas: Canvas,
        w: Int,
        h: Int,
        config: StudioDesignConfig,
        sim: SolarSimulationResult,
        electrical: ElectricalDesign,
        finance: FinancialAnalysis,
        company: CompanyProfile
    ) {
        val navyDark = Color.parseColor("#0B132B")
        val textDark = Color.parseColor("#0F172A")
        val textMuted = Color.parseColor("#475569")
        val amber = Color.parseColor("#F59E0B")

        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply { color = Color.WHITE })

        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navyDark
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textDark
            textSize = 10f
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navyDark
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        var y = 46f
        canvas.drawText("MONTHLY SOLAR GENERATION FORECAST (kWh)", 32f, y, sectionPaint)
        y += 14f

        // Bar Chart Box
        val chartRect = RectF(32f, y, w - 32f, y + 145f)
        canvas.drawRoundRect(chartRect, 8f, 8f, Paint().apply { color = Color.parseColor("#F8FAFC") })
        val maxKwh = (finance.monthlyBreakdown.maxOfOrNull { it.kwh } ?: 1.0).coerceAtLeast(1.0)
        val barSlot = (chartRect.width() - 32f) / 12f
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = amber }
        val tinyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMuted
            textSize = 8.5f
            textAlign = Paint.Align.CENTER
        }
        finance.monthlyBreakdown.forEachIndexed { idx, m ->
            val bh = ((m.kwh / maxKwh) * 95.0).toFloat()
            val bx = chartRect.left + 16f + idx * barSlot + 5f
            val bw = barSlot - 10f
            val bottom = chartRect.bottom - 24f
            canvas.drawRoundRect(RectF(bx, bottom - bh, bx + bw, bottom), 3f, 3f, barPaint)
            canvas.drawText(m.monthShort, bx + bw / 2f, chartRect.bottom - 9f, tinyPaint)
            canvas.drawText(m.kwh.roundToInt().toString(), bx + bw / 2f, bottom - bh - 4f, tinyPaint)
        }

        // Electrical Specs
        y += 170f
        canvas.drawText("ELECTRICAL DESIGN & SINGLE-LINE SPECIFICATIONS", 32f, y, sectionPaint)
        y += 18f
        val specs = listOf(
            "Inverter Configuration" to "${String.format("%.1f", electrical.inverterRatingKw)} kW ${electrical.inverterType} (${electrical.phaseType})",
            "Stringing & MPPT" to "${electrical.stringCount} String(s) × ${electrical.panelsPerString} Panels/String • ${electrical.mpptCount} MPPT • DC/AC ${String.format("%.2f", electrical.dcAcRatio)}",
            "DC Voltage & Current" to "Cold Voc: ${electrical.stringVocColdV.roundToInt()} V • Vmp: ${electrical.stringVmpV.roundToInt()} V • Imp: ${String.format("%.1f", electrical.stringCurrentA)} A",
            "DC & AC Cabling" to "${electrical.dcCableSpec} (ΔV ${String.format("%.2f", electrical.dcVoltageDropPct)}%)  |  ${electrical.acCableSpec} (ΔV ${String.format("%.2f", electrical.acVoltageDropPct)}%)"
        )
        specs.forEach { (k, v) ->
            canvas.drawText("$k:", 32f, y, boldPaint)
            canvas.drawText(v, 165f, y, bodyPaint)
            y += 18f
        }

        // Bill of Materials Table
        y += 18f
        canvas.drawText("ITEMIZED BILL OF MATERIALS (BOM)", 32f, y, sectionPaint)
        y += 14f

        canvas.drawRect(32f, y, w - 32f, y + 22f, Paint().apply { color = navyDark })
        val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("COMPONENT", 40f, y + 14f, thPaint)
        canvas.drawText("SPECIFICATION", 160f, y + 14f, thPaint)
        canvas.drawText("QTY", 415f, y + 14f, thPaint)
        thPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("EST. COST", w - 40f, y + 14f, thPaint)
        thPaint.textAlign = Paint.Align.LEFT
        y += 28f

        val linePaint = Paint().apply { color = Color.parseColor("#E2E8F0"); strokeWidth = 1f }
        val rightBold = Paint(boldPaint).apply { textAlign = Paint.Align.RIGHT }
        electrical.bomItems.forEach { item ->
            canvas.drawText(item.category, 40f, y + 11f, boldPaint)
            canvas.drawText(item.specification.take(44), 160f, y + 11f, bodyPaint)
            canvas.drawText(item.quantity.take(18), 415f, y + 11f, bodyPaint)
            canvas.drawText(SolarEngine.formatInr(item.estimatedCostInr), w - 40f, y + 11f, rightBold)
            canvas.drawLine(32f, y + 19f, w - 32f, y + 19f, linePaint)
            y += 25f
        }

        // Warranty & Terms
        y += 18f
        canvas.drawText("STANDARD WARRANTIES & COMMISSIONING TERMS", 32f, y, sectionPaint)
        y += 16f
        val terms = listOf(
            "• 25-Year Linear Power Output Warranty on PV Modules (12-Year Product Warranty).",
            "• 5 to 10-Year Manufacturer Warranty on Solar String / Hybrid Inverter.",
            "• Structure designed for 150 km/h wind speed with hot-dip galvanized / anodized finish.",
            "• Turnkey DISCOM Net-Metering application, subsidy portal filing & safety earthing included."
        )
        terms.forEach { t ->
            canvas.drawText(t, 36f, y, bodyPaint)
            y += 16f
        }

        if (config.notes.isNotBlank()) {
            y += 10f
            canvas.drawText("Site Notes: ${config.notes.take(160)}", 36f, y, bodyPaint)
        }

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMuted
            textSize = 9f
        }
        canvas.drawText("Prepared by ${company.companyName} via HelioGrid Studio • Page 2 of 2", 32f, h - 22f, footerPaint)
    }
}
