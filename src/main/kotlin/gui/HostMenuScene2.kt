package gui

import entity.PlayerColor
import service.Refreshable
import service.RootService

import tools.aqua.bgw.core.MenuScene
import tools.aqua.bgw.visual.ImageVisual
import tools.aqua.bgw.components.uicomponents.Button
import tools.aqua.bgw.components.uicomponents.CheckBox
import tools.aqua.bgw.components.uicomponents.Label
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
class HostMenuScene2(private val rootService: RootService) : MenuScene(width = 1920,height = 1080), Refreshable {

    // Title of the scene
    private val hostMenuSceneTitle = Label(
        text = "Host Online Game Lobby",
        posX = 497, posY = 55,
        width = 952, height = 192,
        alignment = Alignment.CENTER,
        font = Font(size = 128, Color("#A2B3F6"), "Just Me Again Down Here")
    )

    // Checkbox for first game (determines number of tokens)
    private val firstGameCheckBox = CheckBox(
        text = "First Game",
        posX = 850, posY = 799,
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
           // todo
        }
    }

    // Button to start with random order
    private val startWithRandomOrderButton = Button(
        posX = 1280, posY = 865,
        width = 498, height = 114,
        visual = ImageVisual("hostMenuScene/startWithRandomOrderButton.png")
    ).apply {
        onMouseClicked = {
            // todo
        }
    }

    // Game state tracking
    private val joinedPlayers = mutableListOf<String>()
    private val joinedPlayerLabels = mutableMapOf<String, Label>()
    private val colorButtons = mutableMapOf<String, Button>()
    private val colorIndices = mutableMapOf<String, Int>()
    private val playerColors = mutableMapOf<String, PlayerColor?>()

    private val availableColors = listOf(
        PlayerColor.WHITE,
        PlayerColor.ORANGE,
        PlayerColor.BLACK,
        PlayerColor.BLUE
    )

    private val colorImages = mapOf(
        PlayerColor.WHITE to "gameScene/whiteToken.png",
        PlayerColor.ORANGE to "gameScene/orangeToken.png",
        PlayerColor.BLACK to "gameScene/blackToken.png",
        PlayerColor.BLUE to "gameScene/blueToken.png"
    )

    // Initialise the scene with all its components
    init {
        background = ImageVisual("background.jpg", width = 1920, height = 1080)
        addComponents(hostMenuSceneTitle, firstGameCheckBox, startWithRandomOrderButton,
            startWithDisplayedOrderButton)

        addHostPlayer()
        updateStartButtonState()
    }

    /**
     * Add host directly to the scene.
     */
    private fun addHostPlayer() {
        val hostName = rootService.networkService.client?.playerName ?: "Host"

        joinedPlayers.add(hostName)
        playerColors[hostName] = PlayerColor.WHITE
        colorIndices[hostName] = 0

        val index = joinedPlayers.size - 1
        val posY = 288 + index * 114

        val nameLabel = Label(
            text = hostName,
            posX = 787, posY = posY,
            width = 346, height = 114,
            font = Font(size = 48, Color("#FFFFFF"), "Just Me Again Down Here"),
            visual = ImageVisual("hostMenuScene/blankBox.png")
        )

        val colorButton = Button(
            posX = 1158, posY = posY + 32,
            width = 70, height = 70,
            visual = ImageVisual(colorImages[PlayerColor.WHITE]!!)
        ).apply {
            onMouseClicked = {
                cycleColor(hostName)
                updateStartButtonState()
            }
        }

        joinedPlayerLabels[hostName] = nameLabel
        colorButtons[hostName] = colorButton

        addComponents(nameLabel, colorButton)
    }

    /**
     * Called after a player joins the host menu scene. Displays the players name and adds an icon that lets the host
     * choose the player color.
     */
    override fun refreshHostMenuScene() {
       // todo
        updateStartButtonState()
    }

    /**
     * Function to select player color by clicking and changing between four player tokens
     */
    private fun cycleColor(playerName: String) {
        val currentIndex = colorIndices[playerName] ?: 0
        val nextIndex = (currentIndex + 1) % availableColors.size
        val nextColor = availableColors[nextIndex]

        colorIndices[playerName] = nextIndex
        playerColors[playerName] = nextColor
        colorButtons[playerName]?.visual = ImageVisual(colorImages[nextColor]!!)
    }

    /**
     * Check if game can be started (2-4 players, unique colors)
     */
    private fun canStartGame(): Boolean {
        val playersCount = joinedPlayers.size
        val colorsSelected = playerColors.values.all { it != null }
        val colorsUnique = playerColors.filterValues { it != null }.values.toSet().size == joinedPlayers.size
        return playersCount in 2..4 && colorsSelected && colorsUnique
    }

    /**
     * Enable/disable start buttons
     */
    private fun updateStartButtonState() {
        startWithRandomOrderButton.isDisabled = !canStartGame()
        startWithDisplayedOrderButton.isDisabled = !canStartGame()
    }

}
