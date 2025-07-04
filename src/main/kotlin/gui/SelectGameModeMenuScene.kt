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

import java.awt.Desktop
import java.io.File

/**
 * [MenuScene] that is displayed directly at program start. It includes the name of the game and allows the player to
 * select the game mode (play local, host, join) or look at the manual ("how to"). Furthermore, the application can
 * be exited directly.
 *
 * @param rootService The [RootService] that manages the game state.
 */
class SelectGameModeMenuScene(private val rootService: RootService) : MenuScene(width = 1920, height = 1080),
    Refreshable {

    // Title of the scene
    private val novaLunaTitleName = Label(
        text = "Nova Luna",
        posX = 721, posY = 120,
        width = 477, height = 192,
        alignment = Alignment.CENTER,
        font = Font(size = 128, Color("#A2B3F6"), "Just Me Again Down Here")
    )

    // Button used to exit the application
    private val exitApplicationButton = Button(
        posX = 774, posY = 792,
        width = 346, height = 114,
        visual = ImageVisual("selectGameModeScene/exitApplicationButton.png")
    ).apply {
        onMouseClicked = {
            NovaLunaApplication.exit()
        }
    }

    // Button used to host an online game
    private val hostButton = Button(
        posX = 581, posY = 427,
        width = 346, height = 114,
        visual = ImageVisual("selectGameModeScene/hostButton.png")
    ).apply {
        onMouseClicked = {
            NovaLunaApplication.showMenuScene(HostMenuScene1(rootService))
        }
    }

    // Button used to display the "howto" manual
    private val howToButton = Button(
        posX = 993, posY = 599,
        width = 346, height = 114,
        visual = ImageVisual("selectGameModeScene/howToButton.png")
    ).apply {
        onMouseClicked = {
            Desktop.getDesktop().open(File("howTo.pdf"))
        }
    }

    // Button used to join an online game
    private val joinButton = Button(
        posX = 581, posY = 599,
        width = 346, height = 114,
        visual = ImageVisual("selectGameModeScene/joinButton.png")
    ).apply {
        onMouseClicked = {
            NovaLunaApplication.showMenuScene(JoinMenuScene(rootService))
        }
    }

    // Button used to play a local game
    private val playLocalButton = Button(
        posX = 993, posY = 427,
        width = 346, height = 114,
        visual = ImageVisual("selectGameModeScene/playLocalButton.png")
    ).apply {
        onMouseClicked = {
            NovaLunaApplication.showMenuScene(LocalMenuScene1(rootService))
        }
    }

    // Initialise the scene with all its components
    init {
        background = ImageVisual("background.jpg", width = 1920, height = 1080)
        addComponents(exitApplicationButton, hostButton, howToButton, joinButton, novaLunaTitleName,
            playLocalButton)
    }

}
