package gui

import service.Refreshable
import service.RootService

import tools.aqua.bgw.core.MenuScene

/**
 * [MenuScene] that is displayed when the game is finished. It shows TODO
 *
 * @param rootService The [RootService] that manages the game state.
 */
class NovaLunaFinishedMenuScene(private val rootService: RootService) : MenuScene(1920, 1080), Refreshable {
}