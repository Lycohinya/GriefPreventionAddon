package com.tinyyana.griefPreventionAddon.gui

/**
 * 「環境與保護」頁的固定格位(9×6)。左欄分頁不動,中上逐項選規則,第 3 列看本地值與實效,
 * 第 4 列三組明確按鈕。任何一項都不靠左右鍵或 Shift 切換。
 */
object RulesLayout {
    val SCOPE: List<Int> = listOf(2, 3, 4, 5)
    val CATEGORY: List<Int> = listOf(6, 7, 8)
    val ITEMS: List<Int> = (11..17).toList() + (20..26).toList()
    val SELECTED: List<Int> = listOf(29, 30, 31)
    val LOCAL: List<Int> = listOf(32, 33)
    val EFFECTIVE: List<Int> = listOf(34, 35)
    val ALLOW: List<Int> = listOf(38, 39)
    val DENY: List<Int> = listOf(40, 41)
    val INHERIT: List<Int> = listOf(43, 44)
    const val BACK = 45
    const val ADMIN = 46
    const val RESET = 47
    const val PREVIOUS = 48
    const val INDICATOR = 49
    const val NEXT = 50
    const val NEXT_CATEGORY = 51
    const val HELP = 52
    const val CLOSE = 53

    /** 每類一頁幾條。 */
    val PER_PAGE: Int get() = ITEMS.size
}
