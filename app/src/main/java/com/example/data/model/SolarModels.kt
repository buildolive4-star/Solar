package com.example.data.model

enum class ProjectStage(val label: String) {
    LEAD("Lead"),
    SURVEY("Site Survey"),
    PROPOSAL("Proposal Sent"),
    WON("Won"),
    INSTALLED("Installed");

    companion object {
        fun fromRaw(raw: String?): ProjectStage =
            entries.firstOrNull { it.name == raw } ?: LEAD
    }
}

enum class InquiryStatus(val label: String) {
    NEW("New"),
    CONTACTED("Contacted"),
    VISIT_SCHEDULED("Site Visit"),
    QUOTED("Quote Sent"),
    BOOKED("Booked");

    companion object {
        fun fromRaw(raw: String?): InquiryStatus =
            entries.firstOrNull { it.name == raw } ?: NEW
    }
}

enum class PlantCategory(val label: String, val subtitle: String) {
    RESIDENTIAL("Home", "PM Surya Ghar Subsidy"),
    COMMERCIAL("Business", "40% Tax Benefit"),
    HYBRID("Hybrid", "Solar + Battery");

    companion object {
        fun fromRaw(raw: String?): PlantCategory =
            entries.firstOrNull { it.name == raw } ?: RESIDENTIAL
    }
}

enum class RoofType(val label: String) {
    FLAT_RCC("Flat Roof"),
    GABLE_SLOPED("Sloped Roof"),
    COMMERCIAL_SHED("Tin Shed");

    companion object {
        fun fromRaw(raw: String?): RoofType =
            entries.firstOrNull { it.name == raw } ?: FLAT_RCC
    }
}

enum class ObstacleType(
    val label: String,
    val defaultWidthM: Double,
    val defaultDepthM: Double,
    val defaultHeightM: Double
) {
    WATER_TANK("Water Tank", 1.5, 1.5, 2.0),
    MUMTY("Stair Room", 2.8, 2.6, 2.8),
    TREE("Tree", 2.4, 2.4, 4.0),
    AC_UNIT("AC Unit", 1.1, 0.9, 1.2);

    companion object {
        fun fromRaw(raw: String?): ObstacleType =
            entries.firstOrNull { it.name == raw } ?: WATER_TANK
    }
}

data class RoofObstacle(
    val id: String = "obs_1",
    val type: ObstacleType = ObstacleType.WATER_TANK,
    val label: String = "Water Tank",
    val xNorm: Double = 0.2,
    val yNorm: Double = 0.2,
    val widthM: Double = 1.5,
    val depthM: Double = 1.5,
    val heightM: Double = 2.0
)

data class SolarInquiry(
    val id: String = "",
    val customerName: String = "",
    val phone: String = "",
    val cityName: String = "Jaipur",
    val monthlyBillInr: Double = 4500.0,
    val recommendedKw: Double = 4.0,
    val category: PlantCategory = PlantCategory.RESIDENTIAL,
    val roofType: RoofType = RoofType.FLAT_RCC,
    val address: String = "",
    val notes: String = "",
    val status: InquiryStatus = InquiryStatus.NEW,
    val createdAtMillis: Long = 0L
)

data class IndianCityPreset(
    val name: String,
    val state: String,
    val latitudeDeg: Double,
    val peakSunHoursPerDay: Double,
    val optimalTiltDeg: Double,
    val typicalTariffInr: Double
)

object IndiaCities {
    val all = listOf(
        IndianCityPreset("Jaipur", "Rajasthan", 26.91, 5.75, 26.0, 8.5),
        IndianCityPreset("Delhi NCR", "Delhi", 28.61, 5.35, 28.0, 8.0),
        IndianCityPreset("Ahmedabad", "Gujarat", 23.02, 5.65, 23.0, 7.8),
        IndianCityPreset("Mumbai", "Maharashtra", 19.07, 5.10, 19.0, 11.2),
        IndianCityPreset("Pune", "Maharashtra", 18.52, 5.45, 19.0, 10.5),
        IndianCityPreset("Bengaluru", "Karnataka", 12.97, 5.40, 14.0, 8.6),
        IndianCityPreset("Hyderabad", "Telangana", 17.38, 5.55, 17.0, 9.0),
        IndianCityPreset("Chennai", "Tamil Nadu", 13.08, 5.45, 14.0, 8.2),
        IndianCityPreset("Lucknow", "Uttar Pradesh", 26.85, 5.20, 26.0, 7.5),
        IndianCityPreset("Kolkata", "West Bengal", 22.57, 4.85, 22.0, 8.9),
        IndianCityPreset("Indore", "Madhya Pradesh", 22.72, 5.55, 23.0, 8.0),
        IndianCityPreset("Chandigarh", "Punjab", 30.73, 5.25, 30.0, 7.6)
    )

    fun byName(name: String): IndianCityPreset =
        all.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: all.first()
}

data class PanelModuleSpec(
    val wattageW: Int,
    val name: String,
    val technology: String,
    val lengthM: Double,
    val widthM: Double,
    val vocV: Double,
    val vmpV: Double,
    val impA: Double,
    val efficiencyPct: Double
)

