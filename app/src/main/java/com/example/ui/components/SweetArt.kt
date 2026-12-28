package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.game.SpecialType
import com.example.game.SweetType
import com.example.ui.theme.BarfiGreen
import com.example.ui.theme.BarfiRich
import com.example.ui.theme.BrassTrim
import com.example.ui.theme.JalebiDeep
import com.example.ui.theme.JalebiOrange
import com.example.ui.theme.JamunCore
import com.example.ui.theme.JamunGlow
import com.example.ui.theme.KatliDeep
import com.example.ui.theme.KatliPink
import com.example.ui.theme.LaddooBright
import com.example.ui.theme.LaddooWarm
import com.example.ui.theme.ModakTint
import com.example.ui.theme.ModakWhite
import com.example.ui.theme.PistaEmerald
import com.example.ui.theme.SaffronLight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SweetIcon(
    type: SweetType,
    special: SpecialType = SpecialType.NONE,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * 0.42f

        // Subtle contact shadow beneath every mithai piece
        drawOval(
            color = Color.Black.copy(alpha = 0.25f),
            topLeft = Offset(center.x - r * 0.85f, center.y + r * 0.62f),
            size = Size(r * 1.7f, r * 0.42f)
        )

        if (special == SpecialType.DIYA_COLOR_BOMB) {
            drawDiyaColorBomb(center, r)
            return@Canvas
        }

        // Glow ring for wrapped bomb
        if (special == SpecialType.WRAPPED_BOMB) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(SaffronLight.copy(alpha = 0.9f), BrassTrim.copy(alpha = 0.1f)),
                    center = center,
                    radius = r * 1.25f
                ),
                radius = r * 1.2f,
                center = center
            )
        }

        when (type) {
            SweetType.LADDOO -> drawBesanLaddoo(center, r)
            SweetType.GULAB_JAMUN -> drawGulabJamun(center, r)
            SweetType.PISTA_BARFI -> drawPistaBarfi(center, r)
            SweetType.ROSE_KATLI -> drawRoseKatli(center, r)
            SweetType.COCONUT_MODAK -> drawCoconutModak(center, r)
            SweetType.MANGO_JALEBI -> drawMangoJalebi(center, r)
        }

        // Special booster overlays
        when (special) {
            SpecialType.STRIPED_HORIZONTAL -> {
                val band = r * 0.24f
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.85f),
                    topLeft = Offset(center.x - r * 0.95f, center.y - band * 1.4f),
                    size = Size(r * 1.9f, band * 0.72f),
                    cornerRadius = CornerRadius(band, band)
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.85f),
                    topLeft = Offset(center.x - r * 0.95f, center.y + band * 0.68f),
                    size = Size(r * 1.9f, band * 0.72f),
                    cornerRadius = CornerRadius(band, band)
                )
            }
            SpecialType.STRIPED_VERTICAL -> {
                val band = r * 0.24f
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.85f),
                    topLeft = Offset(center.x - band * 1.4f, center.y - r * 0.95f),
                    size = Size(band * 0.72f, r * 1.9f),
                    cornerRadius = CornerRadius(band, band)
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.85f),
                    topLeft = Offset(center.x + band * 0.68f, center.y - r * 0.95f),
                    size = Size(band * 0.72f, r * 1.9f),
                    cornerRadius = CornerRadius(band, band)
                )
            }
            SpecialType.WRAPPED_BOMB -> {
                drawCircle(
                    color = Color.White.copy(alpha = 0.9f),
                    radius = r * 1.02f,
                    center = center,
                    style = Stroke(width = r * 0.14f)
                )
            }
            else -> Unit
        }
    }
}

