package edu.hitsz.aircraftwar.game.factory

import edu.hitsz.aircraftwar.model.BossEnemy
import edu.hitsz.aircraftwar.model.EliteEnemy
import edu.hitsz.aircraftwar.model.ElitePlusEnemy
import edu.hitsz.aircraftwar.model.EliteProEnemy
import edu.hitsz.aircraftwar.model.Enemy
import edu.hitsz.aircraftwar.model.MobEnemy
import edu.hitsz.aircraftwar.model.Prop
import edu.hitsz.aircraftwar.model.PropBlood
import edu.hitsz.aircraftwar.model.PropBomb
import edu.hitsz.aircraftwar.model.PropBullet
import edu.hitsz.aircraftwar.model.PropBulletPlus
import edu.hitsz.aircraftwar.model.PropFreeze

/**
 * 工厂方法模式：敌机工厂
 */
interface EnemyFactory {
    fun createAircraft(x: Float, y: Float, speedX: Float, speedY: Float, hp: Int): Enemy
}

class MobEnemyFactory : EnemyFactory {
    override fun createAircraft(x: Float, y: Float, speedX: Float, speedY: Float, hp: Int): Enemy =
        MobEnemy(x, y, speedX, speedY, hp)
}

class EliteEnemyFactory : EnemyFactory {
    override fun createAircraft(x: Float, y: Float, speedX: Float, speedY: Float, hp: Int): Enemy =
        EliteEnemy(x, y, speedX, speedY, hp)
}

class ElitePlusFactory : EnemyFactory {
    override fun createAircraft(x: Float, y: Float, speedX: Float, speedY: Float, hp: Int): Enemy =
        ElitePlusEnemy(x, y, speedX, speedY, hp)
}

class EliteProFactory : EnemyFactory {
    override fun createAircraft(x: Float, y: Float, speedX: Float, speedY: Float, hp: Int): Enemy =
        EliteProEnemy(x, y, speedX, speedY, hp)
}

class BossEnemyFactory : EnemyFactory {
    override fun createAircraft(x: Float, y: Float, speedX: Float, speedY: Float, hp: Int): Enemy =
        BossEnemy(x, y, speedX, speedY, hp)
}

/**
 * 简单工厂模式：道具工厂
 */
object PropSimpleFactory {
    fun createProp(x: Float, y: Float, speedX: Float, speedY: Float, type: Int): Prop? = when (type) {
        1 -> PropBlood(x, y, speedX, speedY)
        2 -> PropBullet(x, y, speedX, speedY)
        3 -> PropBomb(x, y, speedX, speedY)
        4 -> PropBulletPlus(x, y, speedX, speedY)
        5 -> PropFreeze(x, y, speedX, speedY)
        else -> null
    }
}
