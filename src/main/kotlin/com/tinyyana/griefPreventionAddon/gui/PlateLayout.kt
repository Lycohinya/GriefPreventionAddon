package com.tinyyana.griefPreventionAddon.gui

import com.tinyyana.griefPreventionAddon.policy.TriState
import com.tinyyana.lycoLib.ui.PanelText
import net.kyori.adventure.text.minimessage.MiniMessage
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer

/**
 * 花域選單的版面(純函式,不碰 Bukkit,可單元測試)。
 *
 * ```
 * row 0      頁籤:總覽/保護/成員/管理
 * row 1..4   具名底片列與按鈕(環境與保護頁的 row 1 是分類頁籤)
 * row 5      頁尾(返回/管理/重設/翻頁/說明/關閉)
 * ```
 * 每個可按的東西都有寫在底片上的名字;沒有資源包時同一個控制項是一顆有名稱的物品。
 */
object PlateLayout {
    const val TAB_ROW = 0
    /** 一般頁面的內容列。 */
    val CONTENT_ROWS = 1..4
    const val FOOTER_ROW = 5
    const val ROWS_PER_PAGE = 4
    /** 清單頁沒有頁籤,第 0 列也放內容。 */
    const val LIST_ROWS_PER_PAGE = 5
    const val RULES_PER_PAGE = 3
    const val HALVES_PER_PAGE = ROWS_PER_PAGE * 2
    val HALF_COLUMNS = listOf(0, 5)
    val SEGMENT_COLUMNS = listOf(0, 3, 6)

    enum class Kind(val width: Int) { TAB(2), ROW(9), HALF(4), SEGMENT(3) }

    enum class Tone(val day: Int, val night: Int) {
        BODY(0x43172A, 0xFFF9E9),
        MUTED(0x8A6F78, 0xB8AFC9),
        ALLOW(0x1A6A5E, 0x82ECCD),
        DENY(0xA8322A, 0xFFAA9C),
        BAR(0xFFFBEB, 0xFFFBEB),
    }

    /** 一個控制項。[label] 省略時取 [cell] 名稱去掉樣式;[status] 是整列右側的狀態字。 */
    data class Control(
        val kind: Kind,
        val row: Int,
        val column: Int,
        val cell: Cell,
        val label: String? = null,
        val status: String = "",
        val statusTone: Tone = Tone.BODY,
        val selected: Boolean = false,
    ) {
        val slots: List<Int> get() = (0 until kind.width).map { row * 9 + column + it }
        /** 放圖示(沒有資源包時放物品)的那一格。 */
        val iconSlot: Int get() = slots.first()
        /** 有資源包時這一格要不要畫圖示;頁籤與三等分鈕只有字。 */
        val showsIcon: Boolean get() = kind == Kind.ROW || kind == Kind.HALF
    }

    /** `ui_plate_{family}_r{row}`,左緣在第 [column] 欄再偏移 [dx] px。 */
    data class Plate(val family: String, val row: Int, val column: Int, val dx: Int = 0) {
        val id: String get() = "ui_plate_${family}_r$row"
        val left: Int get() = column * CELL - 1 + dx
    }

    data class Words(val row: Int, val left: Int, val span: Int, val words: String, val tone: Tone)

    data class Painting(val plates: List<Plate>, val words: List<Words>)

    /** 一列整寬的控制項依序排進內容列;[page] 是已經切好的那一頁。 */
    fun rows(page: List<Pair<Cell, String>>, firstRow: Int = CONTENT_ROWS.first): List<Control> =
        page.mapIndexed { i, (cell, status) -> Control(Kind.ROW, firstRow + i, 0, cell, status = status) }

    /** 半寬按鈕兩兩一列。 */
    fun halves(page: List<Pair<Cell, String>>, firstRow: Int = CONTENT_ROWS.first): List<Control> =
        page.mapIndexed { i, (cell, label) -> Control(Kind.HALF, firstRow + i / 2, HALF_COLUMNS[i % 2], cell, label = label) }

