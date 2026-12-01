package edu.hitsz.aircraftwar.ui.screen

import androidx.annotation.DrawableRes
import edu.hitsz.aircraftwar.R

@DrawableRes
internal fun sceneBackground(difficulty: Int): Int = when (difficulty) {
    1 -> R.drawable.bg
    2 -> R.drawable.bg2
    3 -> R.drawable.bg3
    4 -> R.drawable.bg4
    else -> R.drawable.bg5
}
