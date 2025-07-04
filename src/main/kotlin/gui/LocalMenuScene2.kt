package gui

import entity.PlayerColor
import entity.PlayerType
import service.Refreshable
import service.RootService

import tools.aqua.bgw.core.MenuScene
import tools.aqua.bgw.visual.ImageVisual
import tools.aqua.bgw.visual.ColorVisual
import tools.aqua.bgw.components.uicomponents.Button
import tools.aqua.bgw.components.uicomponents.Label
import tools.aqua.bgw.util.Font
import tools.aqua.bgw.core.Color
import tools.aqua.bgw.core.Alignment
import tools.aqua.bgw.components.uicomponents.TextField
import tools.aqua.bgw.components.uicomponents.UIComponent
import tools.aqua.bgw.components.layoutviews.Pane
import tools.aqua.bgw.components.uicomponents.CheckBox

// Constants (to reduce magic numbers detekt)
const val MAX_PLAYER_LIMIT = 4
const val BUTTON_HEIGHT = 114

/**
 * [MenuScene] that is displayed after selecting to play a new (local) game in the previous menu. It includes a button
 * ("back") to return to the first "local game menu" and two buttons to start the game (by either starting with the
 * displayed player order or a random one). It includes 2 fields for players to add their names and choose their player
 * type and color. It also includes a button that adds one player at a time (a maximum of two players can be added).
 *
 * @param rootService The [RootService] that manages the game state.
 */
class LocalMenuScene2 (private val rootService: RootService) : MenuScene(width = 1920, height = 1080), Refreshable {

