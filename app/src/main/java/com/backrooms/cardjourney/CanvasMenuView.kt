package com.backrooms.cardjourney

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import kotlin.math.min

/**
 * 主菜单 / 选项页：与 PC 端同一套手绘风格（走廊背景 + 暗色面板 + 琥珀描边按钮）。
 * 不再使用原生控件，因此不会出现原生菜单与 PC 端风格不一致的问题。
 */
class CanvasMenuView(ctx: Context, private val host: Host) : BackroomsBackgroundView(ctx) {

    interface Host {
        fun menuStartGame()
        fun menuContinueGame()
        fun menuOptions()
        fun menuExitApp()
        fun musicVolume(): Int
        fun setMusicVolume(v: Int)
        fun soundVolume(): Int
        fun setSoundVolume(v: Int)
        fun brightness(): Int
        fun setBrightness(v: Int)
        fun menuMinigame()
        fun menuAnnouncement()
        fun animationEnabled(): Boolean
        fun setAnimationEnabled(v: Boolean)
        fun language(): String
        fun setLanguage(v: String)
        fun renderScale(): Int
        fun setRenderScale(v: Int)
        fun powerMode(): String
        fun setPowerMode(v: String)
    }

    var optionsOpen = false
        set(value) { field = value; invalidate() }

    /** 教程：6 页签 + 可滚动正文 */
    var tutorialOpen = false
    private var tutTab = 0
    private var tutScroll = 0

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = android.graphics.Typeface.create("sans-serif-condensed", android.graphics.Typeface.BOLD)
    }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = android.graphics.Typeface.create("sans-serif-condensed", android.graphics.Typeface.NORMAL)
    }

    private val amber = Color.rgb(232, 197, 71)
    private val txt = Color.rgb(237, 237, 237)
    private val dim = Color.rgb(143, 143, 143)

    private var dragging = -1
    private var frame = 0L
    private var pressedUntil = 0L

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        invalidate()
    }

    fun gamepadKey(keyCode: Int): Boolean {
        when (keyCode) {
            android.view.KeyEvent.KEYCODE_BUTTON_A -> {
                if (optionsOpen) optionsOpen = false else if (tutorialOpen) tutorialOpen = false else host.menuStartGame()
            }
            android.view.KeyEvent.KEYCODE_BUTTON_Y -> if (!tutorialOpen && !optionsOpen) host.menuMinigame()
            android.view.KeyEvent.KEYCODE_BUTTON_X, android.view.KeyEvent.KEYCODE_BUTTON_START -> optionsOpen = !optionsOpen
            android.view.KeyEvent.KEYCODE_BUTTON_B -> {
                if (optionsOpen || tutorialOpen) { optionsOpen = false; tutorialOpen = false } else host.menuExitApp()
            }
            android.view.KeyEvent.KEYCODE_BUTTON_R1 -> {
                if (tutorialOpen) { tutTab = (tutTab + 1).coerceAtMost(Tutorial.pages.size - 1); tutScroll = 0 }
            }
            android.view.KeyEvent.KEYCODE_BUTTON_L1 -> {
                if (tutorialOpen) { tutTab = (tutTab - 1).coerceAtLeast(0); tutScroll = 0 }
            }
            android.view.KeyEvent.KEYCODE_BUTTON_R2 -> if (tutorialOpen) tutScroll += 5
            android.view.KeyEvent.KEYCODE_BUTTON_L2 -> if (tutorialOpen) tutScroll = (tutScroll - 5).coerceAtLeast(0)
            else -> return false
        }
        invalidate()
        return true
    }

    private fun t(zh: String, en: String) = L10n.tr(host.language(), zh, en)

    init {
        setScene(0, 0)
    }

    private fun sp(v: Float): Float = v * resources.displayMetrics.scaledDensity

    private fun panel(): RectF {
        val pw = min(width - sp(28f), sp(350f))
        val ph = min(height - sp(36f), sp(486f))
        return RectF((width - pw) / 2f, (height - ph) / 2f, (width + pw) / 2f, (height + ph) / 2f)
    }

    private fun sliderTrack(i: Int): RectF {
        val r = panel()
        val top = r.top + sp(64f) + i * sp(58f)
        return RectF(r.left + sp(26f), top + sp(16f), r.right - sp(26f), top + sp(30f))
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()

        // 主菜单：压暗场景，标题 + 按钮列
        paint.color = Color.argb(150, 8, 8, 8)
        canvas.drawRect(0f, 0f, w, h, paint)

        bold.textSize = sp(30f)
        bold.color = amber
        val en = host.language() == "en"
        val title = if (en) "Backrooms Card Journey" else "后室卡牌之旅"
        canvas.drawText(title, sp(28f), sp(86f), bold)

        text.textSize = sp(10.5f)
        text.color = dim
        canvas.drawText("BACKROOMS CARD JOURNEY", sp(30f), sp(104f), text)

        val items = if (host.language() == "en")
            listOf("Start · Prologue", "Continue", "Minigame", "Options", "Update News", "Exit")
        else listOf("开始 · 前室教学", "继续", "小游戏 · 记忆回廊", "选项", "更新公告", "退出")
        var y = h * 0.5f - sp(92f)
        for (i in items.indices) {
            val pressed = if (host.animationEnabled() && System.currentTimeMillis() < pressedUntil) (kotlin.math.sin(frame * 1.8f) * sp(3f)) else 0f
            val br = RectF(sp(24f), y + pressed, sp(24f) + sp(180f), y + sp(40f) + pressed)
            paint.color = Color.argb(210, 20, 20, 20)
            canvas.drawRoundRect(br, sp(6f), sp(6f), paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = sp(1.2f)
            paint.color = Color.argb(170, 232, 197, 71)
            canvas.drawRoundRect(br, sp(6f), sp(6f), paint)
            paint.style = Paint.Style.FILL
            bold.textSize = sp(13f)
            bold.color = txt
            canvas.drawText(items[i], br.left + sp(18f), br.centerY() + sp(4.5f), bold)
            y += sp(46f)
        }

        text.textSize = sp(9.5f)
        text.color = dim
        canvas.drawText(if (en) "v$APP_VERSION · Next: 1.0.0 official" else "版本 v$APP_VERSION  ·  下一版 1.0.0 正式版", sp(26f), h - sp(14f), text)

        // 右下角：游玩教程入口
        val tb = RectF(w - sp(116f), h - sp(46f), w - sp(16f), h - sp(14f))
        paint.color = Color.argb(210, 20, 20, 20)
        canvas.drawRoundRect(tb, sp(7f), sp(7f), paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = sp(1.2f)
        paint.color = Color.argb(170, 232, 197, 71)
        canvas.drawRoundRect(tb, sp(7f), sp(7f), paint)
        paint.style = Paint.Style.FILL
        bold.textSize = sp(11f)
        bold.color = txt
        val tutLabel = t("游玩教程", "Tutorial")
        canvas.drawText(tutLabel, tb.centerX() - bold.measureText(tutLabel) / 2f, tb.centerY() + sp(4f), bold)

        if (optionsOpen) drawOptions(canvas, w, h)
        if (tutorialOpen) drawTutorial(canvas, w, h)
        frame++
        if (host.animationEnabled()) postInvalidateOnAnimation()
    }

    private fun tutorialPanel(): RectF {
        val pw = min(width - sp(20f), sp(430f))
        val ph = min(height - sp(30f), sp(560f))
        return RectF((width - pw) / 2f, (height - ph) / 2f, (width + pw) / 2f, (height + ph) / 2f)
    }

    private fun tabRect(r: RectF, i: Int): RectF {
        val n = Tutorial.pages.size.coerceAtLeast(1)
        val tw = (r.width() - sp(24f) - (n - 1) * sp(4f)) / n
        val left = r.left + sp(12f) + i * (tw + sp(4f))
        return RectF(left, r.top + sp(48f), left + tw, r.top + sp(76f))
    }

    private fun drawTutorial(canvas: Canvas, w: Float, h: Float) {
        paint.color = Color.argb(200, 0, 0, 0)
        canvas.drawRect(0f, 0f, w, h, paint)
        val r = tutorialPanel()
        paint.color = Color.argb(248, 16, 16, 16)
        canvas.drawRoundRect(r, sp(12f), sp(12f), paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = sp(1.4f)
        paint.color = Color.argb(180, 232, 197, 71)
        canvas.drawRoundRect(r, sp(12f), sp(12f), paint)
        paint.style = Paint.Style.FILL
        bold.textSize = sp(17f)
        bold.color = amber
        canvas.drawText(t("游玩教程", "How to Play"), r.left + sp(16f), r.top + sp(34f), bold)

        val page = L10n.page(host.language(), tutTab)
        for (i in Tutorial.pages.indices) {
            val tr = tabRect(r, i)
            paint.color = if (i == tutTab) Color.argb(90, 232, 197, 71) else Color.argb(230, 26, 26, 26)
            canvas.drawRoundRect(tr, sp(6f), sp(6f), paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = sp(1f)
            paint.color = Color.argb(150, 232, 197, 71)
            canvas.drawRoundRect(tr, sp(6f), sp(6f), paint)
            paint.style = Paint.Style.FILL
            bold.textSize = sp(8f)
            bold.color = txt
            canvas.drawText(page.tab, tr.centerX() - bold.measureText(page.tab) / 2f, tr.centerY() + sp(4f), bold)
        }

        // 正文：按宽度折行，可上下拖动
        text.textSize = sp(10f)
        text.color = Color.parseColor("#D8D8D8")
        var y = r.top + sp(96f)
        val lineH = sp(15f)
        var lineIdx = 0
        val bodyBottom = r.bottom - sp(50f)
        var skipped = 0
        for (para in page.lines) {
            var line = ""
            val chunks = ArrayList<String>()
            for (ch in para) {
                if (text.measureText(line + ch) > r.width() - sp(30f)) { chunks.add(line); line = ch.toString() } else line += ch
            }
            if (line.isNotEmpty()) chunks.add(line)
            for (c in chunks) {
                if (skipped < tutScroll) { skipped++; continue }
                if (y > bodyBottom) break
                canvas.drawText(c, r.left + sp(16f), y, text)
                y += lineH
                lineIdx++
            }
            y += sp(4f)
            if (y > bodyBottom) break
        }

        bold.textSize = sp(9.5f)
        bold.color = dim
        canvas.drawText("向下拖动正文可继续阅读 · 第 ${tutTab + 1}/${Tutorial.pages.size} 篇", r.left + sp(16f), r.bottom - sp(16f), bold)
        val close = RectF(r.right - sp(96f), r.bottom - sp(40f), r.right - sp(14f), r.bottom - sp(12f))
        paint.color = Color.argb(225, 30, 30, 30)
        canvas.drawRoundRect(close, sp(6f), sp(6f), paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = sp(1.1f)
        paint.color = Color.argb(160, 232, 197, 71)
        canvas.drawRoundRect(close, sp(6f), sp(6f), paint)
        paint.style = Paint.Style.FILL
        bold.textSize = sp(10.5f)
        bold.color = txt
        val closeLabel = t("关闭", "Close")
        canvas.drawText(closeLabel, close.centerX() - bold.measureText(closeLabel) / 2f, close.centerY() + sp(4f), bold)
    }

    private fun drawOptions(canvas: Canvas, w: Float, h: Float) {
        paint.color = Color.argb(185, 0, 0, 0)
        canvas.drawRect(0f, 0f, w, h, paint)
        val r = panel()
        paint.color = Color.argb(246, 18, 18, 18)
        canvas.drawRoundRect(r, sp(10f), sp(10f), paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = sp(1.3f)
        paint.color = Color.argb(180, 232, 197, 71)
        canvas.drawRoundRect(r, sp(10f), sp(10f), paint)
        paint.style = Paint.Style.FILL

        bold.textSize = sp(17f)
        bold.color = amber
        canvas.drawText(t("选项", "Options"), r.left + sp(20f), r.top + sp(34f), bold)

        val labels = listOf(t("音乐音量", "Music"), t("音效音量", "SFX"), t("界面亮度", "Brightness"))
        val values = listOf(host.musicVolume(), host.soundVolume(), host.brightness())
        for (i in 0 until 3) {
            text.textSize = sp(10.5f)
            text.color = txt
            val tr = sliderTrack(i)
            canvas.drawText(labels[i], tr.left, tr.top - sp(7f), text)
            bold.textSize = sp(10.5f)
            bold.color = amber
            canvas.drawText(values[i].toString(), tr.right - bold.measureText(values[i].toString()), tr.top - sp(7f), bold)
            paint.color = Color.argb(255, 46, 46, 46)
            canvas.drawRoundRect(tr, sp(6f), sp(6f), paint)
            paint.color = Color.argb(255, 232, 197, 71)
            canvas.drawRoundRect(RectF(tr.left, tr.top, tr.left + tr.width() * values[i] / 100f, tr.bottom), sp(6f), sp(6f), paint)
            val kx = tr.left + tr.width() * values[i] / 100f
            paint.color = Color.rgb(255, 236, 160)
            canvas.drawCircle(kx, tr.centerY(), sp(6f), paint)
        }

        val toggleLabels = listOf(t("动画", "Animation"), t("语言", "Language"), t("分辨率", "Resolution"), t("功率", "Power"))
        val toggleValues = listOf(
            if (host.animationEnabled()) t("开", "On") else t("关", "Off"),
            if (host.language() == "en") "English" else "中文",
            "${host.renderScale()}%",
            L10n.text(host.language(), host.powerMode())
        )
        for (i in 0 until 4) {
            val tr = RectF(r.left + sp(22f), r.top + sp(224f) + i * sp(34f), r.right - sp(22f), r.top + sp(224f) + i * sp(34f) + sp(26f))
            paint.color = Color.argb(230, 28, 28, 28)
            canvas.drawRoundRect(tr, sp(5f), sp(5f), paint)
            text.textSize = sp(10f); text.color = txt
            canvas.drawText(toggleLabels[i], tr.left + sp(10f), tr.centerY() + sp(3.5f), text)
            bold.textSize = sp(10f); bold.color = amber
            canvas.drawText(toggleValues[i], tr.right - bold.measureText(toggleValues[i]) - sp(10f), tr.centerY() + sp(3.5f), bold)
        }

        val back = RectF(r.right - sp(104f), r.bottom - sp(46f), r.right - sp(18f), r.bottom - sp(14f))
        paint.color = Color.argb(220, 26, 26, 26)
        canvas.drawRoundRect(back, sp(6f), sp(6f), paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = sp(1.2f)
        paint.color = Color.argb(170, 232, 197, 71)
        canvas.drawRoundRect(back, sp(6f), sp(6f), paint)
        paint.style = Paint.Style.FILL
        bold.textSize = sp(11f)
        bold.color = txt
        val backLabel = t("返回", "Back")
        canvas.drawText(backLabel, back.centerX() - bold.measureText(backLabel) / 2f, back.centerY() + sp(4f), bold)
    }

    private var tutDragY = -1f

    private fun inR(x: Float, y: Float, r: RectF): Boolean = x >= r.left && x <= r.right && y >= r.top && y <= r.bottom

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val x = e.x
        val y = e.y
        if (tutorialOpen) {
            val r = tutorialPanel()
            if (e.action == MotionEvent.ACTION_DOWN) { tutDragY = y }
            if (e.action == MotionEvent.ACTION_MOVE) {
                val dy = y - tutDragY
                if (dy > sp(10f)) { tutScroll = (tutScroll - 1).coerceAtLeast(0); tutDragY = y; invalidate() }
                if (dy < -sp(10f)) { tutScroll += 1; tutDragY = y; invalidate() }
            }
            if (e.action == MotionEvent.ACTION_UP || e.action == MotionEvent.ACTION_DOWN) {
                for (i in Tutorial.pages.indices) {
                    if (inR(x, y, tabRect(r, i))) { tutTab = i; tutScroll = 0; invalidate(); return true }
                }
                val close = RectF(r.right - sp(96f), r.bottom - sp(40f), r.right - sp(14f), r.bottom - sp(12f))
                if (e.action == MotionEvent.ACTION_DOWN && inR(x, y, close)) { tutorialOpen = false; invalidate() }
            }
            return true
        }
        if (optionsOpen) {
            val r = panel()
            if (e.action == MotionEvent.ACTION_DOWN || e.action == MotionEvent.ACTION_MOVE) {
                for (i in 0 until 3) {
                    val tr = sliderTrack(i)
                    if (y >= tr.top - sp(14f) && y <= tr.bottom + sp(16f) && x >= tr.left - sp(12f) && x <= tr.right + sp(12f)) {
                        if (e.action == MotionEvent.ACTION_DOWN) dragging = i
                        if (dragging == i) {
                            val v = ((x - tr.left) / tr.width() * 100f).toInt().coerceIn(0, 100)
                            when (i) {
                                0 -> host.setMusicVolume(v)
                                1 -> host.setSoundVolume(v)
                                else -> host.setBrightness(v)
                            }
                            invalidate()
                        }
                        return true
                    }
                }
            }
            if (e.action == MotionEvent.ACTION_UP) dragging = -1
            if (e.action == MotionEvent.ACTION_DOWN) {
                for (i in 0 until 4) {
                    val tr = RectF(r.left + sp(22f), r.top + sp(224f) + i * sp(34f), r.right - sp(22f), r.top + sp(224f) + i * sp(34f) + sp(26f))
                    if (inR(x, y, tr)) {
                        when (i) {
                            0 -> host.setAnimationEnabled(!host.animationEnabled())
                            1 -> host.setLanguage(if (host.language() == "en") "zh" else "en")
                            2 -> host.setRenderScale(if (host.renderScale() >= 100) 80 else host.renderScale() + 10)
                            3 -> host.setPowerMode(if (host.powerMode() == "省电") "均衡" else if (host.powerMode() == "均衡") "画质" else "省电")
                        }
                        invalidate(); return true
                    }
                }
                val back = RectF(r.right - sp(104f), r.bottom - sp(46f), r.right - sp(18f), r.bottom - sp(14f))
                if (x >= back.left && x <= back.right && y >= back.top && y <= back.bottom) {
                    optionsOpen = false
                    invalidate()
                }
            }
            return true
        }

        if (e.action != MotionEvent.ACTION_DOWN) return true
        val tut = RectF(width - sp(116f), height - sp(46f), width - sp(16f), height - sp(14f))
        if (inR(x, y, tut)) {
            tutorialOpen = true
            tutTab = 0
            tutScroll = 0
            invalidate()
            return true
        }
        var top = height.toFloat() * 0.5f - sp(92f)
        val order = listOf("start", "cont", "mini", "opts", "news", "exit")
        for (k in order) {
            val br = RectF(sp(24f), top, sp(24f) + sp(180f), top + sp(38f))
            if (x >= br.left && x <= br.right && y >= br.top && y <= br.bottom) {
                if (host.animationEnabled()) pressedUntil = System.currentTimeMillis() + 220
                when (k) {
                    "start" -> host.menuStartGame()
                    "cont" -> host.menuContinueGame()
                    "mini" -> host.menuMinigame()
                    "opts" -> optionsOpen = true
                    "news" -> host.menuAnnouncement()
                    "exit" -> host.menuExitApp()
                }
                invalidate()
                return true
            }
            top += sp(46f)
        }
        return true
    }
}
