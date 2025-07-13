package gui

import service.Refreshable
import service.RootService

import tools.aqua.bgw.core.MenuScene
import tools.aqua.bgw.visual.ImageVisual
import tools.aqua.bgw.components.uicomponents.Button
import tools.aqua.bgw.components.uicomponents.Label
import tools.aqua.bgw.util.Font
import tools.aqua.bgw.core.Color
import tools.aqua.bgw.core.Alignment
import gui.NovaLunaApplication.hideMenuScene

/**
 * [MenuScene] that is displayed after selecting a local game in the main menu. It includes a button ("back") to
 * return to the main menu and two buttons to start the game (by either playing the first game or loading a previous
 * one). If it's the first game, another menu scene opens to set up the players.
 *
 * @param rootService The [RootService] that manages the game state.
 */
class LocalMenuScene1 (private val rootService: RootService) : MenuScene(width = 1920, height = 1080), Refreshable {

    // Title of the scene
    private val localMenuSceneTitle = Label(
        text = "Play Local Game",
        posX = 648, posY = 112,
        width = 624, height = 192,
        alignment = Alignment.CENTER,
        font = Font(size = 128, Color("#A2B3F6"), "Just Me Again Down Here")
    )

    // Button used to return to the main menu
    private val backButton = Button(
        posX = 787, posY = 763,
        width = 346, height = 114,
        visual = ImageVisual("localMenuScene1/backButton.png")
    ).apply {
        onMouseClicked = {
            NovaLunaApplication.showMenuScene(SelectGameModeMenuScene(rootService))
        }
    }

    // Button to load a previous game
    private val loadButton = Button(
        posX = 787, posY = 588,
        width = 346, height = 114,
        visual = ImageVisual("localMenuScene1/loadButton.png")
    ).apply {
        onMouseClicked = {
            rootService.gameService.loadGame()
            //NovaLunaApplication.showGameScene(GameScene(rootService))
            //hideMenuScene(0)
        }
    }

    // Button used to play a new game
    private val playNewGameButton = Button(
        posX = 787, posY = 413,
        width = 346, height = 114,
        visual = ImageVisual("localMenuScene1/playNewGameButton.png")
    ).apply {
        onMouseClicked = {
            NovaLunaApplication.showMenuScene(LocalMenuScene2(rootService))
        }
    }

    // Initialise the scene with all its components
    init {
        background = ImageVisual("background.jpg")
        addComponents(localMenuSceneTitle, backButton, loadButton, playNewGameButton)
    }

}

