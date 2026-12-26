package com.backrooms.cardjourney

/** 双端共用文本层：语言切换不改变存档与卡牌 id。 */
object L10n {
    fun isEn(language: String) = language == "en"
    fun tr(language: String, zh: String, en: String) = if (isEn(language)) en else zh

    private val words = mapOf(
        "开始 · 前室教学" to "Start · Prologue", "继续" to "Continue", "选项" to "Options", "退出" to "Exit",
        "更新公告" to "Update News", "游玩教程" to "Tutorial", "小游戏 · 记忆回廊" to "Minigame · Memory Hall",
        "返回主菜单" to "Back to Menu", "返回" to "Back", "关闭" to "Close", "菜单" to "Menu",
        "结束回合" to "End Turn", "手牌" to "Hand", "背包" to "Backpack", "生命" to "HP", "理智" to "Sanity",
        "金币" to "Coins", "进度" to "Progress", "行动力" to "AP", "护盾" to "Shield", "闪避" to "Dodge",
        "幸运" to "Luck", "管理员面板" to "Admin Panel", "管理员" to "Admin", "创造怪物" to "Spawn Monster",
        "销毁怪物" to "Remove Monster", "跳关" to "Jump to Stage", "召唤 NPC" to "Summon NPC",
        "直接通关本关" to "Clear Stage", "回满生命 / 理智" to "Restore HP / Sanity", "金币 +100" to "Coins +100",
        "退出管理员" to "Exit Admin", "未解锁" to "Locked", "选择角色" to "Choose Character",
        "音乐音量" to "Music Volume", "音效音量" to "SFX Volume", "界面亮度" to "Brightness",
        "动画" to "Animation", "语言" to "Language", "分辨率" to "Resolution", "功率" to "Power Mode",
        "屏幕" to "Display", "窗口" to "Windowed", "全屏窗口" to "Borderless", "全屏" to "Fullscreen",
        "省电" to "Battery Saver", "均衡" to "Balanced", "画质" to "Quality", "开" to "On", "关" to "Off",
        "无" to "None", "破甲" to "Armor Pierce", "狂暴" to "Berserk", "连击" to "Combo", "吸血" to "Leech",
        "回血" to "Regen", "再生" to "Regenerate", "反伤" to "Thorns", "自爆" to "Explode",
        "分裂" to "Split", "群集" to "Swarm", "尖啸" to "Screech", "噬理智" to "Mind Eater",
        "噬魂" to "Soul Eater", "腐蚀" to "Corrosion", "恐惧" to "Fear", "静默" to "Silence",
        "召唤" to "Summon", "护盾" to "Shield", "撕裂" to "Rend", "献祭" to "Sacrifice", "赌徒" to "Gambler",
        "连锁" to "Chain", "转化" to "Convert", "共鸣" to "Resonance", "处决" to "Execute", "诅咒" to "Curse",
        "攻击" to "Attack", "防御" to "Defend", "强化" to "Buff", "削弱" to "Debuff", "召唤" to "Summon", "特殊" to "Special",
        "配额" to "Quota", "撤离" to "Extract", "抽牌堆" to "Draw", "弃牌堆" to "Discard", "消耗堆" to "Exhaust",
        "前室" to "Foyer", "现实" to "Reality", "灯下影" to "Lamp Shade", "巢母" to "Broodmother", "巨像" to "Colossus", "回声" to "Echo",
        "武器" to "Weapon", "护甲" to "Armor", "随身装备" to "Relic", "遗物" to "Relic",
        "熵增" to "Entropy", "坚壁" to "Bulwark", "疾行" to "Sprint", "时停" to "Time Stop", "回溯" to "Rewind",
        "净化" to "Purify", "回响" to "Echo", "掠夺" to "Plunder", "议价" to "Haggle", "巧手" to "Deft",
        "藏匿" to "Stash", "常见" to "Common", "少见" to "Uncommon", "稀有" to "Rare", "传说" to "Legendary",
        "徘徊者" to "Wanderer", "剥皮匠" to "Skinner", "低语者" to "Whisperer", "潮汐怪" to "Tide Thing",
        "灯下影" to "Lamp Shade", "无灯人" to "Lightless", "墙面" to "The Wall", "腐蚀犬" to "Corrosion Hound",
        "空壳" to "Husk", "回声" to "Echo", "窃皮者" to "Skin Thief", "猎犬" to "Hound", "笑魇" to "Nightmare",
        "自爆体" to "Bomber", "破甲者" to "Breaker", "噬魂者" to "Soul Eater", "深渊首领" to "Abyss Lord",
        "血月" to "Blood Moon", "低语回廊" to "Whispering Hall", "贪婪商人" to "Greedy Merchant",
        "迷雾" to "Fog", "静电干扰" to "Static",
        "食用牌" to "Food", "休息牌" to "Rest", "功能牌" to "Utility", "战斗牌" to "Attack",
        "防御牌" to "Defense", "移动牌" to "Movement", "精神牌" to "Mental", "交易牌" to "Trade"
    )

