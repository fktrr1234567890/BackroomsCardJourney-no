package com.backrooms.cardjourney

enum class GoalType(val label: String) {
    SEARCH("寻找线索"), ESCAPE("逃脱出口"), PUZZLE("破解谜题"),
    KILL_ALL("清剿怪物"), SURVIVE("生存到底"), BOSS("击杀首领")
}

data class Stage(
    val index: Int,
    val name: String,
    val subtitle: String,
    val goal: GoalType,
    val goalValue: Int,
    val spawnEvery: Int,
    val monsterHp: Int,
    val monsterAtk: Int,
    val reward: Int,
    val bgStart: Int,
    val bgEnd: Int,
    val monsterCount: Int = goalValue,
    val isolation: Boolean = false,
    val theme: Int = index.coerceAtLeast(0) % 6,
    val bonusCoins: Int = 0,
    val bonusAp: Int = 0,
    val sanityDrain: Int = 0,
    val isSpecialStage: Boolean = false,
    val noSpawn: Boolean = false,
    val paletteShift: Int = index,
    val encounterQuota: Int = monsterCount,
    val recommendedTurns: Int = 8,
    val mechanicHint: String = "",
    val avoidablePath: String = "",
    val extractionName: String = "撤离点",
    val bossName: String = "",
    val late: Boolean = false
)

object StageLibrary {
    val prologue = Stage(
        -1, "前室 · 现实", "在掉进后室之前，先学会移动、出牌与撤离",
        GoalType.KILL_ALL, 2, 99, 14, 4, 0,
        0xFFE8E2D0.toInt(), 0xFF9E9E8A.toInt(), 2,
        theme = 0, paletteShift = 501, encounterQuota = 2, recommendedTurns = 5,
        mechanicHint = "攻击牌削血，防御牌挡伤，结束回合后怪物行动。",
        avoidablePath = "可以随时从前门撤离，但教程建议清掉两只练习怪。",
        extractionName = "前门"
    )

