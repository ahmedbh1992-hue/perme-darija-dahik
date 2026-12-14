package com.example

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

data class ExhaustPuff(
    val x: Float,
    val y: Float,
    val z: Float,
    val age: Float
)

data class RenderSceneState(
    val env: RoadEnvironment = RoadEnvironment.RESIDENTIAL,
    val roadOffset: Float = 0f,
    val carX: Float = 1.65f,
    val lateralVelocity: Float = 0f,
    val speedKmh: Float = 30f,
    val isBraking: Boolean = false,
    val lightMode: String = "off", // "off" | "low" | "high" | "fog"
    val activeScenario: DrivingScenario? = null,
    val scenarioZ: Float = -52f,
    val hazardCrossX: Float = -2.6f,
    val slowVehicleZ: Float = -46f,
    val trafficLightGreen: Boolean = false,
    val exhaustPuffs: List<ExhaustPuff> = emptyList(),
    val rainTick: Float = 0f
)

private data class ProjectedPoint(val sx: Float, val sy: Float, val scale: Float, val valid: Boolean)

// True 3D perspective projection matching camera at (0, 5.5, 9.5) looking toward (0, 0, -15)
private fun project3D(wx: Float, wy: Float, wz: Float, w: Float, h: Float): ProjectedPoint {
    val camY = 5.5f
    val camZ = 9.5f
    val pitch = 0.22f // slight downward look toward (0, 0, -15)
    val dx = wx
    val dy = wy - camY
    val dz = wz - camZ

    // Rotate around X by +pitch
    val cosP = cos(pitch)
    val sinP = sin(pitch)
    val ry = dy * cosP - dz * sinP
    val rz = dy * sinP + dz * cosP

    val depth = -rz
    if (depth <= 0.4f) return ProjectedPoint(0f, 0f, 0f, false)

    val fovScale = h * 0.92f
    val sx = w * 0.5f + (dx / depth) * fovScale
    val sy = h * 0.44f - (ry / depth) * fovScale
    return ProjectedPoint(sx, sy, fovScale / depth, true)
}

@Composable
fun Driving3DCanvas(
    state: RenderSceneState,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val horizonY = project3D(0f, 0f, -150f, w, h).sy.coerceIn(h * 0.25f, h * 0.5f)

        drawSkyAndGround(state.env, w, h, horizonY)
        drawRoadSurfaceAndCurbs(state, w, h)
        drawSpacingCheckedScenery(state, w, h)
        drawActiveScenarioElements(state, w, h)
        drawHeadlightCones(state, w, h)
        drawExhaustSmoke(state.exhaustPuffs, w, h)
        drawClassicR4Car(state, w, h)
        drawWeatherOverlay(state, w, h, horizonY)
    }
}

private fun DrawScope.drawSkyAndGround(env: RoadEnvironment, w: Float, h: Float, horizonY: Float) {
    val (skyTop, skyBot, groundTop, groundBot) = when (env) {
        RoadEnvironment.RESIDENTIAL -> listOf(Color(0xFF0284C7), Color(0xFFBAE6FD), Color(0xFFD6B588), Color(0xFFB48B57))
        RoadEnvironment.SOUK -> listOf(Color(0xFFD97706), Color(0xFFFDE68A), Color(0xFFC2955D), Color(0xFF9A6D3B))
        RoadEnvironment.HIGHWAY -> listOf(Color(0xFF1D4ED8), Color(0xFF93C5FD), Color(0xFFB5A27B), Color(0xFF8C7A58))
        RoadEnvironment.NIGHT_FOG -> listOf(Color(0xFF020617), Color(0xFF1E293B), Color(0xFF1E293B), Color(0xFF0F172A))
    }

    drawRect(
        brush = Brush.verticalGradient(listOf(skyTop, skyBot), 0f, horizonY),
        topLeft = Offset.Zero,
        size = Size(w, horizonY + 4f)
    )
    drawRect(
        brush = Brush.verticalGradient(listOf(groundTop, groundBot), horizonY, h),
        topLeft = Offset(0f, horizonY),
        size = Size(w, h - horizonY)
    )

    // Sun or Moon
    val orbColor = if (env == RoadEnvironment.NIGHT_FOG) Color(0xFFE2E8F0) else Color(0xFFFEF08A)
    drawCircle(
        color = orbColor.copy(alpha = 0.9f),
        radius = w * 0.06f,
        center = Offset(w * 0.82f, horizonY * 0.42f)
    )
}

