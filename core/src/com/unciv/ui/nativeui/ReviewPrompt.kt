package com.unciv.ui.nativeui

import com.unciv.UncivGame
import com.unciv.logic.GameInfo
import com.unciv.logic.civilization.NotificationCategory
import com.unciv.logic.civilization.PlayerType

/**
 * When DeCiv asks for an App Store rating: after a good moment, never on the first launch, and
 * at most once every 90 days (iOS also caps the prompt at three a year).
 *
 * A good moment is the start of the player's own turn in a single-player game, once they have
 * a second city, have reached turn 25, or have won, and only on a turn without war news (no
 * attacks, losses or declarations), so the prompt never follows a setback.
 */
object ReviewPrompt {
    const val MINIMUM_LAUNCH = 2
    const val COOLDOWN_DAYS = 90L
    const val CITY_THRESHOLD = 2
    const val TURN_THRESHOLD = 25

    private const val DAY_MILLIS = 24L * 60 * 60 * 1000

    /** Game id and turn last checked, so the check runs once at the start of each turn */
    private var checkedGame: String? = null
    private var checkedTurn = -1

    fun reachedMilestone(cities: Int, turn: Int, won: Boolean) =
        won || cities >= CITY_THRESHOLD || turn >= TURN_THRESHOLD

    fun eligible(launchCount: Int, lastRequest: Long, now: Long) =
        launchCount >= MINIMUM_LAUNCH && (lastRequest == 0L || now - lastRequest >= COOLDOWN_DAYS * DAY_MILLIS)

    /** Called after every world screen update; does its work once per turn */
    fun onWorldUpdate(gameInfo: GameInfo, popupOpen: Boolean) {
        if (checkedGame == gameInfo.gameId && checkedTurn == gameInfo.turns) return
        if (popupOpen) return // check again on the next update of this turn
        checkedGame = gameInfo.gameId
        checkedTurn = gameInfo.turns

        val civ = gameInfo.getCurrentPlayerCivilization()
        if (!civ.isHuman() || civ.isSpectator() || civ.isDefeated()) return
        if (gameInfo.gameParameters.isOnlineMultiplayer) return
        if (gameInfo.civilizations.count { it.playerType == PlayerType.Human } != 1) return
        if (civ.notifications.any { it.category == NotificationCategory.War }) return
        val won = gameInfo.victoryData?.winningCiv == civ.civID
        if (!reachedMilestone(civ.cities.size, gameInfo.turns, won)) return
        request()
    }

    /** The victory screen of a won single-player game is a good moment too */
    fun onVictory(gameInfo: GameInfo) {
        val civ = gameInfo.getCurrentPlayerCivilization()
        if (gameInfo.victoryData?.winningCiv != civ.civID) return
        if (gameInfo.civilizations.count { it.playerType == PlayerType.Human } != 1) return
        request()
    }

    private fun request() {
        // Never in simulator harness runs (--silent, --ui-script): screenshots, previews and tests
        if (System.getProperty("deciv.silent") == "true") return
        val game = UncivGame.Current
        val settings = game.settings
        val now = System.currentTimeMillis()
        if (!eligible(settings.launchCount, settings.lastReviewRequest, now)) return
        settings.lastReviewRequest = now
        settings.save()
        game.requestStoreReview()
    }
}
