package com.backrooms.cardjourney

import kotlin.math.max
import kotlin.math.min
import java.util.Random

data class MonsterAttack(val index: Int, val name: String, val damage: Int, val pierce: Boolean, val note: String = "")

data class PlayerChar(
    val id: Int, val name: String, val desc: String, val maxHpBonus: Int,
    val coinBonus: Int, val startItem: Boolean, val unlockAt: Int
)

data class EventOption(
    val label: String,
    val result: String,
    val hp: Int = 0, val coin: Int = 0, val prog: Int = 0,
    val sanity: Int = 0, val shield: Int = 0, val ap: Int = 0,
    val risk: String = ""
)

data class GameEvent(
    val title: String,
    val desc: String,
    val hpChange: Int,
    val coinChange: Int,
    val progChange: Int,
    val sanityChange: Int = 0,
    val shieldChange: Int = 0,
    val apChange: Int = 0,
    val tag: String = "weird",
    val options: List<EventOption> = emptyList()
)

const val MAX_EQUIP = 3
private const val MERCHANT_CHANCE = 0.45

class GameEngine {
    companion object {
        const val HAND_TARGET = 5
        const val HAND_MAX = 10
        const val DRAW_PER_TURN = 5
        const val MAX_MONSTERS = 8
        const val OFFER_SIZE = 3
        const val REROLL_BASE = 2
        const val REROLL_MAX_PER_TURN = 4
        const val NPC_CHANCE = 0.40
        const val SAVE_VERSION = 2
    }

    var rng = Random()
    var levelIndex = 0
    var hp = 100
    var maxHp = 100
    var sanity = 100
    var coins = 12
    var fragments = 0
    var turn = 0
    var ap = 3
    var shield = 0
    var target = 0
    var progress = 0
    var monsters = mutableListOf<Monster>()
    var hand = mutableListOf<Card>()
    var deck = mutableListOf<Card>()
    var drawPile = mutableListOf<Card>()
    var discardPile = mutableListOf<Card>()
    var exhaustPile = mutableListOf<Card>()
    var inventory = mutableListOf<Item>()
    var equipment = mutableListOf<Equipment>()

    var pendingMerchant = false
    var merchantStock = mutableListOf<Equipment>()
    var boughtThisTurn = false
    var infiniteMode = false
    var score = 0
    var completed = 0
    var cleared = false
    var gameOver = false
    var finishedAll = false
    var message = "欢迎来到后室。"
    var luck = 0
    var dodge = 0
    var silenced = false
    var overcharged = false
    var prologue = false
    var anomaly = ""
    var currentChar: PlayerChar? = null
    var activeEvent: GameEvent? = null
    var specialStageName = ""
    var isSpecial = false
    var attacks = mutableListOf<MonsterAttack>()
    var animating = false
    var threat = 0.0
    var overrideStage: Stage? = null
    var clearedByWipe = false
    var encountersRemaining = 0
    var extractionUsed = false
    var lastIncoming = 0
    var merchantVisitActive = false
    var lastCard: Card? = null

    private var pendingCorrosive = false
    private var pendingFear = false
    private var pendingSilence = false
    private var pendingSpawner = false

    var offerCards = mutableListOf<Card>()
    var offerRerolls = 0
    var offersTurn = -1
    var pendingNpc: Npc? = null
    var pendingStageIndex = 0
    var npcStock = mutableListOf<NpcStock>()
    var npcTalked = false
    var npcMeetings = 0
    private val npcMemory = mutableMapOf<String, Int>()

    val characters = listOf(
        PlayerChar(0, "流浪者", "默认解锁", 0, 0, false, -1),
        PlayerChar(1, "幸存者", "第3关解锁", 20, 0, false, 3),
        PlayerChar(2, "富商", "第6关解锁", 0, 20, false, 6),
        PlayerChar(3, "探险家", "第9关解锁", 0, 0, true, 9),
        PlayerChar(4, "战士", "第12关解锁", 30, 0, false, 12),
        PlayerChar(5, "黑客", "第15关解锁", 0, 30, false, 15),
        PlayerChar(6, "医生", "第18关解锁", 20, 0, false, 18),
        PlayerChar(7, "小偷", "第21关解锁", 0, 40, false, 21),
        PlayerChar(8, "狂战士", "第24关解锁", 30, 0, false, 24),
        PlayerChar(9, "学者", "第27关解锁", 0, 0, true, 27),
        PlayerChar(10, "行者", "第30关解锁", 40, 0, false, 30),
        PlayerChar(11, "无限行者", "无限模式解锁", 30, 20, true, -2)
    )

    private val evtPlaces = listOf(
        "潮湿的角落", "废弃的箱子", "昏暗的走廊", "破裂的镜子", "生锈的管道",
        "停摆的电梯", "长满霉斑的储物间", "被水淹的半层", "挂满旧照片的过道", "没有出口的楼梯间",
        "嗡嗡作响的配电房", "铺满地毯的放映厅", "没有窗户的儿童房", "挂满风铃的天花板",
        "积水的电梯井", "贴满符纸的隔间", "永远在播放广告的电视墙", "散落玩具的走廊"
    )
    private val evtActions = listOf(
        "你发现了一个背包", "你听到了诡异的低语", "一阵阴风吹过", "你踢到了一个硬物", "一扇门突然打开",
        "墙上的钟倒着走", "地上的水洼映出另一个你", "远处传来拖拽声", "有人在你背后轻声数数", "灯忽然全灭了",
        "一张纸条从门缝塞进来", "空气突然变得很甜", "墙里有人敲了三下", "你听见自己的名字被叫到",
        "天花板上滴下温热的液体", "所有的门同时关上", "广播开始倒放", "镜子里多了一个人"
    )

    val allEvents = mutableListOf<GameEvent>()

