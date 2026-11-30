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
import com.example.data.model.RoofObstacle
import com.example.data.model.RoofType
import com.example.data.model.SolarSimulationResult
import com.example.domain.StudioDesignConfig
import com.example.ui.theme.CadGridLine
import com.example.ui.theme.CadMumtyBody
import com.example.ui.theme.CadPanelCell
import com.example.ui.theme.CadPanelCellLight
import com.example.ui.theme.CadPanelGrid
import com.example.ui.theme.CadPanelShaded
import com.example.ui.theme.CadPanelShadedBorder
import com.example.ui.theme.CadParapetTop
import com.example.ui.theme.CadRoofEdge
import com.example.ui.theme.CadRoofSide
import com.example.ui.theme.CadRoofTop
import com.example.ui.theme.CadShadowFill
import com.example.ui.theme.CadSunGlow
import com.example.ui.theme.CadTankBody
import com.example.ui.theme.CadTreeCanopy
import com.example.ui.theme.HelioCyan
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarGoldBright
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private data class Vec3(val x: Double, val y: Double, val z: Double)

@Composable
fun SolarRoof3DCanvas(
    config: StudioDesignConfig,
    simulation: SolarSimulationResult,
    is3DMode: Boolean,
    yawDeg: Float,
    pitchDeg: Float,
    zoomScale: Float,
    selectedObstacleId: String?,
    onOrbitDrag: (deltaYaw: Float, deltaPitch: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF101C3A), MidnightVoid)
                )
            )
            .pointerInput(is3DMode) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    if (is3DMode) {
                        onOrbitDrag(dragAmount.x * 0.45f, dragAmount.y * 0.35f)
                    }
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.54f

        val L = config.roofLengthM
        val W = config.roofWidthM
        val baseBldgH = (config.buildingHeightM * 0.38).coerceIn(1.8, 5.5) // Visualized building depth
        val maxDim = max(L, W).coerceAtLeast(6.0)
        val baseScale = (min(w, h) * 0.56f / maxDim.toFloat()) * zoomScale

        val effYawRad = Math.toRadians(if (is3DMode) yawDeg.toDouble() else 0.0)
        val effPitchRad = Math.toRadians(if (is3DMode) pitchDeg.toDouble().coerceIn(18.0, 82.0) else 90.0)
        val cosY = cos(effYawRad)
        val sinY = sin(effYawRad)
        val sinP = sin(effPitchRad)
        val cosP = cos(effPitchRad)

        fun project(v: Vec3): Offset {
            // Center roof at (0,0) in X/Y
            val rx = v.x - L / 2.0
            val ry = v.y - W / 2.0
            val rz = v.z
            val x1 = rx * cosY - ry * sinY
            val y1 = rx * sinY + ry * cosY
            val sx = cx + (x1 * baseScale).toFloat()
            val sy = cy + (y1 * sinP - rz * cosP).toFloat() * baseScale
            return Offset(sx, sy)
        }

        fun depthKey(v: Vec3): Double {
            val rx = v.x - L / 2.0
            val ry = v.y - W / 2.0
            return rx * sinY + ry * cosY
        }

        // 1. Subtle Blueprint Engineering Ground Grid
        drawBlueprintGrid(L, W, baseBldgH, ::project)

        // 2. Building Extrusion Box (Walls below roof slab)
        if (is3DMode) {
            drawPrism(
                x0 = 0.0, y0 = 0.0, x1 = L, y1 = W,
                zBottom = -baseBldgH, zTop = 0.0,
                topColor = CadRoofTop,
                sideColorA = CadRoofSide,
                sideColorB = Color(0xFF131B2E),
                edgeColor = CadRoofEdge,
                project = ::project,
                depthKey = ::depthKey,
                drawTop = true
            )
        } else {
            val topQuad = listOf(
                project(Vec3(0.0, 0.0, 0.0)),
                project(Vec3(L, 0.0, 0.0)),
                project(Vec3(L, W, 0.0)),
                project(Vec3(0.0, W, 0.0))
            )
            drawQuad(topQuad, CadRoofTop, CadRoofEdge, 2.5f)
        }

        // 3. Gable Ridge or Industrial Shed Accent Lines
        if (config.roofType == RoofType.GABLE_SLOPED) {
            val ridgeH = if (is3DMode) 1.35 else 0.0
            val ridgeA = project(Vec3(0.0, W / 2.0, ridgeH))
            val ridgeB = project(Vec3(L, W / 2.0, ridgeH))
            drawLine(
                color = HelioCyan.copy(alpha = 0.55f),
                start = ridgeA,
                end = ridgeB,
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )
        } else if (config.roofType == RoofType.COMMERCIAL_SHED) {
            for (i in 1..6) {
                val tx = L * i / 7.0
                drawLine(
                    color = CadGridLine.copy(alpha = 0.7f),
                    start = project(Vec3(tx, 0.0, 0.02)),
                    end = project(Vec3(tx, W, 0.02)),
                    strokeWidth = 1.5f
                )
            }
        }

        // 4. Projected Real-Time Sun Shadows on Roof Plane
        simulation.shadows.forEach { shadow ->
            if (shadow.polygon.size >= 3) {
                val path = Path()
                shadow.polygon.forEachIndexed { idx, pt ->
                    val clampedX = pt.x.coerceIn(0.0, L)
                    val clampedY = pt.y.coerceIn(0.0, W)
                    val p = project(Vec3(clampedX, clampedY, 0.03))
                    if (idx == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                }
                path.close()
                drawPath(path, color = CadShadowFill)
            }
        }

        // 5. Flat RCC Parapet Perimeter Walls
        if (config.roofType == RoofType.FLAT_RCC && config.parapetHeightM > 0.1) {
            val pH = config.parapetHeightM.coerceAtMost(2.2)
            val wallT = 0.22
            val parapetSegments = listOf(
                // North wall
                Triple(Vec3(L / 2.0, wallT / 2.0, pH / 2.0), Pair(0.0 to L, 0.0 to wallT), "N"),
                // South wall
                Triple(Vec3(L / 2.0, W - wallT / 2.0, pH / 2.0), Pair(0.0 to L, (W - wallT) to W), "S"),
                // West wall
                Triple(Vec3(wallT / 2.0, W / 2.0, pH / 2.0), Pair(0.0 to wallT, 0.0 to W), "W"),
                // East wall
                Triple(Vec3(L - wallT / 2.0, W / 2.0, pH / 2.0), Pair((L - wallT) to L, 0.0 to W), "E")
            ).sortedBy { depthKey(it.first) }

            parapetSegments.forEach { (_, bounds, _) ->
                val (xr, yr) = bounds
                drawPrism(
                    x0 = xr.first, y0 = yr.first, x1 = xr.second, y1 = yr.second,
                    zBottom = 0.0, zTop = if (is3DMode) pH else 0.05,
                    topColor = CadParapetTop,
                    sideColorA = Color(0xFF2B3954),
                    sideColorB = Color(0xFF202B42),
                    edgeColor = CadRoofEdge.copy(alpha = 0.8f),
                    project = ::project,
                    depthKey = ::depthKey,
                    drawTop = true
                )
            }
        }

        // 6. Painter's Algorithm Depth-Sorted Drawables (Solar Panels + 3D Obstacles)
        val drawItems = mutableListOf<Pair<Double, () -> Unit>>()

        // Tilted Solar Panels
        val tiltRad = Math.toRadians(config.tiltDeg.coerceIn(0.0, 50.0))
        val panelElevationLow = 0.35
        simulation.panels.forEach { panel ->
            val dKey = depthKey(Vec3(panel.centerX, panel.centerY, 0.5))
            drawItems.add(dKey to {
                val hx = panel.widthX / 2.0
                val hy = panel.depthY / 2.0
                val rise = if (is3DMode) (panel.depthY * sin(tiltRad) * 1.15).coerceAtMost(1.3) else 0.0
                val zLow = if (is3DMode) panelElevationLow else 0.06
                val zHigh = zLow + rise

                // Support legs in 3D mode
                if (is3DMode) {
                    val legColor = Color(0xFF94A3B8)
                    val bL = project(Vec3(panel.centerX - hx * 0.7, panel.centerY - hy * 0.8, 0.0))
                    val tL = project(Vec3(panel.centerX - hx * 0.7, panel.centerY - hy * 0.8, zHigh))
                    val bR = project(Vec3(panel.centerX + hx * 0.7, panel.centerY - hy * 0.8, 0.0))
                    val tR = project(Vec3(panel.centerX + hx * 0.7, panel.centerY - hy * 0.8, zHigh))
                    drawLine(legColor, bL, tL, strokeWidth = 1.5f)
                    drawLine(legColor, bR, tR, strokeWidth = 1.5f)
                }

                // Panel corners (north edge raised, south edge low — facing South in India)
                val nw = project(Vec3(panel.centerX - hx, panel.centerY - hy, zHigh))
                val ne = project(Vec3(panel.centerX + hx, panel.centerY - hy, zHigh))
                val se = project(Vec3(panel.centerX + hx, panel.centerY + hy, zLow))
                val sw = project(Vec3(panel.centerX - hx, panel.centerY + hy, zLow))

                val fill = if (panel.shaded) CadPanelShaded else {
                    if ((panel.row + panel.col) % 2 == 0) CadPanelCellLight else CadPanelCell
                }
                val border = if (panel.shaded) CadPanelShadedBorder else CadPanelGrid

                drawQuad(listOf(nw, ne, se, sw), fill, border, 1.4f)

                // Crisp PV cell busbar cross-lines
                val midTop = Offset((nw.x + ne.x) / 2f, (nw.y + ne.y) / 2f)
                val midBot = Offset((sw.x + se.x) / 2f, (sw.y + se.y) / 2f)
                val midLeft = Offset((nw.x + sw.x) / 2f, (nw.y + sw.y) / 2f)
                val midRight = Offset((ne.x + se.x) / 2f, (ne.y + se.y) / 2f)
                drawLine(border.copy(alpha = 0.45f), midTop, midBot, strokeWidth = 0.8f)
                drawLine(border.copy(alpha = 0.45f), midLeft, midRight, strokeWidth = 0.8f)
            })
        }

        // 3D Obstacles
        config.obstacles.forEach { obs ->
            val ox = obs.xNorm * L
            val oy = obs.yNorm * W
            val dKey = depthKey(Vec3(ox, oy, obs.heightM * 0.5)) + 0.05
            val isSelected = obs.id == selectedObstacleId
            drawItems.add(dKey to {
                drawObstacle3D(obs, ox, oy, is3DMode, isSelected, ::project, ::depthKey)
            })
        }

        drawItems.sortedBy { it.first }.forEach { it.second.invoke() }

        // 7. Sun Direction Vector & Glowing Solar Orb
        val sun = simulation.sunPosition
        if (sun.daylightActive) {
            val relAzRad = Math.toRadians(sun.azimuthDeg - (config.azimuthDeg - 180.0))
            val sunDist = maxDim * 0.72
            val sunX = L / 2.0 + sin(relAzRad) * sunDist
            val sunY = W / 2.0 - cos(relAzRad) * sunDist
            val sunZ = if (is3DMode) max(2.2, sin(Math.toRadians(sun.altitudeDeg)) * maxDim * 0.65) else 0.0
            val sunScreen = project(Vec3(sunX, sunY, sunZ))
            val roofCenterScreen = project(Vec3(L / 2.0, W / 2.0, 0.2))

            // Clamped indicator inside viewport margins
            val clampedSun = Offset(
                sunScreen.x.coerceIn(32f, w - 32f),
                sunScreen.y.coerceIn(32f, h - 32f)
            )
            // Golden Sun Ray line
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(SolarGoldBright.copy(alpha = 0.75f), SolarAmber.copy(alpha = 0.05f)),
                    start = clampedSun,
                    end = roofCenterScreen
                ),
                start = clampedSun,
                end = roofCenterScreen,
                strokeWidth = 2.5f
            )
            // Halo + Orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(CadSunGlow.copy(alpha = 0.65f), SolarAmber.copy(alpha = 0.15f), Color.Transparent),
                    center = clampedSun,
                    radius = 36f
                ),
                radius = 36f,
                center = clampedSun
            )
            drawCircle(
                color = SolarGoldBright,
                radius = 11f,
                center = clampedSun
            )
        }

        // 8. North Compass Arrow on top-left corner of canvas
        drawMiniCompass(Offset(42f, 44f), yawDeg, is3DMode)
    }
}