private fun DrawScope.drawBesanLaddoo(center: Offset, r: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFEE99), LaddooBright, LaddooWarm),
            center = Offset(center.x - r * 0.3f, center.y - r * 0.3f),
            radius = r * 1.4f
        ),
        radius = r * 0.95f,
        center = center
    )
    // Textured boondi pearls
    val pearlOffsets = listOf(
        Offset(-0.4f, -0.2f), Offset(0.35f, -0.35f), Offset(0.45f, 0.25f),
        Offset(-0.35f, 0.4f), Offset(0.05f, 0.05f), Offset(-0.1f, -0.5f)
    )
    pearlOffsets.forEach { (ox, oy) ->
        drawCircle(
            color = Color(0xFFFFE066).copy(alpha = 0.65f),
            radius = r * 0.16f,
            center = Offset(center.x + ox * r, center.y + oy * r)
        )
    }
    // Pistachio sliver garnish on top
    rotate(degrees = -22f, pivot = Offset(center.x + r * 0.05f, center.y - r * 0.38f)) {
        drawOval(
            color = Color(0xFF2E7D32),
            topLeft = Offset(center.x - r * 0.22f, center.y - r * 0.48f),
            size = Size(r * 0.52f, r * 0.22f)
        )
    }
    // Specular shine
    drawCircle(
        color = Color.White.copy(alpha = 0.5f),
        radius = r * 0.18f,
        center = Offset(center.x - r * 0.36f, center.y - r * 0.36f)
    )
}

private fun DrawScope.drawGulabJamun(center: Offset, r: Float) {
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(JamunGlow, JamunCore, Color(0xFF4A130D)),
            center = Offset(center.x - r * 0.28f, center.y - r * 0.32f),
            radius = r * 1.45f
        ),
        topLeft = Offset(center.x - r * 0.92f, center.y - r * 0.78f),
        size = Size(r * 1.84f, r * 1.56f)
    )
    // Glossy sugar syrup rim
    drawArc(
        color = Color(0xFFFFCC80).copy(alpha = 0.65f),
        startAngle = 200f,
        sweepAngle = 75f,
        useCenter = false,
        topLeft = Offset(center.x - r * 0.72f, center.y - r * 0.6f),
        size = Size(r * 1.44f, r * 1.2f),
        style = Stroke(width = r * 0.14f, cap = StrokeCap.Round)
    )
    // Tiny rose petal accent
    drawOval(
        color = Color(0xFFF43F5E),
        topLeft = Offset(center.x + r * 0.14f, center.y - r * 0.38f),
        size = Size(r * 0.36f, r * 0.2f)
    )
}

private fun DrawScope.drawPistaBarfi(center: Offset, r: Float) {
    val path = Path().apply {
        moveTo(center.x, center.y - r * 1.0f)
        lineTo(center.x + r * 0.98f, center.y)
        lineTo(center.x, center.y + r * 0.96f)
        lineTo(center.x - r * 0.98f, center.y)
        close()
    }
    drawPath(
        path = path,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF86EFAC), BarfiGreen, BarfiRich),
            start = Offset(center.x - r, center.y - r),
            end = Offset(center.x + r, center.y + r)
        )
    )
    drawPath(
        path = path,
        color = Color(0xFFDCFCE7).copy(alpha = 0.8f),
        style = Stroke(width = r * 0.08f)
    )
    // Silver vark sheen diagonal
    drawLine(
        color = Color.White.copy(alpha = 0.55f),
        start = Offset(center.x - r * 0.42f, center.y - r * 0.45f),
        end = Offset(center.x + r * 0.12f, center.y + r * 0.12f),
        strokeWidth = r * 0.18f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawRoseKatli(center: Offset, r: Float) {
    val hex = Path().apply {
        for (i in 0 until 6) {
            val angle = (PI / 3.0) * i - PI / 6.0
            val px = center.x + (r * 0.96f * cos(angle)).toFloat()
            val py = center.y + (r * 0.96f * sin(angle)).toFloat()
            if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
    }
    drawPath(
        path = hex,
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFBCFE8), KatliPink, KatliDeep),
            center = Offset(center.x - r * 0.25f, center.y - r * 0.25f),
            radius = r * 1.4f
        )
    )
    drawPath(
        path = hex,
        color = Color.White.copy(alpha = 0.65f),
        style = Stroke(width = r * 0.08f)
    )
    // Inner petal star
    drawCircle(
        color = Color.White.copy(alpha = 0.45f),
        radius = r * 0.28f,
        center = Offset(center.x - r * 0.2f, center.y - r * 0.22f)
    )
}

