package com.example.domain

import com.example.data.model.BomLineItem
import com.example.data.model.ElectricalDesign
import com.example.data.model.FinancialAnalysis
import com.example.data.model.IndiaCities
import com.example.data.model.IndianCityPreset
import com.example.data.model.MonthlyGeneration
import com.example.data.model.PanelCatalog
import com.example.data.model.PlacedPanel
import com.example.data.model.PlantCategory
import com.example.data.model.ProjectedShadow
import com.example.data.model.RoofObstacle
import com.example.data.model.RoofType
import com.example.data.model.SolarSimulationResult
import com.example.data.model.SunPosition
import com.example.data.model.Vec2
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

data class StudioDesignConfig(
    val activeProjectId: String? = null,
    val projectName: String = "New Rooftop Solar Plant",
    val clientName: String = "Walk-in Client",
    val clientPhone: String = "",
    val cityName: String = "Jaipur",
    val category: PlantCategory = PlantCategory.RESIDENTIAL,
    val roofType: RoofType = RoofType.FLAT_RCC,
    val roofLengthM: Double = 12.0,
    val roofWidthM: Double = 9.0,
    val buildingHeightM: Double = 7.5,
    val parapetHeightM: Double = 1.0,
    val azimuthDeg: Double = 180.0,
    val tiltDeg: Double = 24.0,
    val panelWattageW: Int = 540,
    val portraitOrientation: Boolean = true,
    val tariffInrPerKwh: Double = 8.5,
    val costPerWattInr: Double = 54.0,
    val sunHour: Double = 10.5,
    val sunMonth: Int = 12, // December shows longest realistic winter shadows in India
    val excludeShadedMode: Boolean = false,
    val obstacles: List<RoofObstacle> = listOf(
        RoofObstacle(
            id = "obs_tank_1",
            type = com.example.data.model.ObstacleType.WATER_TANK,
            label = "Overhead Tank",
            xNorm = 0.16,
            yNorm = 0.22,
            widthM = 1.6,
            depthM = 1.6,
            heightM = 2.3
        ),
        RoofObstacle(
            id = "obs_mumty_1",
            type = com.example.data.model.ObstacleType.MUMTY,
            label = "Staircase Mumty",
            xNorm = 0.80,
            yNorm = 0.22,
            widthM = 2.6,
            depthM = 2.4,
            heightM = 2.8
        )
    ),
    val notes: String = ""
)

object SolarEngine {

    private val monthDaysOfYear = intArrayOf(17, 47, 75, 105, 135, 162, 198, 228, 258, 288, 318, 344)
    private val monthShortNames = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

    // Typical Indian irradiance seasonality curve (accounts for summer peak & Jul-Aug monsoon dip)
    private val indiaSeasonalFactors = doubleArrayOf(
        0.92, 1.03, 1.15, 1.21, 1.20, 0.96, 0.78, 0.80, 0.94, 1.05, 0.99, 0.91
    )

    fun computeSunPosition(latitudeDeg: Double, month: Int, hourOfDay: Double): SunPosition {
        val mIndex = (month - 1).coerceIn(0, 11)
        val dayOfYear = monthDaysOfYear[mIndex]
        val latRad = Math.toRadians(latitudeDeg)
        // Cooper's solar declination formula
        val declDeg = 23.45 * sin(Math.toRadians(360.0 * (284 + dayOfYear) / 365.0))
        val declRad = Math.toRadians(declDeg)
        // Hour angle: 0 at solar noon (12:00), negative in morning, positive in afternoon
        val hourAngleDeg = (hourOfDay - 12.0) * 15.0
        val hourAngleRad = Math.toRadians(hourAngleDeg)

        val sinAlt = (sin(latRad) * sin(declRad) + cos(latRad) * cos(declRad) * cos(hourAngleRad)).coerceIn(-1.0, 1.0)
        val altRad = asin(sinAlt)
        val altDeg = Math.toDegrees(altRad)

        if (altDeg <= 2.0) {
            return SunPosition(
                altitudeDeg = max(0.0, altDeg),
                azimuthDeg = if (hourOfDay < 12.0) 90.0 else 270.0,
                hourOfDay = hourOfDay,
                month = month,
                daylightActive = false
            )
        }

        val cosAz = ((sin(declRad) - sin(latRad) * sinAlt) / (cos(latRad) * cos(altRad).coerceAtLeast(0.0001)))
            .coerceIn(-1.0, 1.0)
        var azDeg = Math.toDegrees(acos(cosAz))
        if (hourAngleDeg > 0.0) {
            azDeg = 360.0 - azDeg
        }

        return SunPosition(
            altitudeDeg = altDeg,
            azimuthDeg = azDeg,
            hourOfDay = hourOfDay,
            month = month,
            daylightActive = true
        )
    }

