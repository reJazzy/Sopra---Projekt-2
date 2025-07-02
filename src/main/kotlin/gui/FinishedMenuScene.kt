package gui

import entity.Player
import service.Refreshable
import service.RootService
import tools.aqua.bgw.components.layoutviews.Pane

import tools.aqua.bgw.core.MenuScene
import tools.aqua.bgw.visual.ImageVisual
import tools.aqua.bgw.components.uicomponents.Button
import tools.aqua.bgw.components.uicomponents.Label
import tools.aqua.bgw.components.uicomponents.TextArea
import tools.aqua.bgw.components.uicomponents.UIComponent
import tools.aqua.bgw.util.Font
import tools.aqua.bgw.core.Color
import tools.aqua.bgw.core.Alignment
import tools.aqua.bgw.visual.ColorVisual

/**
 * [MenuScene] that is displayed when the game is finished. It shows the final placement and includes buttons to
 * either return to the main menu or exit the application.
 *
 * @param rootService The [RootService] that manages the game state.
 */
class FinishedMenuScene(private val rootService: RootService) : MenuScene(width = 1920, height = 1080), Refreshable {

    // Title of the scene
    private val finishedMenuSceneTitle = Label(
        text = "Final Placement",
        posX = 665, posY = 175,
        width = 590, height = 192,
        alignment = Alignment.CENTER,
        font = Font(size = 128, Color("#A2B3F6"), "Just Me Again Down Here")
    )

    // Pane to display the player names (final placement)
    private val placementPane = Pane<UIComponent>(
        posX = 592, posY = 367,
        width = 735, height = 353,
        visual = ColorVisual(Color(hex = "#181929"))
    )

    // Label to display the final placement
    private val finalPlacement = TextArea(
        text = "",
        posX = 20, posY = 20,
        width = 735, height = 353,
        font = Font(size = 48, Color("#FFFFFF"), "Just Me Again Down Here"),
        visual = ColorVisual(Color(red = 181, green = 25, blue =41, alpha = 0))
    ).apply {
        isDisabled = true
    }

    // Button to return to main menu
    private val mainMenuButton = Button(
        posX = 592, posY = 791,
        width = 346, height = 114,
        visual = ImageVisual("finishedMenuScene/mainMenuButton.png")
    ).apply {
        onMouseClicked = {
            NovaLunaApplication.showMenuScene(SelectGameModeMenuScene(rootService))
        }
    }

    // Button to exit the application
    private val exitApplicationButton = Button(
        posX = 981, posY = 791,
        width = 346, height = 114,
        visual = ImageVisual("selectGameModeScene/exitApplicationButton.png")
    ).apply {
        onMouseClicked = {
            NovaLunaApplication.exit()
        }
    }

    // Initialise the scene with all its components
    init {
        background = ImageVisual("background.jpg", width = 1920, height = 1080)
        placementPane.addAll(finalPlacement)
        addComponents(finishedMenuSceneTitle, placementPane, mainMenuButton, exitApplicationButton)
    }

    override fun refreshAfterGameEnd(placementList: List<Player>) {
        finalPlacement.text = placementList
            .withIndex()
            .joinToString(separator = "\n") { (index, player) ->
                "${index + 1}. ${player.name} (${player.tokens} Tokens left)"
            }
    }

}
