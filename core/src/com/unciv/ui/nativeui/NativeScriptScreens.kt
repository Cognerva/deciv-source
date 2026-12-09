package com.unciv.ui.nativeui

import com.unciv.UncivGame
import com.unciv.logic.civilization.AlertType
import com.unciv.logic.civilization.PopupAlert
import com.unciv.models.Counter
import com.unciv.models.ruleset.BeliefType
import com.unciv.ui.screens.diplomacyscreen.DiplomacyScreen
import com.unciv.ui.screens.pickerscreens.GreatPersonPickerScreen
import com.unciv.ui.screens.pickerscreens.ImprovementPickerScreen
import com.unciv.ui.screens.pickerscreens.PantheonPickerScreen
import com.unciv.ui.screens.pickerscreens.PromotionPickerScreen
import com.unciv.ui.screens.pickerscreens.ReligiousBeliefsPickerScreen
import com.unciv.ui.screens.worldscreen.AlertPopup
import com.unciv.ui.popups.AskNumberPopup
import com.unciv.ui.popups.AskTextPopup
import com.unciv.ui.screens.worldscreen.WorldScreen
import com.unciv.view.ForeignCivView

/**
 * Opens screens that only appear late in a game, for the local simulator script
 * (`--ui-script` step `open:<name>`). Nothing here runs in normal play.
 */