    init {
        val places = evtPlaces
        val actions = evtActions
        for (p in places) {
            for (a in actions) {
                val options = listOf(
                    EventOption("谨慎调查", "你获得了补给，也记下了一条安全路线。", hp = 8, coin = 6, prog = 12, sanity = 2, shield = 3),
                    EventOption("直接拿走", "东西归你，但响声惊动了附近的东西。", hp = -5, coin = 18, prog = 18, sanity = -3),
                    EventOption("悄悄离开", "你没有得到太多，但避开了风险。", prog = 6, sanity = 4)
                )
                allEvents.add(GameEvent("事件 · $p", "$a。这里似乎不止一种选择。", 0, 0, 0, tag = "weird", options = options))
            }
        }
    }

    val stage: Stage
        get() = if (prologue) StageLibrary.prologue
        else overrideStage ?: if (infiniteMode) StageLibrary.infinite(score) else StageLibrary.stages[levelIndex.coerceIn(0, StageLibrary.stages.lastIndex)]

    fun newGame(char: PlayerChar, seed: Long = System.nanoTime()) {
        rng = Random(seed)
        equipment.clear(); inventory.clear(); hand.clear(); deck.clear(); drawPile.clear(); discardPile.clear(); exhaustPile.clear()
        pendingMerchant = false; merchantStock.clear(); offerCards.clear(); pendingNpc = null
        currentChar = char
        levelIndex = 0; score = 0; completed = 0; fragments = 0
        infiniteMode = false; finishedAll = false; gameOver = false; cleared = false
        npcMeetings = 0; npcMemory.clear(); luck = 0; anomaly = ""
        maxHp = 100 + char.maxHpBonus; hp = maxHp; sanity = 100; coins = 12 + char.coinBonus
        deck.addAll(CardLibrary.startingDeck())
        drawPile.addAll(deck); deck.clear(); drawPile.shuffle(rng)
        if (char.startItem) inventory.add(ItemLibrary.random(1)[0])
        prologue = true
        startStage(-1, keepHand = true)
    }

    fun startStage(idx: Int, keepHand: Boolean = false) {
        levelIndex = idx
        if (idx >= 0) prologue = false
        val s = stage
        finishedAll = false
        turn = 0; ap = 3 + s.bonusAp; shield = 0; target = 0; progress = 0
        boughtThisTurn = false; cleared = false; gameOver = false; isSpecial = s.isSpecialStage
        activeEvent = null; pendingNpc = null; npcStock.clear(); npcTalked = false
        offerCards.clear(); offerRerolls = 0; offersTurn = -1; threat = 0.0
        attacks.clear(); animating = false; clearedByWipe = false
        pendingMerchant = false; merchantStock.clear(); merchantVisitActive = false
        monsters.clear(); encountersRemaining = s.encounterQuota; extractionUsed = false
        lastIncoming = 0; overcharged = false; silenced = false; dodge = 0
        if (prologue) { anomaly = ""; hp = maxHp; sanity = 100 }
        if (!keepHand) {
            discardPile.addAll(hand); hand.clear()
        }
        if (hand.isEmpty()) drawCards(HAND_TARGET)
        ensureOffers()
        if (!s.noSpawn && encountersRemaining > 0) spawnWave(s.monsterCount.coerceAtMost(encountersRemaining))
        message = "进入 " + s.name + if (s.mechanicHint.isNotEmpty()) " · " + s.mechanicHint else ""
    }

    // ---------- 牌组与抽弃 ----------
    private fun shuffleDiscardIntoDraw() {
        if (discardPile.isEmpty()) return
        drawPile.addAll(discardPile)
        discardPile.clear()
        drawPile.shuffle(rng)
    }

    fun drawCards(n: Int) {
        repeat(n) {
            if (hand.size >= HAND_MAX) return
            if (drawPile.isEmpty()) shuffleDiscardIntoDraw()
            if (drawPile.isEmpty()) return
            hand.add(drawPile.removeAt(drawPile.lastIndex))
        }
    }

    fun discardHand() {
        discardPile.addAll(hand)
        hand.clear()
    }

    private fun finishPlayedCard(c: Card) {
        if (c.exhaust) exhaustPile.add(c) else discardPile.add(c)
    }

    // ---------- 商店 ----------
    fun ensureOffers(): List<Card> {
        if (offerCards.isEmpty() && offersTurn != turn) {
            offerCards.clear(); offerCards.addAll(CardLibrary.offers(OFFER_SIZE)); offersTurn = turn
        }
        return offerCards
    }
    fun offerRerollCost(): Int = REROLL_BASE + offerRerolls * 2
    fun rerollOffers(): Int {
        if (offerRerolls >= REROLL_MAX_PER_TURN) return 2
        val cost = offerRerollCost()
        if (coins < cost) return 1
        coins -= cost; offerRerolls++; offerCards.clear(); offerCards.addAll(CardLibrary.offers(OFFER_SIZE))
        message = "花 $cost 金币刷新了报价"; return 0
    }
    fun buyOffer(index: Int): Int {
        val c = offerCards.getOrNull(index) ?: return 3
        if (deck.size >= 36) return 4
        if (coins < c.price) return 1
        coins -= c.price; discardPile.add(c); offerCards.removeAt(index); boughtThisTurn = true
        message = "买入 ${c.name}（${c.price} 金）"; return 0
    }

    // ---------- 难度与遭遇配额 ----------
    fun handPressure(): Double = ((hand.size - HAND_TARGET) / 4.0).coerceIn(-1.2, 1.5)
    fun threatScale(): Double = (1.0 + handPressure() * 0.12).coerceIn(0.78, 1.28)
    fun spawnChance(): Double = (0.30 + handPressure() * 0.18).coerceIn(0.05, 0.65)

