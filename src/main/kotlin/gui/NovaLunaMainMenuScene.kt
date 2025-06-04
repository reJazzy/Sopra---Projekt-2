package gui

import service.Refreshable
import service.RootService

import tools.aqua.bgw.core.MenuScene

/**
 * [MenuScene] that is displayed directly at program start.
 * It includes [TODO: list all things included].
 *
 * @param rootService The [RootService] that manages the game state.
 */
class NovaLunaMainMenuScene(private val rootService: RootService) : MenuScene(1920, 1080), Refreshable {
}