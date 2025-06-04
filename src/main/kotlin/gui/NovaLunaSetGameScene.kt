package gui

import service.Refreshable
import service.RootService

import tools.aqua.bgw.core.MenuScene

/**
 * [MenuScene] that [TODO]
 *
 * @param rootService The [RootService] that manages the game state.
 */
class NovaLunaSetGameScene(private val rootService: RootService) : MenuScene(1920, 1080), Refreshable {
}