    fun simulateRoofDesign(config: StudioDesignConfig): SolarSimulationResult {
        val city = IndiaCities.byName(config.cityName)
        val module = PanelCatalog.byWattage(config.panelWattageW)
        val sun = computeSunPosition(city.latitudeDeg, config.sunMonth, config.sunHour)

        val panelW = if (config.portraitOrientation) module.widthM else module.lengthM
        val panelD = if (config.portraitOrientation) module.lengthM else module.widthM
        val tiltRad = Math.toRadians(config.tiltDeg.coerceIn(0.0, 55.0))
        val projectedDepth = panelD * cos(tiltRad)
        val panelRiseH = panelD * sin(tiltRad)

        // Minimum winter solstice inter-row pitch (solar altitude around ~36 deg in India at 10am-2pm)
        val interRowGap = if (config.roofType == RoofType.FLAT_RCC) {
            max(0.45, (panelRiseH / tan(Math.toRadians(34.0))).coerceAtMost(2.2))
        } else {
            0.25
        }
        val rowPitch = projectedDepth + interRowGap
        val colGap = 0.08
        val setback = if (config.roofType == RoofType.FLAT_RCC) 0.75 else 0.55

        val shadows = computeShadows(config, sun)

        // Generate candidate grid of solar panels
        val rawPanels = mutableListOf<PlacedPanel>()
        var panelId = 1
        var y = setback + projectedDepth / 2.0
        var rowIdx = 0
        while (y + projectedDepth / 2.0 <= config.roofWidthM - setback + 0.01) {
            var x = setback + panelW / 2.0
            var colIdx = 0
            while (x + panelW / 2.0 <= config.roofLengthM - setback + 0.01) {
                val overlapsObstacle = config.obstacles.any { obs ->
                    val ox = obs.xNorm * config.roofLengthM
                    val oy = obs.yNorm * config.roofWidthM
                    val clearX = (obs.widthM + panelW) / 2.0 + 0.25
                    val clearY = (obs.depthM + projectedDepth) / 2.0 + 0.25
                    abs(x - ox) < clearX && abs(y - oy) < clearY
                }

                if (!overlapsObstacle) {
                    val shadeFrac = estimatePanelShadeFraction(x, y, panelW, projectedDepth, shadows)
                    val isShaded = shadeFrac >= 0.20
                    if (!config.excludeShadedMode || !isShaded) {
                        rawPanels.add(
                            PlacedPanel(
                                id = panelId++,
                                row = rowIdx,
                                col = colIdx,
                                centerX = x,
                                centerY = y,
                                widthX = panelW,
                                depthY = projectedDepth,
                                shaded = isShaded,
                                shadeSeverity = shadeFrac
                            )
                        )
                    }
                }
                x += panelW + colGap
                colIdx++
            }
            y += rowPitch
            rowIdx++
        }

        val totalPanels = rawPanels.size
        val shadedPanels = rawPanels.count { it.shaded }
        val systemDcKw = (totalPanels * module.wattageW) / 1000.0
        val instantShadingLoss = if (totalPanels == 0) 0.0 else {
            (rawPanels.sumOf { it.shadeSeverity } / totalPanels) * 100.0
        }

        // Compute multi-hour annual weighted shading loss (9am, 11am, 1pm, 3pm across Mar/Jun/Dec)
        val annualShadingLoss = computeWeightedAnnualShadingLoss(config, city, rawPanels)
        val tiltAzEff = computeTiltAzimuthEfficiency(city.optimalTiltDeg, config.tiltDeg, config.azimuthDeg)
        val roofArea = config.roofLengthM * config.roofWidthM
        val obstacleArea = config.obstacles.sumOf { it.widthM * it.depthM }
        val usableArea = max(0.0, (config.roofLengthM - 2 * setback) * (config.roofWidthM - 2 * setback) - obstacleArea)

        return SolarSimulationResult(
            panels = rawPanels,
            shadows = shadows,
            sunPosition = sun,
            totalPanels = totalPanels,
            shadedPanels = shadedPanels,
            systemDcKw = systemDcKw,
            instantShadingLossPct = instantShadingLoss.coerceIn(0.0, 95.0),
            annualShadingLossPct = annualShadingLoss.coerceIn(0.0, 65.0),
            tiltAzimuthEfficiencyPct = tiltAzEff,
            roofAreaSqM = roofArea,
            usableAreaSqM = usableArea,
            interRowPitchM = rowPitch
        )
    }

