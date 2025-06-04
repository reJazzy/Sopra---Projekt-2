package gui

import entity.*
import service.*

import tools.aqua.bgw.core.BoardGameScene
import tools.aqua.bgw.core.Color
import tools.aqua.bgw.visual.ColorVisual

/**
 * [BoardGameScene] which is the central scene of the NovaLunaGame. It displays [TODO: list all things included]
 *
 * @param rootService The [RootService] that manages the game state.
 */
class NovaLunaGameScene(private val rootService: RootService) : BoardGameScene(1920, 1080,
    background = ColorVisual(Color(0xEDEFEF))), Refreshable {
}