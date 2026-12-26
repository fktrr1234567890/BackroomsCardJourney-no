package com.backrooms.cardjourney

enum class IntentType(val label: String) {
    ATTACK("攻击"), DEFEND("防御"), BUFF("强化"), DEBUFF("削弱"), SUMMON("召唤"), SPECIAL("特殊")
}

data class Monster(
    val name: String,
    var hp: Int,
    val maxHp: Int,
    var atk: Int,
    val skill: String,
    val intent: IntentType = IntentType.ATTACK,
    val boss: Boolean = false
)

data class MonsterTemplate(
    val id: Int,
    val name: String,
    val family: String,
    val minHp: Int,
    val maxHp: Int,
    val skill: String,
    val weakness: String,
    val counter: String,
    val drop: String,
    val boss: Boolean = false
)

object MonsterLibrary {
    val all: List<MonsterTemplate> = listOf(
        MonsterTemplate(0, "徘徊者", "阈限", 24, 32, "无", "背身受击加伤", "位移绕后", "攻击牌"),
        MonsterTemplate(1, "窃皮者", "阈限", 28, 36, "削弱", "火与光", "先净化再输出", "削弱牌"),
        MonsterTemplate(2, "猎犬", "工业", 32, 40, "连击", "群体伤害", "集群时群攻", "多段牌"),
        MonsterTemplate(3, "巢蛛", "工业", 18, 24, "召唤", "范围伤害", "优先清巢", "召唤类素材"),
        MonsterTemplate(4, "无面者", "工业", 40, 48, "复制", "沉默", "打破复制", "复制类卡牌"),
        MonsterTemplate(5, "笑魇", "阈限", 30, 38, "恐惧", "强光", "带照明", "精神牌"),
        MonsterTemplate(6, "蠕虫", "阈限", 12, 16, "腐蚀", "火焰", "快速清场", "消耗品"),
        MonsterTemplate(7, "派对客", "阈限", 34, 42, "强化", "孤立", "分割击杀", "增益牌"),
        MonsterTemplate(8, "死亡飞蛾", "工业", 26, 34, "致盲", "声音", "制造噪音引诱", "侦察牌"),
        MonsterTemplate(9, "爬行者", "有机", 30, 38, "突袭", "高处", "占据高处", "移动牌"),
        MonsterTemplate(10, "盲者", "黑暗", 36, 44, "静默", "静止", "停手一回合", "静音牌"),
        MonsterTemplate(11, "剥皮匠", "有机", 44, 54, "破甲", "护盾", "保持护盾", "护具素材"),
        MonsterTemplate(12, "低语者", "虚空", 38, 46, "噬理智", "沉默", "打断低语", "精神抗性"),
        MonsterTemplate(13, "潮汐怪", "有机", 50, 60, "群体", "排水", "控制水位", "生存牌"),
        MonsterTemplate(14, "灯下影", "首领", 220, 220, "熄灯", "光照", "维持视野", "首领遗物", true),
        MonsterTemplate(15, "无灯人", "虚空", 46, 56, "熄灯", "备用光源", "携带双光源", "照明装备"),
        MonsterTemplate(16, "墙面", "阈限", 60, 70, "伪装", "侦察", "先探路", "地图类"),
        MonsterTemplate(17, "腐蚀犬", "有机", 42, 50, "腐蚀", "净化", "及时净化", "抗性道具"),
        MonsterTemplate(18, "空壳", "虚空", 40, 48, "反击", "处决", "削血后处决", "稀有卡牌"),
        MonsterTemplate(19, "回声", "首领", 320, 320, "反转", "记忆", "记录并反制", "终局解锁", true),
        MonsterTemplate(20, "修补工", "工业", 36, 44, "回血", "打断", "优先击杀", "装备改造"),
        MonsterTemplate(21, "蜡像", "阈限", 32, 40, "蓄力", "火焰", "逼其移动", "蜡材"),
        MonsterTemplate(22, "播音员", "工业", 30, 38, "召唤", "静音", "切断广播", "信息类"),
        MonsterTemplate(23, "卷帘人", "工业", 40, 48, "封锁", "强制位移", "破坏卷帘", "移动牌"),
        MonsterTemplate(24, "潮湿者", "有机", 38, 46, "吸血", "干燥", "火烤", "治疗素材"),
        MonsterTemplate(25, "拾荒团", "人形", 34, 42, "伏击", "金币", "花钱买路", "金币与装备"),
        MonsterTemplate(26, "守夜人", "人形", 44, 52, "反伤", "谈判", "对话避免战斗", "情报"),
        MonsterTemplate(27, "钟摆", "虚空", 36, 44, "时停", "打断", "打乱节奏", "时间类卡牌"),
        MonsterTemplate(28, "缝合体", "有机", 56, 66, "再生", "断肢", "部位破坏", "稀有素材"),
        MonsterTemplate(29, "镜中人", "虚空", 42, 50, "复制", "弃牌", "精简牌组", "复制类卡牌"),
        MonsterTemplate(30, "巢母", "首领", 260, 260, "召唤", "火焰", "清卵后输出", "首领遗物", true),
        MonsterTemplate(31, "蜡泪", "有机", 30, 38, "减速", "低温", "控制速度", "减速道具"),
        MonsterTemplate(32, "缝口者", "有机", 40, 48, "静默", "物理打断", "保留攻击牌", "静音抗性"),
        MonsterTemplate(33, "影商", "人形", 28, 36, "偷窃", "契约", "拒绝交易", "稀有卡牌"),
        MonsterTemplate(34, "拾音者", "工业", 34, 42, "反击", "静音", "安静通过", "情报"),
        MonsterTemplate(35, "巨像", "首领", 300, 300, "践踏", "关节", "集中破坏", "首领遗物", true),
        MonsterTemplate(36, "白噪", "虚空", 38, 46, "干扰", "静音", "快速结束", "抽牌类"),
        MonsterTemplate(37, "灯蛾", "阈限", 28, 36, "自爆", "黑暗", "关灯诱杀", "照明素材"),
        MonsterTemplate(38, "收容体", "工业", 50, 60, "封锁", "破坏容器", "打破容器", "装备"),
        MonsterTemplate(39, "无面群", "虚空", 44, 52, "群集", "群攻", "群体清场", "群体卡牌")
    )

    fun byName(name: String): MonsterTemplate? = all.firstOrNull { it.name == name }
    fun boss(name: String): MonsterTemplate = all.first { it.name == name && it.boss }
    fun random(level: Int): MonsterTemplate {
        val pool = all.filter { !it.boss }
        return pool[(level * 7 + (0..pool.size).random()) % pool.size]
    }
}