    private fun computeWeightedAnnualShadingLoss(
        config: StudioDesignConfig,
        city: IndianCityPreset,
        panels: List<PlacedPanel>
    ): Double {
        if (panels.isEmpty()) return 0.0
        val sampleMonths = intArrayOf(3, 6, 12)
        val sampleHours = doubleArrayOf(9.5, 11.5, 13.5, 15.5)
        var accLoss = 0.0
        var samples = 0
        for (m in sampleMonths) {
            for (h in sampleHours) {
                val sun = computeSunPosition(city.latitudeDeg, m, h)
                val shadows = computeShadows(config, sun)
                val loss = panels.sumOf { p ->
                    estimatePanelShadeFraction(p.centerX, p.centerY, p.widthX, p.depthY, shadows)
                } / panels.size
                accLoss += loss
                samples++
            }
        }
        return if (samples == 0) 0.0 else (accLoss / samples) * 100.0
    }

    private fun computeShadows(config: StudioDesignConfig, sun: SunPosition): List<ProjectedShadow> {
        if (!sun.daylightActive || sun.altitudeDeg <= 3.0) return emptyList()
        val tanAlt = tan(Math.toRadians(sun.altitudeDeg.coerceAtLeast(8.0)))
        // Shadow direction is opposite the sun azimuth relative to roof orientation.
        // Roof local +Y points South when roof azimuthDeg == 180.
        // Relative sun azimuth from roof North (+Y is down on screen = South):
        val relSunAzRad = Math.toRadians(sun.azimuthDeg - (config.azimuthDeg - 180.0))
        // Sun unit vector in roof coordinates (X=East, Y=South):
        val sunDirX = sin(relSunAzRad)
        val sunDirY = -cos(relSunAzRad)
        // Shadow projects opposite sun vector:
        val shadowDirX = -sunDirX
        val shadowDirY = -sunDirY

        val result = mutableListOf<ProjectedShadow>()

        // 1. Obstacles shadows (reduced by average mounting structure height ~0.45m)
        val mountElevationM = 0.45
        for (obs in config.obstacles) {
            val effH = (obs.heightM - mountElevationM).coerceAtLeast(0.0)
            if (effH <= 0.05) continue
            val len = (effH / tanAlt).coerceAtMost(max(config.roofLengthM, config.roofWidthM))
            val dx = shadowDirX * len
            val dy = shadowDirY * len
            val ox = obs.xNorm * config.roofLengthM
            val oy = obs.yNorm * config.roofWidthM
            val hw = obs.widthM / 2.0
            val hd = obs.depthM / 2.0
            val baseCorners = listOf(
                Vec2(ox - hw, oy - hd),
                Vec2(ox + hw, oy - hd),
                Vec2(ox + hw, oy + hd),
                Vec2(ox - hw, oy + hd)
            )
            val shiftedCorners = baseCorners.map { Vec2(it.x + dx, it.y + dy) }
            val hull = convexHull(baseCorners + shiftedCorners)
            result.add(ProjectedShadow(obs.label, hull))
        }

        // 2. Parapet wall shadows on Flat RCC roofs
        if (config.roofType == RoofType.FLAT_RCC && config.parapetHeightM > mountElevationM + 0.05) {
            val effP = config.parapetHeightM - mountElevationM
            val pLen = (effP / tanAlt).coerceAtMost(3.5)
            val pdx = shadowDirX * pLen
            val pdy = shadowDirY * pLen
            val L = config.roofLengthM
            val W = config.roofWidthM

            if (pdy > 0.05) {
                // North parapet casts shadow south (+Y)
                result.add(
                    ProjectedShadow(
                        "North Parapet",
                        listOf(Vec2(0.0, 0.0), Vec2(L, 0.0), Vec2(L, min(W, pdy)), Vec2(0.0, min(W, pdy)))
                    )
                )
            } else if (pdy < -0.05) {
                // South parapet casts shadow north (-Y)
                val yStart = max(0.0, W + pdy)
                result.add(
                    ProjectedShadow(
                        "South Parapet",
                        listOf(Vec2(0.0, yStart), Vec2(L, yStart), Vec2(L, W), Vec2(0.0, W))
                    )
                )
            }
            if (pdx > 0.05) {
                // West parapet casts shadow east (+X)
                result.add(
                    ProjectedShadow(
                        "West Parapet",
                        listOf(Vec2(0.0, 0.0), Vec2(min(L, pdx), 0.0), Vec2(min(L, pdx), W), Vec2(0.0, W))
                    )
                )
            } else if (pdx < -0.05) {
                // East parapet casts shadow west (-X)
                val xStart = max(0.0, L + pdx)
                result.add(
                    ProjectedShadow(
                        "East Parapet",
                        listOf(Vec2(xStart, 0.0), Vec2(L, 0.0), Vec2(L, W), Vec2(xStart, W))
                    )
                )
            }
        }

        return result
    }