    private fun makeMonster(template: MonsterTemplate): Monster {
        val s = stage
        val factor = if (template.boss) 1.0 else (0.72 + levelIndex.coerceAtLeast(0) * 0.018).coerceAtMost(1.35)
        val base = template.minHp + rng.nextInt((template.maxHp - template.minHp).coerceAtLeast(0) + 1)
        var hp = if (template.boss) base else (base * factor * threatScale()).toInt().coerceAtLeast(8)
        if (anomaly == "迷雾") hp = (hp * 1.20).toInt()
        var atk = if (template.boss) max(8, s.monsterAtk) else max(3, (s.monsterAtk * (0.82 + rng.nextDouble() * 0.30)).toInt())
        if (anomaly == "血月") atk += 2
        val intent = when (template.skill) {
            "召唤", "回血", "强化", "蓄力" -> IntentType.BUFF
            "破甲", "腐蚀", "恐惧", "静默", "削弱", "封锁", "减速" -> IntentType.DEBUFF
            "反伤", "模仿", "复制", "反转", "时停", "干扰" -> IntentType.SPECIAL
            else -> IntentType.ATTACK
        }
        return Monster(template.name, hp, hp, atk, template.skill, intent, template.boss)
    }

    fun spawnMonster(template: MonsterTemplate? = null) {
        if (monsters.size >= MAX_MONSTERS) return
        val t = template ?: MonsterLibrary.random((levelIndex + score).coerceAtLeast(0))
        monsters.add(makeMonster(t))
        target = target.coerceIn(0, monsters.lastIndex)
        message = "${t.name} 出现了"
    }

    fun spawnWave(extra: Int = 0) {
        val s = stage
        if (s.isSpecialStage || s.noSpawn || encountersRemaining <= 0 || monsters.isNotEmpty()) return
        val count = if (s.bossName.isNotEmpty()) 1 else (2 + (threat * 0.15).toInt() + extra).coerceIn(2, minOf(4, encountersRemaining))
        if (s.bossName.isNotEmpty()) {
            spawnMonster(MonsterLibrary.boss(s.bossName)); encountersRemaining--
        } else {
            repeat(count) {
                if (encountersRemaining <= 0 || monsters.size >= MAX_MONSTERS) return@repeat
                spawnMonster(); encountersRemaining--
            }
        }
    }

    fun trySpawn() {
        if (stage.noSpawn || stage.isSpecialStage || encountersRemaining <= 0 || monsters.isNotEmpty()) return
        if (rng.nextDouble() > spawnChance()) return
        spawnWave()
    }

    // ---------- 统一伤害管线 ----------
    fun gainShield(amount: Int) { shield = max(0, shield + max(0, amount)) }

    fun damagePlayer(raw: Int, pierce: Boolean = false, ignoreDodge: Boolean = false) {
        if (gameOver || raw <= 0) return
        var dmg = raw
        if (!ignoreDodge && dodge > 0) { dodge--; message = "你闪开了攻击"; return }
        if (!pierce && shield > 0) { val blocked = min(shield, dmg); shield -= blocked; dmg -= blocked }
        if (dmg > 0) {
            hp -= dmg; lastIncoming += dmg
            if (stage.name.contains("记忆") && hand.isNotEmpty() && rng.nextDouble() < 0.35) {
                val lost = hand.removeAt(rng.nextInt(hand.size)); exhaustPile.add(lost); message = "你忘掉了了一张牌：${lost.name}"
            }
            if (hp <= 0) checkState()
        }
    }

    fun dealDamageToMonster(index: Int, raw: Int, ignoreShield: Boolean = false): Int {
        if (index !in monsters.indices || raw <= 0) return 0
        val m = monsters[index]
        var dmg = raw
        if (!ignoreShield && m.skill in listOf("护盾", "伪装", "反射层")) dmg = (dmg * 0.72).toInt().coerceAtLeast(1)
        if (m.boss) {
            val phase = bossPhase(m)
            if (phase == 2 && rng.nextDouble() < 0.18) dmg = (dmg * 0.6).toInt()
        }
        m.hp -= dmg
        if (m.skill == "反伤") damagePlayer((dmg * 0.18).toInt(), ignoreDodge = true)
        if (m.hp <= 0) removeMonster(index)
        return dmg
    }

    private fun removeMonster(index: Int) {
        if (index !in monsters.indices) return
        val m = monsters.removeAt(index)
        fragments += if (m.boss) 12 else 1
        coins += if (m.boss) 25 else rng.nextInt(3)
        if (m.skill == "自爆") damagePlayer(m.atk, ignoreDodge = true)
        if (m.skill == "分裂" && monsters.size < MAX_MONSTERS && m.maxHp > 12) {
            repeat(2) { if (monsters.size < MAX_MONSTERS) spawnMonster(MonsterLibrary.all.first { it.name == "蠕虫" }) }
            message = "${m.name} 裂成了碎片！"
        } else message = "击倒了 ${m.name}！"
        target = if (monsters.isEmpty()) 0 else target.coerceIn(0, monsters.lastIndex)
    }

