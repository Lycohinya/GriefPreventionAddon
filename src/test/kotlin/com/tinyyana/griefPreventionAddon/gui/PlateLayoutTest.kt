package com.tinyyana.griefPreventionAddon.gui

import com.tinyyana.griefPreventionAddon.gui.PlateLayout.Control
import com.tinyyana.griefPreventionAddon.gui.PlateLayout.Kind
import com.tinyyana.griefPreventionAddon.policy.ClaimFlags
import com.tinyyana.griefPreventionAddon.policy.FlagGroup
import com.tinyyana.griefPreventionAddon.policy.TriState
import com.tinyyana.lycoLib.ui.PanelGlyphs
import com.tinyyana.lycoLib.ui.PanelText
import org.bukkit.Material
import org.bukkit.configuration.file.YamlConfiguration
import java.io.InputStreamReader
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** 花域選單版面:具名頁籤、具名底片列、規則切換順序、兩個語系的短字都放得下。 */
class PlateLayoutTest {
    private fun lang(code: String) = InputStreamReader(javaClass.getResourceAsStream("/languages/messages_$code.yml")!!, Charsets.UTF_8)
        .use { YamlConfiguration.loadConfiguration(it) }

    private val zh = lang("zh_TW")
    private val click = MenuAction.Close

    private fun cell(name: String, action: MenuAction? = click) = Cell("claim", Material.PAPER, "<color:#ffb7d5><bold>$name</bold></color>", action = action)

    private fun tabs(selected: Int) = listOf("overview", "rules", "members", "manage").mapIndexed { i, key ->
        Control(Kind.TAB, 0, i * 2, cell(key, click.takeIf { i != selected }), label = zh.getString("menu.short.$key"), selected = i == selected)
    }

    private fun assertDrawable(painting: PlateLayout.Painting) {
        painting.plates.forEach { plate ->
            assertTrue(PanelGlyphs.has(plate.id), "缺底片 ${plate.id}")
            assertTrue(PanelGlyphs.has("ui_plate_${plate.family}_night_r${plate.row}"), "缺月版 ${plate.id}")
        }
        painting.words.forEach { assertTrue(PanelText.width(it.words) <= it.span, "${it.words} 超出 ${it.span}px") }
    }

    @Test
    fun `四個頁籤都寫名字 只有目前這一頁墊亮底片`() {
        val painting = PlateLayout.paint(tabs(selected = 1))
        assertDrawable(painting)
        assertEquals(listOf("總覽", "保護", "成員", "管理"), painting.words.map { it.words })
        assertEquals(listOf("ui_plate_row_r0", "ui_plate_tab_r0"), painting.plates.map { it.id })
        assertEquals(36, painting.plates.last().left)
    }

    @Test
    fun `選中底片兩側的字各讓開 不貼邊也不出界`() {
        (0..3).forEach { selected ->
            val painting = PlateLayout.paint(tabs(selected))
            val plate = painting.plates.last()
            painting.words.forEachIndexed { i, word ->
                val right = word.left + PanelText.width(word.words)
                if (i < selected) assertTrue(plate.left - right >= 3, "左側 ${word.words} 太貼")
                if (i > selected) assertTrue(word.left - (plate.left + 54) >= 3, "右側 ${word.words} 太貼")
                assertTrue(word.left >= 0 && right <= 162, "${word.words} 出界")
            }
        }
    }

    @Test
    fun `每條規則一列 名稱在左 狀態在右 整列都能按`() {
        val control = Control(Kind.ROW, 2, 0, cell("敵對生物"), label = "敵對生物", status = "預設允許", statusTone = PlateLayout.Tone.ALLOW)
        val painting = PlateLayout.paint(listOf(control))
        assertDrawable(painting)
        assertEquals(listOf("敵對生物", "預設允許"), painting.words.map { it.words })
        assertEquals(listOf("ui_plate_row_r2", "ui_plate_third_r2"), painting.plates.map { it.id })
        assertEquals((18..26).toList(), control.slots)
    }

    @Test
    fun `半寬按鈕兩兩一列 不能按的字變淡`() {
        val controls = PlateLayout.halves(
            listOf(cell("a") to "傳送", cell("b", action = null) to "設傳送點", cell("c") to "新增子花域"),
            firstRow = 2,
        )
        assertEquals(listOf(2 to 0, 2 to 5, 3 to 0), controls.map { it.row to it.column })
        val painting = PlateLayout.paint(controls)
        assertDrawable(painting)
        assertEquals(listOf("傳送", "設傳送點", "新增子花域"), painting.words.map { it.words })
        assertEquals(PlateLayout.Tone.MUTED, painting.words[1].tone)
    }

    @Test
    fun `權限三等分 目前那一顆打記號`() {
        val controls = listOf("建築", "容器", "通行").mapIndexed { i, name ->
            Control(Kind.SEGMENT, 2, PlateLayout.SEGMENT_COLUMNS[i], cell(name, click.takeIf { i != 0 }), label = name, selected = i == 0)
        }
        val painting = PlateLayout.paint(controls)
        assertDrawable(painting)
        assertEquals(listOf("▶ 建築", "容器", "通行"), painting.words.map { it.words })
    }

    @Test
    fun `規則切換第一下一定改變效果 三下回到原點`() {
        listOf(true, false).forEach { inherited ->
            val first = PlateLayout.nextState(TriState.INHERIT, inherited)
            assertEquals(if (inherited) TriState.DENY else TriState.ALLOW, first)
            val second = PlateLayout.nextState(first, inherited)
            assertEquals(if (inherited) TriState.ALLOW else TriState.DENY, second)
            assertEquals(TriState.INHERIT, PlateLayout.nextState(second, inherited))
        }
    }

    @Test
    fun `四個規則分類都有頁籤名稱 規則名稱放得下`() {
        assertEquals(4, FlagGroup.entries.size)
        val tabs = FlagGroup.entries.mapIndexed { i, group ->
            Control(Kind.TAB, 1, i * 2, cell(group.name), label = zh.getString("menu.category.${group.name.lowercase()}"), selected = i == 3)
        }
        assertDrawable(PlateLayout.paint(tabs))
        ClaimFlags.ALL.forEach { flag ->
            val name = zh.getString("flag.${flag.langKey}.name")!!
            assertTrue(PanelText.width(name) <= 5 * 18 - 12, "$name 被截")
        }
    }

    @Test
    fun `兩個語系的頁籤與按鈕字都放得下`() {
        listOf("zh_TW", "en_US").forEach { code ->
            val messages = lang(code)
            listOf("short", "category").forEach { section ->
                messages.getConfigurationSection("menu.$section")!!.getValues(false).values.forEach {
                    assertTrue(PanelText.width(it.toString()) <= 38, "$code $it")
                }
            }
            messages.getConfigurationSection("menu.label")!!.getValues(false).values.forEach {
                val words = it.toString().replace("{count}", "9")
                assertTrue(PanelText.width(words) <= 42, "$code $words")
            }
        }
    }
}