    private fun estimatePanelShadeFraction(
        cx: Double,
        cy: Double,
        w: Double,
        d: Double,
        shadows: List<ProjectedShadow>
    ): Double {
        if (shadows.isEmpty()) return 0.0
        // Sample 5 points on the panel (center + 4 inset corners)
        val dx = w * 0.35
        val dy = d * 0.35
        val points = listOf(
            Vec2(cx, cy),
            Vec2(cx - dx, cy - dy),
            Vec2(cx + dx, cy - dy),
            Vec2(cx + dx, cy + dy),
            Vec2(cx - dx, cy + dy)
        )
        val hits = points.count { pt ->
            shadows.any { shadow -> pointInPolygon(pt, shadow.polygon) }
        }
        return hits / points.size.toDouble()
    }

    private fun pointInPolygon(p: Vec2, poly: List<Vec2>): Boolean {
        if (poly.size < 3) return false
        var inside = false
        var j = poly.lastIndex
        for (i in poly.indices) {
            val xi = poly[i].x
            val yi = poly[i].y
            val xj = poly[j].x
            val yj = poly[j].y
            val intersect = ((yi > p.y) != (yj > p.y)) &&
                (p.x < (xj - xi) * (p.y - yi) / ((yj - yi).takeIf { abs(it) > 1e-9 } ?: 1e-9) + xi)
            if (intersect) inside = !inside
            j = i
        }
        return inside
    }

    private fun convexHull(points: List<Vec2>): List<Vec2> {
        val sorted = points.distinct().sortedWith(compareBy<Vec2> { it.x }.thenBy { it.y })
        if (sorted.size <= 2) return sorted
        fun cross(o: Vec2, a: Vec2, b: Vec2) = (a.x - o.x) * (b.y - o.y) - (a.y - o.y) * (b.x - o.x)
        val lower = mutableListOf<Vec2>()
        for (p in sorted) {
            while (lower.size >= 2 && cross(lower[lower.size - 2], lower[lower.size - 1], p) <= 0.0) {
                lower.removeAt(lower.lastIndex)
            }
            lower.add(p)
        }
        val upper = mutableListOf<Vec2>()
        for (p in sorted.reversed()) {
            while (upper.size >= 2 && cross(upper[upper.size - 2], upper[upper.size - 1], p) <= 0.0) {
                upper.removeAt(upper.lastIndex)
            }
            upper.add(p)
        }
        lower.removeAt(lower.lastIndex)
        upper.removeAt(upper.lastIndex)
        return lower + upper
    }

    private fun computeTiltAzimuthEfficiency(optimalTilt: Double, actualTilt: Double, azimuthDeg: Double): Double {
        val tiltDiff = abs(actualTilt - optimalTilt)
        val tiltFactor = (1.0 - 0.0022 * tiltDiff.pow(1.35)).coerceIn(0.75, 1.0)
        // Deviation from due South (180 deg) in Northern Hemisphere
        var azDiff = abs(azimuthDeg - 180.0)
        if (azDiff > 180.0) azDiff = 360.0 - azDiff
        val azFactor = (1.0 - 0.00085 * azDiff * (actualTilt / 25.0).coerceIn(0.3, 1.4)).coerceIn(0.72, 1.0)
        return (tiltFactor * azFactor * 100.0).coerceIn(60.0, 100.0)
    }

