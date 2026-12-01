package edu.hitsz.aircraftwar.data.model

data class GradeRecord(
    val id: Long = 0L,
    val name: String,
    val score: Int,
    val difficulty: Int,
    val time: String
)
