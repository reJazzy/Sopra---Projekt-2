package gui

import service.ConnectionState
import service.Refreshable
import service.RootService

import tools.aqua.bgw.core.MenuScene
import tools.aqua.bgw.visual.ImageVisual
import tools.aqua.bgw.components.uicomponents.Label
import tools.aqua.bgw.core.Color
import tools.aqua.bgw.util.Font

/**
 * [MenuScene] that is displayed in between the JoinMenuScene and GameScene while the player is waiting for the host
 * to start the game.
 *
 * @param rootService The [RootService] that manages the game state.
 */
class WaitingMenuScene(private val rootService: RootService): MenuScene(width = 1920, height = 1080), Refreshable {

    // Label that displays the currentConnectionState
    private val displayNetworkState = Label(
        text = "",
        posX = 55, posY = 60,
        width = 618, height = 92,
        font = Font(size = 48, Color("#FFFFFF"), "Just Me Again Down Here"),
        visual = ImageVisual("hostMenuScene/connectionState.png")
    )

    // Label for the player to wait
    private val waitingLabel = Label(
        posX = 537, posY = 348,
        width = 839, height = 298,
        visual = ImageVisual("joinMenuScene/waitingLabel.png")
    )

    // Initialise the scene with all its components
    init {
        background = ImageVisual("background.jpg")
        addComponents(waitingLabel, displayNetworkState)
        displayNetworkState.isVisible = false
    }

    override fun refreshConnectionState(state: ConnectionState) {
        displayNetworkState.text = state.toString()
        displayNetworkState.isVisible = displayNetworkState.text.isNotBlank()
    }
}
