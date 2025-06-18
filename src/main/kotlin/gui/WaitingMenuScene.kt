package gui

import service.Refreshable
import service.RootService

import tools.aqua.bgw.core.MenuScene
import tools.aqua.bgw.visual.ImageVisual
import tools.aqua.bgw.components.uicomponents.Label

/**
 * [MenuScene] that is displayed in between the JoinMenuScene and GameScene while the player is waiting for the host
 * to start the game.
 *
 * @param rootService The [RootService] that manages the game state.
 */
class WaitingMenuScene(private val rootService: RootService) : MenuScene(width = 1920, height = 1080), Refreshable {

    // Label for the player to wait
    private val waitingLabel = Label(
        posX = 537, posY = 348,
        width = 839, height = 298,
        visual = ImageVisual("joinMenuScene/waitingLabel.png")
    )

    // Initialise the scene with all its components
    init {
        background = ImageVisual("background.jpg", width = 1920, height = 1080)
        addComponents(waitingLabel)
    }
}
