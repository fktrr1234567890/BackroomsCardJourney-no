package com.backrooms.cardjourney

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.min

/**
 * 安卓端对局画面：与桌面版同一套手绘语言——透视走廊背景、顶部状态 chips、
 * 中部怪物剪影、事件条、底部扇形手牌、左下背包图标、右下结束回合。
 * 全部自绘，不再使用原生控件，从而与 PC 端布局保持一致。
 */
class GameBoardView(
    context: Context,
    private val engine: GameEngine,
    private val host: Host
) : BackroomsBackgroundView(context) {

    interface Host {
        fun boardAfterAction()
        fun boardEndTurn()
        fun boardRestart()
        fun boardOptions()
        fun boardExitToMenu()
        fun boardAdminPassword()
        fun boardAdminPanel()
        fun boardUseItem(index: Int)
        fun boardExtract()
        fun isAdmin(): Boolean
        fun musicVolume(): Int
        fun setMusicVolume(v: Int)
        fun soundVolume(): Int
        fun setSoundVolume(v: Int)
        fun brightnessValue(): Int
        fun setBrightness(v: Int)
        fun animationEnabled(): Boolean
        fun language(): String
    }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans", Typeface.NORMAL)
    }
    private val bold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans", Typeface.BOLD)
    }

    private var menuOpen = false
    private var optionsOpen = false
    /** 卡牌预览：第一次点把牌置顶放大，第二次点才打出 */
    private var previewCard = -1
    private var tutorialOpen = false
    private var tutTab = 0
    private var tutScroll = 0
    private var tutDragY = -1f
    private var attackAnim = false
    private var pulse = 0f
    private var powerMode = "均衡"
    fun setPowerMode(mode: String) { powerMode = mode; invalidate() }
    private var lastHp = 100
    private val lastMonsterHp = HashMap<String, Int>()
    private val tone by lazy {
        try { android.media.ToneGenerator(android.media.AudioManager.STREAM_MUSIC, 70) } catch (e: Exception) { null }
    }
    private var attackStart = 0L
    private var cardPlayStart = 0L
    private var cardPlayActive = false
    private var optDrag = -1
    private var bagOpen = false
    private var verTaps = 0
    private var hint = ""

    private val amber = Color.parseColor("#E8C547")
    private val dim = Color.parseColor("#8F8F8F")
    private val txt = Color.parseColor("#EDEDED")
    private val red = Color.parseColor("#E05252")
    private val purple = Color.parseColor("#B06BE0")
    private val blue = Color.parseColor("#5AA8E0")
    private val green = Color.parseColor("#66BB6A")

    init {
        isClickable = true
        isFocusable = true
    }

    fun refresh() {
        invalidate()
    }

    fun closeOverlays() {
        menuOpen = false
        bagOpen = false
        optionsOpen = false
        tutorialOpen = false
        previewCard = -1
        invalidate()
    }

    fun hasOverlay(): Boolean = menuOpen || bagOpen || optionsOpen || tutorialOpen || previewCard >= 0

    fun openMenu() {
        menuOpen = true
        invalidate()
    }

    private fun sp(v: Float): Float = v * resources.displayMetrics.density
    private fun t(zh: String, en: String) = L10n.tr(host.language(), zh, en)

    // ---------- 绘制 ----------

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()

        // 顶部极淡渐变，压住状态字；底部完全透明（不再有黑边）
        paint.shader = android.graphics.LinearGradient(
            0f, 0f, 0f, sp(64f),
            intArrayOf(Color.argb(70, 0, 0, 0), Color.argb(0, 0, 0, 0)), null,
            android.graphics.Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, sp(64f), paint)
        paint.shader = null

        drawHud(canvas, w, h)
        drawMonsters(canvas, w, h)
        drawCombatHud(canvas, w, h)
        drawPlayerFigure(canvas, w, h)
        drawEventBar(canvas, w, h)
        drawHand(canvas, w, h)
        if (cardPlayActive) drawCardPlayAnim(canvas, w, h)
        drawBottomBar(canvas, w, h)
        drawHorror(canvas, w, h)

        if (bagOpen) drawBag(canvas, w, h)
        if (menuOpen) drawMenu(canvas, w, h)
        if (optionsOpen) drawOptions(canvas, w, h)
        if (tutorialOpen) drawTutorial(canvas, w, h)
        if (host.animationEnabled()) {
            pulse += if (powerMode == "省电") 0.04f else if (powerMode == "画质") 0.14f else 0.08f
            if (powerMode == "省电") postDelayed({ invalidate() }, 70) else postInvalidateOnAnimation()
        }
    }

    private fun chip(canvas: Canvas, x: Float, y: Float, label: String, color: Int): Float {
        text.textSize = sp(11f)
        text.color = color
        val tw = text.measureText(label)
        val r = RectF(x, y, x + tw + sp(18f), y + sp(20f))
        paint.color = Color.argb(135, 12, 12, 12)
        canvas.drawRoundRect(r, sp(10f), sp(10f), paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = sp(1f)
        paint.color = color
        canvas.drawRoundRect(r, sp(10f), sp(10f), paint)
        paint.style = Paint.Style.FILL
        canvas.drawText(label, x + sp(9f), y + sp(14f), text)
        return r.right
    }

    private fun drawHud(canvas: Canvas, w: Float, h: Float) {
        // 左上菜单
        val mr = RectF(sp(12f), sp(12f), sp(78f), sp(38f))
        paint.color = Color.argb(200, 24, 24, 24)
        canvas.drawRoundRect(mr, sp(8f), sp(8f), paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = sp(1.2f)
        paint.color = Color.argb(170, 232, 197, 71)
        canvas.drawRoundRect(mr, sp(8f), sp(8f), paint)
        paint.style = Paint.Style.FILL
        text.textSize = sp(12f)
        text.color = txt
        canvas.drawText(t("菜单", "Menu"), mr.left + sp(20f), mr.centerY() + sp(4f), text)

        // 右上轮回/层级
        bold.textSize = sp(13f)
        bold.color = amber
        val round = if (host.language() == "en") {
            if (engine.prologue) "Foyer · Tutorial" else if (engine.infiniteMode) "Loop ${engine.score + 1}" else "Level ${engine.levelIndex}/30"
        } else if (engine.prologue) "前室 · 教学关" else if (engine.infiniteMode) "第 ${engine.score + 1} 轮回" else "第 ${engine.levelIndex}/30 层"
        canvas.drawText(round, w - sp(16f) - bold.measureText(round), sp(28f), bold)
        text.textSize = sp(9f)
        text.color = Color.parseColor("#B0B0B0")
        val sub = if (engine.stage.isSpecialStage) "特殊层级 " + engine.stage.name
        else if (engine.infiniteMode) "最高通 ${engine.completed}" else engine.stage.name
        canvas.drawText(sub, w - sp(16f) - text.measureText(sub), sp(42f), text)

        // 管理员圆形入口（仅登录后出现）
        if (host.isAdmin()) {
            val cx = w - sp(34f)
            val cy = sp(70f)
            paint.color = Color.argb(120, 58, 42, 18)
            canvas.drawCircle(cx, cy, sp(18f), paint)
            paint.style = Paint.Style.STROKE
            paint.color = amber
            canvas.drawCircle(cx, cy, sp(18f), paint)
            paint.style = Paint.Style.FILL
            text.textSize = sp(9f)
            text.color = amber
            canvas.drawText("管理", cx - text.measureText("管理") / 2f, cy - sp(1f), text)
            canvas.drawText("菜单", cx - text.measureText("菜单") / 2f, cy + sp(10f), text)
        }

        // 状态 chips（两行，避免窄屏溢出）
        var x = sp(12f)
        var y = sp(44f)
        val chips = ArrayList<Pair<String, Int>>()
        chips.add("${t("生命", "HP")} ${engine.hp}/${engine.maxHp}" to red)
        chips.add("${t("理智", "Sanity")} ${engine.sanity}" to purple)
        chips.add("${t("金币", "Coins")} ${engine.coins}" to amber)
        chips.add("${t("进度", "Progress")} ${progressText()}" to blue)
        chips.add("${t("行动", "AP")} ${engine.ap}" to green)
        chips.add("${t("配额", "Quota")} ${engine.encountersRemaining}" to Color.parseColor("#EFB366"))
        chips.add("${t("抽/弃/耗", "D/D/E")} ${engine.drawPile.size}/${engine.discardPile.size}/${engine.exhaustPile.size}" to Color.parseColor("#8ECDC4"))
        if (engine.luck > 0) chips.add("${t("幸运", "Luck")} ${engine.luck}" to Color.parseColor("#F3D35E"))
        if (engine.shield > 0) chips.add("${t("盾", "Shield")} ${engine.shield}" to Color.parseColor("#90CAF9"))
        for ((label, c) in chips) {
            val right = x + sp(9f) * 2 + (text.apply { textSize = sp(11f) }.measureText(label))
            if (right > w - sp(8f)) {
                x = sp(12f)
                y += sp(24f)
            }
            x = chip(canvas, x, y, label, c) + sp(5f)
        }
    }

    private fun progressText(): String {
        val s = engine.stage
        return when (s.goal) {
            GoalType.KILL_ALL, GoalType.BOSS -> if (host.language() == "en") "${engine.monsters.size} left" else "剩 ${engine.monsters.size}"
            GoalType.SURVIVE -> "${engine.turn}/${s.goalValue}"
            else -> "${engine.progress}/${s.goalValue}"
        }
    }

    private fun monsterRect(i: Int, n: Int, w: Float, h: Float): RectF {
        // 怪物区下边界固定抬到事件条上方，信息行不再压到事件条
        val top = sp(100f)
        val bottom = h - sp(258f)
        val spacing = min(w / (n + 1), sp(120f))
        val startX = w / 2f - (n - 1) * spacing / 2f
        val cx = startX + i * spacing
        val ch = min(bottom - top, sp(140f))
        val half = sp(40f)
        return RectF(cx - half, top + (bottom - top - ch) / 2f, cx + half, top + (bottom - top - ch) / 2f + ch)
    }

    private fun drawMonsters(canvas: Canvas, w: Float, h: Float) {
        val ms = engine.monsters
        if (ms.isEmpty()) {
            text.textSize = sp(12f)
            text.color = Color.parseColor("#888888")
            val t = "这一层暂时很安静"
            canvas.drawText(t, w / 2f - text.measureText(t) / 2f, (h * 0.45f), text)
            return
        }
        val n = min(ms.size, 3)
        text.textSize = sp(9.5f)
        text.color = Color.parseColor("#8F8F8F")
        canvas.drawText("场上 ${ms.size} 只", sp(14f), sp(92f), text)
        for (i in 0 until n) {
            val m = ms[i]
            val base = monsterRect(i, n, w, h)
            val sway = if (host.animationEnabled()) (kotlin.math.sin(pulse + i * 1.3f) * sp(2.5f)) else 0f
            val r = RectF(base.left, base.top + sway, base.right, base.bottom + sway)
            val selected = engine.target == i
            paint.color = Color.argb(if (selected) 60 else 24, 0, 0, 0)
            canvas.drawRoundRect(RectF(r.left - sp(8f), r.top - sp(8f), r.right + sp(8f), r.bottom + sp(8f)), sp(10f), sp(10f), paint)
            // 人形剪影：头/肩/躯干/手臂按同一比例缩放，避免被拉扁
            val headR = r.width() * 0.27f
            val hx = r.centerX()
            val hy = r.top + headR + sp(2f)
            paint.color = Color.argb(225, 16, 16, 18)
            canvas.drawCircle(hx, hy, headR, paint)
            val bodyTop = hy + headR * 0.82f
            val shoulder = r.width() * 0.86f
            val hipY = r.bottom - (r.bottom - bodyTop) * 0.24f
            val bodyPath = Path()
            bodyPath.moveTo(hx - shoulder / 2f, bodyTop)
            bodyPath.quadTo(hx, bodyTop - headR * 0.28f, hx + shoulder / 2f, bodyTop)
            bodyPath.lineTo(hx + shoulder * 0.40f, hipY)
            bodyPath.lineTo(hx - shoulder * 0.40f, hipY)
            bodyPath.close()
            canvas.drawPath(bodyPath, paint)
            // 手臂
            paint.strokeWidth = r.width() * 0.14f
            paint.color = Color.argb(210, 16, 16, 18)
            canvas.drawLine(hx - shoulder / 2f, bodyTop + headR * 0.15f, hx - shoulder * 0.62f, hipY, paint)
            canvas.drawLine(hx + shoulder / 2f, bodyTop + headR * 0.15f, hx + shoulder * 0.62f, hipY, paint)
            paint.strokeWidth = sp(1.4f)
            paint.style = Paint.Style.STROKE
            paint.color = if (selected) amber else Color.argb(150, 90, 90, 90)
            canvas.drawCircle(hx, hy, headR, paint)
            canvas.drawPath(bodyPath, paint)
            paint.style = Paint.Style.FILL
            // 眼睛
            paint.color = if (selected) amber else Color.argb(230, 224, 82, 82)
            canvas.drawCircle(hx - headR * 0.36f, hy - headR * 0.06f, headR * 0.17f, paint)
            canvas.drawCircle(hx + headR * 0.36f, hy - headR * 0.06f, headR * 0.17f, paint)
            // 名字与血条
            text.textSize = sp(10f)
            text.color = txt
            val displayName = L10n.text(host.language(), m.name)
            canvas.drawText(displayName, r.centerX() - text.measureText(displayName) / 2f, r.bottom + sp(14f), text)
            val barW = r.width() * 0.9f
            val barY = r.bottom + sp(20f)
            paint.color = Color.argb(200, 40, 40, 40)
            canvas.drawRect(r.centerX() - barW / 2f, barY, r.centerX() + barW / 2f, barY + sp(4f), paint)
            paint.color = red
            val frac = m.hp.toFloat() / m.maxHp.toFloat()
            canvas.drawRect(r.centerX() - barW / 2f, barY, r.centerX() - barW / 2f + barW * frac, barY + sp(4f), paint)
            text.textSize = sp(8f)
            text.color = Color.parseColor("#AAAAAA")
            val stat = "${m.hp}/${m.maxHp} · ${t("攻", "ATK")}${m.atk} · ${engine.monsterIntent(m).label}"
            canvas.drawText(stat, r.centerX() - text.measureText(stat) / 2f, barY + sp(15f), text)
        }
    }

    /** 战斗可读性：预计承伤、护盾、异常因子、手柄提示 */
    private fun drawCombatHud(canvas: Canvas, w: Float, h: Float) {
        val incoming = engine.previewIncoming()
        val bw = min(w - sp(32f), sp(560f))
        val r = RectF(w / 2f - bw / 2f, h - sp(240f), w / 2f + bw / 2f, h - sp(214f))
        paint.color = Color.argb(170, 8, 8, 8)
        canvas.drawRoundRect(r, sp(7f), sp(7f), paint)
        text.textSize = sp(9f)
        text.color = if (incoming >= engine.hp) Color.parseColor("#F06A6A") else Color.parseColor("#C8C8C8")
        val t = if (host.language() == "en") "Incoming $incoming · Shield ${engine.shield} · Dodge ${engine.dodge} · L1/R1 target · Y end"
            else "预计承伤 $incoming · 盾 ${engine.shield} · 闪避 ${engine.dodge} · L1/R1 切目标 · Y 结束回合"
        var d = t
        while (text.measureText(d) > r.width() - sp(12f) && d.length > 8) d = d.substring(0, d.length - 2)
        canvas.drawText(d, r.left + sp(8f), r.centerY() + sp(3f), text)
        if (engine.anomaly.isNotEmpty()) {
            text.textSize = sp(8f)
            text.color = Color.parseColor("#E09A4A")
            canvas.drawText(engine.anomaly, r.right - text.measureText(engine.anomaly) - sp(6f), r.top - sp(4f), text)
        }
    }

    /** 主角：走路时双腿摆动，受伤时抖动 */
    private fun drawPlayerFigure(canvas: Canvas, w: Float, h: Float) {
        val cx = sp(34f) + if (System.currentTimeMillis() < lastHurtUntil) (Math.random().toFloat() * sp(4f) - sp(2f)) else 0f
        val cy = h - sp(236f)
        val leg = if (host.animationEnabled()) kotlin.math.sin(pulse * 1.7f) * sp(4f) else 0f
        paint.strokeWidth = sp(3f)
        paint.color = Color.argb(220, 30, 30, 32)
        canvas.drawLine(cx - sp(4f), cy + sp(12f), cx - sp(5f) + leg, cy + sp(22f), paint)
        canvas.drawLine(cx + sp(4f), cy + sp(12f), cx + sp(5f) - leg, cy + sp(22f), paint)
        paint.color = Color.argb(230, 26, 26, 28)
        canvas.drawRoundRect(RectF(cx - sp(7f), cy - sp(4f), cx + sp(7f), cy + sp(14f)), sp(5f), sp(5f), paint)
        paint.color = Color.parseColor("#C8C0A8")
        canvas.drawCircle(cx, cy - sp(10f), sp(6f), paint)
        paint.color = red
        canvas.drawCircle(cx - sp(2f), cy - sp(11f), sp(1.2f), paint)
        canvas.drawCircle(cx + sp(2f), cy - sp(11f), sp(1.2f), paint)
        text.textSize = sp(7f); text.color = Color.parseColor("#909090")
        canvas.drawText("你", cx - sp(4f), cy + sp(32f), text)
    }

    /** 恐怖氛围：底部/两侧压暗 + 呼吸闪烁，不画黑边 */
    private fun drawHorror(canvas: Canvas, w: Float, h: Float) {
        paint.shader = android.graphics.LinearGradient(0f, h * 0.55f, 0f, h, intArrayOf(Color.TRANSPARENT, Color.argb(95, 0, 0, 0)), null, android.graphics.Shader.TileMode.CLAMP)
        canvas.drawRect(0f, h * 0.55f, w, h, paint)
        paint.shader = null
        val flick = (0.5f + 0.5f * kotlin.math.sin(pulse * 1.3f))
        if (flick > 0.85f) {
            paint.color = Color.argb(10, 255, 255, 255)
            canvas.drawRect(0f, 0f, w, h, paint)
        }
        if (host.animationEnabled()) {
            for (m in engine.monsters) {
                val old = lastMonsterHp[m.name]
                if (old != null && m.hp < old) { roar(); break }
            }
        }
        lastMonsterHp.clear()
        for (m in engine.monsters) lastMonsterHp[m.name] = m.hp
        if (engine.hp < lastHp) lastHurtUntil = System.currentTimeMillis() + 350
        lastHp = engine.hp
    }

    private fun roar() {
        try { tone?.startTone(android.media.ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 320) } catch (e: Exception) {}
    }

    private var lastHurtUntil = 0L

    /** 手柄映射：A 出牌/确认、B 返回、X 预览、Y 结束回合、L1/R1 切目标 */
    fun handleGamepad(keyCode: Int): Boolean {
        return when (keyCode) {
            android.view.KeyEvent.KEYCODE_BUTTON_A -> {
                if (previewCard in engine.hand.indices) {
                    val idx = previewCard; previewCard = -1
                    if (engine.playCard(idx)) host.boardAfterAction() else invalidate()
                } else if (engine.hand.isNotEmpty()) previewCard = 0
                invalidate(); true
            }
            android.view.KeyEvent.KEYCODE_BUTTON_X -> {
                if (engine.hand.isNotEmpty()) { previewCard = (previewCard + 1) % engine.hand.size; invalidate() }
                true
            }
            android.view.KeyEvent.KEYCODE_BUTTON_Y -> { host.boardEndTurn(); true }
            android.view.KeyEvent.KEYCODE_BUTTON_B -> {
                if (tutorialOpen || optionsOpen) { tutorialOpen = false; optionsOpen = false; invalidate() }
                else { menuOpen = true; invalidate() }
                true
            }
            android.view.KeyEvent.KEYCODE_BUTTON_L1 -> {
                if (engine.monsters.isNotEmpty()) engine.target = (engine.target - 1 + engine.monsters.size) % engine.monsters.size
                invalidate(); true
            }
            android.view.KeyEvent.KEYCODE_BUTTON_R1 -> {
                if (engine.monsters.isNotEmpty()) engine.target = (engine.target + 1) % engine.monsters.size
                invalidate(); true
            }
            android.view.KeyEvent.KEYCODE_BUTTON_L2 -> {
                if (engine.hand.isNotEmpty()) { previewCard = (previewCard - 1 + engine.hand.size) % engine.hand.size; invalidate() }
                true
            }
            android.view.KeyEvent.KEYCODE_BUTTON_R2 -> {
                if (engine.hand.isNotEmpty()) { previewCard = (previewCard + 1) % engine.hand.size; invalidate() }
                true
            }
            else -> false
        }
    }

    private fun drawEventBar(canvas: Canvas, w: Float, h: Float) {
        val bw = min(w - sp(40f), sp(560f))
        val r = RectF(w / 2f - bw / 2f, h - sp(212f), w / 2f + bw / 2f, h - sp(184f))
        paint.color = Color.argb(190, 16, 16, 16)
        canvas.drawRoundRect(r, sp(8f), sp(8f), paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = sp(1.2f)
        paint.color = Color.argb(170, 232, 197, 71)
        canvas.drawRoundRect(r, sp(8f), sp(8f), paint)
        paint.style = Paint.Style.FILL
        text.textSize = sp(10f)
        val ev = engine.activeEvent
        val msg = if (ev != null) {
            val tag = if (ev.tag == "good") "【好事】" else if (ev.tag == "bad") "【危险】" else "【异象】"
            tag + ev.title + " —— 点击查看"
        } else if (engine.message.isNotEmpty()) engine.message else hint
        text.color = when (ev?.tag) {
            "good" -> Color.parseColor("#9CE09C")
            "bad" -> Color.parseColor("#E08A8A")
            else -> Color.parseColor("#E6E6E6")
        }
        // 左侧固定「事件」标签，右侧才是正文，视觉上与怪物区彻底分开
        val badge = RectF(r.left + sp(5f), r.top + sp(4f), r.left + sp(40f), r.bottom - sp(4f))
        paint.color = Color.argb(60, 232, 197, 71)
        canvas.drawRoundRect(badge, sp(5f), sp(5f), paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = sp(0.9f)
        paint.color = Color.argb(140, 232, 197, 71)
        canvas.drawRoundRect(badge, sp(5f), sp(5f), paint)
        paint.style = Paint.Style.FILL
        text.textSize = sp(9f)
        text.color = amber
        canvas.drawText("事件", badge.centerX() - text.measureText("事件") / 2f, badge.centerY() + sp(3f), text)

        var t = msg
        val textLeft = badge.right + sp(8f)
        while (text.measureText(t) > r.right - textLeft - sp(8f) && t.length > 4) t = t.substring(0, t.length - 2)
        canvas.drawText(t, textLeft, r.centerY() + sp(4f), text)
    }

    private fun cardRect(i: Int, n: Int, w: Float, h: Float): RectF {
        val cw = sp(62f)
        val ch = sp(96f)
        val mid = (n - 1) / 2f
        val t = if (n <= 1) 0f else (i - mid) / mid
        val spacing = sp(46f)
        val cx = w / 2f + t * (n - 1) * spacing / 2f
        val top = h - sp(150f)
        return RectF(cx - cw / 2f, top, cx + cw / 2f, top + ch)
    }

    private fun drawHand(canvas: Canvas, w: Float, h: Float) {
        val n = engine.hand.size
        if (n == 0) {
            text.textSize = sp(11f)
            text.color = dim
            val t = if (host.language() == "en") "Empty hand · End turn to refill" else "手牌为空 · 结束回合会补满"
            canvas.drawText(t, w / 2f - text.measureText(t) / 2f, h - sp(120f), text)
            return
        }
        for (i in n - 1 downTo 0) {
            if (i == previewCard && n > 1) continue
            val c = engine.hand[i]
            val r = cardRect(i, n, w, h)
            paint.color = Color.argb(235, 20, 20, 22)
            canvas.drawRoundRect(r, sp(8f), sp(8f), paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = sp(1.6f)
            paint.color = c.category.color
            canvas.drawRoundRect(r, sp(8f), sp(8f), paint)
            paint.style = Paint.Style.FILL
            // 顶部类别色条
            paint.color = Color.argb(120, Color.red(c.category.color), Color.green(c.category.color), Color.blue(c.category.color))
            canvas.drawRect(r.left + sp(4f), r.top + sp(4f), r.right - sp(4f), r.top + sp(10f), paint)
            // 名称
            bold.textSize = sp(10f)
            bold.color = txt
            var name = L10n.cardName(host.language(), c.name)
            while (bold.measureText(name) > r.width() - sp(8f) && name.length > 2) name = name.substring(0, name.length - 1)
            canvas.drawText(name, r.left + sp(6f), r.top + sp(28f), bold)
            // 数值
            bold.textSize = sp(15f)
            bold.color = amber
            canvas.drawText(c.v1.toString(), r.left + sp(6f), r.top + sp(52f), bold)
            text.textSize = sp(8f)
            text.color = dim
            canvas.drawText(c.v2.toString(), r.left + sp(6f), r.top + sp(64f), text)
            // 幸运
            if (c.luck > 0) {
                text.textSize = sp(8f)
                text.color = Color.parseColor("#F3D35E")
                canvas.drawText("幸${c.luck}", r.right - sp(22f), r.top + sp(28f), text)
            }
            // 描述
            text.textSize = sp(7.5f)
            text.color = Color.parseColor("#9A9A9A")
            val d = L10n.cardDesc(host.language(), c)
            var d1 = d
            while (text.measureText(d1) > r.width() - sp(10f) && d1.length > 3) d1 = d1.substring(0, d1.length - 1)
            canvas.drawText(d1, r.left + sp(6f), r.bottom - sp(24f), text)
            // 价格
            bold.textSize = sp(9f)
            bold.color = amber
            canvas.drawText("AP " + c.cost, r.left + sp(6f), r.bottom - sp(8f), bold)
        }
        if (previewCard in engine.hand.indices) {
            val c = engine.hand[previewCard]
            val cw = sp(88f)
            val chh = sp(132f)
            val left = w / 2f - cw / 2f
            val top = h - sp(238f)
            val target = engine.monsters.getOrNull(engine.target)
            if (target != null) {
                val info = "${t("预计承伤", "Incoming")} ${engine.previewIncoming()} · " +
                    "${L10n.text(host.language(), target.name)} ${target.hp}/${target.maxHp} · " +
                    engine.monsterIntent(target).label
                val ir = RectF(left, top - sp(24f), left + cw, top - sp(4f))
                paint.color = Color.argb(235, 12, 12, 12)
                canvas.drawRoundRect(ir, sp(6f), sp(6f), paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = sp(1f)
                paint.color = amber
                canvas.drawRoundRect(ir, sp(6f), sp(6f), paint)
                paint.style = Paint.Style.FILL
                text.textSize = sp(7.5f)
                text.color = Color.parseColor("#F0D878")
                var shown = info
                while (text.measureText(shown) > ir.width() - sp(10f) && shown.length > 4) {
                    shown = shown.substring(0, shown.length - 2)
                }
                canvas.drawText(shown, ir.left + sp(5f), ir.centerY() + sp(2.5f), text)
            }
            val rr = RectF(left, top, left + cw, top + chh)
            paint.color = Color.argb(242, 22, 22, 24)
            canvas.drawRoundRect(rr, sp(9f), sp(9f), paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = sp(2f)
            paint.color = c.category.color
            canvas.drawRoundRect(rr, sp(9f), sp(9f), paint)
            paint.style = Paint.Style.FILL
            bold.textSize = sp(11f)
            bold.color = txt
            canvas.drawText(L10n.cardName(host.language(), c.name), rr.left + sp(7f), rr.top + sp(20f), bold)
            text.textSize = sp(8f)
            text.color = dim
            canvas.drawText(L10n.rarity(host.language(), c.rarity) + " · " + L10n.category(host.language(), c.category) + " · AP " + c.cost, rr.left + sp(7f), rr.top + sp(34f), text)
            text.textSize = sp(8f)
            text.color = Color.parseColor("#F3D35E")
            canvas.drawText("${t("数值", "Value")} ${c.v1}/${c.v2} · ${t("幸运", "Luck")} ${c.luck} · ${L10n.skill(host.language(), c.skill)}", rr.left + sp(7f), rr.top + sp(47f), text)
            // 描述换行
            text.textSize = sp(8f)
            text.color = Color.parseColor("#B8B8B8")
            var line = ""
            var y = rr.top + sp(62f)
            for (chr in L10n.cardDesc(host.language(), c)) {
                if (text.measureText(line + chr) > rr.width() - sp(14f)) {
                    canvas.drawText(line, rr.left + sp(7f), y, text); y += sp(11f); line = chr.toString()
                } else line += chr
            }
            if (line.isNotEmpty()) canvas.drawText(line, rr.left + sp(7f), y, text)
            text.textSize = sp(7.5f)
            text.color = amber
            canvas.drawText(t("再点一次出牌", "Tap again to play"), rr.left + sp(7f), rr.bottom - sp(6f), text)
        }
        if (attackAnim) drawAttackNumbers(canvas, w, h)
    }

    private fun drawCardPlayAnim(canvas: Canvas, w: Float, h: Float) {
        val c = engine.lastCard ?: return
        val p = ((System.currentTimeMillis() - cardPlayStart) / 360f).coerceIn(0f, 1f)
        val cw = sp(62f)
        val ch = sp(96f)
        val cx = w / 2f + kotlin.math.sin(p * Math.PI).toFloat() * sp(18f)
        val bottom = h - sp(150f) - p * sp(150f)
        val rr = RectF(cx - cw / 2f, bottom - ch, cx + cw / 2f, bottom)
        paint.color = Color.argb(((1f - p) * 235).toInt(), 20, 20, 22)
        canvas.drawRoundRect(rr, sp(8f), sp(8f), paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = sp(2f)
        paint.color = Color.argb(((1f - p) * 255).toInt(), Color.red(c.category.color), Color.green(c.category.color), Color.blue(c.category.color))
        canvas.drawRoundRect(rr, sp(8f), sp(8f), paint)
        paint.style = Paint.Style.FILL
        bold.textSize = sp(10f)
        bold.color = Color.argb(((1f - p) * 255).toInt(), 237, 237, 237)
        val name = L10n.cardName(host.language(), c.name)
        canvas.drawText(name, rr.left + sp(6f), rr.top + sp(24f), bold)
    }

    fun playCardAnim(onDone: () -> Unit) {
        if (!host.animationEnabled()) { onDone(); return }
        cardPlayActive = true
        cardPlayStart = System.currentTimeMillis()
        invalidate()
        val step = object : Runnable {
            override fun run() {
                invalidate()
                if (System.currentTimeMillis() - cardPlayStart > 360) {
                    cardPlayActive = false
                    onDone()
                } else postDelayed(this, 24)
            }
        }
        post(step)
    }

    private fun drawAttackNumbers(canvas: Canvas, w: Float, h: Float) {
        val elapsed = (System.currentTimeMillis() - attackStart) / 1100.0
        val n = min(engine.monsters.size, 3)
        for ((k, a) in engine.attacks.withIndex()) {
            if (a.index >= n) continue
            val phase = (elapsed * 2.2 - k * 0.22).coerceIn(0.0, 1.0)
            val r = monsterRect(a.index, n, w, h)
            val alpha = ((1.0 - phase * 0.6) * 255).toInt().coerceIn(0, 255)
            bold.textSize = sp(20f)
            bold.color = Color.argb(alpha, 224, 82, 82)
            val t = "-" + a.damage
            canvas.drawText(t, r.centerX() - bold.measureText(t) / 2f, r.top - sp(6f) - (Math.sin(phase * Math.PI) * 20).toFloat(), bold)
        }
    }

    /** 播放怪物齐射动画，结束后结算并回调 */
    fun playAttackAnim(onDone: () -> Unit) {
        attackAnim = true
        attackStart = System.currentTimeMillis()
        val step = object : Runnable {
            override fun run() {
                invalidate()
                if (System.currentTimeMillis() - attackStart > 1100) {
                    attackAnim = false
                    onDone()
                } else postDelayed(this, 40)
            }
        }
        post(step)
    }

    private val bagRect: RectF get() = RectF(sp(12f), height - sp(78f), sp(60f), height - sp(30f))
    private val endRect: RectF get() = RectF(width - sp(112f), height - sp(74f), width - sp(12f), height - sp(30f))
    private val extractRect: RectF get() = RectF(width - sp(112f), height - sp(118f), width - sp(12f), height - sp(80f))

    private fun drawBottomBar(canvas: Canvas, w: Float, h: Float) {
        // 背包图标（数量角标）
        val r = bagRect
        paint.color = Color.argb(190, 18, 18, 18)
        canvas.drawRoundRect(r, sp(10f), sp(10f), paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = sp(1.2f)
        paint.color = Color.argb(180, 232, 197, 71)
        canvas.drawRoundRect(r, sp(10f), sp(10f), paint)
        paint.style = Paint.Style.FILL
        val cx = r.centerX()
        paint.color = amber
        val bodyTop = r.top + sp(13f)
        canvas.drawRoundRect(RectF(cx - sp(13f), bodyTop, cx + sp(13f), r.bottom - sp(7f)), sp(6f), sp(6f), paint)
        // 提手
        canvas.drawArc(RectF(cx - sp(7f), bodyTop - sp(8f), cx + sp(7f), bodyTop + sp(6f)), 180f, 180f, false, paint)
        // 包盖与前袋
        paint.color = Color.argb(255, 25, 25, 27)
        canvas.drawRoundRect(RectF(cx - sp(13f), bodyTop + sp(2f), cx + sp(13f), bodyTop + sp(7f)), sp(2.5f), sp(2.5f), paint)
        canvas.drawRoundRect(RectF(cx - sp(9f), r.bottom - sp(16f), cx + sp(9f), r.bottom - sp(8f)), sp(3f), sp(3f), paint)
        // 肩带
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = sp(1.4f)
        paint.color = amber
        canvas.drawArc(RectF(cx - sp(18f), bodyTop + sp(3f), cx - sp(8f), bodyTop + sp(21f)), 90f, 120f, false, paint)
        canvas.drawArc(RectF(cx + sp(8f), bodyTop + sp(3f), cx + sp(18f), bodyTop + sp(21f)), -30f, 120f, false, paint)
        paint.style = Paint.Style.FILL
        if (engine.inventory.size > 0) {
            paint.color = red
            canvas.drawCircle(r.right - sp(3f), r.top + sp(3f), sp(8f), paint)
            text.textSize = sp(8f)
            text.color = Color.WHITE
            val n = if (engine.inventory.size > 9) "9+" else engine.inventory.size.toString()
            canvas.drawText(n, r.right - sp(3f) - text.measureText(n) / 2f, r.top + sp(6f), text)
        }

        if (engine.canExtract()) {
            val xr = extractRect
            paint.color = Color.parseColor("#4E8A75")
            canvas.drawRoundRect(xr, sp(10f), sp(10f), paint)
            bold.textSize = sp(12f)
            bold.color = Color.WHITE
            val xlabel = t("撤离本层", "Extract")
            canvas.drawText(xlabel, xr.centerX() - bold.measureText(xlabel) / 2f, xr.centerY() + sp(4f), bold)
        }
        // 结束回合
        val er = endRect
        paint.color = amber
        canvas.drawRoundRect(er, sp(10f), sp(10f), paint)
        paint.color = Color.argb(80, 0, 0, 0)
        paint.style = Paint.Style.STROKE
        canvas.drawRoundRect(er, sp(10f), sp(10f), paint)
        paint.style = Paint.Style.FILL
        bold.textSize = sp(12f)
        bold.color = Color.parseColor("#141414")
        val label = t("结束回合", "End Turn")
        canvas.drawText(label, er.centerX() - bold.measureText(label) / 2f, er.centerY() + sp(4f), bold)

        // 装备/道具提示
        text.textSize = sp(9f)
        text.color = Color.argb(150, 170, 170, 170)
        val tip = "${t("装备", "Gear")} ${engine.equipment.size}/${MAX_EQUIP} · ${t("道具", "Items")} ${engine.inventory.size}"
        canvas.drawText(tip, r.right + sp(8f), r.top + sp(14f), text)
        if (hint.isNotEmpty()) {
            text.color = Color.argb(200, 232, 197, 71)
            canvas.drawText(hint, r.right + sp(8f), r.top + sp(28f), text)
        }
    }

    // ---------- 覆盖层 ----------

    private fun panelRect(): RectF {
        val pw = min(width - sp(24f), sp(360f))
        val menuExtra = if (host.isAdmin()) sp(48f) else 0f
        val ph = min(height - sp(40f), sp(420f) + menuExtra)
        return RectF(width / 2f - pw / 2f, height / 2f - ph / 2f, width / 2f + pw / 2f, height / 2f + ph / 2f)
    }

    private fun optTrack(i: Int): RectF {
        val r = panelRect()
        val top = r.top + sp(60f) + i * sp(50f)
        return RectF(r.left + sp(26f), top + sp(12f), r.right - sp(26f), top + sp(23f))
    }

    private fun drawOptions(canvas: Canvas, w: Float, h: Float) {
        paint.color = Color.argb(200, 0, 0, 0)
        canvas.drawRect(0f, 0f, w, h, paint)
        val r = panelRect()
        paint.color = Color.argb(246, 18, 18, 18)
        canvas.drawRoundRect(r, sp(10f), sp(10f), paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = sp(1.3f)
        paint.color = Color.argb(180, 232, 197, 71)
        canvas.drawRoundRect(r, sp(10f), sp(10f), paint)
        paint.style = Paint.Style.FILL

        bold.textSize = sp(16f)
        bold.color = amber
        canvas.drawText(t("选项", "Options"), r.left + sp(20f), r.top + sp(32f), bold)

        val labels = listOf(t("音乐音量", "Music"), t("音效音量", "SFX"), t("界面亮度", "Brightness"))
        val values = listOf(host.musicVolume(), host.soundVolume(), host.brightnessValue())
        for (i in 0 until 3) {
            val tr = optTrack(i)
            text.textSize = sp(10f)
            text.color = txt
            canvas.drawText(labels[i], tr.left, tr.top - sp(7f), text)
            bold.textSize = sp(10f)
            bold.color = amber
            canvas.drawText(values[i].toString(), tr.right - bold.measureText(values[i].toString()), tr.top - sp(7f), bold)
            paint.color = Color.argb(255, 46, 46, 46)
            canvas.drawRoundRect(tr, sp(5f), sp(5f), paint)
            paint.color = amber
            canvas.drawRoundRect(RectF(tr.left, tr.top, tr.left + tr.width() * values[i] / 100f, tr.bottom), sp(5f), sp(5f), paint)
            paint.color = Color.rgb(255, 236, 160)
            canvas.drawCircle(tr.left + tr.width() * values[i] / 100f, tr.centerY(), sp(6f), paint)
        }

        val back = RectF(r.right - sp(104f), r.bottom - sp(44f), r.right - sp(16f), r.bottom - sp(14f))
        paint.color = Color.argb(220, 26, 26, 26)
        canvas.drawRoundRect(back, sp(6f), sp(6f), paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = sp(1.2f)
        paint.color = Color.argb(170, 232, 197, 71)
        canvas.drawRoundRect(back, sp(6f), sp(6f), paint)
        paint.style = Paint.Style.FILL
        bold.textSize = sp(11f)
        bold.color = txt
        val backLabel = t("返回对局", "Back to Game")
        canvas.drawText(backLabel, back.centerX() - bold.measureText(backLabel) / 2f, back.centerY() + sp(4f), bold)
    }

    private fun tutorialRect(): RectF {
        val pw = min(width - sp(20f), sp(430f))
        val ph = min(height - sp(30f), sp(560f))
        return RectF((width - pw) / 2f, (height - ph) / 2f, (width + pw) / 2f, (height + ph) / 2f)
    }

    private fun tutTabRect(r: RectF, i: Int): RectF {
        val n = Tutorial.pages.size.coerceAtLeast(1)
        val tw = (r.width() - sp(24f) - (n - 1) * sp(4f)) / n
        val left = r.left + sp(12f) + i * (tw + sp(4f))
        return RectF(left, r.top + sp(48f), left + tw, r.top + sp(76f))
    }

    private fun drawTutorial(canvas: Canvas, w: Float, h: Float) {
        paint.color = Color.argb(200, 0, 0, 0)
        canvas.drawRect(0f, 0f, w, h, paint)
        val r = tutorialRect()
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
        for (i in Tutorial.pages.indices) {
            val tr = tutTabRect(r, i)
            paint.color = if (i == tutTab) Color.argb(90, 232, 197, 71) else Color.argb(230, 26, 26, 26)
            canvas.drawRoundRect(tr, sp(6f), sp(6f), paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = sp(1f)
            paint.color = Color.argb(150, 232, 197, 71)
            canvas.drawRoundRect(tr, sp(6f), sp(6f), paint)
            paint.style = Paint.Style.FILL
            bold.textSize = sp(10.5f)
            bold.color = txt
            bold.textSize = sp(8f)
            val pageTab = L10n.page(host.language(), i).tab
            canvas.drawText(pageTab, tr.centerX() - bold.measureText(pageTab) / 2f, tr.centerY() + sp(4f), bold)
        }
        val page = L10n.page(host.language(), tutTab)
        text.textSize = sp(10f)
        text.color = Color.parseColor("#D8D8D8")
        var y = r.top + sp(96f)
        val lineH = sp(15f)
        val bodyBottom = r.bottom - sp(50f)
        var skipped = 0
        for (para in page.lines) {
            var line = ""
            val chunks = ArrayList<String>()
            for (c in para) {
                if (text.measureText(line + c) > r.width() - sp(30f)) { chunks.add(line); line = c.toString() } else line += c
            }
            if (line.isNotEmpty()) chunks.add(line)
            for (c in chunks) {
                if (skipped < tutScroll) { skipped++; continue }
                if (y > bodyBottom) break
                canvas.drawText(c, r.left + sp(16f), y, text)
                y += lineH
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

    private fun drawMenu(canvas: Canvas, w: Float, h: Float) {
        paint.color = Color.argb(190, 0, 0, 0)
        canvas.drawRect(0f, 0f, w, h, paint)
        val r = panelRect()
        paint.color = Color.argb(245, 18, 18, 18)
        canvas.drawRoundRect(r, sp(12f), sp(12f), paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = sp(1.4f)
        paint.color = Color.argb(180, 232, 197, 71)
        canvas.drawRoundRect(r, sp(12f), sp(12f), paint)
        paint.style = Paint.Style.FILL
        bold.textSize = sp(18f)
        bold.color = amber
        val menuTitle = t("菜单", "Menu")
        canvas.drawText(menuTitle, r.centerX() - bold.measureText(menuTitle) / 2f, r.top + sp(36f), bold)

        val items = arrayListOf(t("继续", "Resume"), t("重来一次", "Restart Run"), t("选项", "Options"), t("游玩教程", "Tutorial"))
        if (host.isAdmin()) items.add(t("管理员", "Admin"))
        items.add(t("退出至主界面", "Exit to Menu"))
        var y = r.top + sp(58f)
        for (i in items.indices) {
            val br = RectF(r.left + sp(24f), y, r.right - sp(24f), y + sp(40f))
            paint.color = Color.argb(220, 24, 24, 24)
            canvas.drawRoundRect(br, sp(8f), sp(8f), paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = sp(1.2f)
            paint.color = Color.argb(150, 232, 197, 71)
            canvas.drawRoundRect(br, sp(8f), sp(8f), paint)
            paint.style = Paint.Style.FILL
            bold.textSize = sp(12f)
            bold.color = txt
            canvas.drawText(items[i], br.centerX() - bold.measureText(items[i]) / 2f, br.centerY() + sp(4f), bold)
            y += sp(48f)
        }
        text.textSize = sp(9f)
        text.color = dim
        canvas.drawText("v$APP_VERSION", r.left + sp(12f), r.bottom - sp(8f), text)
    }

    private fun drawBag(canvas: Canvas, w: Float, h: Float) {
        paint.color = Color.argb(205, 0, 0, 0)
        canvas.drawRect(0f, 0f, w, h, paint)
        val r = panelRect()
        paint.color = Color.argb(245, 16, 16, 16)
        canvas.drawRoundRect(r, sp(12f), sp(12f), paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = sp(1.4f)
        paint.color = Color.argb(180, 232, 197, 71)
        canvas.drawRoundRect(r, sp(12f), sp(12f), paint)
        paint.style = Paint.Style.FILL
        bold.textSize = sp(16f)
        bold.color = amber
        canvas.drawText("背包", r.left + sp(18f), r.top + sp(30f), bold)
        text.textSize = sp(9f)
        text.color = dim
        canvas.drawText("装备 ${engine.equipment.size}/${MAX_EQUIP} · 道具 ${engine.inventory.size}", r.left + sp(62f), r.top + sp(30f), text)

        // 装备槽
        val tileW = (r.width() - sp(36f)) / 2f
        for (i in 0 until MAX_EQUIP) {
            val col = i % 2
            val row = i / 2
            val tr = RectF(r.left + sp(12f) + col * (tileW + sp(12f)), r.top + sp(44f) + row * sp(40f),
                r.left + sp(12f) + col * (tileW + sp(12f)) + tileW, r.top + sp(44f) + row * sp(40f) + sp(34f))
            paint.color = Color.argb(235, 28, 28, 28)
            canvas.drawRoundRect(tr, sp(6f), sp(6f), paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = sp(0.8f)
            paint.color = Color.argb(120, 90, 90, 90)
            canvas.drawRoundRect(tr, sp(6f), sp(6f), paint)
            paint.style = Paint.Style.FILL
            val e = engine.equipment.getOrNull(i)
            text.textSize = sp(9f)
            if (e == null) {
                text.color = Color.parseColor("#666666")
                canvas.drawText("空槽", tr.left + sp(6f), tr.centerY() + sp(3f), text)
            } else {
                text.color = when (e.slot) {
                    EquipSlot.WEAPON -> Color.parseColor("#E88A5A")
                    EquipSlot.ARMOR -> Color.parseColor("#5AA8E0")
                    else -> Color.parseColor("#8BC34A")
                }
                var n = e.name
                while (text.measureText(n) > tr.width() - sp(10f) && n.length > 2) n = n.substring(0, n.length - 1)
                canvas.drawText(n, tr.left + sp(6f), tr.top + sp(14f), text)
                text.color = Color.parseColor("#9A9A9A")
                text.textSize = sp(8f)
                canvas.drawText("攻+${e.atk} 甲+${e.armor}", tr.left + sp(6f), tr.top + sp(27f), text)
            }
        }

        // 道具列表（点击使用）
        text.textSize = sp(10f)
        text.color = Color.parseColor("#CCCCCC")
        canvas.drawText("道具（点击使用）", r.left + sp(12f), r.top + sp(140f), text)
        if (engine.inventory.isEmpty()) {
            text.color = Color.parseColor("#777777")
            canvas.drawText("背包里还没有东西", r.left + sp(12f), r.top + sp(158f), text)
        }
        val shown = min(engine.inventory.size, 6)
        for (i in 0 until shown) {
            val ir = itemRowRect(i, r)
            val it = engine.inventory[i]
            paint.color = Color.argb(230, 26, 26, 26)
            canvas.drawRoundRect(ir, sp(5f), sp(5f), paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = sp(0.8f)
            paint.color = Color.argb(160, Color.red(it.category.color), Color.green(it.category.color), Color.blue(it.category.color))
            canvas.drawRoundRect(ir, sp(5f), sp(5f), paint)
            paint.style = Paint.Style.FILL
            text.textSize = sp(9f)
            text.color = it.category.color
            canvas.drawText(it.name, ir.left + sp(6f), ir.top + sp(12f), text)
            text.textSize = sp(8f)
            text.color = Color.parseColor("#999999")
            var d = it.desc
            while (text.measureText(d) > ir.width() - sp(10f) && d.length > 3) d = d.substring(0, d.length - 1)
            canvas.drawText(d, ir.left + sp(6f), ir.top + sp(24f), text)
        }

        // 关闭按钮
        val cr = RectF(r.right - sp(80f), r.bottom - sp(38f), r.right - sp(14f), r.bottom - sp(10f))
        paint.color = Color.argb(220, 30, 30, 30)
        canvas.drawRoundRect(cr, sp(6f), sp(6f), paint)
        bold.textSize = sp(11f)
        bold.color = txt
        canvas.drawText("关闭", cr.centerX() - bold.measureText("关闭") / 2f, cr.centerY() + sp(4f), bold)
    }

    private fun itemRowRect(i: Int, panel: RectF): RectF {
        val top = panel.top + sp(146f) + i * sp(40f)
        return RectF(panel.left + sp(12f), top, panel.right - sp(12f), top + sp(34f))
    }

    // ---------- 触摸 ----------

    private fun inR(x: Float, y: Float, r: RectF): Boolean = x >= r.left && x <= r.right && y >= r.top && y <= r.bottom

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.action != MotionEvent.ACTION_DOWN) return true
        val x = e.x
        val y = e.y

        if (tutorialOpen) {
            val r = tutorialRect()
            if (e.action == MotionEvent.ACTION_DOWN) tutDragY = y
            if (e.action == MotionEvent.ACTION_MOVE) {
                val dy = y - tutDragY
                if (dy > sp(10f)) { tutScroll = (tutScroll - 1).coerceAtLeast(0); tutDragY = y; invalidate() }
                if (dy < -sp(10f)) { tutScroll += 1; tutDragY = y; invalidate() }
            }
            if (e.action == MotionEvent.ACTION_DOWN || e.action == MotionEvent.ACTION_UP) {
                for (i in Tutorial.pages.indices) if (inR(x, y, tutTabRect(r, i))) { tutTab = i; tutScroll = 0; invalidate(); return true }
                val close = RectF(r.right - sp(96f), r.bottom - sp(40f), r.right - sp(14f), r.bottom - sp(12f))
                if (e.action == MotionEvent.ACTION_DOWN && inR(x, y, close)) { tutorialOpen = false; invalidate() }
            }
            return true
        }
        if (optionsOpen) {
            val r = panelRect()
            if (e.action == MotionEvent.ACTION_DOWN || e.action == MotionEvent.ACTION_MOVE) {
                for (i in 0 until 3) {
                    val tr = optTrack(i)
                    if (y >= tr.top - sp(14f) && y <= tr.bottom + sp(16f) && x >= tr.left - sp(12f) && x <= tr.right + sp(12f)) {
                        if (e.action == MotionEvent.ACTION_DOWN) optDrag = i
                        if (optDrag == i) {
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
            if (e.action == MotionEvent.ACTION_UP) optDrag = -1
            if (e.action == MotionEvent.ACTION_DOWN) {
                val back = RectF(r.right - sp(104f), r.bottom - sp(44f), r.right - sp(16f), r.bottom - sp(14f))
                if (inR(x, y, back)) { optionsOpen = false; invalidate() }
            }
            return true
        }

        if (menuOpen) {
            val r = panelRect()
            val verRect = RectF(r.left + sp(6f), r.bottom - sp(22f), r.left + sp(90f), r.bottom)
            if (inR(x, y, verRect)) {
                verTaps++
                if (verTaps >= 6) {
                    verTaps = 0
                    menuOpen = false
                    host.boardAdminPassword()
                    invalidate()
                }
                return true
            }
            val keys = arrayListOf("resume", "restart", "opts", "tutor")
            if (host.isAdmin()) keys.add("admin")
            keys.add("exit")
            var top = r.top + sp(58f)
            for (k in keys) {
                val br = RectF(r.left + sp(24f), top, r.right - sp(24f), top + sp(40f))
                if (inR(x, y, br)) {
                    menuOpen = false
                    when (k) {
                        "resume" -> invalidate()
                        "restart" -> host.boardRestart()
                        "opts" -> { optionsOpen = true; menuOpen = false; invalidate() }
                        "tutor" -> { tutorialOpen = true; menuOpen = false; tutTab = 0; tutScroll = 0; invalidate() }
                        "admin" -> host.boardAdminPanel()
                        "exit" -> host.boardExitToMenu()
                    }
                    return true
                }
                top += sp(48f)
            }
            return true
        }

        if (bagOpen) {
            val r = panelRect()
            val closeRect = RectF(r.right - sp(80f), r.bottom - sp(38f), r.right - sp(14f), r.bottom - sp(10f))
            if (inR(x, y, closeRect)) {
                bagOpen = false
                invalidate()
                return true
            }
            val shown = min(engine.inventory.size, 6)
            for (i in 0 until shown) {
                val ir = itemRowRect(i, r)
                if (inR(x, y, ir)) {
                    host.boardUseItem(i)
                    hint = "已使用道具"
                    return true
                }
            }
            return true
        }

        val menuRect = RectF(sp(12f), sp(12f), sp(78f), sp(38f))
        if (inR(x, y, menuRect)) {
            openMenu()
            return true
        }
        if (host.isAdmin()) {
            val cx = width - sp(34f)
            val cy = sp(70f)
            val rr = sp(18f)
            if ((x - cx) * (x - cx) + (y - cy) * (y - cy) <= rr * rr) {
                host.boardAdminPassword()
                return true
            }
        }
        if (inR(x, y, bagRect)) {
            bagOpen = true
            hint = ""
            invalidate()
            return true
        }
        if (engine.canExtract() && inR(x, y, extractRect)) {
            host.boardExtract()
            return true
        }
        if (inR(x, y, endRect)) {
            host.boardEndTurn()
            return true
        }

        val n = min(engine.monsters.size, 3)
        for (i in 0 until n) {
            if (inR(x, y, monsterRect(i, n, width.toFloat(), height.toFloat()))) {
                engine.target = i
                invalidate()
                return true
            }
        }
        val bw = min(width - sp(40f), sp(560f))
        val evRect = RectF(width / 2f - bw / 2f, height - sp(212f), width / 2f + bw / 2f, height - sp(186f))
        if (inR(x, y, evRect)) {
            host.boardAfterAction()
            return true
        }
        // 预览牌被画在屏幕中央：触摸必须命中这张放大牌，而不是它原来的位置
        if (previewCard in engine.hand.indices) {
            val cw = sp(88f); val chh = sp(132f)
            val pr = RectF(width / 2f - cw / 2f, height - sp(238f), width / 2f + cw / 2f, height - sp(238f) + chh)
            if (inR(x, y, pr)) {
                val idx = previewCard
                previewCard = -1
                if (engine.playCard(idx)) host.boardAfterAction() else invalidate()
                return true
            }
        }
        val hn = engine.hand.size
        for (i in hn - 1 downTo 0) {
            if (inR(x, y, cardRect(i, hn, width.toFloat(), height.toFloat()))) {
                if (previewCard == i) {
                    previewCard = -1
                    try { tone?.startTone(android.media.ToneGenerator.TONE_PROP_BEEP, 60) } catch (e: Exception) {}
                if (engine.playCard(i)) host.boardAfterAction() else invalidate()
                } else {
                    previewCard = i
                    invalidate()
                }
                return true
            }
        }
        return true
    }
}