private fun DrawScope.drawRoadSurfaceAndCurbs(state: RenderSceneState, w: Float, h: Float) {
    val segments = 32
    val zStart = 8f
    val zEnd = -120f
    val step = (zStart - zEnd) / segments

    val isSolidLine = state.activeScenario?.type == "overtake" &&
        (state.activeScenario.subtype == "solid_no" || state.activeScenario.subtype == "curve_no")
    val asphaltColor = if (state.env == RoadEnvironment.NIGHT_FOG) Color(0xFF1E293B) else Color(0xFF334155)
    val sidewalkColor = if (state.env == RoadEnvironment.NIGHT_FOG) Color(0xFF475569) else Color(0xFFCBD5E1)

    for (i in 0 until segments) {
        val zNear = zStart - i * step
        val zFar = zNear - step
        val segIndex = ((zNear - state.roadOffset) / 4f).toInt()

        // Sidewalks
        drawQuad3D(-8.2f, 0.05f, zNear, -4.4f, 0.05f, zNear, -4.4f, 0.05f, zFar, -8.2f, 0.05f, zFar, sidewalkColor, w, h)
        drawQuad3D(4.4f, 0.05f, zNear, 8.2f, 0.05f, zNear, 8.2f, 0.05f, zFar, 4.4f, 0.05f, zFar, sidewalkColor, w, h)

        // Asphalt
        drawQuad3D(-4.2f, 0f, zNear, 4.2f, 0f, zNear, 4.2f, 0f, zFar, -4.2f, 0f, zFar, asphaltColor, w, h)

        // Red-and-white Moroccan curbs
        val isRed = (segIndex and 1) == 0
        var rightCurbColor = if (isRed) Color(0xFFDC2626) else Color(0xFFF8FAFC)
        val leftCurbColor = rightCurbColor

        // Blue parking bay highlight during park(blue_ok)
        if (state.activeScenario?.type == "park" && state.activeScenario.subtype == "blue_ok") {
            if (zNear in (state.scenarioZ - 7f)..(state.scenarioZ + 7f)) {
                rightCurbColor = Color(0xFF2563EB)
            }
        }

        drawQuad3D(-4.45f, 0.12f, zNear, -4.15f, 0.12f, zNear, -4.15f, 0.12f, zFar, -4.45f, 0.12f, zFar, leftCurbColor, w, h)
        drawQuad3D(4.15f, 0.12f, zNear, 4.45f, 0.12f, zNear, 4.45f, 0.12f, zFar, 4.15f, 0.12f, zFar, rightCurbColor, w, h)

        // Center line (solid yellow vs dashed)
        if (isSolidLine) {
            drawQuad3D(-0.12f, 0.02f, zNear, 0.12f, 0.02f, zNear, 0.12f, 0.02f, zFar, -0.12f, 0.02f, zFar, Color(0xFFFACC15), w, h)
        } else if ((segIndex and 1) == 0) {
            drawQuad3D(-0.1f, 0.02f, zNear, 0.1f, 0.02f, zNear, 0.1f, 0.02f, zFar, -0.1f, 0.02f, zFar, Color(0xFFFEF08A), w, h)
        }
    }
}

private fun DrawScope.drawSpacingCheckedScenery(state: RenderSceneState, w: Float, h: Float) {
    // Strictly spaced Z slots every 14 units so props NEVER overlap
    val slotSpacing = 14f
    val baseSlot = (state.roadOffset / slotSpacing).toInt()

    for (slot in (baseSlot + 7) downTo (baseSlot - 1)) {
        val worldZ = slot * slotSpacing - state.roadOffset
        if (worldZ < -110f || worldZ > 7f) continue

        val kindLeft = ((slot % 3) + 3) % 3
        val kindRight = (((slot + 1) % 3) + 3) % 3

        // Left side prop
        if (state.env != RoadEnvironment.HIGHWAY && kindLeft == 0) {
            drawCafe3D(-6.4f, worldZ, w, h)
        } else if (state.env != RoadEnvironment.HIGHWAY && kindLeft == 1) {
            drawShop3D(-6.4f, worldZ, Color(0xFF0284C7), w, h)
        } else {
            drawPalm3D(-5.3f, worldZ, w, h)
        }

        // Right side prop (staggered by +7 units for zero symmetry overlap)
        val rightZ = worldZ - 7f
        if (rightZ in -110f..7f) {
            if (state.env == RoadEnvironment.HIGHWAY && (((slot % 4) + 4) % 4) == 0) {
                drawVehicle3D(5.5f, rightZ, Color(0xFF475569), isGendarme = true, w = w, h = h)
            } else if (state.env != RoadEnvironment.HIGHWAY && kindRight == 0) {
                drawShop3D(6.4f, rightZ, Color(0xFFEA580C), w, h)
            } else if (state.env == RoadEnvironment.SOUK && kindRight == 1) {
                drawCafe3D(6.4f, rightZ, w, h)
            } else {
                drawPalm3D(5.3f, rightZ, w, h)
            }
        }
    }
}

