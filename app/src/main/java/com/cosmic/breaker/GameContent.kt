package com.cosmic.breaker

import android.graphics.Color

object GameContent {
    val stages = listOf(
        StageTheme(
            id = 1,
            code = "EARTH ZONE",
            title = "지구권",
            subtitle = "오로라와 위성 궤도",
            description = "구름 벽돌과 위성 구조물을 파괴하며 코스믹 에너지를 수집합니다.",
            palette = ThemePalette(
                topColor = Color.parseColor("#0B1E4A"),
                bottomColor = Color.parseColor("#050816"),
                accentColor = Color.parseColor("#43FFD3"),
                brickColor = Color.parseColor("#A8D8FF"),
                coinColor = Color.parseColor("#FFD54F"),
            ),
            waveAmplitude = 2.5f,
            wavePeriod = 3.0f,
        ),
        StageTheme(
            id = 2,
            code = "SOLAR SYSTEM",
            title = "태양계",
            subtitle = "소행성대와 토성 고리",
            description = "중력장, 멀티볼, 코인 샤워가 본격적으로 등장합니다.",
            palette = ThemePalette(
                topColor = Color.parseColor("#4A210B"),
                bottomColor = Color.parseColor("#140A06"),
                accentColor = Color.parseColor("#FFB74D"),
                brickColor = Color.parseColor("#FFCC80"),
                coinColor = Color.parseColor("#FFF176"),
            ),
            waveAmplitude = 3.5f,
            wavePeriod = 2.5f,
        ),
        StageTheme(
            id = 3,
            code = "STELLAR REACH",
            title = "항성계",
            subtitle = "외계 문명 잔해",
            description = "실드 벽돌과 결정체 오브가 등장하는 신비로운 구간입니다.",
            palette = ThemePalette(
                topColor = Color.parseColor("#35104E"),
                bottomColor = Color.parseColor("#0A0818"),
                accentColor = Color.parseColor("#32FFD2"),
                brickColor = Color.parseColor("#D39BFF"),
                coinColor = Color.parseColor("#F8E473"),
            ),
            waveAmplitude = 4.0f,
            wavePeriod = 2.2f,
        ),
        StageTheme(
            id = 4,
            code = "GALACTIC CORE",
            title = "은하 중심",
            subtitle = "블랙홀 사건 지평선",
            description = "강한 왜곡과 블랙홀 벽돌, 에너지 폭격이 중심이 됩니다.",
            palette = ThemePalette(
                topColor = Color.parseColor("#2A063D"),
                bottomColor = Color.parseColor("#05020A"),
                accentColor = Color.parseColor("#FF5A7A"),
                brickColor = Color.parseColor("#FF99C8"),
                coinColor = Color.parseColor("#FFD166"),
            ),
            waveAmplitude = 5.5f,
            wavePeriod = 1.9f,
        ),
        StageTheme(
            id = 5,
            code = "BEYOND GALAXY",
            title = "다른 은하",
            subtitle = "차원 균열과 보이드",
            description = "위상 변환, 차원 파열, 예측 불가 웨이브가 합쳐진 최종 구역입니다.",
            palette = ThemePalette(
                topColor = Color.parseColor("#271047"),
                bottomColor = Color.parseColor("#02030A"),
                accentColor = Color.parseColor("#80DEEA"),
                brickColor = Color.parseColor("#F7C7FF"),
                coinColor = Color.parseColor("#FFF59D"),
            ),
            waveAmplitude = 7.0f,
            wavePeriod = 1.5f,
        ),
    )

    val levels = listOf(
        LevelSpec("1-1", "저궤도 입문", 3, 8, 1.0f, 0.40f, 1, false, listOf(
            intArrayOf(1,1,1,1,1,1,1,1),
            intArrayOf(1,1,1,1,1,1,1,1),
            intArrayOf(1,1,1,1,1,1,1,1),
        )),
        LevelSpec("1-2", "대기권 상층", 4, 9, 1.1f, 0.45f, 1, false, listOf(
            intArrayOf(1,1,1,0,1,0,1,1,1),
            intArrayOf(1,0,1,1,2,1,1,0,1),
            intArrayOf(1,1,0,1,1,1,0,1,1),
            intArrayOf(0,1,1,1,2,1,1,1,0),
        )),
        LevelSpec("1-3", "위성 벨트", 5, 9, 1.15f, 0.50f, 1, false, listOf(
            intArrayOf(0,1,1,2,1,2,1,1,0),
            intArrayOf(1,1,3,1,1,1,3,1,1),
            intArrayOf(1,2,1,1,1,1,1,2,1),
            intArrayOf(1,1,1,0,1,0,1,1,1),
            intArrayOf(0,1,1,1,1,1,1,1,0),
        )),
        LevelSpec("1-4", "우주 정거장", 5, 10, 1.2f, 0.55f, 1, false, listOf(
            intArrayOf(1,1,0,2,2,2,2,0,1,1),
            intArrayOf(1,4,1,1,1,1,1,1,4,1),
            intArrayOf(0,1,1,3,0,0,3,1,1,0),
            intArrayOf(1,4,1,1,1,1,1,1,4,1),
            intArrayOf(1,1,0,2,2,2,2,0,1,1),
        )),
        LevelSpec("1-5", "궤도 방어선", 4, 7, 1.25f, 0.65f, 1, true, listOf(
            intArrayOf(0,2,2,4,2,2,0),
            intArrayOf(2,1,1,1,1,1,2),
            intArrayOf(2,1,5,5,5,1,2),
            intArrayOf(0,2,2,5,2,2,0),
        )),
        LevelSpec("2-1", "소행성대 입성", 5, 10, 1.3f, 0.55f, 2, false, listOf(
            intArrayOf(1,2,1,0,1,1,0,1,2,1),
            intArrayOf(2,1,3,1,1,1,1,3,1,2),
            intArrayOf(1,1,1,2,0,0,2,1,1,1),
            intArrayOf(0,1,2,1,4,4,1,2,1,0),
            intArrayOf(1,1,1,1,1,1,1,1,1,1),
        )),
        LevelSpec("2-3", "토성 고리", 6, 10, 1.4f, 0.60f, 2, false, listOf(
            intArrayOf(1,1,2,1,0,0,1,2,1,1),
            intArrayOf(1,3,1,1,4,4,1,1,3,1),
            intArrayOf(0,1,1,2,1,1,2,1,1,0),
            intArrayOf(1,1,0,1,5,5,1,0,1,1),
            intArrayOf(2,1,1,1,1,1,1,1,1,2),
            intArrayOf(1,1,3,1,1,1,1,3,1,1),
        )),
    )

    fun stageById(id: Int): StageTheme = stages.first { it.id == id }

    fun levelsForStage(stageId: Int): List<LevelSpec> = levels.filter { it.stageId == stageId }

    fun levelById(id: String): LevelSpec = levels.first { it.id == id }
}
