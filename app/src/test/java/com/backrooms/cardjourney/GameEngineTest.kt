package com.backrooms.cardjourney

import org.junit.Assert.*
import org.junit.Test

/** 1.0 核心规则回归：内容规模、牌组、伤害、商店、事件、存档与关卡。 */
class GameEngineTest {
    private fun e(seed: Long = 42L) = GameEngine().apply { newGame(characters[0], seed) }
    private fun attack(name: String = "测试攻击", damage: Int = 12, exhaust: Boolean = false) =
        Card(900001, name, CardCategory.COMBAT, damage, 3, 1, "测试", exhaust = exhaust)

    @Test fun `卡池为八类各三十张且编号唯一`() {
        assertEquals(240, CardLibrary.all.size)
        assertEquals(240, CardLibrary.all.map { it.id }.toSet().size)
        assertEquals(8, CardLibrary.all.map { it.category }.distinct().size)
        CardCategory.values().forEach { c -> assertEquals(30, CardLibrary.all.count { it.category == c }) }
        assertTrue(CardLibrary.all.all { it.cost >= 0 && it.price > 0 })
    }

    @Test fun `四十种怪物与四个首领齐全`() {
        assertEquals(40, MonsterLibrary.all.size)
        assertEquals(4, MonsterLibrary.all.count { it.boss })
        assertEquals(setOf("灯下影", "巢母", "巨像", "回声"), MonsterLibrary.all.filter { it.boss }.map { it.name }.toSet())
    }

    @Test fun `三十一层主线与四个首领层正确`() {
        assertEquals(31, StageLibrary.stages.size)
        assertEquals(listOf(8, 16, 24, 30), StageLibrary.stages.filter { it.goal == GoalType.BOSS }.map { it.index })
        assertEquals("前室 · 现实", StageLibrary.prologue.name)
    }

    @Test fun `新局先进入前室并抽五张`() {
        val g = e()
        assertTrue(g.prologue)
        assertEquals(GameEngine.HAND_TARGET, g.hand.size)
        assertEquals(GameEngine.HAND_TARGET, g.hand.size)
        assertTrue(g.monsters.isNotEmpty())
    }

    @Test fun `攻击消耗行动力并进入弃牌堆`() {
        val g = e(); g.monsters.clear(); g.hand.clear(); g.hand.add(attack()); g.ap = 3
        assertTrue(g.playCard(0))
        assertEquals(2, g.ap)
        assertEquals(1, g.discardPile.size)
        assertTrue(g.hand.isEmpty())
    }

    @Test fun `消耗牌进入消耗堆且不参与洗回`() {
        val g = e(); g.monsters.clear(); g.hand.clear(); g.hand.add(attack(exhaust = true)); g.ap = 3
        assertTrue(g.playCard(0))
        assertEquals(1, g.exhaustPile.size)
        assertEquals(0, g.discardPile.size)
    }

    @Test fun `抽牌堆为空时自动洗回弃牌堆`() {
        val g = e(); g.hand.clear(); g.drawPile.clear(); g.discardPile.add(attack())
        g.drawCards(1)
        assertEquals(1, g.hand.size)
        assertTrue(g.discardPile.isEmpty())
    }

    @Test fun `普通伤害先扣盾而破甲伤害独立穿盾`() {
        val g = e(); g.hp = 100; g.shield = 30; g.monsters.clear()
        g.monsters.add(Monster("普通", 99, 99, 10, "普通"))
        g.monsters.add(Monster("破甲", 99, 99, 10, "破甲"))
        g.beginTurnEnd(); g.finishTurnEnd()
        assertEquals(20, g.shield)
        assertEquals(90, g.hp)
    }

    @Test fun `买卡进入牌组且不占用当前手牌`() {
        val g = e(); g.coins = 999; g.hand.clear(); g.offerCards.clear()
        val c = CardLibrary.all.first().copy(price = 2)
        g.offerCards.add(c)
        val deckBefore = g.deck.size
        assertEquals(0, g.buyOffer(0))
        assertEquals(deckBefore, g.deck.size)
        assertEquals(1, g.discardPile.size)
        assertTrue(g.hand.isEmpty())
    }

    @Test fun `牌组达到三十六张后拒绝买卡`() {
        val g = e(); g.coins = 999; g.offerCards.clear()
        g.deck.clear(); repeat(36) { g.deck.add(attack()) }
        g.offerCards.add(CardLibrary.all.first().copy(price = 1))
        assertEquals(4, g.buyOffer(0))
    }

