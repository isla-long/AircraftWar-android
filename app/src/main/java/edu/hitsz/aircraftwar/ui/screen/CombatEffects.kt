package edu.hitsz.aircraftwar.ui.screen

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import edu.hitsz.aircraftwar.game.engine.CombatEffectType
import edu.hitsz.aircraftwar.game.engine.RenderCombatEffect
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun DrawScope.drawCombatEffect(effect: RenderCombatEffect, scaleX: Float, scaleY: Float) {
    val center = Offset(effect.x * scaleX, effect.y * scaleY)
    val scale = minOf(scaleX, scaleY)
    val progress = effect.ageTicks.toFloat() / (effect.type.durationTicks - 1)
    val fade = 1f - progress

    when (effect.type) {
        CombatEffectType.ENEMY_HIT -> drawImpact(center, scale, progress, fade, Color(0xFFFFDE91))
        CombatEffectType.HERO_HIT -> drawImpact(center, scale, progress, fade, Color(0xFFFF684E))
        CombatEffectType.ENEMY_DESTROYED -> drawExplosion(center, scale * 30f, fade, 9)
        CombatEffectType.BOSS_DESTROYED -> drawExplosion(center, scale * 75f, fade, 16)
    }
}

private fun DrawScope.drawImpact(center: Offset, scale: Float, progress: Float, fade: Float, color: Color) {
    drawCircle(color, radius = scale * (4f + 12f * progress), center = center, alpha = fade * 0.8f, style = Stroke(scale * 2f))
    drawCircle(Color.White, radius = scale * 3f * fade, center = center, alpha = fade)
    repeat(4) { index ->
        val direction = radialDirection(index, 4, 0.7f)
        val distance = scale * (5f + 15f * progress)
        drawLine(
            color = color,
            start = center + direction * distance,
            end = center + direction * (distance + scale * 7f * fade),
            alpha = fade,
            strokeWidth = scale * 2.4f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawExplosion(center: Offset, size: Float, fade: Float, particleCount: Int) {
    val expansion = 1f - fade * fade
    val orange = Color(0xFFFF842D)
    val gold = Color(0xFFFFCE76)

    drawCircle(
        color = orange,
        radius = size * (0.32f + expansion),
        center = center,
        alpha = fade * 0.65f,
        style = Stroke((size * 0.10f * fade).coerceAtLeast(1f))
    )
    drawCircle(
        color = gold,
        radius = size * (0.28f + expansion * 0.37f),
        center = center,
        alpha = fade * fade * 0.75f
    )
    drawCircle(
        color = Color(0xFFFFF3CB),
        radius = size * 0.24f * fade,
        center = center,
        alpha = fade * fade
    )
    repeat(particleCount) { index ->
        val direction = radialDirection(index, particleCount, (index % 3) * 0.16f)
        val distance = size * (0.22f + expansion * (1f + (index % 4) * 0.18f))
        val particle = center + direction * distance
        drawLine(
            color = if (index % 2 == 0) gold else orange,
            start = particle - direction * (size * 0.23f * fade),
            end = particle,
            alpha = fade,
            strokeWidth = (size * 0.085f * fade).coerceAtLeast(1f),
            cap = StrokeCap.Round
        )
    }
}

private fun radialDirection(index: Int, count: Int, offset: Float): Offset {
    val angle = index * (2 * PI / count) + offset
    return Offset(cos(angle).toFloat(), sin(angle).toFloat())
}