private fun DrawScope.drawActiveScenarioElements(state: RenderSceneState, w: Float, h: Float) {
    val sc = state.activeScenario ?: return
    val z = state.scenarioZ

    when (sc.type) {
        "stop" -> {
            // Stop white line
            drawQuad3D(0.1f, 0.03f, z + 0.3f, 4.0f, 0.03f, z + 0.3f, 4.0f, 0.03f, z - 0.3f, 0.1f, 0.03f, z - 0.3f, Color.White, w, h)
            when (sc.subtype) {
                "stop_sign" -> drawSignPost3D(4.6f, z, Color(0xFFDC2626), Color.White, "STOP", w, h)
                "red_light" -> drawTrafficLight3D(4.6f, z, state.trafficLightGreen, w, h)
                "pedestrian" -> {
                    for (sx in -3..3) {
                        drawQuad3D(sx - 0.25f, 0.03f, z + 1.0f, sx + 0.25f, 0.03f, z + 1.0f, sx + 0.25f, 0.03f, z - 1.0f, sx - 0.25f, 0.03f, z - 1.0f, Color.White, w, h)
                    }
                    drawPedestrians3D(state.hazardCrossX, z, w, h)
                }
                "karrossa" -> drawMoulKarrossa3D(state.hazardCrossX, z, w, h)
                "gendarme_check" -> {
                    drawVehicle3D(3.1f, z, Color(0xFF475569), isGendarme = true, w = w, h = h)
                    drawSignPost3D(4.6f, z, Color(0xFFDC2626), Color.White, "STOP", w, h)
                }
            }
        }
        "overtake" -> {
            val isTruck = state.env == RoadEnvironment.HIGHWAY
            drawVehicle3D(
                1.65f,
                state.slowVehicleZ,
                if (isTruck) Color(0xFF64748B) else Color(0xFFDC2626),
                isTaxi = !isTruck,
                isTruck = isTruck,
                w = w,
                h = h
            )
            val isForbidden = sc.subtype == "solid_no" || sc.subtype == "curve_no"
            val signColor = if (isForbidden) Color(0xFFDC2626) else Color(0xFF2563EB)
            drawSignPost3D(4.6f, z - 4f, Color.White, signColor, if (isForbidden) "X" else "<", w, h)
        }
        "park" -> {
            val isBlue = sc.subtype == "blue_ok"
            if (isBlue) {
                drawQuad3D(1.4f, 0.03f, z + 4.5f, 4.0f, 0.03f, z + 4.5f, 4.0f, 0.03f, z - 4.5f, 1.4f, 0.03f, z - 4.5f, Color(0x553B82F6), w, h)
                drawSignPost3D(4.7f, z + 2f, Color(0xFF2563EB), Color.White, "P", w, h)
            } else {
                drawSignPost3D(4.7f, z + 2f, Color(0xFFDC2626), Color.White, "NO", w, h)
            }
        }
        "speed" -> {
            drawSignPost3D(4.6f, z, Color.White, Color(0xFFDC2626), "${sc.speedLimit}", w, h)
        }
        "lights" -> {
            drawSignPost3D(4.6f, z, Color(0xFF1D4ED8), Color(0xFFFACC15), "L", w, h)
        }
        "mechanic_alert" -> {
            drawSignPost3D(4.6f, z, Color(0xFFDC2626), Color(0xFFFACC15), "!", w, h)
        }
    }
}

