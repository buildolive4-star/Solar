package com.example.ui.studio

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import com.example.data.model.ObstacleType
import com.example.data.model.PlacedPanel
import com.example.data.model.RoofObstacle
import com.example.data.model.RoofType
import com.example.data.model.SolarSimulationResult
import com.example.domain.StudioDesignConfig
import com.example.ui.theme.BuildingGroundShadow
import com.example.ui.theme.DaylightShadow
import com.example.ui.theme.InkDark
import com.example.ui.theme.LawnGreen
import com.example.ui.theme.LawnGrid
import com.example.ui.theme.PanelCellSilver
import com.example.ui.theme.PanelFrameAluminum
import com.example.ui.theme.PanelGlassBright
import com.example.ui.theme.PanelGlassDeep
import com.example.ui.theme.PanelShadedFill
import com.example.ui.theme.PanelShadedFrame
import com.example.ui.theme.ParapetLight
import com.example.ui.theme.ParapetSide
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.RoofConcreteTop
import com.example.ui.theme.RoofSlabEdge
import com.example.ui.theme.SkyHorizon
import com.example.ui.theme.SkyTop
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarOrange
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TankShade
import com.example.ui.theme.TankWhite
import com.example.ui.theme.TreeFoliageDark
import com.example.ui.theme.TreeFoliageLight
import com.example.ui.theme.WallEdge
import com.example.ui.theme.WallShaded
import com.example.ui.theme.WallSunlit
import com.example.ui.theme.WindowFrame
import com.example.ui.theme.WindowGlass
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tan

private data class Vec3(val x: Double, val y: Double, val z: Double)

private data class DepthDrawable(
    val depth: Double,
    val draw: DrawScope.() -> Unit
)

