package com.backrooms.cardjourney

enum class CardCategory(val label: String, val color: Int) {
    FOOD("食用牌", 0xFF8BC34A.toInt()),
    REST("休息牌", 0xFF7986CB.toInt()),
    UTILITY("功能牌", 0xFF26A69A.toInt()),
    COMBAT("战斗牌", 0xFFEF5350.toInt()),
    DEFENSE("防御牌", 0xFF42A5F5.toInt()),
    MOVEMENT("移动牌", 0xFFD98E4A.toInt()),
    MENTAL("精神牌", 0xFFAB47BC.toInt()),
    TRADE("交易牌", 0xFFFFCA28.toInt())
}

enum class CardTarget { ENEMY, ALL_ENEMIES, SELF, NONE }

/**
 * 1.0 卡牌：cost 是行动力费用，price 是商店金币价格，两者彻底分离。
 * 240 张主卡池由 8 类各 30 张构成；旧版 2000 张随机拼接卡牌只作为迁移来源。
 */
data class Card(
    val id: Int,
    val name: String,
    val category: CardCategory,
    val v1: Int,
    val v2: Int,
    val cost: Int,
    val desc: String,
    val weight: Int = 10,
    val luck: Int = 0,
    val skill: String = "",
    val target: CardTarget = CardTarget.ENEMY,
    val exhaust: Boolean = false,
    val draw: Int = 0,
    val apGain: Int = 0,
    val selfDamage: Int = 0,
    val ignoreShield: Boolean = false,
    val price: Int = 3
) {
    val progress: Int
        get() = when (category) {
            CardCategory.UTILITY, CardCategory.MOVEMENT -> v1
            CardCategory.COMBAT, CardCategory.MENTAL, CardCategory.TRADE -> v2
            else -> 0
        }

    val rarity: String
        get() = when {
            weight >= 24 -> "常见"
            weight >= 10 -> "少见"
            weight >= 4 -> "稀有"
            else -> "传说"
        }

    val rarityColor: Int
        get() = when {
            weight >= 24 -> 0xFF9E9E9E.toInt()
            weight >= 10 -> 0xFF66BB6A.toInt()
            weight >= 4 -> 0xFF42A5F5.toInt()
            else -> 0xFFFFB300.toInt()
        }
}

object CardLibrary {
    private val combatNames = listOf(
        "铁棍横扫", "匕首突刺", "重锤", "长矛穿刺", "连锁电弧", "处决令", "血债", "双刃", "蓄力一击", "碎裂",
        "反射", "穿刺箭", "钝击", "收割", "同归于尽", "断筋", "破甲击", "追猎", "连斩", "雷击",
        "扼喉", "狙击", "横扫", "猛击", "绝杀", "血怒", "电锯", "贯穿", "爆破", "终焉"
    )
    private val defenseNames = listOf(
        "护腕格挡", "铁壁", "反震甲", "缩身", "全面防御", "掩体", "借力", "硬壳", "坚守", "转移",
        "铁皮", "沉着", "挡刀", "壁垒", "破釜", "招架", "格挡", "护盾", "蹲伏", "防御姿态",
        "反射层", "铁蒺藜", "坚守阵地", "护住", "硬抗", "不动如山", "堡垒", "绝对防御", "不灭", "终焉壁垒"
    )
    private val movementNames = listOf(
        "侧步", "翻滚", "冲刺", "钩索", "撤步", "绕后", "穿墙", "电梯卡", "疾风", "潜行",
        "换位", "缩地", "攀爬", "撤离", "疾走", "滑铲", "跳跃", "翻越", "飞檐", "穿梭",
        "闪现", "急行", "跃迁", "登高", "越过", "脱离", "追风", "无影", "空间折跃", "终点"
    )
    private val utilityNames = listOf(
        "手电", "地图", "探测", "搜查", "撬锁", "拆解", "标记", "追踪", "记忆", "引路",
        "侦察", "拆信", "布点", "深潜", "回收", "工具包", "备用电池", "频段扫描", "开锁器", "应急修理",
        "线索拼图", "路线规划", "声呐", "热成像", "数据恢复", "万能钥匙", "定位", "解析", "真相", "出口"
    )
    private val mentalNames = listOf(
        "深呼吸", "冥想", "回忆", "信念", "净化", "直面", "低语抵抗", "自我暗示", "静心", "遗忘",
        "共鸣", "呐喊", "祈祷", "崩溃边缘", "清醒", "镇定", "集中", "自我催眠", "记忆锚点", "勇敢",
        "心流", "决心", "抵抗", "遗忘术", "精神壁垒", "理智", "希望", "心灵", "神志", "自我"
    )
    private val tradeNames = listOf(
        "硬币", "讨价", "兜售", "黑市券", "押注", "典当", "小费", "契约", "走私", "掠夺",
        "保险", "分红", "假币", "拍卖", "清算", "交易", "收购", "砍价", "馈赠", "账本",
        "黑金", "投资", "担保", "交换", "商机", "暴利", "垄断", "财富", "交易艺术", "市场"
    )
    private val foodNames = listOf(
        "干粮", "罐头", "热汤", "绷带", "睡袋", "药剂", "烈酒", "篝火", "分食", "硬撑",
        "输血", "康复", "咀嚼", "保鲜", "节食", "口粮", "营养膏", "热水", "糖分", "肉汤",
        "草药", "急救箱", "补给", "军粮", "净水", "温饱", "饱腹", "恢复", "生命", "生存"
    )
    private val restNames = listOf(
        "小憩", "打盹", "休息", "恢复", "睡眠", "梦", "冥想", "深呼吸", "静止", "停手",
        "疗伤", "包扎", "消毒", "检查", "休整", "喘息", "安全屋", "避难", "篝火", "温暖",
        "沉睡", "苏醒", "修复", "恢复体力", "安静", "和平", "暂时安全", "满状态", "新生", "重启"
    )