private fun DrawScope.drawBlueprintGrid(
    L: Double,
    W: Double,
    baseBldgH: Double,
    project: (Vec3) -> Offset
) {
    val margin = 3.0
    val step = 2.0
    val z = -baseBldgH
    var x = -margin
    while (x <= L + margin + 0.01) {
        drawLine(
            color = CadGridLine.copy(alpha = 0.35f),
            start = project(Vec3(x, -margin, z)),
            end = project(Vec3(x, W + margin, z)),
            strokeWidth = 1f
        )
        x += step
    }
    var y = -margin
    while (y <= W + margin + 0.01) {
        drawLine(
            color = CadGridLine.copy(alpha = 0.35f),
            start = project(Vec3(-margin, y, z)),
            end = project(Vec3(L + margin, y, z)),
            strokeWidth = 1f
        )
        y += step
    }
}

private fun DrawScope.drawObstacle3D(
    obs: RoofObstacle,
    ox: Double,
    oy: Double,
    is3DMode: Boolean,
    isSelected: Boolean,
    project: (Vec3) -> Offset,
    depthKey: (Vec3) -> Double
) {
    val hw = obs.widthM / 2.0
    val hd = obs.depthM / 2.0
    val h = if (is3DMode) obs.heightM.coerceAtMost(5.5) else 0.15
    val highlightEdge = if (isSelected) SolarGoldBright else Color(0xFF94A3B8)

    when (obs.type) {
        ObstacleType.WATER_TANK -> {
            // Draw hexagonal prism approximating a cylindrical Sintex tank
            val radius = min(hw, hd)
            val sides = 10
            val botPts = (0 until sides).map { i ->
                val a = 2.0 * Math.PI * i / sides
                project(Vec3(ox + radius * cos(a), oy + radius * sin(a), 0.0))
            }
            val topPts = (0 until sides).map { i ->
                val a = 2.0 * Math.PI * i / sides
                project(Vec3(ox + radius * cos(a), oy + radius * sin(a), h))
            }
            if (is3DMode) {
                for (i in 0 until sides) {
                    val next = (i + 1) % sides
                    val faceColor = if (i % 2 == 0) CadTankBody else Color(0xFF334155)
                    drawQuad(
                        listOf(botPts[i], botPts[next], topPts[next], topPts[i]),
                        faceColor,
                        Color(0xFF1E293B),
                        1f
                    )
                }
            }
            val topPath = Path().apply {
                topPts.forEachIndexed { idx, p -> if (idx == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
                close()
            }
            drawPath(topPath, color = Color(0xFF64748B))
            drawPath(topPath, color = highlightEdge, style = Stroke(width = if (isSelected) 3f else 1.5f))
        }

        ObstacleType.TREE -> {
            // Trunk + vibrant layered 3D canopy
            if (is3DMode) {
                drawPrism(
                    ox - 0.22, oy - 0.22, ox + 0.22, oy + 0.22,
                    0.0, h * 0.45,
                    Color(0xFF78350F), Color(0xFF713F12), Color(0xFF451A03), Color(0xFF451A03),
                    project, depthKey, drawTop = false
                )
            }
            val canopyCenter = project(Vec3(ox, oy, if (is3DMode) h * 0.78 else 0.1))
            val canopyEdge = project(Vec3(ox + hw, oy, if (is3DMode) h * 0.78 else 0.1))
            val rPx = (canopyEdge - canopyCenter).getDistance().coerceIn(14f, 68f)
            drawCircle(color = CadTreeCanopy, radius = rPx, center = canopyCenter)
            drawCircle(
                color = Color(0xFF22C55E).copy(alpha = 0.6f),
                radius = rPx * 0.65f,
                center = Offset(canopyCenter.x - rPx * 0.18f, canopyCenter.y - rPx * 0.18f)
            )
            drawCircle(
                color = if (isSelected) SolarGoldBright else Color(0xFF4ADE80),
                radius = rPx,
                center = canopyCenter,
                style = Stroke(width = if (isSelected) 3f else 1.5f)
            )
        }

        ObstacleType.MUMTY -> {
            drawPrism(
                ox - hw, oy - hd, ox + hw, oy + hd,
                0.0, h,
                topColor = Color(0xFF94A3B8),
                sideColorA = CadMumtyBody,
                sideColorB = Color(0xFF475569),
                edgeColor = highlightEdge,
                project = project,
                depthKey = depthKey,
                drawTop = true
            )
        }

        ObstacleType.AC_UNIT -> {
            drawPrism(
                ox - hw, oy - hd, ox + hw, oy + hd,
                0.0, h,
                topColor = Color(0xFFCBD5E1),
                sideColorA = Color(0xFF64748B),
                sideColorB = Color(0xFF475569),
                edgeColor = highlightEdge,
                project = project,
                depthKey = depthKey,
                drawTop = true
            )
        }
    }
}

private fun DrawScope.drawPrism(
    x0: Double,
    y0: Double,
    x1: Double,
    y1: Double,
    zBottom: Double,
    zTop: Double,
    topColor: Color,
    sideColorA: Color,
    sideColorB: Color,
    edgeColor: Color,
    project: (Vec3) -> Offset,
    depthKey: (Vec3) -> Double,
    drawTop: Boolean
) {
    val b00 = project(Vec3(x0, y0, zBottom))
    val b10 = project(Vec3(x1, y0, zBottom))
    val b11 = project(Vec3(x1, y1, zBottom))
    val b01 = project(Vec3(x0, y1, zBottom))

    val t00 = project(Vec3(x0, y0, zTop))
    val t10 = project(Vec3(x1, y0, zTop))
    val t11 = project(Vec3(x1, y1, zTop))
    val t01 = project(Vec3(x0, y1, zTop))

    val faces = listOf(
        Triple(depthKey(Vec3((x0 + x1) / 2, y0, (zBottom + zTop) / 2)), listOf(b00, b10, t10, t00), sideColorA),
        Triple(depthKey(Vec3((x0 + x1) / 2, y1, (zBottom + zTop) / 2)), listOf(b11, b01, t01, t11), sideColorA),
        Triple(depthKey(Vec3(x0, (y0 + y1) / 2, (zBottom + zTop) / 2)), listOf(b01, b00, t00, t01), sideColorB),
        Triple(depthKey(Vec3(x1, (y0 + y1) / 2, (zBottom + zTop) / 2)), listOf(b10, b11, t11, t10), sideColorB)
    ).sortedBy { it.first }

    // Draw the 2 frontmost side faces
    faces.takeLast(2).forEach { (_, pts, color) ->
        drawQuad(pts, color, edgeColor.copy(alpha = 0.55f), 1.2f)
    }

    if (drawTop) {
        drawQuad(listOf(t00, t10, t11, t01), topColor, edgeColor, 1.5f)
    }
}

private fun DrawScope.drawQuad(
    pts: List<Offset>,
    fill: Color,
    stroke: Color,
    strokeWidth: Float
) {
    val path = Path().apply {
        moveTo(pts[0].x, pts[0].y)
        lineTo(pts[1].x, pts[1].y)
        lineTo(pts[2].x, pts[2].y)
        lineTo(pts[3].x, pts[3].y)
        close()
    }
    drawPath(path, color = fill)
    drawPath(path, color = stroke, style = Stroke(width = strokeWidth))
}

private fun DrawScope.drawMiniCompass(center: Offset, yawDeg: Float, is3DMode: Boolean) {
    val r = 20f
    drawCircle(color = Color(0xCC0B132B), radius = r, center = center)
    drawCircle(color = CadRoofEdge, radius = r, center = center, style = Stroke(width = 1.5f))
    val angleRad = Math.toRadians(if (is3DMode) -yawDeg.toDouble() else 0.0)
    val northTip = Offset(
        center.x + (sin(angleRad) * (r - 4f)).toFloat(),
        center.y - (cos(angleRad) * (r - 4f)).toFloat()
    )
    val southTip = Offset(
        center.x - (sin(angleRad) * (r - 6f)).toFloat(),
        center.y + (cos(angleRad) * (r - 6f)).toFloat()
    )
    drawLine(Color(0xFFEF4444), center, northTip, strokeWidth = 3f, cap = StrokeCap.Round)
    drawLine(Color(0xFF94A3B8), center, southTip, strokeWidth = 2.5f, cap = StrokeCap.Round)
    drawCircle(SolarGoldBright, radius = 2.5f, center = center)
}