    private val rawStages = listOf(
        Stage(0, "Level 0 · 大厅", "潮湿的地毯与永不停歇的荧光灯", GoalType.SEARCH, 40, 3, 24, 6, 8, 0xFFFFFFCC.toInt(), 0xFFD4C485.toInt(), 2, theme = 0, encounterQuota = 2, recommendedTurns = 5, mechanicHint = "搜索会增加进度；清掉当前遭遇后也能推进。", avoidablePath = "沿墙根绕开第一只怪。", extractionName = "来的那扇门"),
        Stage(1, "Level 1 · 仓库", "货架之间有一条维修通道", GoalType.SEARCH, 55, 3, 28, 7, 9, 0xFFBDBDBD.toInt(), 0xFF757575.toInt(), 2, theme = 1, encounterQuota = 2, recommendedTurns = 6, mechanicHint = "功能牌提供进度，战斗牌会惊动更多敌人。", avoidablePath = "从货架背面绕行。", extractionName = "装卸门"),
        Stage(2, "Level 2 · 管道", "狭窄通道让声音传得更远", GoalType.KILL_ALL, 3, 2, 26, 7, 10, 0xFF424242.toInt(), 0xFF8D6E63.toInt(), 3, theme = 1, encounterQuota = 3, recommendedTurns = 6, mechanicHint = "群体伤害能一次处理多只巢蛛。", avoidablePath = "关闭一侧阀门可避开一组敌人。", extractionName = "检修口"),
        Stage(3, "Level 3 · 电力站", "每三回合会短暂断电", GoalType.SURVIVE, 10, 2, 30, 8, 11, 0xFF263238.toInt(), 0xFFFFCC80.toInt(), 2, theme = 1, encounterQuota = 3, recommendedTurns = 10, mechanicHint = "撑过十回合；防御牌能降低断电回合的伤亡。", avoidablePath = "躲进配电柜可跳过一轮攻击。", extractionName = "应急梯"),
        Stage(4, "Level 4 · 办公室", "隔间可以躲藏，但会消耗时间", GoalType.SEARCH, 75, 4, 34, 8, 12, 0xFFCFD8DC.toInt(), 0xFF90A4AE.toInt(), 2, theme = 3, encounterQuota = 2, recommendedTurns = 7, mechanicHint = "找到三份文件；搜索与交易牌效率更高。", avoidablePath = "从消防楼梯绕开办公区。", extractionName = "消防楼梯"),
        Stage(5, "Level 5 · 旅馆", "每扇门后都可能是惊喜或危险", GoalType.ESCAPE, 90, 3, 36, 9, 13, 0xFF800000.toInt(), 0xFF3E2723.toInt(), 3, theme = 4, encounterQuota = 3, recommendedTurns = 8, mechanicHint = "打开五扇门；事件会提供额外进度。", avoidablePath = "走廊尽头有一部送货电梯。", extractionName = "送货电梯"),
        Stage(6, "Level 6 · 黑暗", "没有光，只能听见很近的东西", GoalType.SURVIVE, 14, 2, 40, 9, 14, 0xFF000000.toInt(), 0xFF212121.toInt(), 2, isolation = true, theme = 2, encounterQuota = 3, recommendedTurns = 14, mechanicHint = "找到灯；精神牌可以降低黑暗压力。", avoidablePath = "贴墙前进可避开中央怪物。", extractionName = "安全灯室"),
        Stage(7, "Level 7 · 海洋", "水位正在缓慢上涨", GoalType.SEARCH, 100, 3, 42, 10, 15, 0xFF0277BD.toInt(), 0xFF004D40.toInt(), 2, theme = 5, encounterQuota = 2, recommendedTurns = 8, mechanicHint = "抵达高处出口；移动牌增加进度。", avoidablePath = "沿着漂浮货物前进。", extractionName = "高处栈桥"),
        Stage(8, "Level 8 · 灯下影", "首领层：灯下影会分三阶段熄灯", GoalType.BOSS, 1, 99, 220, 15, 30, 0xFF1A1A1A.toInt(), 0xFF6D4C00.toInt(), 1, isolation = true, theme = 2, encounterQuota = 1, recommendedTurns = 10, mechanicHint = "维持视野，优先处理召唤的分身。", avoidablePath = "战斗前可以修复备用灯。", extractionName = "铜门", bossName = "灯下影"),
        Stage(9, "Level 9 · 海洋深处", "潮水每回合上涨，低处逐渐被淹", GoalType.ESCAPE, 110, 3, 48, 11, 18, 0xFF01579B.toInt(), 0xFF003D33.toInt(), 2, theme = 5, encounterQuota = 3, recommendedTurns = 8, mechanicHint = "移动到高处；移动与生存牌更有效。", avoidablePath = "穿过废弃船舱可避开潮汐怪。", extractionName = "船桥"),
        Stage(10, "Level 10 · 洞穴", "声音会引来洞穴生物", GoalType.KILL_ALL, 4, 2, 46, 11, 19, 0xFF3E2723.toInt(), 0xFF1B0000.toInt(), 4, theme = 4, encounterQuota = 4, recommendedTurns = 7, mechanicHint = "攻击会产生噪音；群攻可以快速清场。", avoidablePath = "沿地下河绕开主洞室。", extractionName = "河洞"),
        Stage(11, "Level 11 · 郊区", "房屋内部的时间流逝更慢", GoalType.SEARCH, 130, 4, 50, 11, 20, 0xFFFF8A65.toInt(), 0xFF4E342E.toInt(), 3, theme = 0, encounterQuota = 3, recommendedTurns = 9, mechanicHint = "搜索三间房；装备能降低探索风险。", avoidablePath = "走后院可避开两只剥皮匠。", extractionName = "地下车库"),
        Stage(12, "Level 12 · 农田", "麦浪会掩盖伏击者", GoalType.ESCAPE, 140, 3, 52, 12, 21, 0xFFFBC02D.toInt(), 0xFF33691E.toInt(), 4, theme = 0, encounterQuota = 4, recommendedTurns = 9, mechanicHint = "穿越田地；群体与位移牌可突破伏击。", avoidablePath = "田埂比麦田中央更安全。", extractionName = "谷仓"),
        Stage(13, "Level 13 · 城市", "楼宇之间可以跳跃，但落地会受伤", GoalType.PUZZLE, 150, 3, 54, 12, 22, 0xFF607D8B.toInt(), 0xFF263238.toInt(), 3, theme = 1, encounterQuota = 3, recommendedTurns = 10, mechanicHint = "抵达塔顶；计算移动与防御的代价。", avoidablePath = "走地下连廊可避开楼顶徘徊者。", extractionName = "塔顶电梯"),
        Stage(14, "Level 14 · 矩阵", "每回合会随机失效一条规则", GoalType.PUZZLE, 160, 3, 56, 13, 23, 0xFF000000.toInt(), 0xFF00C853.toInt(), 3, isolation = true, theme = 5, encounterQuota = 3, recommendedTurns = 10, mechanicHint = "破解三条规则；异常牌可以适应变化。", avoidablePath = "断开的网线旁有维护通道。", extractionName = "核心出口"),
        Stage(15, "Level 15 · 公寓", "越往下越危险，信息不一定真实", GoalType.SEARCH, 170, 4, 58, 13, 24, 0xFF8D6E63.toInt(), 0xFF4E342E.toInt(), 3, theme = 3, encounterQuota = 3, recommendedTurns = 10, mechanicHint = "找到正确楼层；精神牌可识破低语。", avoidablePath = "外墙维修梯通向正确楼层。", extractionName = "天台"),
        Stage(16, "Level 16 · 巢母", "首领层：先清卵，再攻击巢母", GoalType.BOSS, 1, 99, 260, 16, 36, 0xFF2B1B0E.toInt(), 0xFF6B3E1F.toInt(), 1, isolation = true, theme = 4, encounterQuota = 1, recommendedTurns = 12, mechanicHint = "巢母会召唤巢蛛；群体伤害很重要。", avoidablePath = "可以先拆除两个卵囊。", extractionName = "巢穴裂隙", bossName = "巢母"),
        Stage(17, "Level 17 · 医院", "治疗翻倍，但理智持续流失", GoalType.SEARCH, 180, 4, 60, 14, 26, 0xFFE0E0E0.toInt(), 0xFF9E9E9E.toInt(), 2, theme = 3, encounterQuota = 3, recommendedTurns = 10, sanityDrain = 1, mechanicHint = "找到手术室；治疗牌在本层效果翻倍。", avoidablePath = "从护士站绕开缝合者。", extractionName = "手术室"),
        Stage(18, "Level 18 · 博物馆", "展品会改变当前战斗规则", GoalType.ESCAPE, 190, 4, 62, 14, 27, 0xFFD7CCC8.toInt(), 0xFF3E2723.toInt(), 3, theme = 3, encounterQuota = 3, recommendedTurns = 11, mechanicHint = "找到出口；装备与遗物能利用展品规则。", avoidablePath = "闭馆后的员工通道仍可通行。", extractionName = "员工通道"),
        Stage(19, "Level 19 · 记忆", "每次受伤都可能遗忘一张牌", GoalType.SURVIVE, 20, 4, 64, 15, 28, 0xFF9FA8DA.toInt(), 0xFF283593.toInt(), 3, isolation = true, theme = 5, encounterQuota = 3, recommendedTurns = 20, mechanicHint = "保住核心牌；精简牌组能减少遗忘。", avoidablePath = "沿着记忆中的路线可避开低语者。", extractionName = "记忆门"),
        Stage(20, "Level 20 · 阁楼", "木梁会断，站位影响承重", GoalType.SURVIVE, 22, 3, 66, 15, 29, 0xFF795548.toInt(), 0xFF3E2723.toInt(), 4, theme = 4, encounterQuota = 4, recommendedTurns = 22, mechanicHint = "撑到天亮；防御与生存牌更稳定。", avoidablePath = "沿石墙走可避开脆弱木梁。", extractionName = "天窗"),
        Stage(21, "Level 21 · 仓库二", "补给更多，敌人也更多", GoalType.KILL_ALL, 6, 2, 68, 16, 32, 0xFF424242.toInt(), 0xFF000000.toInt(), 6, theme = 1, encounterQuota = 6, recommendedTurns = 12, mechanicHint = "高风险高收益；清空配额后获得大量补给。", avoidablePath = "可以只拿外围补给后撤离。", extractionName = "装卸平台"),
        Stage(22, "Level 22 · 教堂", "祈祷会换来力量，也会欠下债务", GoalType.PUZZLE, 200, 4, 70, 16, 31, 0xFF673AB7.toInt(), 0xFF1A237E.toInt(), 3, theme = 5, encounterQuota = 3, recommendedTurns = 12, mechanicHint = "完成仪式或破坏祭坛；选择长期代价。", avoidablePath = "地下室通往侧门。", extractionName = "侧门"),
        Stage(23, "Level 23 · 地铁", "列车按时刻表到站，错过就要等待", GoalType.ESCAPE, 210, 3, 72, 17, 33, 0xFF37474F.toInt(), 0xFF000000.toInt(), 3, isolation = true, theme = 2, encounterQuota = 3, recommendedTurns = 12, mechanicHint = "赶上列车；移动与时间类卡牌可节省回合。", avoidablePath = "沿铁轨步行能到下一站。", extractionName = "站台末端"),
        Stage(24, "Level 24 · 缝合巨像", "首领层：破坏三个部位", GoalType.BOSS, 1, 99, 300, 18, 42, 0xFF3E2723.toInt(), 0xFF8D6E63.toInt(), 1, isolation = true, theme = 4, encounterQuota = 1, recommendedTurns = 14, mechanicHint = "集中攻击同一部位；践踏前保留护盾。", avoidablePath = "先摧毁两个关节装置。", extractionName = "巨像心脏", bossName = "巨像"),
        Stage(25, "Level 25 · 学校", "课堂会强制你答题交换资源", GoalType.SEARCH, 220, 4, 74, 17, 34, 0xFFAED581.toInt(), 0xFF33691E.toInt(), 3, theme = 3, encounterQuota = 3, recommendedTurns = 12, mechanicHint = "通过三门课；知识类事件会提供增益。", avoidablePath = "从体育馆绕开教学楼。", extractionName = "校门"),
        Stage(26, "Level 26 · 游乐场", "设施随机运转，结果不可预测", GoalType.ESCAPE, 230, 3, 76, 18, 35, 0xFFFF4081.toInt(), 0xFF880E4F.toInt(), 3, theme = 4, encounterQuota = 3, recommendedTurns = 12, mechanicHint = "找到出口；随机强力卡可能改变战局。", avoidablePath = "摩天轮下方有维护通道。", extractionName = "维护门"),
        Stage(27, "Level 27 · 工厂", "传送带会改变敌人位置", GoalType.PUZZLE, 240, 3, 78, 18, 36, 0xFF795548.toInt(), 0xFF212121.toInt(), 4, theme = 1, encounterQuota = 4, recommendedTurns = 13, mechanicHint = "关闭机器；装备与改造能降低压力。", avoidablePath = "上层维修桥可绕过生产线。", extractionName = "控制室"),
        Stage(28, "Level 28 · 实验室", "培养舱可以释放实验体协助你", GoalType.SEARCH, 250, 4, 80, 19, 37, 0xFF80DEEA.toInt(), 0xFF006064.toInt(), 3, theme = 3, encounterQuota = 3, recommendedTurns = 13, mechanicHint = "取得样本；召唤类卡牌能创造优势。", avoidablePath = "通风管道直达样本库。", extractionName = "样本库"),
        Stage(29, "Level 29 · 深渊", "无光无声，只能靠触觉与记忆", GoalType.ESCAPE, 260, 4, 84, 20, 40, 0xFF000000.toInt(), 0xFF380000.toInt(), 3, isolation = true, theme = 2, encounterQuota = 4, recommendedTurns = 14, mechanicHint = "找到下行通道；稀有遗物能显著提升生存。", avoidablePath = "沿岩壁可避开空壳群。", extractionName = "下行通道"),
        Stage(30, "Level 30 · 回声", "最终首领：四阶段规则反转", GoalType.BOSS, 1, 99, 320, 22, 80, 0xFF000000.toInt(), 0xFFB71C1C.toInt(), 1, isolation = true, theme = 2, encounterQuota = 1, recommendedTurns = 16, mechanicHint = "记录回声的行动，在反转阶段保留防御与记忆牌。", avoidablePath = "最终战前会恢复一部分状态。", extractionName = "现实之门", bossName = "回声")
    )

