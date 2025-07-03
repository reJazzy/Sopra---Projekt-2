package gui

import entity.PlayerColor
import entity.PlayerType
import service.Refreshable
import service.RootService

import tools.aqua.bgw.core.MenuScene
import tools.aqua.bgw.visual.ImageVisual
import tools.aqua.bgw.components.uicomponents.Button
import tools.aqua.bgw.components.uicomponents.Label
import tools.aqua.bgw.components.uicomponents.TextField
import tools.aqua.bgw.util.Font
import tools.aqua.bgw.core.Color
import tools.aqua.bgw.core.Alignment

/**
 * [MenuScene] that allows (one) player to join a network game. It includes a field to enter the session id and
 * allows the player set up (name, bot, color). A button to return to the main menu as well as a button to join the
 * game are included.
 *
 * @param rootService The [RootService] that manages the game state.
 */
class JoinMenuScene(private val rootService: RootService) : MenuScene(width = 1920, height = 1080), Refreshable {

    // Title of the scene
    private val joinMenuSceneTitle = Label(
        text = "Join Online Game",
        posX = 635, posY = 99,
        width = 649, height = 192,
        alignment = Alignment.CENTER,
        font = Font(size = 128, Color("#A2B3F6"), "Just Me Again Down Here")
    )

    // Button to enter the session id
    private val enterSessionID = TextField(
        prompt = "Enter Session ID",
        posX = 787, posY = 387,
        width = 346, height = 114,
        font = Font(size = 48, Color("#FFFFFF"), "Just Me Again Down Here"),
        visual = ImageVisual("hostMenuScene/blankBox.png")
    )

    // Index of selected player mode
    private var selectedPlayerModeIndex = 0
    // Bot icon to select player mode
    private val botButton = Button(
        posX = 672, posY = 574,
        width = 85, height = 85,
        visual = ImageVisual("hostMenuScene/player.png")
    ).apply {
        onMouseClicked = {
            selectPlayerMode()
        }
    }

    // Button to enter name
    private val enterNameButton = TextField(
        prompt = "Enter Name",
        posX = 787, posY = 574,
        width = 346, height = 114,
        font = Font(size = 48, Color("#FFFFFF"), "Just Me Again Down Here"),
        visual = ImageVisual("hostMenuScene/blankBox.png")
    )

    // Button to return to main menu
    private val backButton = Button(
        posX = 584, posY = 761,
        width = 346, height = 114,
        visual = ImageVisual("hostMenuScene/backButton.png")
    ).apply {
        onMouseClicked = {
            NovaLunaApplication.showMenuScene(SelectGameModeMenuScene(rootService))
        }
    }

    // Button to join the game
    private val joinButton = Button(
        posX = 990, posY = 761,
        width = 346, height = 114,
        visual = ImageVisual("joinMenuScene/joinButton.png")
    ).apply {
        onMouseClicked = {
            // PlayerType
            val playerModes = listOf(
                PlayerType.NETWORK,
                PlayerType.RANDOM_BOT,
                PlayerType.HARD_BOT
            )
            val selectedPlayerType = playerModes[selectedPlayerModeIndex]
            rootService.networkService.client?.playerType = selectedPlayerType

            // Join network
            rootService.networkService.joinGame(secret = "neumond25",
                name = enterNameButton.text.trim(), sessionID = enterSessionID.text.trim())

            // Switch to WaitingMenuScene
            NovaLunaApplication.showMenuScene(WaitingMenuScene(rootService))
        }
    }

    // Initialise the scene with all its components
    init {
        background = ImageVisual("background.jpg", width = 1920, height = 1080)
        addComponents(joinMenuSceneTitle, enterSessionID, botButton,
            enterNameButton, backButton, joinButton)
    }

    /**
     * Function select the player mode and display the icon
     */
    private fun selectPlayerMode() {
        // Available player modes
        val playerModes = listOf(
            PlayerType.NETWORK, // TODO network oder local? (Host = local?)
            PlayerType.RANDOM_BOT,
            PlayerType.HARD_BOT
        )

        // Map images to player mode
        val playerModeImages = mapOf(
            PlayerType.NETWORK to "hostMenuScene/player.png",
            PlayerType.RANDOM_BOT to "hostMenuScene/randomBot.png",
            PlayerType.HARD_BOT to "hostMenuScene/hardBot.png"
        )

        // Iterate through modes
        selectedPlayerModeIndex = (selectedPlayerModeIndex + 1) % playerModes.size
        botButton.visual = ImageVisual(playerModeImages.getValue(playerModes[selectedPlayerModeIndex]))
    }

}
