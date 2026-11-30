package com.example.ui.auth

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CompassCalibration
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.auth.attemptAutoSignIn
import com.example.data.auth.onGoogleSignInClicked
import com.example.ui.theme.CadPanelCellLight
import com.example.ui.theme.CadPanelGrid
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.HelioCyan
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.PanelOutline
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarGoldBright
import com.example.ui.theme.YieldEmerald

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var isCheckingAutoSignIn by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isCheckingAutoSignIn = false
                onAuthSuccess()
            },
            onUnauthenticated = {
                isCheckingAutoSignIn = false
            },
            scope = scope
        )
    }

    val infiniteTransition = rememberInfiniteTransition(label = "solar_glow")
    val sunPulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DeepObsidian, MidnightVoid, Color(0xFF040812))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Hero Isometric Solar Engineering Graphic
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(164.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    SolarAmber.copy(alpha = 0.24f),
                                    HelioCyan.copy(alpha = 0.08f),
                                    Color.Transparent
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(144.dp)) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        // Radiant Sun Arc
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(SolarGoldBright.copy(alpha = 0.85f), SolarAmber.copy(alpha = 0.2f), Color.Transparent),
                                center = Offset(cx + 22f, cy - 26f),
                                radius = 44f * sunPulse
                            ),
                            radius = 44f * sunPulse,
                            center = Offset(cx + 22f, cy - 26f)
                        )
                        drawCircle(
                            color = SolarGoldBright,
                            radius = 15f,
                            center = Offset(cx + 22f, cy - 26f)
                        )
                        // Isometric Solar Panel Diamond
                        val pTop = Offset(cx - 4f, cy - 24f)
                        val pRight = Offset(cx + 52f, cy + 8f)
                        val pBottom = Offset(cx - 4f, cy + 42f)
                        val pLeft = Offset(cx - 60f, cy + 8f)
                        val panelPath = Path().apply {
                            moveTo(pTop.x, pTop.y)
                            lineTo(pRight.x, pRight.y)
                            lineTo(pBottom.x, pBottom.y)
                            lineTo(pLeft.x, pLeft.y)
                            close()
                        }
                        drawPath(panelPath, color = CadPanelCellLight)
                        drawPath(panelPath, color = SolarAmber, style = Stroke(width = 3f))

                        // Cell grid lines
                        for (i in 1..3) {
                            val t = i / 4f
                            val lStart = Offset(
                                pTop.x + (pLeft.x - pTop.x) * t,
                                pTop.y + (pLeft.y - pTop.y) * t
                            )
                            val lEnd = Offset(
                                pRight.x + (pBottom.x - pRight.x) * t,
                                pRight.y + (pBottom.y - pRight.y) * t
                            )
                            drawLine(CadPanelGrid.copy(alpha = 0.7f), lStart, lEnd, strokeWidth = 1.6f)

                            val rStart = Offset(
                                pTop.x + (pRight.x - pTop.x) * t,
                                pTop.y + (pRight.y - pTop.y) * t
                            )
                            val rEnd = Offset(
                                pLeft.x + (pBottom.x - pLeft.x) * t,
                                pLeft.y + (pBottom.y - pLeft.y) * t
                            )
                            drawLine(CadPanelGrid.copy(alpha = 0.7f), rStart, rEnd, strokeWidth = 1.6f)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    color = SolarAmber.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.border(1.dp, SolarAmber.copy(alpha = 0.4f), RoundedCornerShape(50))
                ) {
                    Text(
                        text = "PRO SOLAR EPC SUITE • INDIA EDITION",
                        style = MaterialTheme.typography.labelSmall,
                        color = SolarGoldBright,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "HelioGrid Studio",
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Interactive 3D rooftop CAD, live sun-shadow simulation, SLD electrical engineering, PM Surya Ghar PDF proposals & cloud CRM.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 4 Core Capabilities Grid
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FeatureTile(
                        icon = Icons.Default.ViewInAr,
                        tint = HelioCyan,
                        title = "3D CAD & Sun Sim",
                        subtitle = "Orbitable roof, obstacles & real shadow loss",
                        modifier = Modifier.weight(1f)
                    )
                    FeatureTile(
                        icon = Icons.Default.Bolt,
                        tint = SolarAmber,
                        title = "SLD & BOM Engine",
                        subtitle = "Auto-stringing, inverter & cable sizing",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FeatureTile(
                        icon = Icons.Default.Description,
                        tint = YieldEmerald,
                        title = "PDF Proposals",
                        subtitle = "PM Surya Ghar ROI & instant WhatsApp share",
                        modifier = Modifier.weight(1f)
                    )
                    FeatureTile(
                        icon = Icons.Default.CompassCalibration,
                        tint = SolarGoldBright,
                        title = "Field Sensors",
                        subtitle = "Live roof compass & tilt clinometer",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Auth Action Card
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (errorMessage != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Text(
                            text = errorMessage ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        errorMessage = null
                        isLoading = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isLoading = false
                                errorMessage = msg
                            },
                            scope = scope,
                            onAuthCancelled = {
                                isLoading = false
                            }
                        )
                    },
                    enabled = !isLoading && !isCheckingAutoSignIn,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SolarAmber,
                        contentColor = Color(0xFF1A1000)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("google_sign_in_button")
                ) {
                    if (isLoading || isCheckingAutoSignIn) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = Color(0xFF1A1000),
                            strokeWidth = 2.5.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (isCheckingAutoSignIn) "Restoring Session..." else "Signing in...",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.WbSunny,
                            contentDescription = "Google Sign-In",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Sign in with Google",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Cloud-syncs all 3D solar designs, client CRM & company branding securely.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun FeatureTile(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SlateSurface.copy(alpha = 0.9f),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.border(1.dp, PanelOutline.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
