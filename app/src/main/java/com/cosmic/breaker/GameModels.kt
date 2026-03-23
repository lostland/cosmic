package com.cosmic.breaker

import kotlin.math.cos
import kotlin.math.sin

enum class Screen {
    SPLASH,
    MAIN,
    STAGE_SELECT,
    LEVEL_SELECT,
    PLAYING,
    CLEAR,
    GAME_OVER,
    UPGRADE
}

enum class BrickKind {
    NORMAL,
    ARMORED,
    CLOUD,
    MOVING,
    BOSS_CORE
}

data class ThemePalette(
    val topColor: Int,
    val bottomColor: Int,
    val accentColor: Int,
    val brickColor: Int,
    val coinColor: Int,
)

data class StageTheme(
    val id: Int,
    val code: String,
    val title: String,
    val subtitle: String,
    val description: String,
    val palette: ThemePalette,
    val waveAmplitude: Float,
    val wavePeriod: Float,
)

data class LevelSpec(
    val id: String,
    val name: String,
    val rows: Int,
    val cols: Int,
    val ballSpeedScale: Float,
    val coinDropRate: Float,
    val stageId: Int,
    val boss: Boolean = false,
    val layout: List<IntArray>,
)

data class Brick(
    val row: Int,
    val col: Int,
    val kind: BrickKind,
    var hp: Int,
    val maxHp: Int = hp,
    val moveAxisX: Boolean = false,
)

data class Ball(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var radius: Float,
)

data class Paddle(
    var x: Float,
    var width: Float,
    var height: Float,
)

data class CoinParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    val value: Int,
)

data class FallingItem(
    var x: Float,
    var y: Float,
    val type: String,
    var speed: Float,
)

data class UpgradeState(
    var paddleWidthLevel: Int = 0,
    var paddleSpeedLevel: Int = 0,
    var ballSizeLevel: Int = 0,
    var coinValueLevel: Int = 0,
    var startLifeLevel: Int = 0,
)

data class PlayerProgress(
    var totalCoins: Int = 12450,
    var lives: Int = 3,
    var lastPlayedLevelId: String = "2-3",
    var currentStage: Int = 1,
    var currentLevel: Int = 1,
    val clearedLevels: MutableSet<String> = mutableSetOf("1-1"),
    val unlockedStages: MutableSet<Int> = mutableSetOf(1),
    val upgrades: UpgradeState = UpgradeState(),
)

data class ActiveEffect(
    val type: String,
    var remaining: Float,
)

fun stageWaveOffset(theme: StageTheme, row: Int, col: Int, time: Float): Float {
    val phaseOffset = (col * 0.3f + row * 0.5f)
    val harmonic = sin(time * (6.28f / theme.wavePeriod) + phaseOffset) * theme.waveAmplitude
    val extra = cos(time * 0.8f + row * 0.17f - col * 0.11f) * (theme.waveAmplitude * 0.18f)
    return harmonic + extra
}