    val stages: List<Stage> = rawStages.mapIndexed { i, st ->
        if (i < 21) st.copy(index = i)
        else {
            // 只交换相邻主题，不破坏教学与首领节奏
            val order = listOf(21, 22, 23, 24, 27, 26, 25, 28, 29, 30)
            rawStages[order[i - 21]].copy(index = i, late = i >= 21)
        }
    }

    fun bonus(name: String, theme: Int): Stage = Stage(
        10000 + theme, name, "安全的房间，可以整理牌组与装备",
        GoalType.SURVIVE, 1, 99, 1, 1, 0,
        0xFFFFFFCC.toInt(), 0xFFD4C485.toInt(), 0,
        theme = theme, isSpecialStage = true, noSpawn = true,
        bonusCoins = 18, bonusAp = 1, paletteShift = theme + 41,
        encounterQuota = 0, recommendedTurns = 1
    )

    fun isSpecialRound(round: Int): Boolean {
        val r = round + 1
        return r % 7 == 0 || r % 11 == 0
    }

    private fun bangStage(r: Int, base: Stage): Stage = base.copy(
        name = "!", subtitle = "所有的标识都反了过来", goal = GoalType.KILL_ALL, goalValue = 8,
        monsterHp = 60 + r * 12, monsterAtk = 12 + r * 2, reward = 40 + r * 8,
        bgStart = 0xFF120018.toInt(), bgEnd = 0xFF7A0A2A.toInt(), monsterCount = 8,
        isolation = true, theme = 5, bonusCoins = 40 + r * 6, isSpecialStage = true,
        encounterQuota = 8, recommendedTurns = 10, mechanicHint = "异常层：清空配额后撤离。",
        avoidablePath = "可以放弃部分奖励直接撤离。", extractionName = "反转门", paletteShift = 97
    )