private fun DrawScope.drawHeadlightCones(state: RenderSceneState, w: Float, h: Float) {
    if (state.lightMode == "off") return
    val coneColor = when (state.lightMode) {
        "fog" -> Color(0x55FBBF24)
        "high" -> Color(0x55FEF9C3)
        else -> Color(0x38FEF9C3)
    }
    val reachZ = if (state.lightMode == "high") -34f else -20f
    val spread = if (state.lightMode == "high") 2.6f else 1.9f
    drawQuad3D(
        state.carX - 0.65f, 0.04f, -0.4f,
        state.carX + 0.65f, 0.04f, -0.4f,
        state.carX + spread, 0.04f, reachZ,
        state.carX - spread, 0.04f, reachZ,
        coneColor, w, h
    )
}

private fun DrawScope.drawExhaustSmoke(puffs: List<ExhaustPuff>, w: Float, h: Float) {
    puffs.forEach { puff ->
        val p = project3D(puff.x, puff.y, puff.z, w, h)
        if (p.valid) {
            val alpha = (1f - puff.age).coerceIn(0f, 0.55f)
            val radius = (0.14f + puff.age * 0.3f) * p.scale
            drawCircle(
                color = Color(0xFFCBD5E1).copy(alpha = alpha),
                radius = radius,
                center = Offset(p.sx, p.sy)
            )
        }
    }
}

private fun DrawScope.drawClassicR4Car(state: RenderSceneState, w: Float, h: Float) {
    val p = project3D(state.carX, 0f, 1.5f, w, h)
    if (!p.valid) return
    val s = p.scale
    val cx = p.sx
    val baseY = p.sy

    val tiltDeg = (-state.lateralVelocity * 1.4f).coerceIn(-6f, 6f)
    val cargoTiltDeg = (-state.lateralVelocity * 3.8f).coerceIn(-16f, 16f)

    rotate(degrees = tiltDeg, pivot = Offset(cx, baseY - 0.7f * s)) {
        // Shadow
        drawOval(
            color = Color(0x66000000),
            topLeft = Offset(cx - 1.05f * s, baseY - 0.15f * s),
            size = Size(2.1f * s, 0.38f * s)
        )

        // Wheels
        drawRoundRect(
            color = Color(0xFF0F172A),
            topLeft = Offset(cx - 0.96f * s, baseY - 0.42f * s),
            size = Size(0.28f * s, 0.44f * s),
            cornerRadius = CornerRadius(4f, 4f)
        )
        drawRoundRect(
            color = Color(0xFF0F172A),
            topLeft = Offset(cx + 0.68f * s, baseY - 0.42f * s),
            size = Size(0.28f * s, 0.44f * s),
            cornerRadius = CornerRadius(4f, 4f)
        )

        // Main white body
        drawRoundRect(
            color = Color(0xFFF8FAFC),
            topLeft = Offset(cx - 0.9f * s, baseY - 0.92f * s),
            size = Size(1.8f * s, 0.62f * s),
            cornerRadius = CornerRadius(8f, 8f)
        )

        // Colorful Driving School Doors (left red, right blue)
        drawRect(
            color = Color(0xFFDC2626),
            topLeft = Offset(cx - 0.92f * s, baseY - 0.88f * s),
            size = Size(0.14f * s, 0.48f * s)
        )
        drawRect(
            color = Color(0xFF2563EB),
            topLeft = Offset(cx + 0.78f * s, baseY - 0.88f * s),
            size = Size(0.14f * s, 0.48f * s)
        )

        // Cabin & Rear Window
        drawRoundRect(
            color = Color(0xFFE2E8F0),
            topLeft = Offset(cx - 0.74f * s, baseY - 1.48f * s),
            size = Size(1.48f * s, 0.6f * s),
            cornerRadius = CornerRadius(10f, 10f)
        )
        drawRoundRect(
            color = Color(0xFF1E293B),
            topLeft = Offset(cx - 0.6f * s, baseY - 1.4f * s),
            size = Size(1.2f * s, 0.42f * s),
            cornerRadius = CornerRadius(6f, 6f)
        )

        // Bumper
        drawRoundRect(
            color = Color(0xFF94A3B8),
            topLeft = Offset(cx - 0.94f * s, baseY - 0.4f * s),
            size = Size(1.88f * s, 0.14f * s),
            cornerRadius = CornerRadius(4f, 4f)
        )

        // Brake Lights (bright glowing red when braking!)
        val brakeColor = if (state.isBraking) Color(0xFFFF1744) else Color(0xFF7F1D1D)
        drawRoundRect(
            color = brakeColor,
            topLeft = Offset(cx - 0.78f * s, baseY - 0.76f * s),
            size = Size(0.28f * s, 0.16f * s),
            cornerRadius = CornerRadius(3f, 3f)
        )
        drawRoundRect(
            color = brakeColor,
            topLeft = Offset(cx + 0.5f * s, baseY - 0.76f * s),
            size = Size(0.28f * s, 0.16f * s),
            cornerRadius = CornerRadius(3f, 3f)
        )

        // Roof Rack
        drawRect(
            color = Color(0xFF475569),
            topLeft = Offset(cx - 0.68f * s, baseY - 1.54f * s),
            size = Size(1.36f * s, 0.08f * s)
        )

        // Driving School "L" Sign on roof
        drawRoundRect(
            color = Color(0xFFFACC15),
            topLeft = Offset(cx - 0.22f * s, baseY - 1.94f * s),
            size = Size(0.44f * s, 0.36f * s),
            cornerRadius = CornerRadius(4f, 4f)
        )
        // Letter L stroke inside sign
        drawRect(
            color = Color(0xFF1E3A8A),
            topLeft = Offset(cx - 0.08f * s, baseY - 1.88f * s),
            size = Size(0.07f * s, 0.24f * s)
        )
        drawRect(
            color = Color(0xFF1E3A8A),
            topLeft = Offset(cx - 0.08f * s, baseY - 1.7f * s),
            size = Size(0.18f * s, 0.06f * s)
        )

        // Swaying Suitcase & Blue Boutagaz on roof!
        rotate(degrees = cargoTiltDeg, pivot = Offset(cx, baseY - 1.54f * s)) {
            // Brown Suitcase
            drawRoundRect(
                color = Color(0xFF92400E),
                topLeft = Offset(cx - 0.62f * s, baseY - 1.82f * s),
                size = Size(0.46f * s, 0.26f * s),
                cornerRadius = CornerRadius(3f, 3f)
            )
            // Blue Boutagaz Cylinder
            drawRoundRect(
                color = Color(0xFF0284C7),
                topLeft = Offset(cx + 0.2f * s, baseY - 1.98f * s),
                size = Size(0.36f * s, 0.44f * s),
                cornerRadius = CornerRadius(8f, 8f)
            )
            // Brass valve
            drawRect(
                color = Color(0xFFFACC15),
                topLeft = Offset(cx + 0.33f * s, baseY - 2.08f * s),
                size = Size(0.1f * s, 0.1f * s)
            )
        }
    }
}