private fun DrawScope.drawCoconutModak(center: Offset, r: Float) {
    val modak = Path().apply {
        moveTo(center.x, center.y - r * 1.05f)
        cubicTo(
            center.x + r * 0.35f, center.y - r * 0.55f,
            center.x + r * 0.98f, center.y - r * 0.05f,
            center.x + r * 0.85f, center.y + r * 0.65f
        )
        quadraticTo(center.x, center.y + r * 1.02f, center.x - r * 0.85f, center.y + r * 0.65f)
        cubicTo(
            center.x - r * 0.98f, center.y - r * 0.05f,
            center.x - r * 0.35f, center.y - r * 0.55f,
            center.x, center.y - r * 1.05f
        )
        close()
    }
    drawPath(
        path = modak,
        brush = Brush.verticalGradient(
            colors = listOf(ModakWhite, Color(0xFFE0F2FE), ModakTint),
            startY = center.y - r,
            endY = center.y + r
        )
    )
    // Pleats
    listOf(-0.35f, 0f, 0.35f).forEach { ox ->
        drawLine(
            color = Color(0xFF38BDF8).copy(alpha = 0.45f),
            start = Offset(center.x, center.y - r * 0.82f),
            end = Offset(center.x + ox * r, center.y + r * 0.68f),
            strokeWidth = r * 0.08f,
            cap = StrokeCap.Round
        )
    }
    // Saffron dot crown
    drawCircle(
        color = Color(0xFFF59E0B),
        radius = r * 0.14f,
        center = Offset(center.x, center.y - r * 0.58f)
    )
}

private fun DrawScope.drawMangoJalebi(center: Offset, r: Float) {
    // Rich translucent glow base
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFED7AA), JalebiOrange.copy(alpha = 0.35f), Color.Transparent),
            center = center,
            radius = r * 1.05f
        ),
        radius = r * 0.95f,
        center = center
    )
    val spiral = Path()
    val steps = 54
    for (i in 0..steps) {
        val t = i / steps.toFloat()
        val angle = t * 5.2f * PI.toFloat()
        val rad = r * (0.14f + t * 0.78f)
        val x = center.x + cos(angle) * rad
        val y = center.y + sin(angle) * rad
        if (i == 0) spiral.moveTo(x, y) else spiral.lineTo(x, y)
    }
    drawPath(
        path = spiral,
        color = JalebiDeep,
        style = Stroke(width = r * 0.25f, cap = StrokeCap.Round)
    )
    drawPath(
        path = spiral,
        color = JalebiOrange,
        style = Stroke(width = r * 0.15f, cap = StrokeCap.Round)
    )
    drawPath(
        path = spiral,
        color = Color(0xFFFFF7ED).copy(alpha = 0.55f),
        style = Stroke(width = r * 0.045f, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawDiyaColorBomb(center: Offset, r: Float) {
    val rays = listOf(
        Color(0xFFFDE047), PistaEmerald, KatliPink, Color(0xFF38BDF8), JalebiOrange, Color(0xFFF43F5E)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, Color(0xFFFDE047), Color(0xFF78350F)),
            center = center,
            radius = r * 1.08f
        ),
        radius = r * 0.98f,
        center = center
    )
    rays.forEachIndexed { idx, color ->
        val angle = idx * (2.0 * PI / rays.size)
        val px = center.x + (r * 0.58f * cos(angle)).toFloat()
        val py = center.y + (r * 0.58f * sin(angle)).toFloat()
        drawCircle(color = color, radius = r * 0.2f, center = Offset(px, py))
    }
    drawCircle(color = Color.White, radius = r * 0.26f, center = center)
}