    private val skills = listOf(
        "", "连击", "吸血", "撕裂", "献祭", "赌徒", "连锁", "转化", "共鸣", "处决", "诅咒", "熵增",
        "反震", "坚壁", "时停", "闪避", "净化", "回响", "疾行", "回溯", "掠夺", "议价", "巧手", "藏匿"
    )

    val all: List<Card> = run {
        val out = ArrayList<Card>(240)
        var id = 0
        fun addGroup(cat: CardCategory, names: List<String>) {
            names.forEachIndexed { i, name ->
                val tier = i / 10
                val weight = when (tier) { 0 -> 26; 1 -> 12; 2 -> 4; else -> 1 }
                val luck = if (tier == 0) 1 else tier + 1
                val skill = skills[(i * 5 + cat.ordinal * 3) % skills.size]
                var v1 = 0
                var v2 = 0
                var cost = 0
                var desc = ""
                var target = CardTarget.SELF
                var exhaust = false
                var draw = 0
                var apGain = 0
                var selfDamage = 0
                var ignoreShield = false
                when (cat) {
                    CardCategory.COMBAT -> {
                        cost = (i / 10).coerceAtMost(3)
                        v1 = 5 + i % 5 + tier * 3
                        v2 = 1 + i % 3
                        target = if (i in listOf(4, 13, 18, 24, 28)) CardTarget.ALL_ENEMIES else CardTarget.ENEMY
                        exhaust = i in listOf(8, 14, 24, 28, 29)
                        selfDamage = if (skill == "献祭") 2 + tier else 0
                        ignoreShield = skill == "处决" || i in listOf(11, 27)
                        desc = "造成 $v1 点伤害" + (if (target == CardTarget.ALL_ENEMIES) "（全体）" else "") +
                            (if (selfDamage > 0) "，自身失去 $selfDamage 生命" else "")
                    }
                    CardCategory.DEFENSE -> {
                        cost = (i / 11).coerceAtMost(3)
                        v1 = 4 + i % 4 + tier * 3
                        v2 = if (i % 4 == 0) 2 + tier else 0
                        draw = if (i in listOf(5, 10, 20, 29)) 1 else 0
                        desc = "获得 $v1 点护盾" + (if (v2 > 0) "，生命 +$v2" else "")
                    }
                    CardCategory.MOVEMENT -> {
                        cost = if (i in listOf(0, 11, 19)) 0 else (i / 12).coerceAtMost(2)
                        v1 = 8 + i % 5 + tier * 3
                        v2 = if (skill == "闪避") 1 else 0
                        apGain = if (skill == "疾行") 1 else 0
                        desc = "进度 +$v1" + (if (v2 > 0) "，闪避 $v2 回合" else "")
                    }
                    CardCategory.UTILITY -> {
                        cost = if (i in listOf(0, 6, 11, 14)) 0 else (i / 13).coerceAtMost(2)
                        v1 = 7 + i % 5 + tier * 3
                        v2 = 1 + i % 4
                        draw = if (i in listOf(10, 18, 23, 29)) 1 else 0
                        desc = "进度 +$v1，金币 +$v2"
                    }
                    CardCategory.MENTAL -> {
                        cost = (i / 12).coerceAtMost(2)
                        v1 = 5 + i % 5 + tier * 3
                        v2 = 1 + i % 4
                        draw = if (i in listOf(7, 10, 20, 29)) 1 else 0
                        desc = "理智 +$v1，进度 +$v2"
                    }
                    CardCategory.TRADE -> {
                        cost = (i / 12).coerceAtMost(2)
                        v1 = 3 + i % 5 + tier * 3
                        v2 = 1 + i % 4
                        desc = "金币 +$v1，进度 +$v2"
                    }
                    CardCategory.FOOD -> {
                        cost = if (i in listOf(0, 3, 9, 12, 22)) 0 else (i / 15).coerceAtMost(1)
                        v1 = 4 + i % 5 + tier * 2
                        v2 = 1 + i % 4
                        exhaust = true
                        desc = "生命 +$v1，理智 +$v2"
                    }
                    CardCategory.REST -> {
                        cost = (i / 13).coerceAtMost(2)
                        v1 = 3 + i % 4 + tier * 2
                        v2 = 1 + i % 2
                        apGain = if (i in listOf(0, 3, 10, 20, 29)) 1 else 0
                        exhaust = true
                        desc = "生命 +$v1，行动力 +$v2" + (if (apGain > 0) "，本回合行动力 +$apGain" else "")
                    }
                }
                if (skill.isNotEmpty()) desc = skill + "：" + desc
                if (luck > 0) desc += " · 幸运 $luck"
                if (ignoreShield) desc += " · 无视护盾"
                if (exhaust) desc += " · 消耗"
                if (draw > 0) desc += " · 抽 $draw 张"
                val strength = v1 + v2 * 2 + luck * 2 + (if (exhaust) 2 else 0)
                val price = (3 + cost * 3 + strength / 7).coerceAtLeast(2)
                out.add(Card(id, name, cat, v1, v2, cost, desc, weight, luck, skill, target, exhaust, draw, apGain, selfDamage, ignoreShield, price))
                id++
            }
        }
        addGroup(CardCategory.COMBAT, combatNames)
        addGroup(CardCategory.DEFENSE, defenseNames)
        addGroup(CardCategory.MOVEMENT, movementNames)
        addGroup(CardCategory.UTILITY, utilityNames)
        addGroup(CardCategory.MENTAL, mentalNames)
        addGroup(CardCategory.TRADE, tradeNames)
        addGroup(CardCategory.FOOD, foodNames)
        addGroup(CardCategory.REST, restNames)
        out
    }