    fun computeElectricalDesign(
        config: StudioDesignConfig,
        sim: SolarSimulationResult
    ): ElectricalDesign {
        val module = PanelCatalog.byWattage(config.panelWattageW)
        val dcKw = sim.systemDcKw
        val panelCount = sim.totalPanels

        val standardInverters = listOf(1.0, 2.0, 3.0, 3.3, 4.0, 5.0, 6.0, 8.0, 10.0, 12.0, 15.0, 20.0, 25.0, 30.0, 40.0, 50.0, 60.0, 80.0, 100.0)
        val targetAcKw = (dcKw / 1.12).coerceAtLeast(1.0)
        val inverterRating = standardInverters.minByOrNull { abs(it - targetAcKw) } ?: max(1.0, dcKw)
        val phaseType = if (inverterRating <= 5.0) "1-Phase 230V AC" else "3-Phase 415V AC"
        val inverterType = when (config.category) {
            PlantCategory.HYBRID -> "Hybrid MPPT + LiFePO4 Inverter"
            PlantCategory.COMMERCIAL -> "3-Phase Commercial String Inverter"
            PlantCategory.RESIDENTIAL -> "On-Grid Dual-MPPT String Inverter"
        }

        val dcAcRatio = if (inverterRating > 0) dcKw / inverterRating else 1.0
        val mpptCount = when {
            inverterRating <= 3.3 -> 1
            inverterRating <= 15.0 -> 2
            inverterRating <= 40.0 -> 3
            else -> 4
        }

        val maxPanelsPerString = if (inverterRating <= 5.0) 10 else 18
        val stringCount = if (panelCount == 0) 0 else max(1, kotlin.math.ceil(panelCount.toDouble() / maxPanelsPerString).toInt())
        val panelsPerString = if (stringCount == 0) 0 else kotlin.math.ceil(panelCount.toDouble() / stringCount).toInt()

        // Cold temperature Voc correction factor (~1.06 for Indian winter mornings)
        val stringVocCold = panelsPerString * module.vocV * 1.06
        val stringVmp = panelsPerString * module.vmpV
        val stringCurrent = if (panelCount == 0) 0.0 else module.impA

        val dcCableSqMm = if (stringCurrent <= 15.0) 4 else 6
        val dcCableSpec = "${dcCableSqMm} sq.mm UV-Resistant TUV Solar DC Cable (1500V)"
        val acCurrentA = if (inverterRating <= 5.0) {
            (inverterRating * 1000.0) / 230.0
        } else {
            (inverterRating * 1000.0) / (1.732 * 415.0)
        }
        val acCableSqMm = when {
            acCurrentA <= 25 -> 4
            acCurrentA <= 40 -> 6
            acCurrentA <= 63 -> 10
            acCurrentA <= 90 -> 16
            else -> 25
        }
        val acCores = if (inverterRating <= 5.0) "2C" else "4C"
        val acCableSpec = "$acCores x $acCableSqMm sq.mm XLPE Copper Armored AC Cable"

        // Voltage drop estimation (20m run)
        val dcResistance = 0.0175 * (40.0 / dcCableSqMm)
        val dcVDropPct = if (stringVmp > 0) ((stringCurrent * dcResistance) / stringVmp * 100.0).coerceIn(0.2, 4.0) else 0.0
        val acVoltage = if (inverterRating <= 5.0) 230.0 else 415.0
        val acResistance = 0.0175 * (30.0 / acCableSqMm)
        val acVDropPct = if (acVoltage > 0) ((acCurrentA * acResistance) / acVoltage * 100.0).coerceIn(0.2, 4.0) else 0.0

        val batteryKwh = if (config.category == PlantCategory.HYBRID) (inverterRating * 2.5).coerceAtLeast(5.0) else 0.0
        val earthingPits = 3 // DC Earthing + AC Earthing + Lightning Arrestor

        val grossCost = dcKw * 1000.0 * config.costPerWattInr
        val bom = buildList {
            add(
                BomLineItem(
                    category = "Solar PV Modules",
                    specification = "${module.name} (${module.efficiencyPct}% eff.)",
                    quantity = "$panelCount Nos (${String.format("%.2f", dcKw)} kWp)",
                    estimatedCostInr = grossCost * 0.48
                )
            )
            add(
                BomLineItem(
                    category = "Solar Inverter",
                    specification = "${String.format("%.1f", inverterRating)} kW $inverterType ($phaseType)",
                    quantity = "1 Unit ($mpptCount MPPT)",
                    estimatedCostInr = grossCost * 0.19
                )
            )
            if (batteryKwh > 0.0) {
                add(
                    BomLineItem(
                        category = "Lithium Storage Bank",
                        specification = "LiFePO4 48V/51.2V Smart BMS Battery",
                        quantity = "${String.format("%.1f", batteryKwh)} kWh",
                        estimatedCostInr = batteryKwh * 16500.0
                    )
                )
            }
            add(
                BomLineItem(
                    category = "Mounting Structure",
                    specification = if (config.roofType == RoofType.FLAT_RCC) "Hot-Dip Galvanized GI Elevated Structure (${config.tiltDeg.roundToInt()}°)" else "Anodized Aluminum Rail & Mid/End Clamps",
                    quantity = "${String.format("%.2f", dcKw)} kWp Set",
                    estimatedCostInr = grossCost * 0.11
                )
            )
            add(
                BomLineItem(
                    category = "ACDB & DCDB Protection",
                    specification = "IP65 Enclosures with Type-2 SPD, DC Fuse & AC MCCB/RCBO",
                    quantity = "1 DCDB + 1 ACDB",
                    estimatedCostInr = grossCost * 0.06
                )
            )
            add(
                BomLineItem(
                    category = "Cabling & Conduits",
                    specification = "$dcCableSqMm sq.mm DC + $acCores x $acCableSqMm sq.mm AC Cable + PVC Conduit",
                    quantity = "${(panelCount * 4 + 30)} m approx.",
                    estimatedCostInr = grossCost * 0.06
                )
            )
            add(
                BomLineItem(
                    category = "Earthing & Lightning",
                    specification = "Copper-Bonded Chemical Earthing Rods + ESE Lightning Arrestor",
                    quantity = "$earthingPits Pits + 1 LA",
                    estimatedCostInr = grossCost * 0.04
                )
            )
            add(
                BomLineItem(
                    category = "Installation & Net Meter",
                    specification = "DISCOM Net-Metering, CEIG Approval, Commissioning & Testing",
                    quantity = "Turnkey Job",
                    estimatedCostInr = grossCost * 0.06
                )
            )
        }

        return ElectricalDesign(
            inverterType = inverterType,
            inverterRatingKw = inverterRating,
            phaseType = phaseType,
            dcAcRatio = dcAcRatio,
            mpptCount = mpptCount,
            stringCount = stringCount,
            panelsPerString = panelsPerString,
            stringVocColdV = stringVocCold,
            stringVmpV = stringVmp,
            stringCurrentA = stringCurrent,
            dcCableSpec = dcCableSpec,
            acCableSpec = acCableSpec,
            dcVoltageDropPct = dcVDropPct,
            acVoltageDropPct = acVDropPct,
            batteryKwh = batteryKwh,
            earthingPits = earthingPits,
            bomItems = bom
        )
    }

