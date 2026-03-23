package com.cosmic.breaker

import android.graphics.RectF
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

class GameEngine(
    private val progress: PlayerProgress,
) {
    var currentScreen: Screen = Screen.SPLASH
    var selectedStageId: Int = 1
    var selectedLevelId: String = "1-1"
    var stageTheme: StageTheme = GameContent.stageById(1)
    var levelSpec: LevelSpec = GameContent.levelById("1-1")
    var ball = Ball(0f, 0f, 320f, -420f, 14f)
    var paddle = Paddle(0f, 180f, 22f)
    val bricks = mutableListOf<Brick>()
    val coins = mutableListOf<CoinParticle>()
    val fallingItems = mutableListOf<FallingItem>()
    val effects = mutableListOf<ActiveEffect>()
    var combo = 0
    var coinsCollectedInRun = 0
    var bossHp = 30
    var stageClearBonus = 150
    var splashElapsed = 0f
    var showAdBonusPrompt = false
    var lastMessage = "우주 탐사를 시작할 준비 완료"
    private var rng = Random(42)

    fun update(delta: Float, width: Float, height: Float, touchX: Float?) {
        when (currentScreen) {
            Screen.SPLASH -> {
                splashElapsed += delta
                if (splashElapsed > 1.5f) currentScreen = Screen.MAIN
            }
            Screen.PLAYING -> updateGameplay(delta, width, height, touchX)
            else -> Unit
        }
    }

    fun startLevel(levelId: String, width: Float, height: Float) {
        levelSpec = GameContent.levelById(levelId)
        stageTheme = GameContent.stageById(levelSpec.stageId)
        selectedStageId = levelSpec.stageId
        selectedLevelId = levelId
        progress.currentStage = selectedStageId
        progress.lastPlayedLevelId = levelId
        currentScreen = Screen.PLAYING
        combo = 0
        coinsCollectedInRun = 0
        bossHp = if (levelSpec.boss) 30 else 0
        stageClearBonus = if (levelSpec.boss) 300 else 150
        effects.clear()
        fallingItems.clear()
        coins.clear()
        createBricks(levelSpec)
        val widthBoost = 1f + progress.upgrades.paddleWidthLevel * 0.1f
        paddle.width = 180f * widthBoost
        paddle.x = width / 2f
        ball = Ball(
            x = width / 2f,
            y = height * 0.78f,
            vx = 280f * levelSpec.ballSpeedScale,
            vy = -420f * levelSpec.ballSpeedScale,
            radius = 14f + progress.upgrades.ballSizeLevel * 1.5f,
        )
        lastMessage = "${levelSpec.id} ${levelSpec.name} 시작!"
    }

    private fun createBricks(spec: LevelSpec) {
        bricks.clear()
        spec.layout.forEachIndexed { row, cols ->
            cols.forEachIndexed { col, value ->
                when (value) {
                    0 -> Unit
                    1 -> bricks += Brick(row, col, BrickKind.NORMAL, 1)
                    2 -> bricks += Brick(row, col, BrickKind.ARMORED, 2)
                    3 -> bricks += Brick(row, col, BrickKind.CLOUD, 1)
                    4 -> bricks += Brick(row, col, BrickKind.MOVING, 1, moveAxisX = true)
                    5 -> bricks += Brick(row, col, BrickKind.BOSS_CORE, if (spec.boss) 6 else 3)
                }
            }
        }
    }

    private fun updateGameplay(delta: Float, width: Float, height: Float, touchX: Float?) {
        touchX?.let { paddle.x = it.coerceIn(paddle.width / 2f + 16f, width - paddle.width / 2f - 16f) }
        ball.x += ball.vx * delta
        ball.y += ball.vy * delta

        if (ball.x < ball.radius || ball.x > width - ball.radius) {
            ball.vx *= -1f
            ball.x = ball.x.coerceIn(ball.radius, width - ball.radius)
        }
        if (ball.y < ball.radius + 80f) {
            ball.vy = abs(ball.vy)
        }

        val paddleTop = height - 110f
        if (ball.y + ball.radius >= paddleTop && ball.y + ball.radius <= paddleTop + 40f &&
            ball.x in (paddle.x - paddle.width / 2f)..(paddle.x + paddle.width / 2f) && ball.vy > 0f
        ) {
            val hit = (ball.x - paddle.x) / (paddle.width / 2f)
            ball.vx = 430f * hit
            ball.vy = -abs(ball.vy)
        }

        val brickTop = 130f
        val brickAreaWidth = width - 48f
        val brickW = brickAreaWidth / levelSpec.cols
        val brickH = 30f
        val iterator = bricks.iterator()
        while (iterator.hasNext()) {
            val brick = iterator.next()
            val x = 24f + brick.col * brickW
            val y = brickTop + brick.row * 36f + stageWaveOffset(stageTheme, brick.row, brick.col, splashElapsed)
            val move = if (brick.kind == BrickKind.MOVING) kotlin.math.sin(splashElapsed * 1.8f + brick.col) * 12f else 0f
            val rect = RectF(x + move, y, x + brickW - 8f + move, y + brickH)
            if (rect.contains(ball.x, ball.y - ball.radius) || rect.contains(ball.x, ball.y + ball.radius) || rect.contains(ball.x - ball.radius, ball.y) || rect.contains(ball.x + ball.radius, ball.y)) {
                ball.vy *= -1f
                brick.hp -= 1 + if (progress.upgrades.ballSizeLevel > 1) 1 else 0
                combo += 1
                if (brick.kind == BrickKind.BOSS_CORE && levelSpec.boss) bossHp = max(0, bossHp - 4)
                spawnCoins(rect.centerX(), rect.centerY(), brick)
                spawnItem(rect.centerX(), rect.centerY())
                if (brick.hp <= 0) {
                    iterator.remove()
                }
                break
            }
        }

        updateCoins(delta, width)
        updateItems(delta, height)
        updateEffects(delta)

        if (ball.y > height + 40f) {
            progress.lives -= 1
            if (progress.lives <= 0) {
                currentScreen = Screen.GAME_OVER
                lastMessage = "라이프를 모두 잃었습니다. 다시 탐사하세요."
            } else {
                ball.x = width / 2f
                ball.y = height * 0.78f
                ball.vx = 280f * levelSpec.ballSpeedScale
                ball.vy = -420f * levelSpec.ballSpeedScale
                lastMessage = "오브 재배치! 남은 라이프 ${progress.lives}"
            }
        }

        if (bricks.isEmpty() || (levelSpec.boss && bossHp <= 0)) {
            currentScreen = Screen.CLEAR
            progress.clearedLevels += levelSpec.id
            unlockProgression(levelSpec)
            val reward = stageClearBonus + coinsCollectedInRun
            progress.totalCoins += reward
            showAdBonusPrompt = true
            lastMessage = "레벨 클리어! 기본 보상 ${reward} 코인 획득"
        }

        splashElapsed += delta
    }

    private fun unlockProgression(level: LevelSpec) {
        val stageLevels = GameContent.levelsForStage(level.stageId)
        if (stageLevels.all { it.id in progress.clearedLevels } && level.stageId < 5) {
            progress.unlockedStages += (level.stageId + 1)
        }
    }

    private fun spawnCoins(x: Float, y: Float, brick: Brick) {
        val multiplier = when {
            combo >= 20 -> 3
            combo >= 10 -> 2
            combo >= 5 -> 1
            else -> 0
        }
        val dropCount = when (brick.kind) {
            BrickKind.ARMORED -> 5
            BrickKind.BOSS_CORE -> 7
            else -> 3
        } + multiplier
        repeat(dropCount) {
            val value = when {
                combo >= 20 -> 10
                combo >= 10 -> 5
                else -> 1
            }
            coins += CoinParticle(
                x = x,
                y = y,
                vx = rng.nextFloat() * 180f - 90f,
                vy = -(rng.nextFloat() * 160f + 60f),
                life = 2f,
                value = value,
            )
        }
    }

    private fun spawnItem(x: Float, y: Float) {
        if (rng.nextFloat() <= 0.15f) {
            val type = listOf("WIDE", "SLOW", "SHIELD", "MAGNET", "MULTI", "LASER").random(rng)
            fallingItems += FallingItem(x, y, type, 120f)
        }
    }

    private fun updateCoins(delta: Float, width: Float) {
        val iterator = coins.iterator()
        while (iterator.hasNext()) {
            val coin = iterator.next()
            coin.life -= delta
            coin.vy += 250f * delta
            coin.x += coin.vx * delta
            coin.y += coin.vy * delta
            val magnet = effects.any { it.type == "MAGNET" }
            if (magnet) {
                val targetX = width - 120f
                val targetY = 56f
                coin.x += (targetX - coin.x) * 0.08f
                coin.y += (targetY - coin.y) * 0.08f
                if (abs(coin.x - targetX) < 10f && abs(coin.y - targetY) < 10f) {
                    coinsCollectedInRun += coin.value * (1 + progress.upgrades.coinValueLevel)
                    iterator.remove()
                }
            } else if (coin.life <= 0f) {
                iterator.remove()
            }
        }
    }

    private fun updateItems(delta: Float, height: Float) {
        val iterator = fallingItems.iterator()
        while (iterator.hasNext()) {
            val item = iterator.next()
            item.y += item.speed * delta
            val paddleTop = height - 110f
            if (item.y >= paddleTop && item.x in (paddle.x - paddle.width / 2f)..(paddle.x + paddle.width / 2f)) {
                activateItem(item.type)
                iterator.remove()
            } else if (item.y > height) {
                iterator.remove()
            }
        }
    }

    fun activateSkill(type: String) {
        when (type) {
            "긴급 보호막" -> if (spendCoins(50)) activateItem("SHIELD", 99f)
            "코인 폭격" -> if (spendCoins(80)) repeat(20) { spawnCoins(ball.x, 220f, Brick(0, 0, BrickKind.BOSS_CORE, 1)) }
            "오브 귀환" -> if (spendCoins(30)) ball.y -= 180f
            "랜덤 아이템" -> if (spendCoins(60)) activateItem(listOf("WIDE", "MAGNET", "MULTI", "LASER").random())
            "시간 정지" -> if (spendCoins(120)) activateItem("SLOW", 3f)
            "코인 멀티" -> if (spendCoins(100)) effects += ActiveEffect("COIN_X2", 10f)
        }
    }

    private fun spendCoins(amount: Int): Boolean {
        if (progress.totalCoins < amount) {
            lastMessage = "코인이 부족합니다."
            return false
        }
        progress.totalCoins -= amount
        return true
    }

    private fun activateItem(type: String, duration: Float = defaultDuration(type)) {
        when (type) {
            "WIDE" -> paddle.width = min(paddle.width * 1.25f, 320f)
            "MULTI" -> coinsCollectedInRun += 25
            "LASER" -> removeFrontRow()
            "SHIELD" -> progress.lives = min(progress.lives + 1, 5)
        }
        effects.removeAll { it.type == type }
        effects += ActiveEffect(type, duration)
        lastMessage = "$type 아이템 발동"
    }

    private fun defaultDuration(type: String): Float = when (type) {
        "WIDE" -> 15f
        "SLOW" -> 10f
        "MAGNET" -> 12f
        "MULTI" -> 6f
        "LASER" -> 4f
        else -> 8f
    }

    private fun removeFrontRow() {
        if (bricks.isNotEmpty()) {
            val targetRow = bricks.minOf { it.row }
            bricks.removeAll { it.row == targetRow }
        }
    }

    private fun updateEffects(delta: Float) {
        val iterator = effects.iterator()
        while (iterator.hasNext()) {
            val effect = iterator.next()
            effect.remaining -= delta
            if (effect.remaining <= 0f) {
                if (effect.type == "WIDE") paddle.width = max(180f, paddle.width / 1.25f)
                iterator.remove()
            }
        }
    }

    fun applyAdBonus() {
        if (showAdBonusPrompt) {
            val bonus = stageClearBonus + coinsCollectedInRun
            progress.totalCoins += bonus
            showAdBonusPrompt = false
            lastMessage = "광고 2배 보상 적용! 추가 ${bonus} 코인 획득"
        }
    }

    fun resetRun() {
        progress.lives = 3 + progress.upgrades.startLifeLevel
        combo = 0
        coinsCollectedInRun = 0
        currentScreen = Screen.STAGE_SELECT
        lastMessage = "스테이지를 다시 선택하세요."
    }

    fun buyUpgrade(type: String): Boolean {
        val cost = when (type) {
            "패들 너비" -> 200 * (progress.upgrades.paddleWidthLevel + 1)
            "패들 속도" -> 300 * (progress.upgrades.paddleSpeedLevel + 1)
            "오브 크기" -> 250 * (progress.upgrades.ballSizeLevel + 1)
            "코인 가치" -> 400 * (progress.upgrades.coinValueLevel + 1)
            "시작 라이프" -> 500 * (progress.upgrades.startLifeLevel + 1)
            else -> return false
        }
        if (!spendCoins(cost)) return false
        when (type) {
            "패들 너비" -> progress.upgrades.paddleWidthLevel += 1
            "패들 속도" -> progress.upgrades.paddleSpeedLevel += 1
            "오브 크기" -> progress.upgrades.ballSizeLevel += 1
            "코인 가치" -> progress.upgrades.coinValueLevel += 1
            "시작 라이프" -> progress.upgrades.startLifeLevel += 1
        }
        lastMessage = "$type 업그레이드 완료"
        return true
    }
}
