package gui

import entity.PlayerColor
import entity.PlayerType
import service.Refreshable
import service.RootService

import tools.aqua.bgw.core.MenuScene
import tools.aqua.bgw.visual.ImageVisual
import tools.aqua.bgw.components.uicomponents.Button
import tools.aqua.bgw.components.uicomponents.CheckBox
import tools.aqua.bgw.components.uicomponents.Label
import tools.aqua.bgw.components.uicomponents.TextField
import tools.aqua.bgw.util.Font
import tools.aqua.bgw.core.Color
import tools.aqua.bgw.core.Alignment

/**
 * [MenuScene] that allows the host to set up the game. The scene includes buttons to return to the main menu and start
 * the game with the displayed or random order. The host can enter a session id and his/her name as well as choose
 * the player mode and color.
 *
 * @param rootService The [RootService] that manages the game state.
 */
class HostMenuScene(private val rootService: RootService) : MenuScene(width = 1920,height = 1080), Refreshable {

    // Title of the scene
    private val hostMenuSceneTitle = Label(
        text = "Host Online Game",
        posX = 619, posY = 19,
        width = 681, height = 192,
        alignment = Alignment.CENTER,
        font = Font(size = 128, Color("#A2B3F6"), "Just Me Again Down Here")
    )

    // Button to return to main menu
    private val backButton = Button(
        posX = 294, posY = 865,
        width = 346, height = 114,
        visual = ImageVisual("hostMenuScene/backButton.png")
    ).apply {
        onMouseClicked = {
            NovaLunaApplication.showMenuScene(SelectGameModeMenuScene(rootService))
        }
    }

    // Index of selected player mode
    private var selectedPlayerModeIndex = 0
    // Bot icon to select player mode
    private val botButton = Button(
        posX = 660, posY = 340,
        width = 85, height = 85,
        visual = ImageVisual("hostMenuScene/player.png")
    ).apply {
        onMouseClicked = {
            selectPlayerMode()
        }
    }

    // Index for player color
    private var selectedPlayerColorIndex = 0
    // Button to select player color
    private val colorButton = Button(
        posX = 1157, posY = 355,
        width = 70, height = 70,
        visual = ImageVisual("gameScene/whiteToken.png")
    ).apply {
        onMouseClicked = {
            selectPlayerColor()
        }
    }

    // Button to enter (host) name
    private val enterNameButton = TextField(
        prompt = "Enter Name",
        posX = 778, posY = 325,
        width = 346, height = 114,
        font = Font(size = 48, Color("#FFFFFF"), "Just Me Again Down Here"),
        visual = ImageVisual("hostMenuScene/blankBox.png")
    )

    // Button to set the session id
    private val setSessionID = TextField(
        prompt = "Set Session ID",
        posX = 778, posY = 211,
        width = 346, height = 114,
        font = Font(size = 48, Color("#FFFFFF"), "Just Me Again Down Here"),
        visual = ImageVisual("hostMenuScene/blankBox.png")
    )

    // Checkbox for first game (determines number of tokens)
    private val firstGameCheckBox = CheckBox(
        text = "First Game",
        posX = 850, posY = 787,
        width = 220, height = 72,
        font = Font(size = 48, Color(hex = "#A2B3F6"), family= "Just Me Again Down Here")
    )

    // Button to start with displayed order
    private val startWithDisplayedOrderButton = Button(
        posX = 711, posY = 865,
        width = 498, height = 114,
        visual = ImageVisual("hostMenuScene/startWithDisplayedOrderButton.png")
    ).apply {
        onMouseClicked = {
            // TODO start game with displayed order and switch to game scene
        }
    }

    // Button to start with random order
    private val startWithRandomOrderButton = Button(
        posX = 1280, posY = 865,
        width = 498, height = 114,
        visual = ImageVisual("hostMenuScene/startWithRandomOrderButton.png")
    ).apply {
        onMouseClicked = {
            // TODO start game with random order (ie shuffle!) and switch to game scene
        }
    }

    // TODO maybe display joined players (dont know how network works yet) -> add in kdoc

    // Initialise the scene with all its components
    init {
        background = ImageVisual("background.jpg", width = 1920, height = 1080)
        addComponents(hostMenuSceneTitle, backButton, botButton, colorButton, enterNameButton,
            setSessionID, startWithDisplayedOrderButton, startWithRandomOrderButton, firstGameCheckBox)
    }

    /**
     * Function to select the player mode and display the icon
     */
    private fun selectPlayerMode() {
        // TODO start game with this mode -> current mode = hosts mode!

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

    /**
     * Function for selecting the player color (and display the icon)
     */
    private fun selectPlayerColor() {
        // Options
        val availableColors = listOf(
            PlayerColor.BLACK,
            PlayerColor.ORANGE,
            PlayerColor.WHITE,
            PlayerColor.BLUE
        )

        // Map colors and token images
        val colorImages = mapOf(
            PlayerColor.BLACK to "gameScene/blackToken.png",
            PlayerColor.ORANGE to "gameScene/orangeToken.png",
            PlayerColor.WHITE to "gameScene/whiteToken.png",
            PlayerColor.BLUE to "gameScene/blueToken.png"
        )

        selectedPlayerColorIndex = (selectedPlayerColorIndex + 1) % availableColors.size
        colorButton.visual = ImageVisual(colorImages.getValue(availableColors[selectedPlayerColorIndex]))
    }

}
