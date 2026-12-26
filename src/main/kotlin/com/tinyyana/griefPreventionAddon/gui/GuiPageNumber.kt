package com.tinyyana.griefPreventionAddon.gui

import com.tinyyana.lycoLib.ui.PanelText
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextColor

/** 底欄第 4 欄中央的 `1/N`。畫在深色底條上,日夜同一個亮色。 */
internal object GuiPageNumber {
    /** 六列箱子的底欄。 */
    const val ROW = 5

    /** 以第 4 欄為中心、借左右兩欄的寬度,`10/12` 也不必截。 */
    const val LEFT = 3 * 18 - 1
    const val SPAN = 3 * 18

    val INK: TextColor = TextColor.color(0xFFFBEB)

    fun words(page: Int, pages: Int): String = "$page/$pages"

    /**
     * 把頁碼插進已經組好的標題。最後一個子元件是標題文字,它寫完不歸位游標,
     * 所以頁碼要排在它前面(底圖之後,才不會被蓋住)。
     */
    fun insert(title: Component, words: String): Component {
        val parts = title.children()
        if (parts.isEmpty()) return title
        val number = PanelText.centredIn(ROW, LEFT, SPAN, words, INK)
        return title.children(parts.dropLast(1) + number + parts.last())
    }
}