object NativeScriptScreens {
    fun open(name: String) {
        val game = UncivGame.Current
        if (name == "cleanShots") {
            // Screenshots: no tips over the game
            game.settings.showTutorials = false
            game.settings.save()
            return
        }
        if (name.startsWith("language:")) {
            // Localized store screenshots: switch the game language in place (e.g. language:German)
            game.settings.language = name.removePrefix("language:")
            game.settings.updateLocaleFromLanguage()
            game.settings.save()
            game.translations.tryReadTranslationForCurrentLanguage()
            return
        }
        if (name == "mapEditor") return game.pushScreen(com.unciv.ui.screens.mapeditorscreen.MapEditorScreen())
        val world = game.screen as? WorldScreen ?: game.worldScreen ?: return
        if (name == "doubleTap" || name == "twoFingerTap") {
            // Map gestures through the real input pipeline, at the screen center
            val input = com.badlogic.gdx.Gdx.input.inputProcessor ?: return
            val x = com.badlogic.gdx.Gdx.graphics.width / 2
            val y = com.badlogic.gdx.Gdx.graphics.height / 2
            if (name == "doubleTap") repeat(2) {
                input.touchDown(x, y, 0, 0)
                input.touchUp(x, y, 0, 0)
            } else {
                input.touchDown(x - 60, y, 0, 0)
                input.touchDown(x + 60, y, 1, 0)
                input.touchUp(x + 60, y, 1, 0)
                input.touchUp(x - 60, y, 0, 0)
            }
            return
        }
        val civ = world.selectedCiv
        when {
            name == "pantheon" -> game.pushScreen(PantheonPickerScreen(civ))
            name == "religion" -> game.pushScreen(ReligiousBeliefsPickerScreen(civ,
                Counter(mapOf(BeliefType.Founder to 1, BeliefType.Follower to 1)), pickIconAndName = true))
            name == "greatPerson" -> game.pushScreen(GreatPersonPickerScreen(world, civ))
            name == "promotion" -> {
                val unit = civ.units.getCivUnits().firstOrNull { it.baseUnit.isMilitary } ?: return
                unit.promotions.XP += 40
                game.pushScreen(PromotionPickerScreen(unit))
            }
            name == "improvements" -> {
                val unit = civ.units.getCivUnits().firstOrNull { it.cache.hasUniqueToBuildImprovements } ?: return
                game.pushScreen(ImprovementPickerScreen(unit.getTile(), unit) {})
            }
            name == "conquest" -> {
                val city = civ.gameInfo.getCities().firstOrNull { it.civ != civ && it.civ.isMajorCiv() } ?: return
                AlertPopup(world, PopupAlert(AlertType.CityConquered, city.id))
            }
            name == "askText" -> AskTextPopup(world, label = "Choose a name for your religion", defaultText = "Hello",
                validate = { it.length > 3 }).open()
            name == "askNumber" -> AskNumberPopup(world, label = "Enter the amount of gold", defaultValue = 50,
                amountButtons = listOf(50, 500), bounds = 0..1000).open()
            name == "selectCity" -> {
                val city = civ.cities.firstOrNull() ?: return
                world.bottomUnitTable.citySelected(city)
                world.shouldUpdate = true
            }
            name == "autoConstruct" -> {
                // Every idle city picks what the game's automation would build
                for (city in civ.cities)
                    if (city.cityConstructions.constructionQueue.isEmpty())
                        com.unciv.logic.automation.city.ConstructionAutomation(city.cityConstructions).chooseNextConstruction()
                world.shouldUpdate = true
            }
            name == "wideStats" -> {
                // The widest top bar stats: six-digit gold and a policy ready to adopt
                civ.addGold(123456 - civ.gold)
                civ.policies.addCulture(civ.policies.getCultureNeededForNextPolicy())
                world.shouldUpdate = true
            }
            name == "cityBattle" -> {
                // Our capital bombarding an enemy scout: the city card with Enter sits under the battle
                // preview, the widest pairing on a portrait phone (support report, 2026-12-08)
                val enemyCiv = runCatching { civ.gameInfo.getBarbarianCivilization() }.getOrNull()
                    ?: civ.gameInfo.getAliveMajorCivs().firstOrNull { it != civ && civ.isAtWarWith(it) }
                    ?: return println("[UiScript] cityBattle: no enemy civ")
                val city = civ.getCapital() ?: return println("[UiScript] cityBattle: no capital")
                val target = city.getCenterTile().getTilesInDistance(2)
                    .firstOrNull { it.isLand && !it.isImpassible() && it.getUnits().none() && !it.isCityCenter() }
                    ?: return println("[UiScript] cityBattle: no free tile near ${city.name}")
                val enemy = civ.gameInfo.tileMap.placeUnitNearTile(target.position, "Scout", enemyCiv)
                    ?: return println("[UiScript] cityBattle: could not place")
                println("[UiScript] cityBattle: ${city.name} vs ${enemy.name} at ${enemy.getTile().position}")
                city.attackedThisTurn = false
                civ.cache.updateViewableTiles()
                world.bottomUnitTable.citySelected(city)
                world.mapHolder.onTileClicked(world.selectedGameView.getTile(enemy.getTile()))
                world.shouldUpdate = true
            }
            name == "battle" || name == "battle:promote" -> {
                // An enemy next to one of our melee units, selected as its target: the battle preview.
                // battle:promote gives the unit a promotion to pick, so its card shows Promote.
                val enemyCiv = runCatching { civ.gameInfo.getBarbarianCivilization() }.getOrNull()
                    ?: civ.gameInfo.getAliveMajorCivs().firstOrNull { it != civ && civ.isAtWarWith(it) }
                    ?: return println("[UiScript] battle: no enemy civ")
                fun freeNeighbour(unit: com.unciv.logic.map.mapunit.MapUnit) = unit.getTile().neighbors
                    .firstOrNull { it.isLand && !it.isImpassible() && it.getUnits().none() && !it.isCityCenter() }
                val unit = civ.units.getCivUnits()
                    .firstOrNull { it.baseUnit.isMelee() && !it.isCivilian() && !it.isEmbarked() && freeNeighbour(it) != null }
                    ?: civ.getCapital()?.let { civ.units.placeUnitNearTile(it.location, "Swordsman") }
                    ?: return println("[UiScript] battle: no melee unit")
                val target = freeNeighbour(unit) ?: return println("[UiScript] battle: no free tile next to ${unit.name}")
                val enemy = civ.gameInfo.tileMap.placeUnitNearTile(target.position, "Spearman", enemyCiv) ?: return println("[UiScript] battle: could not place")
                println("[UiScript] battle: ${unit.name} at ${unit.getTile().position} vs ${enemy.name} at ${enemy.getTile().position}")
                unit.currentMovement = unit.getMaxMovement().toFloat()
                if (name == "battle:promote") unit.promotions.XP = unit.promotions.xpForNextPromotion()
                civ.cache.updateViewableTiles()
                val view = world.selectedGameView
                world.bottomUnitTable.selectUnit(view.getForeignMapUnitView(unit).tryGetMapUnitView()!!)
                world.mapHolder.onTileClicked(view.getTile(enemy.getTile()))
                world.shouldUpdate = true
            }
            name == "skipIdleUnits" -> {
                // As if the player had told every idle unit to wait this turn
                for (unit in civ.units.getDueUnits().toList()) unit.due = false
                world.shouldUpdate = true
            }
            name.startsWith("zoom:") -> {
                // Store screenshots: a closer look at the map than the default zoom
                world.mapHolder.zoom(name.removePrefix("zoom:").toFloatOrNull() ?: return)
                world.shouldUpdate = true
            }
            name.startsWith("center:") -> {
                // Store screenshots: point the camera at a showcase spot without selecting anything
                val tile = when (name.removePrefix("center:")) {
                    "capital" -> civ.getCapital()?.getCenterTile()
                    "wonder" -> civ.cities.maxByOrNull { city ->
                        city.cityConstructions.getBuiltBuildings().count { it.isWonder } * 100 + city.population.population
                    }?.getCenterTile()
                    "coast" -> civ.units.getCivUnits().firstOrNull { it.baseUnit.isWaterUnit }?.getTile()
                        ?: civ.cities.firstOrNull { it.isCoastal() }?.getCenterTile()
                    "front" -> civ.units.getCivUnits().firstOrNull { unit ->
                        unit.baseUnit.isMilitary && unit.getTile().neighbors.any { tile -> tile.getUnits().any { it.civ.isAtWarWith(civ) } }
                    }?.getTile()
                    else -> null
                } ?: return println("[UiScript] $name: nothing to center on")
                world.mapHolder.setCenterPosition(tile.position, immediately = true, selectUnit = false)
                world.shouldUpdate = true
            }
            name.startsWith("autoplay:") -> {
                // Lets the AI play our side too, to reach a developed empire for screenshots
                game.settings.autoPlay.autoPlayMaxTurns = name.removePrefix("autoplay:").toIntOrNull() ?: return
                world.autoPlay.startMultiturnAutoPlay()
                world.nextTurn()
            }
            name.startsWith("trade:") -> {
                val other = civ.gameInfo.getCivilizationOrNull(name.removePrefix("trade:")) ?: return
                game.pushScreen(DiplomacyScreen(world.selectedGameView.civView, ForeignCivView(other, civ), showTrade = true))
            }
        }
    }
}