private fun DrawScope.drawWeatherOverlay(state: RenderSceneState, w: Float, h: Float, horizonY: Float) {
    val isFogScenario = state.activeScenario?.type == "lights" && state.activeScenario.subtype == "fog_lights"
    if (state.env == RoadEnvironment.NIGHT_FOG || isFogScenario) {
        val fogAlpha = if (isFogScenario) 0.44f else 0.24f
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF94A3B8).copy(alpha = fogAlpha), Color.Transparent),
                horizonY - 20f,
                h * 0.78f
            ),
            topLeft = Offset(0f, 0f),
            size = Size(w, h)
        )
    }

    if (state.env == RoadEnvironment.NIGHT_FOG) {
        // Animated raindrops
        for (i in 0 until 45) {
            val rx = ((i * 97 + (state.rainTick * 40).toInt()) % w.toInt()).toFloat()
            val ry = ((i * 173 + (state.rainTick * 520).toInt()) % h.toInt()).toFloat()
            drawLine(
                color = Color(0x9993C5FD),
                start = Offset(rx, ry),
                end = Offset(rx - 4f, ry + 18f),
                strokeWidth = 2f
            )
        }
    }
}

private fun DrawScope.drawQuad3D(
    x1: Float, y1: Float, z1: Float,
    x2: Float, y2: Float, z2: Float,
    x3: Float, y3: Float, z3: Float,
    x4: Float, y4: Float, z4: Float,
    color: Color,
    w: Float,
    h: Float
) {
    val p1 = project3D(x1, y1, z1, w, h)
    val p2 = project3D(x2, y2, z2, w, h)
    val p3 = project3D(x3, y3, z3, w, h)
    val p4 = project3D(x4, y4, z4, w, h)
    if (!p1.valid || !p2.valid || !p3.valid || !p4.valid) return
    val path = Path().apply {
        moveTo(p1.sx, p1.sy)
        lineTo(p2.sx, p2.sy)
        lineTo(p3.sx, p3.sy)
        lineTo(p4.sx, p4.sy)
        close()
    }
    drawPath(path, color = color)
}

