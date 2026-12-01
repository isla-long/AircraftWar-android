package edu.hitsz.aircraftwar.game.observer

import edu.hitsz.aircraftwar.model.GameContextActions

/**
 * 观察者模式：炸弹与冰冻道具观察者
 */
interface PropObserver {
    fun onBomb(actions: GameContextActions)
    fun onFreeze(actions: GameContextActions)
}

class DefaultPropObserver : PropObserver {
    override fun onBomb(actions: GameContextActions) {
        actions.onBombActivated()
    }

    override fun onFreeze(actions: GameContextActions) {
        actions.onFreezeActivated()
    }
}