    // ---------- 出牌 ----------
    fun playCard(index: Int): Boolean {
        if (gameOver || cleared || activeEvent != null || pendingNpc != null || merchantVisitActive) return false
        if (index !in hand.indices) return false
        val c = hand[index]
        if (ap < c.cost) { message = "行动力不足"; return false }
        ap -= c.cost
        hand.removeAt(index)
        if (c.selfDamage > 0) damagePlayer(c.selfDamage, ignoreDodge = true)
        message = "使用了 ${c.name}"
        threat = (threat + 0.25 + c.cost * 0.12).coerceAtMost(2.5)

        when (c.category) {
            CardCategory.FOOD -> {
                val mult = if (stage.name.contains("医院")) 2 else 1
                hp = min(maxHp, hp + c.v1 * mult); sanity = min(100, sanity + c.v2)
            }
            CardCategory.REST -> { hp = min(maxHp, hp + c.v1); ap += c.v2 + c.apGain }
            CardCategory.UTILITY -> {
                progress += c.v1; coins += c.v2
                if (c.skill == "巧手") progress += c.luck * 3
                if (c.skill == "藏匿") gainShield(c.luck * 3)
                if (c.skill == "回溯" && hand.size < HAND_MAX) { hand.add(c); ap += c.cost; return true }
            }
            CardCategory.COMBAT -> {
                var d = c.v1 + equipAtk()
                if (c.skill == "撕裂") d += c.luck * 2
                if (c.skill == "共鸣") d += hand.size * 3
                if (c.skill == "回响") d += lastIncoming / 2
                if (c.skill == "献祭") d += c.selfDamage * 3
                if (c.skill == "赌徒") {
                    if (rng.nextDouble() < 0.5) { d *= 3; message = "赌赢了！三倍伤害" }
                    else { damagePlayer(6, ignoreDodge = true); message = "赌输了，反噬 6 点" }
                }
                val crit = rng.nextDouble() < (c.luck + luck) * 0.025
                if (crit) d *= 2
                if (c.target == CardTarget.ALL_ENEMIES) {
                    for (i in monsters.indices.reversed()) dealDamageToMonster(i, (d * 0.72).toInt(), c.ignoreShield)
                } else if (monsters.isNotEmpty()) {
                    val idx = target.coerceIn(0, monsters.lastIndex)
                    if (c.skill == "处决" && monsters[idx].hp <= monsters[idx].maxHp * 0.3) {
                        monsters[idx].hp = 0; removeMonster(idx)
                    } else if (c.skill == "诅咒") {
                        monsters[idx].hp = (monsters[idx].hp * 0.72).toInt(); monsters[idx].atk = (monsters[idx].atk * 0.82).toInt().coerceAtLeast(1)
                        dealDamageToMonster(idx, d, c.ignoreShield)
                    } else if (c.skill == "连击") {
                        dealDamageToMonster(idx, d / 2, c.ignoreShield)
                        if (idx in monsters.indices) dealDamageToMonster(idx, d - d / 2, c.ignoreShield)
                    } else dealDamageToMonster(idx, d, c.ignoreShield)
                    if (c.skill == "吸血") hp = min(maxHp, hp + d / 4)
                } else progress += c.v2
                if (crit) message = "暴击！${c.name}"
            }
            CardCategory.DEFENSE -> {
                var sh = c.v1 + equipArmor()
                if (c.skill == "坚壁") sh += c.luck * 3
                gainShield(sh); hp = min(maxHp, hp + c.v2)
                if (c.skill == "反震") for (i in monsters.indices.reversed()) dealDamageToMonster(i, sh / 4)
                if (c.skill == "时停") dodge += 1
            }
            CardCategory.MOVEMENT -> {
                progress += c.v1
                if (c.skill == "闪避") dodge += c.v2.coerceAtLeast(1)
                if (c.skill == "疾行") ap += c.apGain.coerceAtLeast(1)
                if (c.skill == "回溯" && hand.size < HAND_MAX) { hand.add(c); ap += c.cost; return true }
            }
            CardCategory.MENTAL -> {
                sanity = min(100, sanity + c.v1 + if (c.skill == "净化") c.luck * 4 else 0); progress += c.v2
                if (c.skill == "回响" && hand.size < HAND_MAX) hand.add(CardLibrary.randomOne())
                if (c.skill == "转化") { sanity = max(0, sanity - 5); gainShield(8) }
            }
            CardCategory.TRADE -> {
                var gain = c.v1
                if (c.skill == "掠夺") gain += c.luck * 3
                if (c.skill == "议价") gain += c.luck
                coins += gain; progress += c.v2
            }
        }
        if (c.draw > 0) drawCards(c.draw)
        if (c.category != CardCategory.UTILITY && c.category != CardCategory.MOVEMENT || c.skill != "回溯") finishPlayedCard(c)
        if (c.category == CardCategory.COMBAT) lastCard = c
        if (c.skill == "熵增") {
            when (rng.nextInt(4)) {
                0 -> if (monsters.isNotEmpty()) dealDamageToMonster(target.coerceIn(0, monsters.lastIndex), 18)
                1 -> hp = min(maxHp, hp + 15)
                2 -> coins += 18
                else -> if (encountersRemaining > 0) spawnMonster()
            }
        }
        checkState(); return true
    }

    // ---------- 回合 ----------
    fun monsterIntent(m: Monster): IntentType = if (m.boss) {
        when {
            m.hp > m.maxHp * 0.75 -> IntentType.ATTACK
            m.hp > m.maxHp * 0.45 -> if (turn % 2 == 0) IntentType.SUMMON else IntentType.DEBUFF
            m.hp > m.maxHp * 0.20 -> IntentType.SPECIAL
            else -> IntentType.ATTACK
        }
    } else m.intent

    fun bossPhase(m: Monster): Int = when {
        m.hp > m.maxHp * 0.75 -> 1
        m.hp > m.maxHp * 0.45 -> 2
        m.hp > m.maxHp * 0.20 -> 3
        else -> 4
    }

    fun previewIncoming(): Int = monsters.sumOf { m ->
        var a = m.atk
        if (m.skill == "狂暴" && m.hp < m.maxHp / 2) a *= 2
        if (m.skill == "连击") a += m.atk / 2
        a
    }