    private fun weightedPick(pool: List<Card>, rand: java.util.Random): Card {
        val total = pool.sumOf { it.weight }.coerceAtLeast(1)
        var r = rand.nextInt(total)
        for (c in pool) {
            r -= c.weight
            if (r < 0) return c
        }
        return pool.last()
    }

    fun random(n: Int): List<Card> {
        if (n <= 0) return emptyList()
        val rand = java.util.Random()
        val pool = all.toMutableList()
        return List(n.coerceAtMost(pool.size)) {
            val c = weightedPick(pool, rand)
            pool.removeAll { it.id == c.id }
            c
        }
    }

    fun randomOne(): Card = weightedPick(all, java.util.Random())

    fun startingHand(target: Int = 6): List<Card> {
        val rand = java.util.Random()
        val out = ArrayList<Card>(target)
        val combat = all.filter { it.category == CardCategory.COMBAT }
        val defense = all.filter { it.category == CardCategory.DEFENSE }
        repeat(2) {
            val available = combat.filter { c -> out.none { old -> old.id == c.id } }
            if (available.isNotEmpty()) out.add(weightedPick(available, rand))
        }
        out.add(weightedPick(defense, rand))
        while (out.size < target) out.add(randomOne())
        return out.distinctBy { it.id }.take(target)
    }

    fun startingDeck(): List<Card> = buildList {
        add(all.first { it.name == "铁棍横扫" })
        add(all.first { it.name == "匕首突刺" })
        add(all.first { it.name == "护腕格挡" })
        add(all.first { it.name == "缩身" })
        add(all.first { it.name == "深呼吸" })
        repeat(7) { add(randomOne()) }
    }

    fun offers(n: Int = 3): List<Card> = random(n)
    fun byCategory(cat: CardCategory, n: Int): List<Card> = random(n).filter { it.category == cat }.ifEmpty { all.filter { it.category == cat }.take(n) }

    /** 新档按 1.0 id 读取；0.9.x 旧档 id 映射到同位置的新卡，避免继续按钮失效。 */
    fun byId(id: Int): Card? = all.getOrNull(id) ?: all.getOrNull(Math.floorMod(id, all.size))
}
