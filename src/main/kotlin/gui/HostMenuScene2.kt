package gui

import entity.Player
import entity.PlayerColor
import entity.PlayerType
import service.ConnectionState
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
import tools.aqua.bgw.visual.ColorVisual

const val BUTTON_OFFSET = 288

/**
 * [MenuScene] that allows the host to set up the game. The scene includes buttons to return to the main menu and start
 * the game with the displayed or random order. The host can enter a session id and his/her name as well as choose
 * the player mode and color.
 *
 * @param rootService The [RootService] that manages the game state.
 */
class HostMenuScene2(private val rootService: RootService, sessionID: String) : MenuScene(width = 1920,
    height = 1080), Refreshable {

    // Label that displays the currentConnectionState
    private val displayNetworkState = Label(
        text = "",
        posX = 55, posY = 94,
        width = 610, height = 83.2,
        font = Font(size = 48, Color("#FFFFFF"), "Just Me Again Down Here"),
        visual = ImageVisual("hostMenuScene/connectionState.png"),
        alignment = Alignment.CENTER
    )

    // Label that displays the current session id
    private val displaySessionID = Label(
        text = "Session ID: $sessionID",
        posX = 1259, posY = 94,
        width = 610, height = 83.2,
        font = Font(size = 48, Color("#FFFFFF"), "Just Me Again Down Here"),
        visual = ImageVisual("hostMenuScene/connectionState.png"),
        alignment = Alignment.CENTER
    )

    // Error label (for start buttons)
    private val errorLabel = Label(
        text = "",
        posX = 787, posY = 222,
        width = 349, height = 48,
        alignment = Alignment.CENTER,
        font = Font(size = 32, color = Color("#FFFFFF"), family = "Just Me Again Down Here"),
        visual = ColorVisual(Color("#3B0B07"))
    )

    // Title of the scene
    private val hostMenuSceneTitle = Label(
        text = "Game Lobby",
        posX = 739, posY = 40,
        width = 441, height = 192,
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
            val player = collectPlayerData()
            checkNotNull(player) {"Error in hosting a game: somehow players are null"}
            rootService.networkService.startNewHostedGame(
                playerList = player,
                isFirstGame = firstGameCheckBox.isChecked,
                randomOrder = false,
                speed = 500 // normal speed as default
            )
        }
    }

    // Button to start with random order
    private val startWithRandomOrderButton = Button(
        posX = 1280, posY = 865,
        width = 498, height = 114,
        visual = ImageVisual("hostMenuScene/startWithRandomOrderButton.png")
    ).apply {
        onMouseClicked = {
            val player = collectPlayerData()
            checkNotNull(player) {"Error in hosting a game: somehow players are null"}
            rootService.networkService.startNewHostedGame(
                playerList = player,
                isFirstGame = firstGameCheckBox.isChecked,
                randomOrder = true,
                speed = 500 // normal speed as default
            )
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
        background = ImageVisual("background.jpg")
        addComponents(displayNetworkState, hostMenuSceneTitle, firstGameCheckBox, startWithRandomOrderButton,
            startWithDisplayedOrderButton, errorLabel, displaySessionID)

        displayNetworkState.isVisible = false

        addHostPlayer()
        updateStartButtonState()
        validateInputs()
    }

    /**
     * Add host directly to the scene.
     */
    private fun addHostPlayer() {
        val hostName = rootService.networkService.client?.playerName ?: "Host"
        addPlayer(hostName)
    }

    /**
     * Add all players that are currently connected to the host to the scene.
     */
    private fun addConnectedPlayers(otherPlayers : List<String>?) {
        if (otherPlayers == null) return

        println(">>> entering addConnectedPlayers")
        otherPlayers.forEach { name ->
            addPlayer(name)
            println(joinedPlayers)
        }

        validateInputs()
    }

    /**
     * Called after a player joins the host menu scene. Displays the players name and adds an icon that lets the host
     * choose the player color.
     */
    override fun refreshHostMenuScene() {
        println("refresh wurde gecallt")
        if(rootService.networkService.connectionState != ConnectionState.WAITING_FOR_GUEST) return
        NovaLunaApplication.showMenuScene(this)
        println("refreshHostMenuScene CALLED on ${this.hashCode()}")
        // Clean previous player labels/buttons
        joinedPlayerLabels.values.forEach { removeComponents(it) }
        colorButtons.values.forEach { removeComponents(it) }

        joinedPlayers.clear()
        joinedPlayerLabels.clear()
        colorButtons.clear()
        colorIndices.clear()
        playerColors.clear()

        removeComponents(displaySessionID)

        addHostPlayer()
        addConnectedPlayers(rootService.networkService.client?.otherPlayers)
        updateStartButtonState()
        validateInputs()
    }

    override fun refreshConnectionState(state: ConnectionState) {
        displayNetworkState.text = state.toString().trim()
        displayNetworkState.isVisible = displayNetworkState.text.isNotBlank()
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

        validateInputs()
    }

    /**
     * Check if game can be started (2-4 players, unique colors)
     */
    private fun canStartGame(): Boolean {
        val playersCount = joinedPlayers.size
        val colorsSelected = playerColors.values.all { it != null }
        val colorsUnique = playerColors.filterValues { it != null }.values.toSet().size == joinedPlayers.size
        return playersCount in 2..MAX_PLAYER_LIMIT && colorsSelected && colorsUnique
    }

    /**
     * Enable/disable start buttons
     */
    private fun updateStartButtonState() {
        startWithRandomOrderButton.isDisabled = !canStartGame()
        startWithDisplayedOrderButton.isDisabled = !canStartGame()
    }

    /**
     * Function to get the relevant data for the game set up (start buttons with or without random order)
     */
    private fun collectPlayerData(): List<Player>? {
        println(rootService.networkService.client?.playerName)
        val clientName = rootService.networkService.client?.playerName
        println(rootService.networkService.client?.playerType)
        val clientType = rootService.networkService.client?.playerType

        // Reduce number of return statements for detekt
        if (clientName == null || clientType == null) return null

        val players = joinedPlayers.map { name ->
            val color = playerColors[name] ?: error("Color must not be null for player $name")
            val type = if (name == clientName) clientType else PlayerType.NETWORK
            val height = joinedPlayers.indexOf(name)
            Player(
                name = name,
                height = height,
                playerType = type,
                playerColor = color
            )
        }

        // Optional: Check for duplicate names or colors
        val namesUnique = players.map { it.name }.toSet().size == players.size
        val colorsUnique = players.map { it.playerColor }.toSet().size == players.size
        // Return detekt warning for return statements as well
        return if (namesUnique && colorsUnique) players else null
    }

    /**
     * Function to validate input -> show error message as long as the colors are not distinct
     */
    private fun validateInputs() {
        val colors = playerColors.values.filterNotNull()
        if (colors.toSet().size < colors.size) {
            errorLabel.isVisible = true
            errorLabel.text = "The player colors must be distinct."
            startWithDisplayedOrderButton.isDisabled = true
            startWithRandomOrderButton.isDisabled = true
        } else {
            errorLabel.isVisible = false
            updateStartButtonState()
        }
    }

    private fun addPlayer(name: String) {
        joinedPlayers.add(name)
        playerColors[name] = PlayerColor.WHITE
        colorIndices[name] = 0

        val index = joinedPlayers.size - 1
        val posY = BUTTON_OFFSET + index * BUTTON_HEIGHT

        val nameLabel = Label(
            text = name,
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
                cycleColor(name)
                updateStartButtonState()
            }
        }

        joinedPlayerLabels[name] = nameLabel
        colorButtons[name] = colorButton

        addComponents(nameLabel, colorButton)
    }

}