    fun beginTurnEnd(): Int {
        if (gameOver || cleared || animating) return 4
        if (activeEvent != null) return 1
        if (pendingNpc != null) return 2
        if (merchantVisitActive) return 3
        attacks.clear(); pendingCorrosive = false; pendingFear = false; pendingSilence = false; pendingSpawner = false
        for (i in monsters.indices) {
            val m = monsters[i]
            var atk = m.atk
            when (m.skill) {
                "狂暴" -> if (m.hp < m.maxHp / 2) atk *= 2
                "连击" -> atk += m.atk / 2
                "吸血" -> m.hp = min(m.maxHp, m.hp + m.atk / 2)
                "回血", "再生" -> m.hp = min(m.maxHp, m.hp + 6)
                "尖啸", "噬理智" -> sanity = max(0, sanity - 2)
                "噬魂" -> sanity = max(0, sanity - 3)
                "腐蚀" -> pendingCorrosive = true
                "恐惧" -> pendingFear = true
                "静默" -> if (rng.nextDouble() < 0.35) pendingSilence = true
                "召唤" -> pendingSpawner = true
                "强化" -> for (other in monsters) other.atk += 1
            }
            attacks.add(MonsterAttack(i, m.name, atk, m.skill == "破甲", m.skill))
        }
        animating = true; message = "怪物开始行动……"; return 0
    }

    fun finishTurnEnd(): Int {
        if (!animating) return 0
        animating = false; lastIncoming = 0
        var dmg = 0; var pierce = 0
        for (a in attacks) { if (a.pierce) pierce += a.damage else dmg += a.damage }
        if (pendingCorrosive) { maxHp = max(40, maxHp - 2); hp = min(hp, maxHp) }
        if (pendingFear) sanity = max(0, sanity - 4)
        damagePlayer(dmg)
        if (pierce > 0) damagePlayer(pierce, pierce = true)
        if (pendingSpawner && encountersRemaining > 0 && monsters.size < MAX_MONSTERS && rng.nextDouble() < 0.35) {
            spawnMonster(); encountersRemaining--
        }
        attacks.clear()
        if (gameOver) return 0
        turn++
        ap = (if (silenced) 2 else 3) + stage.bonusAp - if (overcharged) 1 else 0
        overcharged = false; silenced = pendingSilence
        if (stage.sanityDrain > 0) sanity = max(0, sanity - stage.sanityDrain)
        boughtThisTurn = false; offerCards.clear(); offerRerolls = 0
        if (turn % 2 == 0) sanity = max(0, sanity - 1)
        if (anomaly == "低语回廊") sanity = max(0, sanity - 2)
        if (anomaly == "静电干扰" && turn % 3 == 0) ap = max(0, ap - 1)
        if (stage.name.contains("矩阵") && turn % 3 == 0) { shield = 0; message = "矩阵规则失效：护盾被清空" }
        discardHand(); drawCards(DRAW_PER_TURN)
        // 只有当前遭遇清空且还有配额时才刷下一波，避免每回合无限刷怪
        if (monsters.isEmpty() && encountersRemaining > 0 && turn % stage.spawnEvery.coerceAtLeast(1) == 0) spawnWave()
        if (turn > 1 && rng.nextDouble() < 0.10 && activeEvent == null) activeEvent = allEvents[rng.nextInt(allEvents.size)]
        rollMerchant(force = hand.isEmpty() && monsters.isNotEmpty())
        checkState(); return 0
    }

    fun endTurn(): Int {
        val r = beginTurnEnd()
        if (r != 0) return r
        return finishTurnEnd()
    }

    private fun rollMerchant(force: Boolean = false) {
        pendingMerchant = false; merchantStock.clear(); merchantVisitActive = false
        if (force || rng.nextDouble() < MERCHANT_CHANCE) {
            merchantStock.addAll(EquipmentLibrary.random(3).map { if (anomaly == "贪婪商人") it.copy(price = (it.price * 1.3).toInt()) else it })
            pendingMerchant = true; merchantVisitActive = true
        }
    }

    fun leaveMerchant(): Boolean {
        if (!merchantVisitActive) { pendingMerchant = false; return false }
        merchantVisitActive = false; pendingMerchant = false; merchantStock.clear()
        message = "商人耽误了时间，本回合结束"
        return if (!cleared && !gameOver && activeEvent == null) { endTurn() == 0 } else true
    }

    fun buyEquipment(index: Int): Int {
        val e = merchantStock.getOrNull(index) ?: return 3
        if (coins < e.price) return 1
        coins -= e.price
        val old = equipment.firstOrNull { it.slot == e.slot }
        if (old != null) { equipment.remove(old); coins += (old.price * 0.30).toInt(); message = "替换 ${old.name}，回收 ${(old.price * 0.30).toInt()} 金" }
        equipment.add(e); merchantStock.removeAt(index); boughtThisTurn = true
        if (merchantStock.isEmpty()) { pendingMerchant = false; merchantVisitActive = false }
        message = "装备了 ${e.name}"; return 0
    }

    fun sellEquipment(index: Int): Int {
        val e = equipment.getOrNull(index) ?: return 1
        val value = (e.price * 0.35).toInt().coerceAtLeast(1)
        equipment.removeAt(index); coins += value; message = "回收 ${e.name}，获得 $value 金"; return value
    }

    fun equipAtk(): Int = equipment.sumOf { it.atk }
    fun equipArmor(): Int = equipment.sumOf { it.armor }
    fun equipSlotsLeft(): Int = (MAX_EQUIP - equipment.size).coerceAtLeast(0)

    // ---------- 事件与 NPC ----------
    fun resolveEvent(optionIndex: Int = 0) {
        val e = activeEvent ?: return
        val opt = e.options.getOrNull(optionIndex)
        if (opt != null) {
            hp = min(maxHp, max(0, hp + opt.hp)); coins = max(0, coins + opt.coin); progress = max(0, progress + opt.prog)
            sanity = max(0, min(100, sanity + opt.sanity)); gainShield(opt.shield); ap += opt.ap
            message = opt.result
        } else {
            hp = min(maxHp, max(0, hp + e.hpChange)); coins = max(0, coins + e.coinChange); progress = max(0, progress + e.progChange)
            sanity = max(0, min(100, sanity + e.sanityChange)); gainShield(e.shieldChange); ap += e.apChange
            message = "事件结算完成"
        }
        activeEvent = null; checkState()
    }