    @Test fun `同槽装备购买自动替换并回收三成`() {
        val g = e(); g.coins = 999; g.merchantStock.clear()
        val old = Equipment(990001, "旧武器", EquipSlot.WEAPON, 1, 0, "旧", 100)
        val next = Equipment(990002, "新武器", EquipSlot.WEAPON, 4, 0, "新", 20)
        g.equipment.add(old); g.merchantStock.add(next)
        val before = g.coins
        assertEquals(0, g.buyEquipment(0))
        assertEquals(1, g.equipment.size)
        assertEquals("新武器", g.equipment.single().name)
        assertEquals(before - 20 + 30, g.coins)
    }

    @Test fun `主动回收装备返还三五折`() {
        val g = e(); g.equipment.add(Equipment(990003, "护甲", EquipSlot.ARMOR, 0, 2, "测试", 100))
        val before = g.coins
        assertEquals(35, g.sellEquipment(0))
        assertEquals(before + 35, g.coins)
    }

    @Test fun `离开商人会结束当前回合`() {
        val g = e(); g.merchantVisitActive = true; g.pendingMerchant = true
        val turn = g.turn
        assertTrue(g.leaveMerchant())
        assertEquals(turn + 1, g.turn)
    }

    @Test fun `事件固定提供三个可见选项并正确结算`() {
        val g = e(); val ev = g.allEvents.first(); g.activeEvent = ev
        assertEquals(3, ev.options.size)
        val before = g.coins
        g.resolveEvent(1)
        assertEquals(before + ev.options[1].coin, g.coins)
        assertNull(g.activeEvent)
    }

    @Test fun `撤离保留部分奖励并标记通关`() {
        val g = e(); g.progress = 40
        val before = g.coins
        assertTrue(g.extract())
        assertTrue(g.cleared)
        assertTrue(g.extractionUsed)
        assertTrue(g.coins > before)
    }

    @Test fun `撤离奖励只结算一次且能推进前室`() {
        val g = e(); g.progress = 40
        val before = g.coins
        assertTrue(g.extract())
        val after = g.coins
        assertEquals(after - before, g.earnedClearReward())
        assertFalse(g.extract())
        assertEquals(after, g.coins)
        assertTrue(g.cleared)
        g.advance()
        assertFalse(g.prologue)
        assertEquals(0, g.levelIndex)
        assertFalse(g.cleared)
    }

    @Test fun `前室通关后必须推进到第零层`() {
        val g = e()
        assertTrue(g.prologue)
        g.adminEndStage()
        assertTrue(g.cleared)
        g.advance()
        assertFalse(g.prologue)
        assertEquals(0, g.levelIndex)
        assertFalse(g.cleared)
    }

    @Test fun `已清场存档继续不会重新刷怪`() {
        val g = e(); g.adminKillAll()
        assertTrue(g.cleared)
        val restored = GameEngine()
        assertTrue(restored.restoreSave(g.exportSave()))
        assertTrue(restored.cleared)
        assertTrue(restored.monsters.isEmpty())
    }

    @Test fun `存档保留牌组各堆装备与金币`() {
        val g = e(); g.coins = 77; g.hand.clear(); g.drawPile.clear(); g.discardPile.clear(); g.exhaustPile.clear()
        val cards = CardLibrary.all.take(4)
        g.hand.add(cards[0]); g.drawPile.add(cards[1]); g.discardPile.add(cards[2]); g.exhaustPile.add(cards[3])
        g.equipment.add(EquipmentLibrary.all.first())
        val restored = GameEngine()
        assertTrue(restored.restoreSave(g.exportSave()))
        assertEquals(77, restored.coins)
        assertEquals(listOf(cards[0].name), restored.hand.map { it.name })
        assertEquals(listOf(cards[1].name), restored.drawPile.map { it.name })
        assertEquals(listOf(cards[2].name), restored.discardPile.map { it.name })
        assertEquals(listOf(cards[3].name), restored.exhaustPile.map { it.name })
        assertEquals(1, restored.equipment.size)
    }

    @Test fun `首领四阶段意图随血量变化`() {
        val g = e(); val m = Monster("回声", 100, 100, 10, "", IntentType.ATTACK, true)
        assertEquals(1, g.bossPhase(m))
        m.hp = 60; assertEquals(2, g.bossPhase(m))
        m.hp = 30; assertEquals(3, g.bossPhase(m))
        m.hp = 10; assertEquals(4, g.bossPhase(m))
    }

    @Test fun `管理员可跳转全部三十一层`() {
        val g = e()
        for (i in 0..30) { g.adminJumpTo(i); assertEquals(i, g.levelIndex) }
    }

    @Test fun `旧版属性存档可以迁移到新规则`() {
        val g = GameEngine()
        val ok = g.restoreSave("v=1\nlevel=2\nhp=80\nmaxHp=100\nsanity=70\ncoins=30\nturn=3\nap=2\nchar=0\nhand=1\nmon=\n")
        assertTrue(ok)
        assertEquals(2, g.levelIndex)
        assertEquals(80, g.hp)
        assertTrue(g.drawPile.isNotEmpty())
    }
}
