package com.unciv.ui.nativeui

import com.unciv.ui.screens.worldscreen.WorldScreen

/**
 * Pass and play hand-off between human players on one device: the next player's nation and a
 * button to start their turn. The map stays covered until they tap it.
 */
class PlayerReadyPresenter(private val worldScreen: WorldScreen, private val onStart: () -> Unit) : NativeFormPresenter() {
    override fun NativeForm.build() {
        // The player whose turn starts now; the hand-off is always for the current player
        val civ = worldScreen.gameInfo.getCurrentPlayerCivilization()
        val nation = civ.nation
        title = "[${civ.civName}] ready?"
        subtitle = "Pass & play"
        section(id = "player") {
            row("nation", civ.civName, detail = nation.getLeaderDisplayName().takeIf { it != civ.civName },
                icon = NativeForm.Option(nation.name, nation.name, icon = "NationIcons/${nation.name}",
                    background = "#" + nation.getOuterColor().toString().take(6),
                    tint = "#" + nation.getInnerColor().toString().take(6)))
            text("handoff", "Hand the device to the player of [${civ.civName}]. The map stays hidden until they start their turn.")
        }
        primary("Start my turn", symbol = "play.fill") { onStart() }
    }
}
