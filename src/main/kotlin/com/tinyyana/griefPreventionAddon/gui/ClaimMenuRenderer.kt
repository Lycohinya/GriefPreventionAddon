package com.tinyyana.griefPreventionAddon.gui

import com.tinyyana.lycoLib.icon.LycoIcons
import com.tinyyana.lycoLib.menu.MenuBuilder
import com.tinyyana.lycoLib.menu.MenuSize
import com.tinyyana.lycoLib.menu.NavigationSlots
import com.tinyyana.lycoLib.style.deserializeUpright
import com.tinyyana.lycoLib.ui.MenuTheme
import com.tinyyana.lycoLib.ui.MenuThemes
import com.tinyyana.lycoLib.ui.PanelGlyphs
import com.tinyyana.lycoLib.ui.PanelText
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextColor
import net.kyori.adventure.text.minimessage.MiniMessage
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.SkullMeta

/**
 * 把一份 [PageModel] 畫成視窗。所有頁面共用這一支,版面見 [PlateLayout]。
 *
 * 有資源包:`shell_clean_6` 背景+具名底片,字畫在標題上,格子放透明物件(整塊底片都能按、滑過去有說明)。
 * 沒有資源包(或這一版的包缺 glyph):每個控制項是第一格的一顆有名稱的物品,同樣的動作。
 * 狀態字在標題上,內容變了就重開視窗。
 */
class ClaimMenuRenderer(
    private val builder: MenuBuilder = MenuBuilder(MiniMessage.miniMessage()),
) {
    private val mm = MiniMessage.miniMessage()
    private val size = MenuSize.LARGE
    private val nav = NavigationSlots.resolve(size)

    fun open(player: Player, holder: ClaimMenuHolder, model: PageModel) {
        val painting = PlateLayout.paint(model.controls.map { it.copy(label = drawable(it.label ?: PlateLayout.plain(it.cell.name)), status = drawable(it.status)) })
        val frame = MenuThemes.frame(player, "shell_clean_${size.rows}", painting.plates.map { it.id }.distinct())
        holder.decorated = frame.decorated()

        var title: Component = Component.empty()
        if (holder.decorated) {
            PanelGlyphs.drawAt(frame.background())?.let { title = it }
            painting.plates.forEach { plate ->
                PanelGlyphs.drawAt(frame.id(plate.id), plate.left)?.let { title = title.append(it) }
            }
            val night = frame.theme() == MenuTheme.NIGHT
            painting.words.forEach { word ->
                if (word.words.isEmpty()) return@forEach
                title = title.append(PanelText.at(word.row, word.left, word.words, ink(word.tone, night)))
            }
            model.footer[FooterSlot.INDICATOR]?.pageNumber?.let { number ->
                val span = PAGE_CELLS * 18
                val left = PAGE_COLUMN * 18 - 1 + (span - PanelText.width(number)) / 2
                title = title.append(PanelText.at(PlateLayout.FOOTER_ROW, left, number, ink(PlateLayout.Tone.BAR, night)))
            }
        }
        title = title.append(frame.caption(Component.text(model.title)))

        val inv = builder.build(holder, size, title)
        holder.setInventory(inv)
        draw(inv, holder, model)
        player.openInventory(inv)
    }

    private fun draw(inv: Inventory, holder: ClaimMenuHolder, model: PageModel) {
        holder.actions.clear()
        model.controls.forEach { control ->
            if (holder.decorated) {
                control.slots.forEach { slot ->
                    if (slot == control.iconSlot && control.showsIcon) put(inv, holder, slot, control.cell)
                    else bind(inv, holder, slot, hitbox(control.cell.name, control.cell.lore), control.cell)
                }
            } else {
                put(inv, holder, control.iconSlot, control.cell)
            }
        }
        model.footer.forEach { (slot, cell) -> put(inv, holder, footerSlot(slot), cell) }
        builder.finish(inv, holder.decorated)
    }

    private fun bind(inv: Inventory, holder: ClaimMenuHolder, slot: Int, stack: ItemStack, cell: Cell) {
        inv.setItem(slot, stack)
        cell.action?.let { holder.actions[slot] = it }
    }

    private fun put(inv: Inventory, holder: ClaimMenuHolder, slot: Int, cell: Cell) {
        if (cell.head != null) {
            // 玩家平面頭像:與 Lycovelia 主選單同一份契約(PlayerPortraitContractTest)——
            // 頭顱掛 `lycohinya:menu_portrait`(資源包畫成正面平面頭,沒標記的頭顱不受影響),
            // 名稱前接 `<head:UUID>` 文字物件(原版就會畫 2D 頭,沒有資源包也看得到)。
            val stack = ItemStack(Material.PLAYER_HEAD)
            stack.editMeta { meta ->
                (meta as? SkullMeta)?.owningPlayer = Bukkit.getOfflinePlayer(cell.head)
                val cmd = meta.customModelDataComponent
                cmd.strings = listOf(PORTRAIT_MODEL)
                meta.setCustomModelDataComponent(cmd)
                meta.displayName(mm.deserializeUpright("<white><head:${cell.head}></white> ${cell.name}"))
                if (cell.lore.isNotEmpty()) meta.lore(cell.lore.map { mm.deserializeUpright(it) })
                if (cell.glint) meta.setEnchantmentGlintOverride(true)
            }
            inv.setItem(slot, stack)
        } else if (cell.pageNumber != null && holder.decorated) {
            // 頁碼已經寫在底欄上,這一格只留滑過去的說明
            inv.setItem(slot, hitbox(cell.name, cell.lore))
        } else {
            builder.placeIcon(inv, slot, cell.iconId, cell.name, cell.lore, cell.fallback, cell.glint)
        }
        cell.action?.let { holder.actions[slot] = it }
    }

    private fun hitbox(name: String, lore: List<String>): ItemStack =
        LycoIcons.itemOr("works_hitbox", Material.GRAY_STAINED_GLASS_PANE).also { stack ->
            stack.editMeta { meta ->
                meta.displayName(mm.deserializeUpright(name))
                if (lore.isNotEmpty()) meta.lore(lore.map { mm.deserializeUpright(it) })
            }
        }

    /** 題字字型沒有的字(別名裡的 emoji 等)換成問號;完整名稱在物品說明上。 */
    private fun drawable(words: String): String {
        val out = StringBuilder()
        words.codePoints().forEach { point ->
            val glyph = String(Character.toChars(point))
            out.append(if (PanelText.supports(glyph)) glyph else "?")
        }
        return out.toString()
    }

    private fun ink(tone: PlateLayout.Tone, night: Boolean): TextColor = TextColor.color(if (night) tone.night else tone.day)

    private fun footerSlot(slot: FooterSlot): Int = when (slot) {
        FooterSlot.BACK -> nav.back
        FooterSlot.HOME -> nav.home
        FooterSlot.RESET -> nav.home + 1
        FooterSlot.PREVIOUS -> nav.previousPage
        FooterSlot.INDICATOR -> nav.pageIndicator
        FooterSlot.NEXT -> nav.nextPage
        FooterSlot.HELP -> nav.help
        FooterSlot.CLOSE -> nav.rightClose
    }

    companion object {
        const val PORTRAIT_MODEL = "lycohinya:menu_portrait"
        /** 頁碼以第 4 欄為中心,借左右兩欄。 */
        private const val PAGE_COLUMN = 3
        private const val PAGE_CELLS = 3
    }
}