object PanelCatalog {
    val modules = listOf(
        PanelModuleSpec(540, "540W Mono PERC", "Mono PERC", 2.27, 1.13, 49.5, 41.6, 12.98, 21.1),
        PanelModuleSpec(580, "580W TOPCon Bifacial", "TOPCon", 2.28, 1.13, 51.4, 43.2, 13.43, 22.5),
        PanelModuleSpec(620, "620W N-Type Pro", "N-Type", 2.38, 1.13, 53.8, 45.1, 13.75, 23.0),
        PanelModuleSpec(450, "450W Compact", "Mono PERC", 1.91, 1.13, 41.5, 34.8, 12.93, 20.8)
    )

    fun byWattage(wattageW: Int): PanelModuleSpec =
        modules.minByOrNull { kotlin.math.abs(it.wattageW - wattageW) } ?: modules.first()
}

data class SolarProject(
    val id: String = "",
    val projectName: String = "",
    val clientName: String = "",
    val clientPhone: String = "",
    val cityName: String = "Jaipur",
    val stage: String = ProjectStage.LEAD.name,
    val category: String = PlantCategory.RESIDENTIAL.name,
    val roofType: String = RoofType.FLAT_RCC.name,
    val roofLengthM: Double = 12.0,
    val roofWidthM: Double = 9.0,
    val buildingHeightM: Double = 7.5,
    val parapetHeightM: Double = 1.0,
    val azimuthDeg: Double = 180.0,
    val tiltDeg: Double = 24.0,
    val panelWattageW: Long = 540L,
    val portraitOrientation: Boolean = true,
    val tariffInrPerKwh: Double = 8.5,
    val costPerWattInr: Double = 54.0,
    val estimatedKw: Double = 0.0,
    val panelCount: Long = 0L,
    val shadingLossPct: Double = 0.0,
    val obstacles: List<RoofObstacle> = emptyList(),
    val notes: String = "",
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L
) {
    fun parsedStage(): ProjectStage = ProjectStage.fromRaw(stage)
    fun parsedCategory(): PlantCategory = PlantCategory.fromRaw(category)
    fun parsedRoofType(): RoofType = RoofType.fromRaw(roofType)
    fun parsedObstacles(): List<RoofObstacle> = obstacles
}

data class CompanyProfile(
    val id: String = "company",
    val companyName: String = "HelioGrid Solar",
    val installerPhone: String = "",
    val installerEmail: String = "",
    val city: String = "Jaipur",
    val defaultTariff: Double = 8.5,
    val defaultCostPerWatt: Double = 54.0
)

data class SunPosition(
    val altitudeDeg: Double,
    val azimuthDeg: Double,
    val hourOfDay: Double,
    val month: Int,
    val daylightActive: Boolean
)

data class Vec2(val x: Double, val y: Double)

data class PlacedPanel(
    val id: Int,
    val row: Int,
    val col: Int,
    val centerX: Double,
    val centerY: Double,
    val widthX: Double,
    val depthY: Double,
    val shaded: Boolean,
    val shadeSeverity: Double
)

data class ProjectedShadow(
    val sourceLabel: String,
    val polygon: List<Vec2>
)

data class SolarSimulationResult(
    val panels: List<PlacedPanel>,
    val shadows: List<ProjectedShadow>,
    val sunPosition: SunPosition,
    val totalPanels: Int,
    val shadedPanels: Int,
    val systemDcKw: Double,
    val instantShadingLossPct: Double,
    val annualShadingLossPct: Double,
    val tiltAzimuthEfficiencyPct: Double,
    val roofAreaSqM: Double,
    val usableAreaSqM: Double,
    val interRowPitchM: Double
)

data class ElectricalDesign(
    val inverterType: String,
    val inverterRatingKw: Double,
    val phaseType: String,
    val dcAcRatio: Double,
    val mpptCount: Int,
    val stringCount: Int,
    val panelsPerString: Int,
    val stringVocColdV: Double,
    val stringVmpV: Double,
    val stringCurrentA: Double,
    val dcCableSpec: String,
    val acCableSpec: String,
    val dcVoltageDropPct: Double,
    val acVoltageDropPct: Double,
    val batteryKwh: Double,
    val earthingPits: Int,
    val bomItems: List<BomLineItem>
)

data class BomLineItem(
    val category: String,
    val specification: String,
    val quantity: String,
    val estimatedCostInr: Double
)

data class MonthlyGeneration(
    val monthShort: String,
    val kwh: Double
)

data class FinancialAnalysis(
    val annualGenerationKwh: Double,
    val monthlyAvgGenerationKwh: Double,
    val monthlyBreakdown: List<MonthlyGeneration>,
    val grossSystemCostInr: Double,
    val subsidyOrTaxBenefitInr: Double,
    val benefitLabel: String,
    val netInvestmentInr: Double,
    val year1SavingsInr: Double,
    val monthlyAvgSavingsInr: Double,
    val paybackYears: Double,
    val lifetime25YrSavingsInr: Double,
    val lifetime25YrNetProfitInr: Double,
    val irrPercent: Double,
    val co2OffsetTonnes25Yr: Double,
    val equivalentTreesPlanted: Int
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
