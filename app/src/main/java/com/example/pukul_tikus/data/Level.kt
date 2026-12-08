package com.example.pukul_tikus.data

data class Level(
    val number: Int,
    val targetScore: Int,
    val durationSec: Int,
    val moleUpTimeMs: Long,     // berapa lama tikus muncul
    val spawnIntervalMs: Long,  // jeda kosong setelah tikus hilang
    val bombChance: Float,      // peluang yang muncul adalah bomb (0f - 1f)
    val goldenChance: Float,     // peluang yang muncul adalah golden mole
    val helmetChance: Float = 0f,
    val maxMoles: Int = 1
) {
    // 1 bintang = capai target, 2 bintang = 150%, 3 bintang = 200%
    fun starsFor(score: Int): Int = when {
        score >= targetScore * 2 -> 3
        score >= targetScore * 3 / 2 -> 2
        score >= targetScore -> 1
        else -> 0
    }
}