    val adjectives = mapOf(
        "微弱" to "Faint", "普通" to "Plain", "精良" to "Fine", "优秀" to "Superior", "稀有" to "Rare",
        "史诗" to "Epic", "传说" to "Legendary", "神秘" to "Mystic", "陈旧" to "Worn", "崭新" to "Pristine",
        "破损" to "Broken", "精巧" to "Precise", "原始" to "Primal", "强化" to "Reinforced", "腐蚀" to "Corroded",
        "闪光" to "Shining", "寂静" to "Silent", "温暖" to "Warm", "冰冷" to "Frozen", "狂热" to "Frenzied",
        "冷静" to "Calm", "贪婪" to "Greedy", "希望" to "Hopeful", "绝望" to "Hopeless", "虚空" to "Void"
    )
    val nouns = mapOf(
        "罐头" to "Can", "面包" to "Bread", "饼干" to "Cracker", "牛奶" to "Milk", "肉干" to "Jerky",
        "蘑菇" to "Mushroom", "糖果" to "Candy", "热汤" to "Soup", "苹果" to "Apple", "巧克力" to "Chocolate",
        "睡袋" to "Sleeping Bag", "折叠床" to "Cot", "旧沙发" to "Sofa", "毛毯" to "Blanket", "帐篷" to "Tent",
        "吊床" to "Hammock", "靠椅" to "Chair", "枕头" to "Pillow", "地铺" to "Bedroll", "休息室" to "Lounge",
        "钥匙" to "Key", "手电筒" to "Flashlight", "地图" to "Map", "扳手" to "Wrench", "电池" to "Battery",
        "绳索" to "Rope", "打火机" to "Lighter", "胶带" to "Tape", "撬棍" to "Crowbar", "探测器" to "Detector",
        "铁棍" to "Pipe", "匕首" to "Dagger", "斧头" to "Axe", "棒球棍" to "Bat", "钢管" to "Steel Rod",
        "电击器" to "Stunner", "长矛" to "Spear", "锤子" to "Hammer", "菜刀" to "Cleaver", "弩" to "Crossbow",
        "护甲" to "Armor", "盾牌" to "Shield", "头盔" to "Helmet", "掩体" to "Cover", "绷带" to "Bandage",
        "防毒面具" to "Gas Mask", "护目镜" to "Goggles", "铁板" to "Plate", "护腕" to "Bracer", "防护服" to "Suit",
        "跑鞋" to "Runners", "滑铲" to "Slide", "翻滚" to "Roll", "冲刺" to "Dash", "钩索" to "Grapple",
        "闪现" to "Blink", "电梯卡" to "Lift Card", "通风管" to "Vent", "传送符" to "Teleport", "跳板" to "Springboard",
        "冥想" to "Meditation", "祈祷" to "Prayer", "回忆" to "Memory", "音乐" to "Music", "日记" to "Diary",
        "照片" to "Photo", "安慰" to "Comfort", "催眠" to "Hypnosis", "信念" to "Conviction", "微笑" to "Smile",
        "硬币" to "Coin", "钱包" to "Wallet", "贩卖机" to "Vending Machine", "以物易物" to "Barter", "折扣券" to "Coupon",
        "走私货" to "Contraband", "黑市券" to "Black Market Ticket", "典当票" to "Pawn Ticket", "小费" to "Tip", "保险箱" to "Safe"
    )

    fun text(language: String, value: String): String {
        if (!isEn(language)) return value
        words[value]?.let { return it }
        var out = value
        for ((zh, en) in words) out = out.replace(zh, en)
        return out
    }

    fun cardName(language: String, name: String): String {
        if (!isEn(language)) return name
        for ((zh, en) in adjectives) if (name.startsWith(zh)) {
            val noun = name.removePrefix(zh)
            return en + " " + (nouns[noun] ?: noun)
        }
        return name
    }

    fun category(language: String, category: CardCategory) = text(language, category.label)
    fun rarity(language: String, rarity: String) = text(language, rarity)
    fun skill(language: String, skill: String) = text(language, skill)