private fun DrawScope.drawPalm3D(wx: Float, wz: Float, w: Float, h: Float) {
    val base = project3D(wx, 0f, wz, w, h)
    if (!base.valid) return
    val s = base.scale
    // Trunk
    drawRect(
        color = Color(0xFF78350F),
        topLeft = Offset(base.sx - 0.14f * s, base.sy - 3.8f * s),
        size = Size(0.28f * s, 3.8f * s)
    )
    // Leaves
    for (angle in listOf(-40f, -15f, 15f, 40f)) {
        rotate(degrees = angle, pivot = Offset(base.sx, base.sy - 3.7f * s)) {
            drawOval(
                color = Color(0xFF15803D),
                topLeft = Offset(base.sx - 0.9f * s, base.sy - 4.1f * s),
                size = Size(1.8f * s, 0.55f * s)
            )
        }
    }
}

private fun DrawScope.drawCafe3D(wx: Float, wz: Float, w: Float, h: Float) {
    val base = project3D(wx, 0f, wz, w, h)
    if (!base.valid) return
    val s = base.scale
    // Wall
    drawRect(
        color = Color(0xFFFEF3C7),
        topLeft = Offset(base.sx - 1.4f * s, base.sy - 2.9f * s),
        size = Size(2.8f * s, 2.9f * s)
    )
    // Red awning
    val awningX = if (wx < 0) base.sx + 0.8f * s else base.sx - 2.0f * s
    drawRect(
        color = Color(0xFFB91C1C),
        topLeft = Offset(awningX, base.sy - 2.1f * s),
        size = Size(1.2f * s, 0.38f * s)
    )
    // Outdoor table & customer
    val tx = if (wx < 0) base.sx + 1.3f * s else base.sx - 1.3f * s
    drawRect(color = Color.White, topLeft = Offset(tx - 0.25f * s, base.sy - 0.65f * s), size = Size(0.5f * s, 0.65f * s))
    drawCircle(color = Color(0xFF1D4ED8), radius = 0.22f * s, center = Offset(tx + 0.35f * s, base.sy - 0.9f * s))
}

private fun DrawScope.drawShop3D(wx: Float, wz: Float, accent: Color, w: Float, h: Float) {
    val base = project3D(wx, 0f, wz, w, h)
    if (!base.valid) return
    val s = base.scale
    drawRect(
        color = Color(0xFFFDE047),
        topLeft = Offset(base.sx - 1.4f * s, base.sy - 3.2f * s),
        size = Size(2.8f * s, 3.2f * s)
    )
    drawRect(
        color = accent,
        topLeft = Offset(base.sx - 0.9f * s, base.sy - 1.9f * s),
        size = Size(1.8f * s, 1.9f * s)
    )
}

private fun DrawScope.drawVehicle3D(
    wx: Float, wz: Float, color: Color,
    isTaxi: Boolean = false, isTruck: Boolean = false, isGendarme: Boolean = false,
    w: Float, h: Float
) {
    val base = project3D(wx, 0f, wz, w, h)
    if (!base.valid) return
    val s = base.scale
    val heightFactor = if (isTruck) 1.95f else 1.25f
    drawRoundRect(
        color = color,
        topLeft = Offset(base.sx - 0.9f * s, base.sy - heightFactor * s),
        size = Size(1.8f * s, heightFactor * s),
        cornerRadius = CornerRadius(6f, 6f)
    )
    if (isTaxi) {
        drawRect(
            color = Color(0xFFFACC15),
            topLeft = Offset(base.sx - 0.24f * s, base.sy - 1.48f * s),
            size = Size(0.48f * s, 0.22f * s)
        )
    } else if (isGendarme) {
        drawRect(
            color = Color(0xFF2563EB),
            topLeft = Offset(base.sx - 0.35f * s, base.sy - 1.48f * s),
            size = Size(0.35f * s, 0.2f * s)
        )
        drawRect(
            color = Color(0xFFEF4444),
            topLeft = Offset(base.sx, base.sy - 1.48f * s),
            size = Size(0.35f * s, 0.2f * s)
        )
    }
}

