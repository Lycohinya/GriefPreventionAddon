package com.tinyyana.griefPreventionAddon.gui

import com.tinyyana.griefPreventionAddon.policy.ClaimFlags
import com.tinyyana.lycoLib.icon.LycoIcons
import com.tinyyana.lycoLib.ui.PanelGlyphs
import org.bukkit.Material
import org.bukkit.configuration.file.YamlConfiguration
import java.io.File
import java.io.InputStreamReader
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** 清單頁與設定頁分開、題名牌只有純文字、圖示代號都存在且不用貼圖自帶綠橫條的那一顆。 */
class MenuSafetyTest {
    @Test
    fun `只有挑地的兩頁是清單頁`() {
        assertEquals(listOf(MenuPage.SCOPES, MenuPage.MY_CLAIMS), MenuPage.entries.filter { it.isList })
    }

    @Test
    fun `清單從第 0 列排起 五列都有底片`() {
        val cell = Cell("section_home_land", Material.GRASS_BLOCK, "#125")
        val controls = PlateLayout.rows(List(PlateLayout.LIST_ROWS_PER_PAGE) { cell to "16×16" }, firstRow = 0)
        assertEquals(listOf(0, 1, 2, 3, 4), controls.map { it.row })
        PlateLayout.paint(controls).plates.forEach { assertTrue(PanelGlyphs.has(it.id), "缺底片 ${it.id}") }
    }

    private fun messages(code: String) =
        InputStreamReader(javaClass.getResourceAsStream("/languages/messages_$code.yml")!!, Charsets.UTF_8)
            .use { YamlConfiguration.loadConfiguration(it) }

    @Test
    fun `總覽第五列顯示全部花域和含目前花域的總數，清單標題不變`() {
        val zh = messages("zh_TW")
        val name = assertNotNull(zh.getString("menu.overview.mine-name"))
        val count = assertNotNull(zh.getString("menu.label.mine-status")).replace("{count}", "2")
        val cell = Cell("home", Material.OAK_DOOR, name)
        val row = PlateLayout.Control(PlateLayout.Kind.ROW, 4, 0, cell, status = count)
        val words = PlateLayout.paint(listOf(row)).words.map { it.words }
        assertEquals(listOf("全部花域", "2 塊"), words)
        assertFalse("我的其他花域" in name)
        assertEquals("我的花域", zh.getString("menu.page.mine"))

        val en = messages("en_US")
        assertEquals("All my claims", PlateLayout.plain(assertNotNull(en.getString("menu.overview.mine-name"))))
        assertEquals("My claims", en.getString("menu.page.mine"))
    }

    @Test
    fun `題名牌的頁名沒有樣式標籤`() {
        listOf("zh_TW", "en_US").forEach { code ->
            val messages = messages(code)
            listOf("mine", "scopes").forEach {
                val name = assertNotNull(messages.getString("menu.page.$it"), "$code $it")
                assertFalse('<' in name, "$code $name")
            }
        }
        assertEquals("我的花域", PlateLayout.plain("<color:#ffb7d5><bold>我的花域</bold></color>"))
    }

    @Test
    fun `選單用到的圖示代號都存在`() {
        val literal = Regex("(?:Cell\\(\\s*|iconId\\s*=\\s*)\"([a-z0-9_]+)\"")
        val used = File("src/main/kotlin").walk().filter { it.extension == "kt" }
            .flatMap { file -> literal.findAll(file.readText()).map { it.groupValues[1] } }
            .toSet() + ClaimFlags.ALL.map { it.iconId }
        assertTrue(used.size > 10)
        used.forEach {
            assertNotNull(LycoIcons.material(it), "沒有這個圖示:$it")
            assertNotEquals("claim", it)
        }
    }
}
