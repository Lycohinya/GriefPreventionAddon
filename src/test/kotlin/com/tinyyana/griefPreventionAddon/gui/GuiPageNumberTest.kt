package com.tinyyana.griefPreventionAddon.gui

import com.tinyyana.lycoLib.ui.PanelText
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** 底欄頁碼:寫得下、以第 4 欄為中心,而且標題文字仍排在最後。 */
class GuiPageNumberTest {
    @Test
    fun `寬度足夠且置中於第4欄`() {
        assertTrue(GuiPageNumber.SPAN >= 28)
        // 第 4 欄左緣 71、寬 18
        assertEquals(4 * 18 - 1 + 9, GuiPageNumber.LEFT + GuiPageNumber.SPAN / 2)
        listOf("1/2", "10/12", "99/99").forEach { assertTrue(PanelText.width(it) <= GuiPageNumber.SPAN, it) }
    }

    @Test
    fun `插在標題文字之前`() {
        val title = Component.empty().append(Component.text("底圖")).append(Component.text("標題"))
        val out = GuiPageNumber.insert(title, "10/12")
        assertEquals(3, out.children().size)
        assertEquals(Component.text("標題"), out.children().last())
        val drawn = PlainTextComponentSerializer.plainText().serialize(out.children()[1])
        assertEquals("10/12", drawn.filter { it.isDigit() || it == '/' || it == '…' })
    }

    @Test
    fun `沒有子元件的純文字標題原樣保留`() {
        val plain = Component.text("規則")
        assertEquals(plain, GuiPageNumber.insert(plain, "1/2"))
    }
}