    private fun rollNpc(nextStage: Stage): Boolean {
        if (nextStage.isolation || rng.nextDouble() >= NPC_CHANCE) return false
        val npc = NpcLibrary.random(); pendingNpc = npc; npcStock.clear(); npcStock.addAll(npc.stock); npcTalked = false
        npcMeetings++; npcMemory[npc.name] = (npcMemory[npc.name] ?: 0) + 1
        message = "在通往「${nextStage.name}」的路上遇到了 ${npc.name}"; return true
    }

    fun npcAllowed(): Boolean = !stage.isolation
    fun npcTalk(): String {
        val n = pendingNpc ?: return "没有人可以交谈。"
        if (npcTalked) return "你们已经聊过了。"
        npcTalked = true
        val meet = npcMemory[n.name] ?: 1
        return if (n.friendly) {
            val heal = min(10 + meet * 2, maxHp - hp); hp = min(maxHp, hp + 10 + meet * 2)
            n.talkLines[rng.nextInt(n.talkLines.size)] + "（生命 +$heal；第 $meet 次见面）"
        } else {
            sanity = max(0, sanity - 8); checkState(); n.talkLines[rng.nextInt(n.talkLines.size)] + "（理智 -8）"
        }
    }

    fun npcBuy(index: Int): String {
        val n = pendingNpc ?: return "这里没有商人。"
        val st = npcStock.getOrNull(index) ?: return "这件东西已经不在了。"
        if (coins < st.price) return "金币不足。"
        if (st.card != null && deck.size >= 36) return "牌组已满。"
        coins -= st.price
        if (!n.friendly && rng.nextDouble() < 0.25) { npcStock.removeAt(index); sanity = max(0, sanity - 5); checkState(); return "盒子里是空的……（理智 -5）" }
        if (st.card != null) discardPile.add(st.card)
        if (st.item != null) inventory.add(st.item)
        npcStock.removeAt(index); message = "从 ${n.name} 处买入 ${st.name}"; checkState()
        return "获得「${st.name}」（-${st.price} 金）"
    }

    fun resolveNpc() { pendingNpc = null; npcStock.clear(); npcTalked = false; startStage(pendingStageIndex) }

    // ---------- 通关、撤离与推进 ----------
    fun canExtract(): Boolean = !cleared && !gameOver && (progress > 0 || turn > 0 || monsters.isEmpty())

    fun earnedClearReward(): Int {
        val s = stage
        return if (extractionUsed) (s.reward * 0.45).toInt() + progress / 20
        else s.reward + s.bonusCoins + progress / 15
    }

    fun extract(): Boolean {
        if (!canExtract()) return false
        val partial = (stage.reward * 0.45).toInt() + progress / 20
        coins += partial; fragments += 1; cleared = true; clearedByWipe = false; extractionUsed = true
        message = "从${stage.extractionName}撤离，保留部分奖励（+$partial 金）"; return true
    }

    fun checkState() {
        if (hp <= 0 || sanity <= 0) {
            hp = max(0, hp); sanity = max(0, sanity); gameOver = true; message = "你倒下了……"; return
        }
        if (cleared || isSpecial && stage.noSpawn) {
            if (stage.noSpawn && !cleared) { cleared = true; coins += stage.bonusCoins }
            return
        }
        val s = stage
        val won = when (s.goal) {
            GoalType.KILL_ALL -> monsters.isEmpty() && encountersRemaining <= 0
            GoalType.BOSS -> monsters.isEmpty() && encountersRemaining <= 0
            GoalType.SURVIVE -> turn >= s.goalValue
            else -> progress >= s.goalValue
        }
        if (won) {
            cleared = true; completed++; clearedByWipe = s.goal == GoalType.KILL_ALL || s.goal == GoalType.BOSS
            val reward = s.reward + s.bonusCoins + progress / 15
            coins += reward; fragments += if (s.goal == GoalType.BOSS) 12 else 2
            if (s.goal == GoalType.BOSS && equipment.size < MAX_EQUIP) {
                val relic = EquipmentLibrary.bossRelic(s.bossName)
                if (relic != null) equipment.add(relic)
            }
            message = "通关！获得 $reward 金"
        }
    }

    fun advance() {
        if (!cleared || finishedAll) return
        cleared = false; finishedAll = false
        if (prologue) { prologue = false; anomaly = ""; startStage(0); message = "你掉进了后室。真正的旅程开始了。"; return }
        if (overrideStage != null) { overrideStage = null; startStage(levelIndex); return }
        if (infiniteMode) {
            score++
            if (score % 4 == 0) anomaly = listOf("血月", "低语回廊", "贪婪商人", "迷雾", "静电干扰")[rng.nextInt(5)]
            val next = StageLibrary.infinite(score)
            if (next.isSpecialStage) { startStage(levelIndex); activeEvent = goodEvent(); return }
            if (!rollNpc(next)) startStage(levelIndex)
            return
        }
        if (levelIndex >= StageLibrary.stages.lastIndex) { finishedAll = true; return }
        if (clearedByWipe && (levelIndex + 1) % 4 == 0) { startBonusStage(); return }
        val next = levelIndex + 1; pendingStageIndex = next
        if (!rollNpc(StageLibrary.stages[next])) startStage(next)
    }

