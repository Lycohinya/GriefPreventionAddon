package com.tinyyana.griefPreventionAddon.gui

import org.bukkit.configuration.file.YamlConfiguration
import org.junit.jupiter.api.Test
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class RulesLayoutTest {

    @Test
    fun `固定格位互不重疊且避開左欄與分隔欄`() {
        val cells = RulesLayout.SCOPE + RulesLayout.CATEGORY + RulesLayout.ITEMS + RulesLayout.SELECTED +
            RulesLayout.LOCAL + RulesLayout.EFFECTIVE + RulesLayout.ALLOW + RulesLayout.DENY + RulesLayout.INHERIT +
            listOf(
                RulesLayout.BACK, RulesLayout.ADMIN, RulesLayout.RESET, RulesLayout.PREVIOUS, RulesLayout.INDICATOR,
                RulesLayout.NEXT, RulesLayout.NEXT_CATEGORY, RulesLayout.HELP, RulesLayout.CLOSE,
            )
        assertEquals(cells.size, cells.toSet().size)
        assertTrue(cells.none { it < 45 && it % 9 <= 1 })
        assertEquals(14, RulesLayout.PER_PAGE)
        assertEquals(47, RulesLayout.RESET)
    }

    @Test
    fun `選單只認普通左鍵 三態靠按鈕`() {
        val source = File("src/main/kotlin/com/tinyyana/griefPreventionAddon/gui/ClaimMenu.kt").readText(Charsets.UTF_8)
        assertTrue("if (click != ClickType.LEFT) return" in source)
        assertTrue("isRightClick" !in source && "SHIFT_LEFT" !in source)
    }

    @Test
    fun `兩個語系都有新的文字`() {
        for (lang in listOf("zh_TW", "en_US")) {
            val yaml = YamlConfiguration.loadConfiguration(File("src/main/resources/languages/messages_$lang.yml"))
            for (key in listOf(
                "rules.scope-name", "rules.category-next", "rules.button-name", "rules.already", "rules.reset-nothing",
                "members.scope-name", "manage.spawn-set-name", "manage.spawn-clear-name", "confirm.clear-spawn-name", "band.everyone",
            )) {
                assertNotNull(yaml.getString("menu.$key"), "$lang menu.$key")
            }
        }
    }
}
