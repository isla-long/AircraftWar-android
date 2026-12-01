package edu.hitsz.aircraftwar.game.strategy

import edu.hitsz.aircraftwar.model.AbstractAircraft
import edu.hitsz.aircraftwar.model.BaseBullet
import edu.hitsz.aircraftwar.model.Enemy
import edu.hitsz.aircraftwar.model.EnemyBullet
import edu.hitsz.aircraftwar.model.HeroBullet
import kotlin.math.cos
import kotlin.math.sin

/**
 * 策略模式：射击策略接口与 5 种实现
 */
interface ShootStrategy {
    fun makeBullets(
        x: Float,
        y: Float,
        distance: Float,
        speed: Float,
        power: Int,
        aircraft: AbstractAircraft
    ): List<BaseBullet>
}

class ZeroStrategy : ShootStrategy {
    override fun makeBullets(
        x: Float,
        y: Float,
        distance: Float,
        speed: Float,
        power: Int,
        aircraft: AbstractAircraft
    ): List<BaseBullet> = emptyList()
}

class SingleStrategy : ShootStrategy {
    override fun makeBullets(
        x: Float,
        y: Float,
        distance: Float,
        speed: Float,
        power: Int,
        aircraft: AbstractAircraft
    ): List<BaseBullet> {
        val bx = x + distance
        val by = y
        val bullet = if (aircraft is Enemy) {
            EnemyBullet(bx, by, 0f, speed, power)
        } else {
            HeroBullet(bx, by, 0f, speed, power)
        }
        return listOf(bullet)
    }
}

class DoubleStrategy : ShootStrategy {
    private val shootNum = 2
    override fun makeBullets(
        x: Float,
        y: Float,
        distance: Float,
        speed: Float,
        power: Int,
        aircraft: AbstractAircraft
    ): List<BaseBullet> {
        return List(shootNum) { i ->
            val offsetX = (i * 2 - shootNum + 1) * 10f
            if (aircraft is Enemy) {
                EnemyBullet(x + offsetX, y, 0f, speed, power)
            } else {
                HeroBullet(x + offsetX, y, 0f, speed, power)
            }
        }
    }
}

class SectorStrategy : ShootStrategy {
    private val shootNum = 3
    override fun makeBullets(
        x: Float,
        y: Float,
        distance: Float,
        speed: Float,
        power: Int,
        aircraft: AbstractAircraft
    ): List<BaseBullet> {
        return List(shootNum) { i ->
            val offset = (i * 2 - shootNum + 1).toFloat()
            if (aircraft is Enemy) {
                EnemyBullet(x + offset * 10f, y, offset, speed, power)
            } else {
                HeroBullet(x + offset * 10f, y, offset, speed, power)
            }
        }
    }
}

class CircleStrategy : ShootStrategy {
    private val shootNum = 20
    override fun makeBullets(
        x: Float,
        y: Float,
        distance: Float,
        speed: Float,
        power: Int,
        aircraft: AbstractAircraft
    ): List<BaseBullet> {
        return List(shootNum) { i ->
            val angleRadians = Math.toRadians(i * (360.0 / shootNum))
            val bx = x + (distance * cos(angleRadians)).toFloat()
            val by = y + (distance * sin(angleRadians)).toFloat()
            val sx = (speed * sin(angleRadians)).toFloat()
            val sy = (speed * cos(angleRadians)).toFloat()
            if (aircraft is Enemy) {
                EnemyBullet(bx, by, sx, sy, power)
            } else {
                HeroBullet(bx, by, sx, sy, power)
            }
        }
    }
}