    private fun bangBangStage(r: Int, base: Stage): Stage = base.copy(
        name = "!-!", subtitle = "层级编号正在否定它自己", goal = GoalType.SURVIVE, goalValue = 10,
        monsterHp = 50 + r * 10, monsterAtk = 10 + r * 2, reward = 45 + r * 9,
        bgStart = 0xFF00121A.toInt(), bgEnd = 0xFF00566B.toInt(), monsterCount = 10,
        isolation = true, theme = 2, bonusCoins = 45 + r * 7, bonusAp = 1,
        sanityDrain = 3, isSpecialStage = true, encounterQuota = 10, recommendedTurns = 10,
        mechanicHint = "异常层：每回合损失 3 理智，撑过十回合。",
        avoidablePath = "保留精神牌可以提前撤离。", extractionName = "否定门", paletteShift = 313
    )

    fun infinite(round: Int): Stage {
        val r = round + 1
        val base = infiniteBase(round)
        return when {
            r % 7 == 0 && r % 11 != 0 -> bangStage(r, base)
            r % 11 == 0 -> bangBangStage(r, base)
            else -> base
        }
    }

    private fun infiniteBase(round: Int): Stage {
        val r = round + 1
        val types = listOf(GoalType.KILL_ALL, GoalType.SEARCH, GoalType.SURVIVE, GoalType.ESCAPE, GoalType.PUZZLE)
        val g = types[(r - 1) % types.size]
        val count = minOf(6, 1 + r / 2)
        val goalValue = when (g) {
            GoalType.SURVIVE -> 8 + r * 2
            GoalType.KILL_ALL -> count
            else -> 60 + r * 20
        }
        return Stage(
            1000 + r, "无限回廊 · 第 $r 轮", "规则每隔五轮叠加", g, goalValue, 3,
            40 + r * 10, 8 + r * 2, 20 + r * 5,
            0xFF1B1B1B.toInt(), 0xFF4A148C.toInt(), count,
            isolation = r >= 4, theme = 5, paletteShift = r * 37,
            encounterQuota = count + 1, recommendedTurns = 8 + r,
            mechanicHint = "无限模式每五轮叠加一条规则。",
            avoidablePath = "进度足够后可以从侧缝撤离。", extractionName = "侧缝"
        )
    }
}