private fun DrawScope.drawMoulKarrossa3D(wx: Float, wz: Float, w: Float, h: Float) {
    val base = project3D(wx, 0f, wz, w, h)
    if (!base.valid) return
    val s = base.scale
    // Wooden cart
    drawRoundRect(
        color = Color(0xFF92400E),
        topLeft = Offset(base.sx - 0.7f * s, base.sy - 0.85f * s),
        size = Size(1.4f * s, 0.55f * s),
        cornerRadius = CornerRadius(4f, 4f)
    )
    // Cart wheels
    drawCircle(color = Color(0xFF0F172A), radius = 0.24f * s, center = Offset(base.sx - 0.45f * s, base.sy - 0.24f * s))
    drawCircle(color = Color(0xFF0F172A), radius = 0.24f * s, center = Offset(base.sx + 0.45f * s, base.sy - 0.24f * s))
    // Vegetable crates (tomatoes red, mint green, potatoes amber)
    drawRect(color = Color(0xFFDC2626), topLeft = Offset(base.sx - 0.55f * s, base.sy - 1.15f * s), size = Size(0.38f * s, 0.3f * s))
    drawRect(color = Color(0xFF16A34A), topLeft = Offset(base.sx - 0.1f * s, base.sy - 1.18f * s), size = Size(0.38f * s, 0.33f * s))
    drawRect(color = Color(0xFFD97706), topLeft = Offset(base.sx + 0.32f * s, base.sy - 1.1f * s), size = Size(0.34f * s, 0.25f * s))
    // Person pushing
    drawRect(color = Color(0xFF0F766E), topLeft = Offset(base.sx - 1.15f * s, base.sy - 1.35f * s), size = Size(0.4f * s, 1.0f * s))
    drawCircle(color = Color(0xFFFDBA74), radius = 0.2f * s, center = Offset(base.sx - 0.95f * s, base.sy - 1.55f * s))
}

private fun DrawScope.drawPedestrians3D(wx: Float, wz: Float, w: Float, h: Float) {
    val base = project3D(wx, 0f, wz, w, h)
    if (!base.valid) return
    val s = base.scale
    listOf(-0.4f, 0.4f).forEach { ox ->
        val px = base.sx + ox * s
        drawRect(color = Color(0xFF2563EB), topLeft = Offset(px - 0.18f * s, base.sy - 1.25f * s), size = Size(0.36f * s, 1.1f * s))
        drawCircle(color = Color(0xFFFDBA74), radius = 0.18f * s, center = Offset(px, base.sy - 1.42f * s))
    }
}

private fun DrawScope.drawSignPost3D(wx: Float, wz: Float, bg: Color, border: Color, code: String, w: Float, h: Float) {
    val base = project3D(wx, 0f, wz, w, h)
    if (!base.valid) return
    val s = max(0.15f, base.scale)
    // Pole
    drawRect(
        color = Color(0xFF94A3B8),
        topLeft = Offset(base.sx - 0.06f * s, base.sy - 2.3f * s),
        size = Size(0.12f * s, 2.3f * s)
    )
    // Sign board
    drawRoundRect(
        color = border,
        topLeft = Offset(base.sx - 0.58f * s, base.sy - 3.35f * s),
        size = Size(1.16f * s, 1.16f * s),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawRoundRect(
        color = bg,
        topLeft = Offset(base.sx - 0.46f * s, base.sy - 3.23f * s),
        size = Size(0.92f * s, 0.92f * s),
        cornerRadius = CornerRadius(4f, 4f)
    )
}

private fun DrawScope.drawTrafficLight3D(wx: Float, wz: Float, isGreen: Boolean, w: Float, h: Float) {
    val base = project3D(wx, 0f, wz, w, h)
    if (!base.valid) return
    val s = max(0.15f, base.scale)
    drawRect(color = Color(0xFF334155), topLeft = Offset(base.sx - 0.08f * s, base.sy - 3.2f * s), size = Size(0.16f * s, 3.2f * s))
    drawRoundRect(color = Color(0xFF0F172A), topLeft = Offset(base.sx - 0.34f * s, base.sy - 3.9f * s), size = Size(0.68f * s, 1.3f * s), cornerRadius = CornerRadius(6f, 6f))
    drawCircle(
        color = if (isGreen) Color(0xFF22C55E) else Color(0xFFEF4444),
        radius = 0.22f * s,
        center = Offset(base.sx, base.sy - if (isGreen) 2.9f * s else 3.55f * s)
    )
}