    private fun startBonusStage() {
        clearedByWipe = false; overrideStage = StageLibrary.bonus("休整层 · 无怪区", stage.theme)
        startStage(levelIndex); activeEvent = goodEvent(); message = "前面是一间空房间——先喘口气"
    }

    fun enterInfiniteMode() {
        infiniteMode = true; score = 0; finishedAll = false; cleared = false; gameOver = false
        pendingNpc = null; activeEvent = null; overrideStage = null; clearedByWipe = false; startStage(0)
    }

    // ---------- 管理员 ----------
    fun adminSpawn(name: String, hp: Int, atk: Int, skill: String) {
        if (monsters.size >= MAX_MONSTERS) return
        val h = hp.coerceAtLeast(1); monsters.add(Monster(name, h, h, atk.coerceAtLeast(0), skill))
        target = target.coerceIn(0, monsters.lastIndex); message = "管理员召唤了 $name"
    }
    fun adminKillAll() { monsters.clear(); target = 0; encountersRemaining = 0; message = "管理员清空了怪物"; checkState() }
    fun adminKill(index: Int) { if (index in monsters.indices) { monsters.removeAt(index); target = if (monsters.isEmpty()) 0 else target.coerceIn(0, monsters.lastIndex) }; checkState() }
    fun adminJumpTo(idx: Int) { infiniteMode = false; overrideStage = null; finishedAll = false; gameOver = false; startStage(idx.coerceIn(0, StageLibrary.stages.lastIndex)) }
    fun adminJumpInfinite(round: Int) { infiniteMode = true; overrideStage = null; score = round.coerceAtLeast(0); gameOver = false; startStage(levelIndex) }
    fun adminSummonNpc(kind: NpcKind? = null) { val npc = if (kind == null) NpcLibrary.random() else NpcLibrary.byKind(kind); pendingNpc = npc; npcStock.clear(); npcStock.addAll(npc.stock); npcTalked = false; npcMeetings++ }
    fun adminEndStage() { val s = stage; when (s.goal) { GoalType.KILL_ALL, GoalType.BOSS -> { monsters.clear(); encountersRemaining = 0 }; GoalType.SURVIVE -> turn = max(turn, s.goalValue); else -> progress = max(progress, s.goalValue) }; checkState(); clearedByWipe = false }
    fun adminHeal() { hp = maxHp; sanity = 100; gameOver = false; message = "管理员恢复了你的状态" }
    fun adminCoins(n: Int) { coins = max(0, coins + n) }

    // ---------- 道具 ----------
    fun useItem(index: Int) {
        if (gameOver || cleared || index !in inventory.indices) return
        val it = inventory.removeAt(index); message = "使用了道具 ${it.name}"
        if (it.luckBonus > 0) luck = min(30, luck + it.luckBonus)
        when (it.category) {
            ItemCategory.HEAL -> { hp = min(maxHp, hp + it.power); gainShield(2) }
            ItemCategory.HOPE -> { hp = min(maxHp, hp + it.power / 2); sanity = min(100, sanity + it.power / 2) }
            ItemCategory.EXPLORE -> progress += it.power
            ItemCategory.GUARD -> { gainShield(it.power); if (it.tag == "反震") for (i in monsters.indices.reversed()) dealDamageToMonster(i, it.power / 4) }
            ItemCategory.TRADE -> coins += it.power / 2
            ItemCategory.DOOM -> { for (i in monsters.indices.reversed()) dealDamageToMonster(i, it.power); damagePlayer(it.power / 4, ignoreDodge = true) }
            ItemCategory.MONSTER -> if (monsters.isNotEmpty()) dealDamageToMonster(target.coerceIn(0, monsters.lastIndex), it.power)
            ItemCategory.TIME -> { ap += 2; if (it.tag == "静滞") dodge += 1 }
            ItemCategory.FATE -> { progress += it.power; coins += it.power / 5 }
            ItemCategory.MYSTIC -> { hp = min(maxHp, hp + it.power / 3); sanity = min(100, sanity + it.power / 3); progress += it.power / 3 }
        }
        checkState()
    }

    fun goodEvent(): GameEvent = GameEvent(
        "遗落的补给箱", "有人把东西放在门口，像是专门留给你的。", maxHp / 5, 18 + score * 2, 20,
        sanityChange = 10, shieldChange = 12, tag = "good"
    )

    fun generateSpecialStageName(): String {
        val adj = listOf("扭曲的", "血红的", "耀眼的", "崩坏的", "寂静的")
        val noun = listOf("迷宫", "休息室", "虚空", "祭坛", "捷径")
        return "特殊关卡 " + adj[rng.nextInt(adj.size)] + noun[rng.nextInt(noun.size)]
    }

    fun anomalyDesc(): String = when (anomaly) {
        "血月" -> "血月：所有怪物攻击 +2"
        "低语回廊" -> "低语回廊：每回合额外流失 2 理智"
        "贪婪商人" -> "贪婪商人：商人价格 +30%"
        "迷雾" -> "迷雾：怪物生命 +20%"
        "静电干扰" -> "静电干扰：每 3 回合行动力 -1"
        else -> ""
    }