    /**
     * 按一下規則列會改成什麼。三態照樣都走得到,而且第一下一定改變實際效果:
     * 繼承 → 與繼承值相反 → 與繼承值相同(明確寫下)→ 繼承。
     */
    fun nextState(local: TriState, inheritedAllowed: Boolean): TriState {
        val same = if (inheritedAllowed) TriState.ALLOW else TriState.DENY
        val opposite = if (inheritedAllowed) TriState.DENY else TriState.ALLOW
        return when (local) {
            TriState.INHERIT -> opposite
            opposite -> same
            else -> TriState.INHERIT
        }
    }

    fun paint(controls: List<Control>, measure: (String) -> Int = PanelText::width): Painting {
        val plates = mutableListOf<Plate>()
        val words = mutableListOf<Words>()
        controls.filter { it.kind == Kind.TAB }.map { it.row }.distinct().forEach { plates += Plate("row", it, 0) }
        for (c in controls) {
            val label = c.label ?: plain(c.cell.name)
            val left = c.column * CELL - 1
            val ink = when {
                c.selected -> Tone.BODY
                c.cell.action == null && (c.kind == Kind.HALF || c.kind == Kind.SEGMENT) -> Tone.MUTED
                else -> Tone.BODY
            }
            fun centered(text: String, from: Int, width: Int, tone: Tone, pad: Int = PAD) {
                val span = width - pad * 2
                val fitted = fit(text, span, measure)
                words += Words(c.row, from + pad + (span - measure(fitted)) / 2, span, fitted, tone)
            }
            when (c.kind) {
                Kind.TAB -> {
                    if (c.selected) plates += Plate("tab", c.row, c.column, dx = 1)
                    // 選中頁籤的底片比兩格寬,字的中心跟著底片走
                    // 旁邊沒選的字往外讓,才不會貼著亮底片的邊
                    val selected = controls.firstOrNull { it.kind == Kind.TAB && it.row == c.row && it.selected }
                    val nudge = when {
                        selected == null || c.selected -> 0
                        c.column < selected.column -> -TAB_NUDGE
                        else -> TAB_NUDGE
                    }
                    centered(label, c.column * CELL + nudge, TAB_PLATE, ink, pad = 8)
                }
                Kind.ROW -> {
                    plates += Plate("row", c.row, 0)
                    val columns = if (c.status.isEmpty()) 8 else 5
                    val span = columns * CELL - PAD * 2
                    words += Words(c.row, left + CELL + PAD, span, fit(label, span, measure), ink)
                    if (c.status.isNotEmpty()) {
                        plates += Plate("third", c.row, STATUS_COLUMN)
                        centered(c.status, STATUS_COLUMN * CELL - 1, 3 * CELL, c.statusTone)
                    }
                }
                Kind.HALF -> {
                    plates += Plate("half", c.row, c.column)
                    centered(label, left + CELL, 3 * CELL, ink)
                }
                Kind.SEGMENT -> {
                    plates += Plate("third", c.row, c.column)
                    centered(if (c.selected) "▶ $label" else label, left, 3 * CELL, if (c.selected) Tone.ALLOW else ink)
                }
            }
        }
        return Painting(plates, words)
    }

    fun plain(name: String): String = PLAIN.serialize(MINI.deserialize(name))

    /** 放不下就從尾端省略;完整文字在物品說明上。 */
    fun fit(words: String, span: Int, measure: (String) -> Int = PanelText::width): String {
        if (measure(words) <= span) return words
        val points = words.codePoints().toArray()
        for (keep in points.size - 1 downTo 1) {
            val candidate = String(points, 0, keep) + "…"
            if (measure(candidate) <= span) return candidate
        }
        return "…"
    }

    private const val CELL = 18
    private const val PAD = 6
    private const val TAB_PLATE = 54
    private const val TAB_NUDGE = 2
    private const val STATUS_COLUMN = 6
    private val MINI = MiniMessage.miniMessage()
    private val PLAIN = PlainTextComponentSerializer.plainText()
}