    fun cardDesc(language: String, c: Card): String {
        if (!isEn(language)) return c.desc
        val base = when (c.category) {
            CardCategory.FOOD -> "Restore ${c.v1} HP and ${c.v2} sanity"
            CardCategory.REST -> "Restore ${c.v1} HP and +${c.v2} AP"
            CardCategory.UTILITY -> "+${c.v1} progress, +${c.v2} coins"
            CardCategory.COMBAT -> "Deal ${c.v1} damage, +${c.v2} progress"
            CardCategory.DEFENSE -> "+${c.v1} shield, restore ${c.v2} HP"
            CardCategory.MOVEMENT -> "+${c.v1} progress, dodge ${c.v2} turns"
            CardCategory.MENTAL -> "Restore ${c.v1} sanity, +${c.v2} progress"
            CardCategory.TRADE -> "+${c.v1} coins, +${c.v2} progress"
        }
        return (if (c.skill.isNotEmpty()) skill(language, c.skill) + ": " else "") + base +
            (if (c.luck > 0) " · Luck ${c.luck}" else "")
    }

    fun page(language: String, index: Int): Tutorial.Page {
        if (!isEn(language)) return Tutorial.pages[index]
        val tabs = listOf("1 Prologue", "2 Controls", "3 Combat", "4 Cards", "5 Equipment", "6 Settings")
        val titles = listOf("Learn the controls in the real world", "How a turn works", "Read every monster at a glance",
            "Card mechanics and trade-offs", "Merchants, equipment and events", "Options, shortcuts and gamepads")
        val bodies = listOf(
            listOf("New runs begin in the Foyer, the real world before the Backrooms. It is a safe two-monster tutorial.",
                "HP is at the top left and sanity at the top right. Both refill in the Foyer, so experiment freely.",
                "Tap an attack card, then tap the large preview itself to play it. You can cancel by tapping elsewhere.",
                "Clearing the Foyer takes you directly to Level 0; every control is the same there."),
            listOf("Monsters wait until you press End Turn. Their intent is always visible before they act.",
                "After resolution, turn +1, AP refills, and you draw back up to five cards. Empty piles reshuffle.",
                "Each card shows an AP cost. Attack, defense and utility cards share the same action economy.",
                "Each layer has an encounter quota. Clearing it and the field advances the layer; you may extract early for partial rewards.",
                "HP, sanity and coins carry between layers. Only a new run or the Foyer refills them."),
            listOf("Each monster shows its name, HP, attack and intent. The selected target has a gold outline.",
                "Incoming damage is shown above the hand. Shield absorbs damage unless part of the attack pierces armor.",
                "Attack, defend, buff, debuff, drain and summon intents use distinct labels and colors.",
                "Bosses change phase as HP falls and reveal their next intent before acting.",
                "Damaged monsters roar and shake. Red damage numbers confirm the hit."),
            listOf("The card pool contains 240 designed cards in eight categories. Costs are AP, not shop prices.",
                "Exhaust cards leave the deck for the run. Draw effects can chain, but an empty deck cycles your discard pile.",
                "Mechanics include Pierce, Execute, Leech, Thorns, Split, Shield, Dodge and Curse; read the preview before spending AP.",
                "Cards bought from merchants go into your discard pile. The deck limit is 36 cards.",
                "Use the pile counters to plan combos instead of spending your whole hand at random."),
            listOf("Equipment has three slots: weapon, armor and relic. Buying a same-slot item replaces the old one with a 30% refund.",
                "You can recover equipped items from the backpack for 35% of their price.",
                "Events always offer three choices with visible costs and outcomes. Leaving a merchant ends the current turn.",
                "Infinite mode can trigger extra events and anomalies. Four bosses appear at levels 8, 16, 24 and 30.",
                "Boss relics are permanent run items and remain visible in your equipment slots."),
            listOf("Options include music, SFX, brightness, power, resolution, Chinese/English and animation.",
                "Desktop display modes: Borderless, Fullscreen and Windowed. Alt+Enter also toggles fullscreen.",
                "Desktop keys: 1-9 cards, Q/E target, Space end turn, B backpack, M menu, T tutorial, F11 fullscreen, Esc back, X extract.",
                "Gamepad auto-connects on desktop and mobile. A confirm/play, B back/menu, X preview, Y end turn.",
                "L1/L2 and R1/R2 mean left/right shoulder, row 1/2. Turning animation off also stops movement effects.")
        )
        return Tutorial.Page(tabs[index], titles[index], bodies[index])
    }
}
