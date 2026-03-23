package com.cosmic.breaker

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.max
import kotlin.random.Random

class CosmicBreakerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    private val progress = PlayerProgress()
    private val engine = GameEngine(progress)
    private var lastFrameNanos = 0L
    private var touchX: Float? = null
    private val rng = Random(7)
    private val stars = List(120) { Star(rng.nextFloat(), rng.nextFloat(), rng.nextFloat() * 2f + 0.5f) }

    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
    }
    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#F4F7FF")
        textSize = 32f
    }
    private val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#43FFD3")
        style = Paint.Style.FILL
    }
    private val panelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(170, 8, 15, 33)
        style = Paint.Style.FILL
    }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = Color.argb(220, 255, 255, 255)
    }

    init {
        isClickable = true
        isFocusable = true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val now = System.nanoTime()
        if (lastFrameNanos == 0L) lastFrameNanos = now
        val delta = ((now - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.033f)
        lastFrameNanos = now
        engine.update(delta, width.toFloat(), height.toFloat(), touchX)
        drawBackground(canvas)
        when (engine.currentScreen) {
            Screen.SPLASH -> drawSplash(canvas)
            Screen.MAIN -> drawMain(canvas)
            Screen.STAGE_SELECT -> drawStageSelect(canvas)
            Screen.LEVEL_SELECT -> drawLevelSelect(canvas)
            Screen.PLAYING -> drawGameplay(canvas)
            Screen.CLEAR -> drawClear(canvas)
            Screen.GAME_OVER -> drawGameOver(canvas)
            Screen.UPGRADE -> drawUpgrade(canvas)
        }
        postInvalidateOnAnimation()
    }

    private fun drawBackground(canvas: Canvas) {
        val palette = engine.stageTheme.palette
        val gradient = LinearGradient(0f, 0f, 0f, height.toFloat(), palette.topColor, palette.bottomColor, Shader.TileMode.CLAMP)
        val paint = Paint().apply { shader = gradient }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        stars.forEachIndexed { index, star ->
            val alpha = (120 + 100 * kotlin.math.sin(engine.splashElapsed * star.speed + index)).toInt().coerceIn(40, 255)
            starPaint.alpha = alpha
            canvas.drawCircle(star.x * width, star.y * height, star.speed * 1.8f, starPaint)
        }
    }

    private fun drawSplash(canvas: Canvas) {
        titlePaint.textSize = 74f
        canvas.drawText("COSMIC BREAKER", width / 2f, height * 0.42f, titlePaint)
        bodyPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("우주 구조물을 부수고 코스믹 에너지를 수확하세요", width / 2f, height * 0.5f, bodyPaint)
    }

    private fun drawMain(canvas: Canvas) {
        titlePaint.textSize = 82f
        canvas.drawText("✦ COSMIC BREAKER ✦", width / 2f, 140f, titlePaint)
        drawTopHud(canvas)
        drawPanel(canvas, 48f, 220f, width - 48f, 430f)
        bodyPaint.textSize = 42f
        canvas.drawText("▶ CONTINUE", 84f, 290f, bodyPaint)
        bodyPaint.textSize = 30f
        canvas.drawText("마지막 진행: ${progress.lastPlayedLevelId}", 84f, 336f, bodyPaint)
        canvas.drawText("현재 메시지: ${engine.lastMessage}", 84f, 378f, bodyPaint)
        drawButton(canvas, RectF(60f, 470f, width / 2f - 20f, 570f), "스테이지 선택")
        drawButton(canvas, RectF(width / 2f + 20f, 470f, width - 60f, 570f), "업그레이드")
        drawButton(canvas, RectF(60f, 610f, width - 60f, 710f), "게임 시작")
    }

    private fun drawStageSelect(canvas: Canvas) {
        titlePaint.textSize = 60f
        canvas.drawText("스테이지 선택", width / 2f, 110f, titlePaint)
        drawTopHud(canvas)
        var top = 170f
        GameContent.stages.forEach { stage ->
            val unlocked = stage.id in progress.unlockedStages
            val rect = RectF(40f, top, width - 40f, top + 160f)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (unlocked) stage.palette.topColor else Color.argb(140, 80, 80, 80)
            }
            canvas.drawRoundRect(rect, 28f, 28f, paint)
            canvas.drawRoundRect(rect, 28f, 28f, strokePaint)
            bodyPaint.textSize = 38f
            canvas.drawText("Stage ${stage.id} · ${stage.code}", rect.left + 30f, rect.top + 55f, bodyPaint)
            bodyPaint.textSize = 30f
            canvas.drawText(stage.title + if (!unlocked) "  🔒" else "", rect.left + 30f, rect.top + 98f, bodyPaint)
            canvas.drawText(stage.subtitle, rect.left + 30f, rect.top + 136f, bodyPaint)
            top += 182f
        }
    }

    private fun drawLevelSelect(canvas: Canvas) {
        titlePaint.textSize = 56f
        val stage = GameContent.stageById(engine.selectedStageId)
        canvas.drawText("${stage.code} · 레벨 선택", width / 2f, 110f, titlePaint)
        drawTopHud(canvas)
        var top = 170f
        GameContent.levelsForStage(stage.id).forEach { level ->
            val unlocked = isLevelUnlocked(level)
            drawPanel(canvas, 40f, top, width - 40f, top + 120f)
            bodyPaint.textSize = 36f
            canvas.drawText("${level.id} ${level.name}${if (level.boss) " [BOSS]" else ""}", 60f, top + 48f, bodyPaint)
            bodyPaint.textSize = 28f
            canvas.drawText("코인 드롭 ${(level.coinDropRate * 100).toInt()}% · 속도 ${(level.ballSpeedScale * 100).toInt()}%", 60f, top + 88f, bodyPaint)
            canvas.drawText(if (unlocked) "입장 가능" else "이전 레벨 클리어 필요", width - 230f, top + 88f, bodyPaint)
            top += 136f
        }
    }

    private fun drawGameplay(canvas: Canvas) {
        drawTopHud(canvas)
        drawGameplayHud(canvas)
        drawBricks(canvas)
        drawBall(canvas)
        drawPaddle(canvas)
        drawCoins(canvas)
        drawItems(canvas)
        drawBottomSkills(canvas)
    }

    private fun drawClear(canvas: Canvas) {
        drawPanel(canvas, 30f, 180f, width - 30f, height - 120f)
        titlePaint.textSize = 64f
        canvas.drawText("✦ LEVEL CLEAR! ✦", width / 2f, 260f, titlePaint)
        bodyPaint.textAlign = Paint.Align.CENTER
        bodyPaint.textSize = 38f
        canvas.drawText("획득 코인: 🪙 ${engine.coinsCollectedInRun + engine.stageClearBonus}", width / 2f, 340f, bodyPaint)
        canvas.drawText("보너스 상자가 흔들리며 빛나고 있습니다", width / 2f, 400f, bodyPaint)
        drawButton(canvas, RectF(70f, 470f, width - 70f, 580f), "📺 광고 보고 2배 받기")
        drawButton(canvas, RectF(70f, 610f, width / 2f - 15f, 700f), "그냥 받기")
        drawButton(canvas, RectF(width / 2f + 15f, 610f, width - 70f, 700f), "다음 레벨")
        bodyPaint.textSize = 28f
        canvas.drawText(engine.lastMessage, width / 2f, 760f, bodyPaint)
        bodyPaint.textAlign = Paint.Align.LEFT
    }

    private fun drawGameOver(canvas: Canvas) {
        drawPanel(canvas, 40f, 250f, width - 40f, height - 180f)
        titlePaint.textSize = 60f
        canvas.drawText("GAME OVER", width / 2f, 350f, titlePaint)
        bodyPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("오브를 다시 정비하고 우주 탐사를 재시도하세요", width / 2f, 430f, bodyPaint)
        drawButton(canvas, RectF(70f, 520f, width - 70f, 620f), "재시작")
        drawButton(canvas, RectF(70f, 650f, width - 70f, 750f), "스테이지 선택")
        bodyPaint.textAlign = Paint.Align.LEFT
    }

    private fun drawUpgrade(canvas: Canvas) {
        titlePaint.textSize = 58f
        canvas.drawText("영구 업그레이드", width / 2f, 110f, titlePaint)
        drawTopHud(canvas)
        val upgrades = listOf(
            "패들 너비" to "패들 폭 +10% / 비용 증가형",
            "패들 속도" to "터치 반응 여유 확보",
            "오브 크기" to "명중 안정성 향상",
            "코인 가치" to "획득 코인 배수 강화",
            "시작 라이프" to "초기 라이프 +1",
        )
        var top = 170f
        upgrades.forEach { (name, desc) ->
            drawPanel(canvas, 40f, top, width - 40f, top + 110f)
            bodyPaint.textSize = 34f
            canvas.drawText(name, 60f, top + 44f, bodyPaint)
            bodyPaint.textSize = 26f
            canvas.drawText(desc, 60f, top + 84f, bodyPaint)
            canvas.drawText("구매", width - 130f, top + 68f, bodyPaint)
            top += 126f
        }
    }

    private fun drawBricks(canvas: Canvas) {
        val spec = engine.levelSpec
        val brickAreaWidth = width - 48f
        val brickW = brickAreaWidth / spec.cols
        val brickH = 30f
        engine.bricks.forEach { brick ->
            val x = 24f + brick.col * brickW
            val y = 130f + brick.row * 36f + stageWaveOffset(engine.stageTheme, brick.row, brick.col, engine.splashElapsed)
            val move = if (brick.kind == BrickKind.MOVING) kotlin.math.sin(engine.splashElapsed * 1.8f + brick.col) * 12f else 0f
            val rect = RectF(x + move, y, x + brickW - 8f + move, y + brickH)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = when (brick.kind) {
                    BrickKind.NORMAL -> engine.stageTheme.palette.brickColor
                    BrickKind.ARMORED -> Color.parseColor("#90A4AE")
                    BrickKind.CLOUD -> Color.argb(140, 255, 255, 255)
                    BrickKind.MOVING -> Color.parseColor("#FFD54F")
                    BrickKind.BOSS_CORE -> Color.parseColor("#FF6B8A")
                }
            }
            canvas.drawRoundRect(rect, 10f, 10f, paint)
            strokePaint.color = Color.argb(220, 255, 255, 255)
            canvas.drawRoundRect(rect, 10f, 10f, strokePaint)
            if (brick.hp > 1) {
                bodyPaint.textSize = 22f
                canvas.drawText(brick.hp.toString(), rect.centerX() - 8f, rect.centerY() + 8f, bodyPaint)
            }
        }
    }

    private fun drawBall(canvas: Canvas) {
        val ballPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawCircle(engine.ball.x, engine.ball.y, engine.ball.radius, ballPaint)
        val trail = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(90, 255, 255, 255) }
        repeat(4) { index ->
            canvas.drawCircle(
                engine.ball.x - engine.ball.vx * 0.01f * index,
                engine.ball.y - engine.ball.vy * 0.01f * index,
                engine.ball.radius - index,
                trail,
            )
        }
    }

    private fun drawPaddle(canvas: Canvas) {
        val top = height - 110f
        val rect = RectF(engine.paddle.x - engine.paddle.width / 2f, top, engine.paddle.x + engine.paddle.width / 2f, top + engine.paddle.height)
        accentPaint.color = engine.stageTheme.palette.accentColor
        canvas.drawRoundRect(rect, 20f, 20f, accentPaint)
    }

    private fun drawCoins(canvas: Canvas) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = engine.stageTheme.palette.coinColor }
        engine.coins.forEach { coin ->
            canvas.drawCircle(coin.x, coin.y, 8f, paint)
        }
    }

    private fun drawItems(canvas: Canvas) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#80CBC4") }
        engine.fallingItems.forEach { item ->
            val rect = RectF(item.x - 24f, item.y - 14f, item.x + 24f, item.y + 14f)
            canvas.drawRoundRect(rect, 12f, 12f, paint)
            bodyPaint.textSize = 18f
            canvas.drawText(item.type, item.x - 18f, item.y + 6f, bodyPaint)
        }
    }

    private fun drawGameplayHud(canvas: Canvas) {
        bodyPaint.textSize = 30f
        canvas.drawText("${engine.levelSpec.id} ${engine.levelSpec.name}", 30f, 52f, bodyPaint)
        canvas.drawText("🪙 ${progress.totalCoins + engine.coinsCollectedInRun}", width - 250f, 52f, bodyPaint)
        canvas.drawText("❤️ ${"❤".repeat(max(0, progress.lives))}", 30f, 88f, bodyPaint)
        canvas.drawText("콤보 x${max(1, engine.combo)}", width - 220f, 88f, bodyPaint)
        if (engine.levelSpec.boss) {
            canvas.drawText("BOSS HP ${max(0, engine.bossHp)}", width / 2f - 70f, 88f, bodyPaint)
        }
        bodyPaint.textSize = 24f
        var x = 30f
        engine.effects.take(4).forEach { effect ->
            canvas.drawText("${effect.type} ${(effect.remaining).toInt()}s", x, height - 150f, bodyPaint)
            x += 180f
        }
    }

    private fun drawBottomSkills(canvas: Canvas) {
        val skills = listOf("긴급 보호막", "코인 폭격", "오브 귀환")
        var left = 30f
        skills.forEach { skill ->
            val rect = RectF(left, height - 90f, left + 210f, height - 30f)
            drawMiniButton(canvas, rect, skill)
            left += 225f
        }
    }

    private fun drawTopHud(canvas: Canvas) {
        bodyPaint.textSize = 30f
        canvas.drawText("🪙 보유 코인: ${progress.totalCoins}", width - 300f, 52f, bodyPaint)
    }

    private fun drawPanel(canvas: Canvas, left: Float, top: Float, right: Float, bottom: Float) {
        val rect = RectF(left, top, right, bottom)
        canvas.drawRoundRect(rect, 30f, 30f, panelPaint)
        canvas.drawRoundRect(rect, 30f, 30f, strokePaint)
    }

    private fun drawButton(canvas: Canvas, rect: RectF, label: String) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(rect.left, rect.top, rect.right, rect.bottom, engine.stageTheme.palette.accentColor, engine.stageTheme.palette.coinColor, Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(rect, 28f, 28f, paint)
        canvas.drawRoundRect(rect, 28f, 28f, strokePaint)
        bodyPaint.textAlign = Paint.Align.CENTER
        bodyPaint.textSize = 34f
        canvas.drawText(label, rect.centerX(), rect.centerY() + 12f, bodyPaint)
        bodyPaint.textAlign = Paint.Align.LEFT
    }

    private fun drawMiniButton(canvas: Canvas, rect: RectF, label: String) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(170, 15, 26, 56) }
        canvas.drawRoundRect(rect, 18f, 18f, paint)
        canvas.drawRoundRect(rect, 18f, 18f, strokePaint)
        bodyPaint.textAlign = Paint.Align.CENTER
        bodyPaint.textSize = 22f
        canvas.drawText(label, rect.centerX(), rect.centerY() + 8f, bodyPaint)
        bodyPaint.textAlign = Paint.Align.LEFT
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                touchX = event.x
                handleTap(event.x, event.y)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> touchX = null
        }
        return true
    }

    private fun handleTap(x: Float, y: Float) {
        when (engine.currentScreen) {
            Screen.MAIN -> when {
                y in 470f..570f && x < width / 2f -> engine.currentScreen = Screen.STAGE_SELECT
                y in 470f..570f && x >= width / 2f -> engine.currentScreen = Screen.UPGRADE
                y in 610f..710f -> {
                    engine.selectedStageId = progress.currentStage
                    engine.currentScreen = Screen.LEVEL_SELECT
                }
            }
            Screen.STAGE_SELECT -> {
                val index = ((y - 170f) / 182f).toInt()
                val stage = GameContent.stages.getOrNull(index + 0) ?: return
                if (stage.id in progress.unlockedStages) {
                    engine.selectedStageId = stage.id
                    engine.stageTheme = stage
                    engine.currentScreen = Screen.LEVEL_SELECT
                }
            }
            Screen.LEVEL_SELECT -> {
                val levels = GameContent.levelsForStage(engine.selectedStageId)
                val index = ((y - 170f) / 136f).toInt()
                val level = levels.getOrNull(index) ?: return
                if (isLevelUnlocked(level)) {
                    progress.lives = 3 + progress.upgrades.startLifeLevel
                    engine.startLevel(level.id, width.toFloat(), height.toFloat())
                }
            }
            Screen.CLEAR -> when {
                y in 470f..580f -> engine.applyAdBonus()
                y in 610f..700f && x < width / 2f -> engine.currentScreen = Screen.STAGE_SELECT
                y in 610f..700f && x >= width / 2f -> goToNextLevel()
            }
            Screen.GAME_OVER -> when {
                y in 520f..620f -> engine.startLevel(engine.selectedLevelId, width.toFloat(), height.toFloat())
                y in 650f..750f -> engine.resetRun()
            }
            Screen.UPGRADE -> {
                if (y < 160f) {
                    engine.currentScreen = Screen.MAIN
                    return
                }
                val index = ((y - 170f) / 126f).toInt()
                val target = listOf("패들 너비", "패들 속도", "오브 크기", "코인 가치", "시작 라이프").getOrNull(index)
                if (target != null) engine.buyUpgrade(target)
            }
            Screen.PLAYING -> {
                if (y > height - 90f) {
                    val index = ((x - 30f) / 225f).toInt()
                    val skill = listOf("긴급 보호막", "코인 폭격", "오브 귀환").getOrNull(index)
                    if (skill != null) engine.activateSkill(skill)
                }
            }
            else -> Unit
        }
    }

    private fun goToNextLevel() {
        val levels = GameContent.levelsForStage(engine.selectedStageId)
        val currentIndex = levels.indexOfFirst { it.id == engine.selectedLevelId }
        val next = levels.getOrNull(currentIndex + 1)
        if (next != null && isLevelUnlocked(next)) {
            progress.lives = 3 + progress.upgrades.startLifeLevel
            engine.startLevel(next.id, width.toFloat(), height.toFloat())
        } else {
            engine.currentScreen = Screen.STAGE_SELECT
        }
    }

    private fun isLevelUnlocked(level: LevelSpec): Boolean {
        if (level.stageId !in progress.unlockedStages) return false
        val levels = GameContent.levelsForStage(level.stageId)
        val index = levels.indexOfFirst { it.id == level.id }
        if (index <= 0) return true
        return levels[index - 1].id in progress.clearedLevels
    }

    data class Star(val x: Float, val y: Float, val speed: Float)
}