@Composable
fun SolarRoof3DCanvas(
    config: StudioDesignConfig,
    simulation: SolarSimulationResult,
    cameraYawDeg: Float,
    cameraPitchDeg: Float,
    zoomScale: Float,
    selectedObstacleId: String?,
    onOrbitDelta: (yawDelta: Float, pitchDelta: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(SkyHorizon)
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onOrbitDelta(dragAmount.x * 0.42f, dragAmount.y * 0.32f)
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.54f

        val L = config.roofLengthM
        val W = config.roofWidthM
        val H = (config.buildingHeightM * 0.45).coerceIn(2.6, 5.2)

        val yawRad = Math.toRadians(cameraYawDeg.toDouble())
        val pitchRad = Math.toRadians(cameraPitchDeg.toDouble().coerceIn(14.0, 88.0))
        val cosY = cos(yawRad)
        val sinY = sin(yawRad)
        val cosP = cos(pitchRad)
        val sinP = sin(pitchRad)

        val maxDim = max(L, W).coerceAtLeast(6.0)
        val baseScale = (min(w, h) * 0.62f / maxDim.toFloat()) * zoomScale

        // Perspective-enhanced orthographic projection for realistic architectural depth
        val focalDist = maxDim * 4.5
        fun project(p: Vec3): Offset {
            val rx = p.x * cosY - p.y * sinY
            val ry = p.x * sinY + p.y * cosY
            val depth = ry * cosP - p.z * sinP
            val persp = (focalDist / (focalDist + depth * 0.45)).coerceIn(0.75, 1.35)
            val sx = cx + (rx * baseScale * persp).toFloat()
            val sy = cy + ((ry * sinP - p.z * cosP) * baseScale * persp).toFloat()
            return Offset(sx, sy)
        }

        fun depthOf(p: Vec3): Double {
            val ry = p.x * sinY + p.y * cosY
            return ry * cosP - p.z * sinP
        }

        // Camera forward view vector (pointing from scene toward camera)
        val camDirX = sinY * cosP
        val camDirY = cosY * cosP
        val camDirZ = sinP

        fun isFaceVisible(nx: Double, ny: Double, nz: Double): Boolean {
            return (nx * camDirX + ny * camDirY + nz * camDirZ) > -0.02
        }

        // 1. Bright Daylight Sky Gradient + Soft Sunlit Clouds + Sun Orb
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(SkyTop, SkyHorizon, Color(0xFFEAF7EE)),
                startY = 0f,
                endY = h
            )
        )

        // Subtle soft daytime clouds
        drawCircle(
            color = Color.White.copy(alpha = 0.55f),
            radius = w * 0.14f,
            center = Offset(w * 0.22f, h * 0.14f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.48f),
            radius = w * 0.11f,
            center = Offset(w * 0.30f, h * 0.15f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.42f),
            radius = w * 0.10f,
            center = Offset(w * 0.78f, h * 0.17f)
        )

        // Realistic Daylight Sun Orb positioned from SunPosition
        val sun = simulation.sunPosition
        if (sun.daylightActive) {
            val relAz = Math.toRadians(sun.azimuthDeg - (config.azimuthDeg - 180.0))
            val sunDist = maxDim * 1.35
            val sunVec = Vec3(
                x = sin(relAz) * sunDist * cos(Math.toRadians(sun.altitudeDeg)),
                y = -cos(relAz) * sunDist * cos(Math.toRadians(sun.altitudeDeg)),
                z = H + sin(Math.toRadians(sun.altitudeDeg)) * sunDist * 0.75 + 2.5
            )
            val sunScreen = project(sunVec).let {
                Offset(it.x.coerceIn(36f, w - 36f), it.y.coerceIn(26f, h * 0.32f))
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFFBEB),
                        SolarAmber.copy(alpha = 0.55f),
                        Color.Transparent
                    ),
                    center = sunScreen,
                    radius = 46f
                ),
                radius = 46f,
                center = sunScreen
            )
            drawCircle(
                color = Color(0xFFFDE047),
                radius = 12f,
                center = sunScreen
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = 6f,
                center = sunScreen
            )
        }

        // 2. Lush Sunlit Courtyard / Ground Plane
        val lawnMargin = max(L, W) * 0.52
        val gxMin = -L / 2.0 - lawnMargin
        val gxMax = L / 2.0 + lawnMargin
        val gyMin = -W / 2.0 - lawnMargin
        val gyMax = W / 2.0 + lawnMargin

        drawQuad(
            pts = listOf(
                project(Vec3(gxMin, gyMin, 0.0)),
                project(Vec3(gxMax, gyMin, 0.0)),
                project(Vec3(gxMax, gyMax, 0.0)),
                project(Vec3(gxMin, gyMax, 0.0))
            ),
            fill = LawnGreen,
            stroke = LawnGrid,
            strokeWidth = 1.5f
        )

        // Crisp concrete walkway border around the house base
        val walkPad = 1.15
        drawQuad(
            pts = listOf(
                project(Vec3(-L / 2.0 - walkPad, -W / 2.0 - walkPad, 0.02)),
                project(Vec3(L / 2.0 + walkPad, -W / 2.0 - walkPad, 0.02)),
                project(Vec3(L / 2.0 + walkPad, W / 2.0 + walkPad, 0.02)),
                project(Vec3(-L / 2.0 - walkPad, W / 2.0 + walkPad, 0.02))
            ),
            fill = Color(0xFFE7ECEF),
            stroke = Color(0xFFCBD5E1),
            strokeWidth = 1.2f
        )

        // Subtle courtyard garden grid lines
        val step = (maxDim / 5.0).coerceAtLeast(2.0)
        var gx = gxMin + step
        while (gx < gxMax) {
            drawLine(
                color = LawnGrid.copy(alpha = 0.55f),
                start = project(Vec3(gx, gyMin, 0.01)),
                end = project(Vec3(gx, gyMax, 0.01)),
                strokeWidth = 1f
            )
            gx += step
        }
        var gy = gyMin + step
        while (gy < gyMax) {
            drawLine(
                color = LawnGrid.copy(alpha = 0.55f),
                start = project(Vec3(gxMin, gy, 0.01)),
                end = project(Vec3(gxMax, gy, 0.01)),
                strokeWidth = 1f
            )
            gy += step
        }

        // 3. Soft Ground Cast Shadow of the House
        if (sun.daylightActive && sun.altitudeDeg > 4.0) {
            val relSunAzRad = Math.toRadians(sun.azimuthDeg - (config.azimuthDeg - 180.0))
            val shadowLen = (H / tan(Math.toRadians(sun.altitudeDeg.coerceAtLeast(15.0)))).coerceAtMost(maxDim * 0.65)
            val sdx = -sin(relSunAzRad) * shadowLen
            val sdy = cos(relSunAzRad) * shadowLen

            val basePts = listOf(
                Vec3(-L / 2.0, -W / 2.0, 0.03),
                Vec3(L / 2.0, -W / 2.0, 0.03),
                Vec3(L / 2.0, W / 2.0, 0.03),
                Vec3(-L / 2.0, W / 2.0, 0.03)
            )
            val shiftedPts = basePts.map { Vec3(it.x + sdx, it.y + sdy, 0.03) }
            // Draw soft shadow footprint connecting base & shifted roof footprint
            drawQuad(
                pts = shiftedPts.map { project(it) },
                fill = BuildingGroundShadow,
                stroke = null
            )
            // Connect edges for continuous ground shadow
            for (i in 0 until 4) {
                val next = (i + 1) % 4
                drawQuad(
                    pts = listOf(
                        project(basePts[i]),
                        project(basePts[next]),
                        project(shiftedPts[next]),
                        project(shiftedPts[i])
                    ),
                    fill = BuildingGroundShadow,
                    stroke = null
                )
            }
        }

        // 4. 3D Architectural House Walls (Depth-sorted with Windows & Entrance Door)
        val halfL = L / 2.0
        val halfW = W / 2.0

        data class WallSpec(
            val corners: List<Vec3>,
            val normal: Vec3,
            val fillColor: Color,
            val isFront: Boolean,
            val spanLen: Double,
            val drawFacadeDetails: () -> Unit
        )

        fun drawWindow(
            p0: Vec3,
            dirX: Double,
            dirY: Double,
            uStart: Double,
            uEnd: Double,
            zBot: Double,
            zTop: Double
        ) {
            val a = Vec3(p0.x + dirX * uStart, p0.y + dirY * uStart, zBot)
            val b = Vec3(p0.x + dirX * uEnd, p0.y + dirY * uEnd, zBot)
            val c = Vec3(p0.x + dirX * uEnd, p0.y + dirY * uEnd, zTop)
            val d = Vec3(p0.x + dirX * uStart, p0.y + dirY * uStart, zTop)
            drawQuad(
                pts = listOf(project(a), project(b), project(c), project(d)),
                fill = WindowGlass,
                stroke = WindowFrame,
                strokeWidth = 1.6f
            )
            // Center vertical mullion & glass glare reflection
            val uMid = (uStart + uEnd) / 2.0
            drawLine(
                color = WindowFrame,
                start = project(Vec3(p0.x + dirX * uMid, p0.y + dirY * uMid, zBot)),
                end = project(Vec3(p0.x + dirX * uMid, p0.y + dirY * uMid, zTop)),
                strokeWidth = 1.2f
            )
            drawLine(
                color = Color.White.copy(alpha = 0.65f),
                start = project(Vec3(p0.x + dirX * (uStart + (uEnd - uStart) * 0.2), p0.y + dirY * (uStart + (uEnd - uStart) * 0.2), zTop - (zTop - zBot) * 0.2)),
                end = project(Vec3(p0.x + dirX * (uStart + (uEnd - uStart) * 0.45), p0.y + dirY * (uStart + (uEnd - uStart) * 0.45), zBot + (zTop - zBot) * 0.25)),
                strokeWidth = 1.4f
            )
        }

        fun drawDoor(
            p0: Vec3,
            dirX: Double,
            dirY: Double,
            uStart: Double,
            uEnd: Double,
            zTop: Double
        ) {
            val a = Vec3(p0.x + dirX * uStart, p0.y + dirY * uStart, 0.05)
            val b = Vec3(p0.x + dirX * uEnd, p0.y + dirY * uEnd, 0.05)
            val c = Vec3(p0.x + dirX * uEnd, p0.y + dirY * uEnd, zTop)
            val d = Vec3(p0.x + dirX * uStart, p0.y + dirY * uStart, zTop)
            drawQuad(
                pts = listOf(project(a), project(b), project(c), project(d)),
                fill = Color(0xFF8B5E3C),
                stroke = Color(0xFF5C3A21),
                strokeWidth = 1.8f
            )
            // Small porch overhang above entrance
            val pad = 0.25
            drawLine(
                color = RoofSlabEdge,
                start = project(Vec3(p0.x + dirX * (uStart - pad), p0.y + dirY * (uStart - pad), zTop + 0.08)),
                end = project(Vec3(p0.x + dirX * (uEnd + pad), p0.y + dirY * (uEnd + pad), zTop + 0.08)),
                strokeWidth = 3f
            )
        }

        val walls = listOf(
            // South Front Wall (+Y) — Sunlit primary facade with door + windows
            WallSpec(
                corners = listOf(
                    Vec3(-halfL, halfW, 0.0),
                    Vec3(halfL, halfW, 0.0),
                    Vec3(halfL, halfW, H),
                    Vec3(-halfL, halfW, H)
                ),
                normal = Vec3(0.0, 1.0, 0.0),
                fillColor = WallSunlit,
                isFront = true,
                spanLen = L
            ) {
                val origin = Vec3(-halfL, halfW + 0.02, 0.0)
                // Ground floor door in middle + 2 windows; upper floor 3 windows if tall enough
                val doorW = (L * 0.14).coerceIn(1.0, 1.8)
                drawDoor(origin, 1.0, 0.0, L * 0.5 - doorW / 2.0, L * 0.5 + doorW / 2.0, (H * 0.44).coerceAtMost(1.8))
                val winW = (L * 0.16).coerceIn(1.0, 2.0)
                val z1Bot = H * 0.18
                val z1Top = H * 0.44
                drawWindow(origin, 1.0, 0.0, L * 0.15, L * 0.15 + winW, z1Bot, z1Top)
                drawWindow(origin, 1.0, 0.0, L * 0.85 - winW, L * 0.85, z1Bot, z1Top)
                if (H >= 2.8) {
                    val z2Bot = H * 0.58
                    val z2Top = H * 0.84
                    drawWindow(origin, 1.0, 0.0, L * 0.15, L * 0.15 + winW, z2Bot, z2Top)
                    drawWindow(origin, 1.0, 0.0, L * 0.5 - winW / 2.0, L * 0.5 + winW / 2.0, z2Bot, z2Top)
                    drawWindow(origin, 1.0, 0.0, L * 0.85 - winW, L * 0.85, z2Bot, z2Top)
                }
            },
            // East Wall (+X) — Softly shaded side facade with windows
            WallSpec(
                corners = listOf(
                    Vec3(halfL, -halfW, 0.0),
                    Vec3(halfL, halfW, 0.0),
                    Vec3(halfL, halfW, H),
                    Vec3(halfL, -halfW, H)
                ),
                normal = Vec3(1.0, 0.0, 0.0),
                fillColor = WallShaded,
                isFront = false,
                spanLen = W
            ) {
                val origin = Vec3(halfL + 0.02, -halfW, 0.0)
                val winW = (W * 0.20).coerceIn(1.0, 1.8)
                drawWindow(origin, 0.0, 1.0, W * 0.22, W * 0.22 + winW, H * 0.22, H * 0.46)
                drawWindow(origin, 0.0, 1.0, W * 0.78 - winW, W * 0.78, H * 0.22, H * 0.46)
                if (H >= 2.8) {
                    drawWindow(origin, 0.0, 1.0, W * 0.22, W * 0.22 + winW, H * 0.60, H * 0.84)
                    drawWindow(origin, 0.0, 1.0, W * 0.78 - winW, W * 0.78, H * 0.60, H * 0.84)
                }
            },
            // West Wall (-X) — Sunlit warm side facade with windows
            WallSpec(
                corners = listOf(
                    Vec3(-halfL, halfW, 0.0),
                    Vec3(-halfL, -halfW, 0.0),
                    Vec3(-halfL, -halfW, H),
                    Vec3(-halfL, halfW, H)
                ),
                normal = Vec3(-1.0, 0.0, 0.0),
                fillColor = Color(0xFFF3ECE0),
                isFront = false,
                spanLen = W
            ) {
                val origin = Vec3(-halfL - 0.02, -halfW, 0.0)
                val winW = (W * 0.20).coerceIn(1.0, 1.8)
                drawWindow(origin, 0.0, 1.0, W * 0.22, W * 0.22 + winW, H * 0.22, H * 0.46)
                drawWindow(origin, 0.0, 1.0, W * 0.78 - winW, W * 0.78, H * 0.22, H * 0.46)
                if (H >= 2.8) {
                    drawWindow(origin, 0.0, 1.0, W * 0.22, W * 0.22 + winW, H * 0.60, H * 0.84)
                    drawWindow(origin, 0.0, 1.0, W * 0.78 - winW, W * 0.78, H * 0.60, H * 0.84)
                }
            },
            // North Back Wall (-Y)
            WallSpec(
                corners = listOf(
                    Vec3(halfL, -halfW, 0.0),
                    Vec3(-halfL, -halfW, 0.0),
                    Vec3(-halfL, -halfW, H),
                    Vec3(halfL, -halfW, H)
                ),
                normal = Vec3(0.0, -1.0, 0.0),
                fillColor = WallShaded,
                isFront = false,
                spanLen = L
            ) {
                val origin = Vec3(-halfL, -halfW - 0.02, 0.0)
                val winW = (L * 0.16).coerceIn(1.0, 1.9)
                drawWindow(origin, 1.0, 0.0, L * 0.22, L * 0.22 + winW, H * 0.56, H * 0.82)
                drawWindow(origin, 1.0, 0.0, L * 0.78 - winW, L * 0.78, H * 0.56, H * 0.82)
            }
        )

        walls
            .sortedBy { wall -> wall.corners.sumOf { depthOf(it) } / 4.0 }
            .forEach { wall ->
                if (isFaceVisible(wall.normal.x, wall.normal.y, wall.normal.z)) {
                    drawQuad(
                        pts = wall.corners.map { project(it) },
                        fill = wall.fillColor,
                        stroke = WallEdge,
                        strokeWidth = 1.4f
                    )
                    // Floor cornice band dividing 1st & 2nd floor
                    if (H >= 2.8) {
                        drawLine(
                            color = WallEdge.copy(alpha = 0.7f),
                            start = project(Vec3(wall.corners[0].x, wall.corners[0].y, H * 0.50)),
                            end = project(Vec3(wall.corners[1].x, wall.corners[1].y, H * 0.50)),
                            strokeWidth = 2.2f
                        )
                    }
                    wall.drawFacadeDetails()
                }
            }

        // 5. Overhanging Concrete Roof Slab & Roof Deck Surface
        val eave = 0.28
        val slabThick = 0.24
        val slabTopZ = H + slabThick

        // Draw crisp overhang slab edges
        val slabWalls = listOf(
            Triple(
                listOf(Vec3(-halfL - eave, halfW + eave, H), Vec3(halfL + eave, halfW + eave, H), Vec3(halfL + eave, halfW + eave, slabTopZ), Vec3(-halfL - eave, halfW + eave, slabTopZ)),
                Vec3(0.0, 1.0, 0.0),
                RoofSlabEdge
            ),
            Triple(
                listOf(Vec3(halfL + eave, -halfW - eave, H), Vec3(halfL + eave, halfW + eave, H), Vec3(halfL + eave, halfW + eave, slabTopZ), Vec3(halfL + eave, -halfW - eave, slabTopZ)),
                Vec3(1.0, 0.0, 0.0),
                Color(0xFF7C8EA3)
            ),
            Triple(
                listOf(Vec3(-halfL - eave, halfW + eave, H), Vec3(-halfL - eave, -halfW - eave, H), Vec3(-halfL - eave, -halfW - eave, slabTopZ), Vec3(-halfL - eave, halfW + eave, slabTopZ)),
                Vec3(-1.0, 0.0, 0.0),
                RoofSlabEdge
            ),
            Triple(
                listOf(Vec3(halfL + eave, -halfW - eave, H), Vec3(-halfL - eave, -halfW - eave, H), Vec3(-halfL - eave, -halfW - eave, slabTopZ), Vec3(halfL + eave, -halfW - eave, slabTopZ)),
                Vec3(0.0, -1.0, 0.0),
                Color(0xFF7C8EA3)
            )
        )
        slabWalls.forEach { (pts, n, col) ->
            if (isFaceVisible(n.x, n.y, n.z)) {
                drawQuad(pts.map { project(it) }, fill = col, stroke = Color(0xFF64748B), strokeWidth = 1f)
            }
        }

        val roofDeckColor = when (config.roofType) {
            RoofType.FLAT_RCC -> RoofConcreteTop
            RoofType.GABLE_SLOPED -> Color(0xFFE7CFC2) // Warm terracotta-tinted roof tiles
            RoofType.COMMERCIAL_SHED -> Color(0xFFD6E0EA) // Industrial galvanized steel sheet
        }

        // Top Roof Surface
        val roofZ = slabTopZ
        drawQuad(
            pts = listOf(
                project(Vec3(-halfL - eave, -halfW - eave, roofZ)),
                project(Vec3(halfL + eave, -halfW - eave, roofZ)),
                project(Vec3(halfL + eave, halfW + eave, roofZ)),
                project(Vec3(-halfL - eave, halfW + eave, roofZ))
            ),
            fill = roofDeckColor,
            stroke = RoofSlabEdge,
            strokeWidth = 1.6f
        )

        // Subtle architectural terrace tile lines / tin shed corrugation ribs
        if (config.roofType == RoofType.COMMERCIAL_SHED) {
            val ribCount = (L * 1.4).toInt().coerceIn(8, 28)
            for (i in 1 until ribCount) {
                val x = -halfL + (L * i / ribCount.toDouble())
                drawLine(
                    color = Color(0xFF94A3B8).copy(alpha = 0.5f),
                    start = project(Vec3(x, -halfW, roofZ + 0.01)),
                    end = project(Vec3(x, halfW, roofZ + 0.01)),
                    strokeWidth = 1.1f
                )
            }
        } else if (config.roofType == RoofType.GABLE_SLOPED) {
            // Draw crisp center gable ridge highlight line
            drawLine(
                color = Color(0xFFB45309).copy(alpha = 0.55f),
                start = project(Vec3(-halfL - eave, 0.0, roofZ + 0.03)),
                end = project(Vec3(halfL + eave, 0.0, roofZ + 0.03)),
                strokeWidth = 3f
            )
        } else {
            // Subtle RCC roof cooling tile grid
            val cols = (L / 2.2).toInt().coerceIn(3, 10)
            val rows = (W / 2.2).toInt().coerceIn(3, 8)
            for (i in 1 until cols) {
                val x = -halfL + (L * i / cols.toDouble())
                drawLine(
                    color = Color(0xFFCBD5E1).copy(alpha = 0.7f),
                    start = project(Vec3(x, -halfW, roofZ + 0.01)),
                    end = project(Vec3(x, halfW, roofZ + 0.01)),
                    strokeWidth = 0.9f
                )
            }
            for (j in 1 until rows) {
                val y = -halfW + (W * j / rows.toDouble())
                drawLine(
                    color = Color(0xFFCBD5E1).copy(alpha = 0.7f),
                    start = project(Vec3(-halfL, y, roofZ + 0.01)),
                    end = project(Vec3(halfL, y, roofZ + 0.01)),
                    strokeWidth = 0.9f
                )
            }
        }

        // Helper to map roof local (x in 0..L, y in 0..W) to 3D scene coords
        fun roofPt(x: Double, y: Double, zAboveRoof: Double): Vec3 {
            val gableLift = if (config.roofType == RoofType.GABLE_SLOPED) {
                val distFromRidge = abs((y - halfW) / halfW).coerceIn(0.0, 1.0)
                (1.0 - distFromRidge) * 1.05
            } else 0.0
            return Vec3(x - halfL, y - halfW, roofZ + gableLift + zAboveRoof)
        }

        // 6. Real-Time Daylight Shadows Projected on the Roof Deck
        simulation.shadows.forEach { shadow ->
            if (shadow.polygon.size >= 3) {
                val path = Path()
                shadow.polygon.forEachIndexed { idx, pt ->
                    val sp = project(
                        roofPt(
                            pt.x.coerceIn(0.0, L),
                            pt.y.coerceIn(0.0, W),
                            0.02
                        )
                    )
                    if (idx == 0) path.moveTo(sp.x, sp.y) else path.lineTo(sp.x, sp.y)
                }
                path.close()
                drawPath(path = path, color = DaylightShadow)
            }
        }

        // 7. Depth-Sorted Rooftop Objects: Parapet Walls + Solar Panels + Obstacles
        val drawQueue = mutableListOf<DepthDrawable>()

        // 7a. Parapet Walls (Flat Roof only)
        if (config.roofType == RoofType.FLAT_RCC && config.parapetHeightM > 0.08) {
            val pH = (config.parapetHeightM * 0.55).coerceIn(0.18, 0.95)
            val t = 0.18
            val parapetSegments = listOf(
                // North parapet
                Triple(Vec3(-halfL, -halfW, roofZ), Vec3(halfL, -halfW + t, roofZ + pH), ParapetLight),
                // South parapet
                Triple(Vec3(-halfL, halfW - t, roofZ), Vec3(halfL, halfW, roofZ + pH), ParapetSide),
                // West parapet
                Triple(Vec3(-halfL, -halfW, roofZ), Vec3(-halfL + t, halfW, roofZ + pH), ParapetLight),
                // East parapet
                Triple(Vec3(halfL - t, -halfW, roofZ), Vec3(halfL, halfW, roofZ + pH), ParapetSide)
            )
            parapetSegments.forEach { (minP, maxP, topColor) ->
                val center = Vec3((minP.x + maxP.x) / 2.0, (minP.y + maxP.y) / 2.0, (minP.z + maxP.z) / 2.0)
                drawQueue.add(
                    DepthDrawable(depthOf(center)) {
                        drawArchitecturalBox(
                            minP = minP,
                            maxP = maxP,
                            topColor = topColor,
                            frontColor = ParapetLight,
                            sideColor = ParapetSide,
                            strokeColor = RoofSlabEdge,
                            project = ::project,
                            isVisible = ::isFaceVisible
                        )
                    }
                )
            }
        }

        // 7b. Realistic Tilted Monocrystalline Solar Panels
        val tiltRad = Math.toRadians(config.tiltDeg.coerceIn(0.0, 50.0))
        val legHeight = if (config.roofType == RoofType.FLAT_RCC) 0.28 else 0.12

        simulation.panels.forEach { panel: PlacedPanel ->
            val panelCenter = roofPt(panel.centerX, panel.centerY, legHeight + 0.25)
            drawQueue.add(
                DepthDrawable(depthOf(panelCenter)) {
                    val halfPx = panel.widthX / 2.0
                    val halfPy = panel.depthY / 2.0
                    val riseZ = (panel.depthY * sin(tiltRad)).coerceIn(0.06, 1.35)

                    val x1 = panel.centerX - halfPx
                    val x2 = panel.centerX + halfPx
                    val yNorth = panel.centerY - halfPy
                    val ySouth = panel.centerY + halfPy

                    val zSouth = legHeight
                    val zNorth = legHeight + riseZ

                    // Soft dark shadow directly under tilted panel
                    drawQuad(
                        pts = listOf(
                            project(roofPt(x1 + 0.04, yNorth + 0.04, 0.025)),
                            project(roofPt(x2 + 0.04, yNorth + 0.04, 0.025)),
                            project(roofPt(x2 + 0.04, ySouth + 0.04, 0.025)),
                            project(roofPt(x1 + 0.04, ySouth + 0.04, 0.025))
                        ),
                        fill = Color(0x360F172A),
                        stroke = null
                    )

                    // Galvanized steel mounting legs (North higher legs + South shorter legs)
                    val legColor = Color(0xFF64748B)
                    drawLine(
                        color = legColor,
                        start = project(roofPt(x1 + 0.14, yNorth + 0.10, 0.0)),
                        end = project(roofPt(x1 + 0.14, yNorth + 0.10, zNorth)),
                        strokeWidth = 2.0f
                    )
                    drawLine(
                        color = legColor,
                        start = project(roofPt(x2 - 0.14, yNorth + 0.10, 0.0)),
                        end = project(roofPt(x2 - 0.14, yNorth + 0.10, zNorth)),
                        strokeWidth = 2.0f
                    )
                    drawLine(
                        color = legColor,
                        start = project(roofPt(x1 + 0.14, ySouth - 0.10, 0.0)),
                        end = project(roofPt(x1 + 0.14, ySouth - 0.10, zSouth)),
                        strokeWidth = 1.6f
                    )
                    drawLine(
                        color = legColor,
                        start = project(roofPt(x2 - 0.14, ySouth - 0.10, 0.0)),
                        end = project(roofPt(x2 - 0.14, ySouth - 0.10, zSouth)),
                        strokeWidth = 1.6f
                    )

                    // Panel 4 corners in 3D
                    val tl = project(roofPt(x1, yNorth, zNorth))
                    val tr = project(roofPt(x2, yNorth, zNorth))
                    val br = project(roofPt(x2, ySouth, zSouth))
                    val bl = project(roofPt(x1, ySouth, zSouth))

                    val path = Path().apply {
                        moveTo(tl.x, tl.y)
                        lineTo(tr.x, tr.y)
                        lineTo(br.x, br.y)
                        lineTo(bl.x, bl.y)
                        close()
                    }

                    // Glossy Monocrystalline Silicon Gradient or Warm Shaded Warning Fill
                    val panelBrush = if (panel.shaded) {
                        Brush.linearGradient(
                            colors = listOf(PanelShadedFill, Color(0xFFC2410C)),
                            start = tl,
                            end = br
                        )
                    } else {
                        Brush.linearGradient(
                            colors = listOf(PanelGlassBright, PanelGlassDeep, Color(0xFF0A1D42)),
                            start = tl,
                            end = br
                        )
                    }
                    drawPath(path = path, brush = panelBrush)

                    // Fine Solar Cell Busbar Grid (1 vertical split + 2 horizontal splits)
                    val gridColor = if (panel.shaded) {
                        PanelShadedFrame.copy(alpha = 0.55f)
                    } else {
                        PanelCellSilver.copy(alpha = 0.36f)
                    }
                    // Mid vertical cell divider
                    drawLine(
                        color = gridColor,
                        start = Offset((tl.x + tr.x) / 2f, (tl.y + tr.y) / 2f),
                        end = Offset((bl.x + br.x) / 2f, (bl.y + br.y) / 2f),
                        strokeWidth = 0.8f
                    )
                    // 2 horizontal cell dividers
                    for (f in listOf(0.33f, 0.67f)) {
                        val lx = tl.x + (bl.x - tl.x) * f
                        val ly = tl.y + (bl.y - tl.y) * f
                        val rx = tr.x + (br.x - tr.x) * f
                        val ry = tr.y + (br.y - tr.y) * f
                        drawLine(
                            color = gridColor,
                            start = Offset(lx, ly),
                            end = Offset(rx, ry),
                            strokeWidth = 0.8f
                        )
                    }

                    // Subtle diagonal sunlight sheen reflection on unshaded glass
                    if (!panel.shaded && sun.daylightActive) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.22f),
                            start = Offset(tl.x + (tr.x - tl.x) * 0.22f, tl.y + (tr.y - tl.y) * 0.22f),
                            end = Offset(tl.x + (bl.x - tl.x) * 0.55f, tl.y + (bl.y - tl.y) * 0.55f),
                            strokeWidth = 2.0f,
                            cap = StrokeCap.Round
                        )
                    }

                    // Crisp metallic silver aluminum outer frame
                    drawPath(
                        path = path,
                        color = if (panel.shaded) PanelShadedFrame else PanelFrameAluminum,
                        style = Stroke(width = if (panel.shaded) 1.8f else 1.4f)
                    )
                }
            )
        }

        // 7c. Detailed Architectural 3D Obstacles
        config.obstacles.forEach { obs: RoofObstacle ->
            val ox = obs.xNorm * L
            val oy = obs.yNorm * W
            val obsH = (obs.heightM * 0.62).coerceIn(0.6, 3.6)
            val isSelected = obs.id == selectedObstacleId
            val obsCenter = roofPt(ox, oy, obsH * 0.5)

            drawQueue.add(
                DepthDrawable(depthOf(obsCenter)) {
                    val hw = obs.widthM / 2.0
                    val hd = obs.depthM / 2.0
                    val baseMin = roofPt(ox - hw, oy - hd, 0.0)
                    val baseMax = roofPt(ox + hw, oy + hd, obsH)

                    when (obs.type) {
                        ObstacleType.WATER_TANK -> {
                            // Concrete pedestal
                            drawArchitecturalBox(
                                minP = baseMin,
                                maxP = Vec3(baseMax.x, baseMax.y, baseMin.z + 0.28),
                                topColor = RoofConcreteTop,
                                frontColor = ParapetLight,
                                sideColor = RoofSlabEdge,
                                strokeColor = if (isSelected) SolarOrange else SubtleBorder,
                                project = ::project,
                                isVisible = ::isFaceVisible
                            )
                            // White ribbed cylindrical water tank
                            val tankRadiusM = min(hw, hd) * 0.88
                            val tankBottomZ = baseMin.z + 0.28
                            val tankTopZ = baseMax.z
                            val cx3 = (baseMin.x + baseMax.x) / 2.0
                            val cy3 = (baseMin.y + baseMax.y) / 2.0
                            val segments = 16
                            val botPts = (0 until segments).map { i ->
                                val a = 2.0 * PI * i / segments
                                project(Vec3(cx3 + cos(a) * tankRadiusM, cy3 + sin(a) * tankRadiusM, tankBottomZ))
                            }
                            val topPts = (0 until segments).map { i ->
                                val a = 2.0 * PI * i / segments
                                project(Vec3(cx3 + cos(a) * tankRadiusM, cy3 + sin(a) * tankRadiusM, tankTopZ))
                            }
                            // Cylinder body silhouette
                            val leftIdx = botPts.indices.minByOrNull { botPts[it].x } ?: 0
                            val rightIdx = botPts.indices.maxByOrNull { botPts[it].x } ?: 0
                            val bodyPath = Path().apply {
                                moveTo(topPts[leftIdx].x, topPts[leftIdx].y)
                                lineTo(botPts[leftIdx].x, botPts[leftIdx].y)
                                lineTo(botPts[rightIdx].x, botPts[rightIdx].y)
                                lineTo(topPts[rightIdx].x, topPts[rightIdx].y)
                                close()
                            }
                            drawPath(
                                path = bodyPath,
                                brush = Brush.horizontalGradient(
                                    colors = listOf(TankWhite, TankWhite, TankShade),
                                    startX = topPts[leftIdx].x,
                                    endX = topPts[rightIdx].x
                                )
                            )
                            // Bottom rounded ellipse
                            val botPath = Path().apply {
                                botPts.forEachIndexed { idx, p -> if (idx == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
                                close()
                            }
                            drawPath(botPath, color = TankShade)
                            // Horizontal strengthening ribs
                            for (ribFrac in listOf(0.35, 0.65)) {
                                val rz = tankBottomZ + (tankTopZ - tankBottomZ) * ribFrac
                                val ribL = project(Vec3(cx3 - tankRadiusM * 0.95, cy3, rz))
                                val ribR = project(Vec3(cx3 + tankRadiusM * 0.95, cy3, rz))
                                drawLine(
                                    color = RoofSlabEdge.copy(alpha = 0.6f),
                                    start = ribL,
                                    end = ribR,
                                    strokeWidth = 1.4f
                                )
                            }
                            // Top cap
                            val topPath = Path().apply {
                                topPts.forEachIndexed { idx, p -> if (idx == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
                                close()
                            }
                            drawPath(topPath, color = PureWhiteSurface)
                            drawPath(
                                topPath,
                                color = if (isSelected) SolarOrange else RoofSlabEdge,
                                style = Stroke(width = if (isSelected) 2.4f else 1.4f)
                            )
                            // Dark top lid
                            val lidCenter = project(Vec3(cx3, cy3, tankTopZ + 0.05))
                            drawCircle(color = Color(0xFF334155), radius = max(3f, baseScale * 0.16f), center = lidCenter)
                        }

                        ObstacleType.MUMTY -> {
                            // Cream architectural staircase room + overhanging top slab
                            drawArchitecturalBox(
                                minP = baseMin,
                                maxP = baseMax,
                                topColor = ParapetLight,
                                frontColor = WallSunlit,
                                sideColor = WallShaded,
                                strokeColor = if (isSelected) SolarOrange else WallEdge,
                                project = ::project,
                                isVisible = ::isFaceVisible
                            )
                            // Small overhanging roof slab on mumty
                            val ov = 0.15
                            drawArchitecturalBox(
                                minP = Vec3(baseMin.x - ov, baseMin.y - ov, baseMax.z),
                                maxP = Vec3(baseMax.x + ov, baseMax.y + ov, baseMax.z + 0.16),
                                topColor = RoofConcreteTop,
                                frontColor = RoofSlabEdge,
                                sideColor = Color(0xFF7C8EA3),
                                strokeColor = if (isSelected) SolarOrange else RoofSlabEdge,
                                project = ::project,
                                isVisible = ::isFaceVisible
                            )
                        }

                        ObstacleType.TREE -> {
                            // Brown tree trunk + lush layered green foliage crown
                            val cx3 = (baseMin.x + baseMax.x) / 2.0
                            val cy3 = (baseMin.y + baseMax.y) / 2.0
                            val trunkBase = project(Vec3(cx3, cy3, baseMin.z))
                            val trunkTop = project(Vec3(cx3, cy3, baseMin.z + obsH * 0.55))
                            drawLine(
                                color = Color(0xFF78350F),
                                start = trunkBase,
                                end = trunkTop,
                                strokeWidth = max(4f, baseScale * 0.28f),
                                cap = StrokeCap.Round
                            )
                            val crownCenter = project(Vec3(cx3, cy3, baseMin.z + obsH * 0.78))
                            val crownR = max(12f, (min(hw, hd).toFloat() * baseScale * 0.92f))
                            drawCircle(
                                color = TreeFoliageDark,
                                radius = crownR,
                                center = Offset(crownCenter.x + crownR * 0.15f, crownCenter.y + crownR * 0.12f)
                            )
                            drawCircle(
                                color = TreeFoliageLight,
                                radius = crownR * 0.82f,
                                center = Offset(crownCenter.x - crownR * 0.18f, crownCenter.y - crownR * 0.12f)
                            )
                            drawCircle(
                                color = Color(0xFF4ADE80).copy(alpha = 0.75f),
                                radius = crownR * 0.45f,
                                center = Offset(crownCenter.x - crownR * 0.25f, crownCenter.y - crownR * 0.26f)
                            )
                            if (isSelected) {
                                drawCircle(
                                    color = SolarOrange,
                                    radius = crownR + 3f,
                                    center = crownCenter,
                                    style = Stroke(width = 2.4f)
                                )
                            }
                        }

                        ObstacleType.AC_UNIT -> {
                            drawArchitecturalBox(
                                minP = baseMin,
                                maxP = baseMax,
                                topColor = PureWhiteSurface,
                                frontColor = Color(0xFFF1F5F9),
                                sideColor = TankShade,
                                strokeColor = if (isSelected) SolarOrange else RoofSlabEdge,
                                project = ::project,
                                isVisible = ::isFaceVisible
                            )
                            val fanCenter = project(
                                Vec3(
                                    (baseMin.x + baseMax.x) / 2.0,
                                    baseMax.y + 0.02,
                                    (baseMin.z + baseMax.z) / 2.0
                                )
                            )
                            drawCircle(
                                color = Color(0xFF334155),
                                radius = max(3.5f, baseScale * 0.22f),
                                center = fanCenter
                            )
                        }
                    }
                }
            )
        }

        // Execute painter's algorithm back-to-front draw order
        drawQueue.sortedBy { it.depth }.forEach { item ->
            item.draw(this)
        }

        // 8. Clean Daylight Compass Badge (Top-Right)
        val compassCenter = Offset(w - 30f, 30f)
        val compassR = 17f
        drawCircle(
            color = PureWhiteSurface.copy(alpha = 0.92f),
            radius = compassR,
            center = compassCenter
        )
        drawCircle(
            color = SubtleBorder,
            radius = compassR,
            center = compassCenter,
            style = Stroke(width = 1.4f)
        )
        val northAngle = Math.toRadians(-cameraYawDeg.toDouble() - (config.azimuthDeg - 180.0) - 90.0)
        val nx = compassCenter.x + (cos(northAngle) * (compassR - 4f)).toFloat()
        val ny = compassCenter.y + (sin(northAngle) * (compassR - 4f)).toFloat()
        val sx = compassCenter.x - (cos(northAngle) * (compassR - 6f)).toFloat()
        val sy = compassCenter.y - (sin(northAngle) * (compassR - 6f)).toFloat()
        drawLine(color = SolarOrange, start = compassCenter, end = Offset(nx, ny), strokeWidth = 3f, cap = StrokeCap.Round)
        drawLine(color = InkDark.copy(alpha = 0.45f), start = compassCenter, end = Offset(sx, sy), strokeWidth = 2f, cap = StrokeCap.Round)
        drawCircle(color = InkDark, radius = 2.5f, center = compassCenter)
    }
}

private fun DrawScope.drawQuad(
    pts: List<Offset>,
    fill: Color,
    stroke: Color?,
    strokeWidth: Float = 1.2f
) {
    if (pts.size < 3) return
    val path = Path().apply {
        moveTo(pts[0].x, pts[0].y)
        for (i in 1 until pts.size) {
            lineTo(pts[i].x, pts[i].y)
        }
        close()
    }
    drawPath(path = path, color = fill)
    if (stroke != null) {
        drawPath(path = path, color = stroke, style = Stroke(width = strokeWidth))
    }
}

private fun DrawScope.drawArchitecturalBox(
    minP: Vec3,
    maxP: Vec3,
    topColor: Color,
    frontColor: Color,
    sideColor: Color,
    strokeColor: Color,
    project: (Vec3) -> Offset,
    isVisible: (Double, Double, Double) -> Boolean
) {
    // South (+Y)
    if (isVisible(0.0, 1.0, 0.0)) {
        drawQuad(
            listOf(
                project(Vec3(minP.x, maxP.y, minP.z)),
                project(Vec3(maxP.x, maxP.y, minP.z)),
                project(Vec3(maxP.x, maxP.y, maxP.z)),
                project(Vec3(minP.x, maxP.y, maxP.z))
            ),
            fill = frontColor,
            stroke = strokeColor,
            strokeWidth = 1.1f
        )
    }
    // North (-Y)
    if (isVisible(0.0, -1.0, 0.0)) {
        drawQuad(
            listOf(
                project(Vec3(maxP.x, minP.y, minP.z)),
                project(Vec3(minP.x, minP.y, minP.z)),
                project(Vec3(minP.x, minP.y, maxP.z)),
                project(Vec3(maxP.x, minP.y, maxP.z))
            ),
            fill = sideColor,
            stroke = strokeColor,
            strokeWidth = 1.1f
        )
    }
    // East (+X)
    if (isVisible(1.0, 0.0, 0.0)) {
        drawQuad(
            listOf(
                project(Vec3(maxP.x, minP.y, minP.z)),
                project(Vec3(maxP.x, maxP.y, minP.z)),
                project(Vec3(maxP.x, maxP.y, maxP.z)),
                project(Vec3(maxP.x, minP.y, maxP.z))
            ),
            fill = sideColor,
            stroke = strokeColor,
            strokeWidth = 1.1f
        )
    }
    // West (-X)
    if (isVisible(-1.0, 0.0, 0.0)) {
        drawQuad(
            listOf(
                project(Vec3(minP.x, maxP.y, minP.z)),
                project(Vec3(minP.x, minP.y, minP.z)),
                project(Vec3(minP.x, minP.y, maxP.z)),
                project(Vec3(minP.x, maxP.y, maxP.z))
            ),
            fill = frontColor,
            stroke = strokeColor,
            strokeWidth = 1.1f
        )
    }
    // Top (+Z)
    drawQuad(
        listOf(
            project(Vec3(minP.x, minP.y, maxP.z)),
            project(Vec3(maxP.x, minP.y, maxP.z)),
            project(Vec3(maxP.x, maxP.y, maxP.z)),
            project(Vec3(minP.x, maxP.y, maxP.z))
        ),
        fill = topColor,
        stroke = strokeColor,
        strokeWidth = 1.1f
    )
}