    // ---------- 存档（双端共用，平台层只负责原子写入） ----------
    fun exportSave(): String {
        fun ids(list: List<Card>) = list.joinToString(",") { it.id.toString() }
        fun eq(list: List<Equipment>) = list.joinToString(",") { it.id.toString() }
        fun inv(list: List<Item>) = list.joinToString(",") { it.id.toString() }
        val ev = activeEvent
        return buildString {
            append("v=$SAVE_VERSION\n")
            append("level=$levelIndex\nhp=$hp\nmaxHp=$maxHp\nsanity=$sanity\ncoins=$coins\nfragments=$fragments\n")
            append("turn=$turn\nap=$ap\nshield=$shield\nprogress=$progress\ntarget=$target\nluck=$luck\n")
            append("infinite=$infiniteMode\nscore=$score\ncompleted=$completed\nprologue=$prologue\nanomaly=${anomaly.encode()}\n")
            append("cleared=$cleared\nextractionUsed=$extractionUsed\n")
            append("char=${currentChar?.id ?: 0}\nhand=${ids(hand)}\ndeck=${ids(deck)}\ndraw=${ids(drawPile)}\ndiscard=${ids(discardPile)}\nexhaust=${ids(exhaustPile)}\n")
            append("inv=${inv(inventory)}\nequip=${eq(equipment)}\nquota=$encountersRemaining\n")
            append("mon=${monsters.joinToString("|") { "${it.name},${it.hp},${it.maxHp},${it.atk},${it.skill},${it.intent.name},${it.boss}" }}\n")
            append("merchant=$pendingMerchant\nmerchantActive=$merchantVisitActive\nmerchantStock=${eq(merchantStock)}\n")
            append("event=${ev?.title?.encode() ?: ""}\neventDesc=${ev?.desc?.encode() ?: ""}\neventHp=${ev?.hpChange ?: 0}\neventCoin=${ev?.coinChange ?: 0}\neventProg=${ev?.progChange ?: 0}\neventSanity=${ev?.sanityChange ?: 0}\neventShield=${ev?.shieldChange ?: 0}\neventAp=${ev?.apChange ?: 0}\neventTag=${ev?.tag ?: ""}\n")
        }
    }

    fun restoreSave(text: String): Boolean {
        return try {
            val p = mutableMapOf<String, String>()
            text.lineSequence().forEach { line -> val i = line.indexOf('='); if (i > 0) p[line.substring(0, i)] = line.substring(i + 1) }
            fun i(k: String, d: Int = 0) = p[k]?.toIntOrNull() ?: d
            fun b(k: String, d: Boolean = false) = p[k]?.toBoolean() ?: d
            fun cards(k: String) = p[k].orEmpty().split(',').mapNotNull { it.toIntOrNull()?.let(CardLibrary::byId) }.toMutableList()
            fun eqs(k: String) = p[k].orEmpty().split(',').mapNotNull { it.toIntOrNull()?.let(EquipmentLibrary::byId) }.toMutableList()
            fun items(k: String) = p[k].orEmpty().split(',').mapNotNull { it.toIntOrNull()?.let(ItemLibrary::byId) }.toMutableList()
            currentChar = characters.find { it.id == i("char") } ?: characters[0]
            levelIndex = i("level").coerceIn(0, StageLibrary.stages.lastIndex)
            maxHp = i("maxHp", 100).coerceAtLeast(40); hp = i("hp", maxHp).coerceIn(1, maxHp)
            sanity = i("sanity", 100).coerceIn(1, 100); coins = i("coins", 12).coerceAtLeast(0); fragments = i("fragments")
            turn = i("turn"); ap = i("ap", 3).coerceAtLeast(0); shield = i("shield").coerceAtLeast(0); progress = i("progress").coerceAtLeast(0); target = i("target").coerceAtLeast(0); luck = i("luck")
            infiniteMode = b("infinite"); score = i("score"); completed = i("completed"); prologue = b("prologue"); anomaly = p["anomaly"]?.decode().orEmpty()
            hand = cards("hand"); deck = cards("deck"); drawPile = cards("draw"); discardPile = cards("discard"); exhaustPile = cards("exhaust")
            if (deck.isEmpty() && drawPile.isEmpty() && discardPile.isEmpty() && exhaustPile.isEmpty()) {
                deck.addAll(CardLibrary.startingDeck()); drawPile.addAll(deck); deck.clear(); drawPile.shuffle(rng)
            }
            inventory = items("inv"); equipment = eqs("equip"); encountersRemaining = i("quota", stage.encounterQuota).coerceAtLeast(0); extractionUsed = b("extractionUsed", b("extracted"))
            cleared = b("cleared")
            monsters.clear()
            p["mon"].orEmpty().split('|').forEach { rec ->
                val f = rec.split(',')
                if (f.size >= 5) {
                    val h = f[1].toIntOrNull() ?: return@forEach
                    val intent = runCatching { IntentType.valueOf(f[5]) }.getOrDefault(IntentType.ATTACK)
                    monsters.add(Monster(f[0], h, f[2].toIntOrNull() ?: h, f[3].toIntOrNull() ?: 1, f[4], intent, f.getOrNull(6)?.toBoolean() ?: false))
                }
            }
            if (monsters.isEmpty() && encountersRemaining > 0 && !stage.noSpawn && !cleared) spawnWave()
            pendingMerchant = b("merchant"); merchantVisitActive = b("merchantActive"); merchantStock = eqs("merchantStock")
            offerCards.clear(); offerRerolls = 0; ensureOffers()
            activeEvent = if (p["event"].orEmpty().isNotEmpty()) GameEvent(
                p["event"]!!.decode(), p["eventDesc"].orEmpty().decode(), i("eventHp"), i("eventCoin"), i("eventProg"),
                i("eventSanity"), i("eventShield"), i("eventAp"), p["eventTag"].orEmpty()
            ) else null
            pendingNpc = null; npcStock.clear(); npcTalked = false; attacks.clear(); animating = false
            gameOver = false; finishedAll = false; overrideStage = null
            if (hand.isEmpty()) drawCards(DRAW_PER_TURN)
            target = if (monsters.isEmpty()) 0 else target.coerceIn(0, monsters.lastIndex)
            if (!cleared) checkState()
            message = "从存档继续"; true
        } catch (e: Exception) { false }
    }

    private fun String.encode(): String = java.net.URLEncoder.encode(this, "UTF-8")
    private fun String.decode(): String = java.net.URLDecoder.decode(this, "UTF-8")
}