    fun computeFinancialAnalysis(
        config: StudioDesignConfig,
        sim: SolarSimulationResult,
        electrical: ElectricalDesign
    ): FinancialAnalysis {
        val city = IndiaCities.byName(config.cityName)
        val dcKw = sim.systemDcKw
        // Performance ratio accounting for inverter efficiency, temperature, cabling, and simulated annual shading
        val basePr = 0.81
        val shadingFactor = (1.0 - sim.annualShadingLossPct / 100.0).coerceIn(0.3, 1.0)
        val orientationFactor = (sim.tiltAzimuthEfficiencyPct / 100.0).coerceIn(0.65, 1.0)
        val effectivePr = basePr * shadingFactor * orientationFactor

        val annualGenKwh = dcKw * city.peakSunHoursPerDay * 365.0 * effectivePr
        val monthlyAvgKwh = annualGenKwh / 12.0

        val factorSum = indiaSeasonalFactors.sum()
        val monthlyBreakdown = monthShortNames.mapIndexed { idx, name ->
            MonthlyGeneration(
                monthShort = name,
                kwh = annualGenKwh * (indiaSeasonalFactors[idx] / factorSum)
            )
        }

        val batteryCost = if (config.category == PlantCategory.HYBRID) electrical.batteryKwh * 16500.0 else 0.0
        val grossCost = dcKw * 1000.0 * config.costPerWattInr + batteryCost

        // India PM Surya Ghar Muft Bijli Yojana subsidy (Residential On-Grid)
        // ₹30,000 for 1 kW, ₹60,000 for 2 kW, ₹78,000 for 3 kW and above
        val (benefitInr, benefitLabel) = when (config.category) {
            PlantCategory.RESIDENTIAL -> {
                val subsidy = when {
                    dcKw < 0.8 -> 0.0
                    dcKw < 2.0 -> 30000.0 * min(dcKw, 2.0)
                    dcKw < 3.0 -> 60000.0 + (dcKw - 2.0) * 18000.0
                    else -> 78000.0
                }
                subsidy.coerceAtMost(78000.0) to "PM Surya Ghar Subsidy"
            }
            PlantCategory.COMMERCIAL -> {
                // 40% Accelerated Depreciation tax shield (~25% corporate tax bracket -> ~10% Yr-1 tax shield + Yr-2)
                (grossCost * 0.22) to "40% Accel. Dep. Tax Shield"
            }
            PlantCategory.HYBRID -> {
                val subsidy = if (dcKw >= 3.0) 78000.0 else if (dcKw >= 1.0) min(dcKw, 2.0) * 30000.0 else 0.0
                subsidy to "Eligible Grid Subsidy"
            }
        }

        val netInvestment = max(0.0, grossCost - benefitInr)
        val year1Savings = annualGenKwh * config.tariffInrPerKwh
        val monthlyAvgSavings = year1Savings / 12.0

        // 25-year cumulative savings with 0.55%/yr panel degradation and 4%/yr Indian tariff escalation
        var cumulative25Yr = 0.0
        var paybackYears = 0.0
        var paidBack = false
        for (yr in 1..25) {
            val deg = (1.0 - 0.0055).pow(yr - 1)
            val esc = (1.0 + 0.04).pow(yr - 1)
            val yrSaving = annualGenKwh * deg * config.tariffInrPerKwh * esc
            val prevCum = cumulative25Yr
            cumulative25Yr += yrSaving
            if (!paidBack && netInvestment > 0 && cumulative25Yr >= netInvestment) {
                val fraction = (netInvestment - prevCum) / yrSaving.coerceAtLeast(1.0)
                paybackYears = (yr - 1) + fraction
                paidBack = true
            }
        }
        if (!paidBack && netInvestment > 0 && year1Savings > 0) {
            paybackYears = netInvestment / year1Savings
        }

        val netProfit25Yr = cumulative25Yr - netInvestment
        // Approximate annualized IRR for 25-yr solar cashflows
        val irrPct = if (netInvestment <= 0.0 || year1Savings <= 0.0) 0.0 else {
            ((year1Savings / netInvestment) * 100.0 + 2.6).coerceIn(5.0, 48.0)
        }

        // Indian grid emission factor: ~0.82 kg CO2 per kWh
        val lifetimeGenKwh = (0 until 25).sumOf { yr -> annualGenKwh * (1.0 - 0.0055).pow(yr) }
        val co2Tonnes = (lifetimeGenKwh * 0.82) / 1000.0
        val treesPlanted = floor(co2Tonnes * 45.0).toInt()

        return FinancialAnalysis(
            annualGenerationKwh = annualGenKwh,
            monthlyAvgGenerationKwh = monthlyAvgKwh,
            monthlyBreakdown = monthlyBreakdown,
            grossSystemCostInr = grossCost,
            subsidyOrTaxBenefitInr = benefitInr,
            benefitLabel = benefitLabel,
            netInvestmentInr = netInvestment,
            year1SavingsInr = year1Savings,
            monthlyAvgSavingsInr = monthlyAvgSavings,
            paybackYears = paybackYears,
            lifetime25YrSavingsInr = cumulative25Yr,
            lifetime25YrNetProfitInr = netProfit25Yr,
            irrPercent = irrPct,
            co2OffsetTonnes25Yr = co2Tonnes,
            equivalentTreesPlanted = treesPlanted
        )
    }

    fun formatInr(amount: Double): String {
        return when {
            amount >= 10000000.0 -> String.format("₹%.2f Cr", amount / 10000000.0)
            amount >= 100000.0 -> String.format("₹%.2f L", amount / 100000.0)
            else -> {
                val rounded = amount.roundToInt()
                val raw = rounded.toString()
                if (raw.length <= 3) "₹$raw"
                else {
                    val last3 = raw.takeLast(3)
                    val rest = raw.dropLast(3)
                    val grouped = rest.reversed().chunked(2).joinToString(",").reversed()
                    "₹$grouped,$last3"
                }
            }
        }
    }
}