    // Pane (used for add / remove player)
    private val contentPane = Pane<UIComponent>(
        width = 1920, height = 1080,
        visual = ImageVisual("background.jpg", width = 1920, height = 1080)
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
    private val localMenuSceneTitle = Label(
        text = "Set Up To 4 Players",
        posX = 550, posY = 30,
        width = 864, height = 192,
        alignment = Alignment.CENTER,
        font = Font(size = 128, Color("#A2B3F6"), "Just Me Again Down Here")
    )

    // Checkbox for first game (determines number of tokens)
    private val firstGameCheckBox = CheckBox(
        text = "First Game",
        posX = 850, posY = 765,
        width = 220, height = 72,
        font = Font(size = 48, Color(hex = "#A2B3F6"), family= "Just Me Again Down Here")
    )

    // Button to return to the previous menu
    private val backButton = Button(
        posX = 276, posY = 860,
        width = 346, height = 114,
        visual = ImageVisual("hostMenuScene/backButton.png")
    ).apply {
        onMouseClicked = {
            NovaLunaApplication.showMenuScene(LocalMenuScene1(rootService))
        }
    }

    // Button to start with displayed order
    private val startWithDisplayedOrderButton = Button(
        posX = 711, posY = 860,
        width = 498, height = 114,
        visual = ImageVisual("hostMenuScene/startWithDisplayedOrderButton.png")
    ).apply {
        onMouseClicked = {
            val data = collectPlayerData()
            if(data !=null){
                val (names, colors, bots) = data
                rootService.gameService.startGame(
                    playerNames = names,
                    playerColors = colors,
                    playerBotType = bots,
                    firstGame = firstGameCheckBox.isChecked,
                    orderIsRandom = false,
                    simulationSpeed = 500, // normal speed as default
                    isNetwork = false
                )
            } else {
                println("Check names and colors (must be unique)!")
            }
        }
    }

    // Button to start with random order
    private val startWithRandomOrderButton = Button(
        posX = 1298, posY = 860,
        width = 498, height = 114,
        visual = ImageVisual("hostMenuScene/startWithRandomOrderButton.png")
    ).apply {
        onMouseClicked = {
            val data = collectPlayerData()
            if(data !=null){
                val (names, colors, bots) = data
                rootService.gameService.startGame(
                    playerNames = names,
                    playerColors = colors,
                    playerBotType = bots,
                    firstGame = firstGameCheckBox.isChecked,
                    orderIsRandom = true,
                    simulationSpeed = 500, // normal speed as default
                    isNetwork = false
                )
            } else {
                println("Check names and colors (must be unique)!")
            }
        }
    }

    // Add-Button
    private val playerAdd = Button(
        posX = 938, posY = 551 - 2 * 114,
        width = 44, height = 44,
        visual = ImageVisual("localMenuScene2/addSymbol.png")
    ).apply {
        onMouseClicked = {
            addPlayer()
        }
    }

    // Lists (easier for adding players (-> MauMau))
    private val playerInputs = mutableListOf<TextField>()
    private val botButtons = mutableListOf<Button>()
    private val colorButtons = mutableListOf<Button>()
    private val removeButtons = mutableListOf<Button?>()
    private val botIndices = mutableListOf<Int>()
    private val colorIndices = mutableListOf<Int>()

    // Initialise the scene with all its components (and two player inputs per default)
    init {
        contentPane.addAll(localMenuSceneTitle, backButton, startWithDisplayedOrderButton,
            startWithRandomOrderButton, playerAdd, firstGameCheckBox, errorLabel)

        addPlayer()
        addPlayer()

        addComponents(contentPane)

        validateInputs()
    }

    /**
     * Function to add a player and the components to enter the name, select bot and color
     */
    private fun addPlayer() {
        if (playerInputs.size >= MAX_PLAYER_LIMIT) return
        val index = playerInputs.size

        // Enter name
        val nameInput = TextField(
            prompt = "Enter Name",
            posX = 787, posY = 288 + index * 114,
            width = 346, height = 114,
            font = Font(size = 48, Color("#FFFFFFF"), "Just Me Again Down Here"),
            visual = ImageVisual("hostMenuScene/blankBox.png")
        )

        // Select player mode
        val botButton = Button(
            posX = 674, posY = 288 + index * 114 + 14,
            width = 85, height = 85,
            visual = ImageVisual("hostMenuScene/player.png")
        ).apply {
            onMouseClicked = {
                selectPlayerMode(index)
            }
        }

        // Select player color
        val colorButton = Button(
            posX = 1158, posY = 320 + index * 114 + 4,
            width = 70, height = 70,
            visual = ImageVisual("gameScene/whiteToken.png")
        ).apply {
            onMouseClicked = {
                selectPlayerColor(index)
            }
        }

        // Remove player (only show for 3rd and 4th player)
        val removeButton:Button? = if(index >=2) {
            Button(
                posX = 1238, posY = 320 + index * 114 + 4,
                width = 70, height = 70,
                visual = ImageVisual("localMenuScene2/removeSymbol.png")
            ).apply {
                onMouseClicked = {
                    removePlayer(index)
                }
            }
        } else { null }

        playerInputs.add(nameInput)
        botButtons.add(botButton)
        colorButtons.add(colorButton)
        botIndices.add(0)
        colorIndices.add(0)

        // Add components
        contentPane.addAll(nameInput, botButton, colorButton)
        if (removeButton != null) {
            removeButtons.add(removeButton)
            contentPane.add(removeButton)
        } else { removeButtons.add(null) }

        playerAdd.posY += BUTTON_HEIGHT

        // Remove "add" button after fourth player has been added
        if (playerInputs.size >= MAX_PLAYER_LIMIT) {
            contentPane.remove(playerAdd)
        }

        // Show "add" button again, after a player has been removed
        if (playerInputs.size < MAX_PLAYER_LIMIT && !contentPane.contains(playerAdd)) {
            contentPane.add(playerAdd)
        }

        // Validate inputs
        nameInput.onKeyReleased = { validateInputs() }
        validateInputs()
    }

    /**
     * Function to remove players (only player 3 and 4 as the minimum is set to 2 players)
     */
    private fun removePlayer(index: Int) {
        if (playerInputs.size <= 2) return // Minimum = 2 players

        // Remove components
        contentPane.remove(playerInputs[index])
        contentPane.remove(botButtons[index])
        contentPane.remove(colorButtons[index])
        removeButtons[index]?.let { removeButton ->
            contentPane.remove(removeButton)
        }

        // Remove from lists
        playerInputs.removeAt(index)
        botButtons.removeAt(index)
        colorButtons.removeAt(index)
        removeButtons.removeAt(index)
        botIndices.removeAt(index)
        colorIndices.removeAt(index)

        // Reposition
        for (i in index until playerInputs.size) {
            val offset = BUTTON_HEIGHT

            playerInputs[i].posY -= offset
            botButtons[i].posY -= offset
            colorButtons[i].posY -= offset

            removeButtons[i]?.let { removeButton ->
                removeButton.posY -= offset

                val currentIndex = i
                removeButton.onMouseClicked = {
                    removePlayer(currentIndex)
                }
            }
        }

        // Update event handler
        for (i in index until playerInputs.size) {
            val currentIndex = i

            botButtons[i].onMouseClicked = {
                selectPlayerMode(currentIndex)
            }

            colorButtons[i].onMouseClicked = {
                selectPlayerColor(currentIndex)
            }

            removeButtons.getOrNull(i)?.onMouseClicked = {
                removePlayer(currentIndex)
            }
        }

        // Add "add" button again, if necessary
        if (!contentPane.contains(playerAdd)) {
            contentPane.add(playerAdd)
        }
        playerAdd.posY -= BUTTON_HEIGHT

        validateInputs()
    }

    /**
     * Function to select player mode by clicking and changing between three icons
     */
    private fun selectPlayerMode(index: Int) {
        val playerModes = listOf(
            PlayerType.LOCAL,
            PlayerType.RANDOM_BOT,
            PlayerType.HARD_BOT
        )

        val playerModeImages = mapOf(
            PlayerType.LOCAL to "hostMenuScene/player.png",
            PlayerType.RANDOM_BOT to "hostMenuScene/randomBot.png",
            PlayerType.HARD_BOT to "hostMenuScene/hardBot.png"
        )

        botIndices[index] = (botIndices[index] + 1) % playerModes.size
        botButtons[index].visual = ImageVisual(playerModeImages.getValue(playerModes[botIndices[index]]))
    }

    /**
     * Function to select player color by clicking and changing between four player tokens
     */
    private fun selectPlayerColor(index: Int) {
        val availableColors = listOf(
            PlayerColor.WHITE,
            PlayerColor.ORANGE,
            PlayerColor.BLACK,
            PlayerColor.BLUE
        )

        val colorImages = mapOf(
            PlayerColor.WHITE to "gameScene/whiteToken.png",
            PlayerColor.ORANGE to "gameScene/orangeToken.png",
            PlayerColor.BLACK to "gameScene/blackToken.png",
            PlayerColor.BLUE to "gameScene/blueToken.png"
        )

        colorIndices[index] = (colorIndices[index] + 1) % availableColors.size
        colorButtons[index].visual = ImageVisual(colorImages.getValue(availableColors[colorIndices[index]]))

        validateInputs()
    }

    /**
     * Function to get the relevant data for the game set up (start buttons with or without random order)
     */
    private fun collectPlayerData(): Triple<List<String>, List<PlayerColor>, List<Int>>? {
        val names = playerInputs.map { it.text.trim() }
        val colors = colorIndices.map {
            listOf(
                PlayerColor.WHITE,
                PlayerColor.ORANGE,
                PlayerColor.BLACK,
                PlayerColor.BLUE
            )[it]
        }
        val botTypes = botIndices.toList()

        return Triple(names, colors, botTypes)
    }

    /**
     * Function to validate input -> show error message as long as the colors are not distinct
     */
    private fun validateInputs() {
        val names = playerInputs.map { it.text.trim() }
        val colors = colorIndices.map {
            listOf(
                PlayerColor.WHITE,
                PlayerColor.ORANGE,
                PlayerColor.BLACK,
                PlayerColor.BLUE
            )[it]
        }

        when {
            names.any { it.isBlank() } -> {
                errorLabel.isVisible = true
                errorLabel.text = "Empty names are not allowed."
                startWithDisplayedOrderButton.isDisabled = true
                startWithRandomOrderButton.isDisabled = true
            }

            colors.toSet().size < colors.size -> {
                errorLabel.isVisible = true
                errorLabel.text = "The player colors must be distinct."
                startWithDisplayedOrderButton.isDisabled = true
                startWithRandomOrderButton.isDisabled = true
            }

            else -> {
                errorLabel.isVisible = false
                startWithDisplayedOrderButton.isDisabled = false
                startWithRandomOrderButton.isDisabled = false
            }
        }
    }

}
