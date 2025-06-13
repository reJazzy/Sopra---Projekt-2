package gui

import entity.Player
import entity.Tile
import service.RootService
import service.Refreshable

import tools.aqua.bgw.core.BoardGameScene
import tools.aqua.bgw.visual.ImageVisual
import tools.aqua.bgw.components.uicomponents.Button
import tools.aqua.bgw.components.uicomponents.Label
import tools.aqua.bgw.util.Font
import tools.aqua.bgw.core.Alignment
import tools.aqua.bgw.core.Color

/**
 * [BoardGameScene] which is the central scene of the NovaLunaGame. It displays the moon wheel, draw stack as well as
 * the meeple. Depending on the game mode, the following buttons are visible: undo, redo, save game, 1x / 2x / 3x
 * simulation speed. In case of 0-2 tiles around the wheel, a refill button is available. The scene also shows the
 * current players "discard area" and allows him/her to click on the other players names to look at their tiles.
 *
 * @param rootService The [RootService] that manages the game state.
 */
class GameScene(private val rootService: RootService) : BoardGameScene(width = 1920, height = 1080), Refreshable {

    // TODO: add tiles (probably bidirectional map)

    // Player token visuals
    private val whiteToken = ImageVisual("gameScene/whiteToken.png")
    private val blueToken = ImageVisual("gameScene/blueToken.png")
    private val orangeToken = ImageVisual("gameScene/orangeToken.png")
    private val blackToken = ImageVisual("gameScene/blackToken.png")

    // Moon wheel and meeple visuals
    private val moonWheel = ImageVisual("gameScene/moonWheel.png")
    private val meeple = ImageVisual("gameScene/meeple.png")

    // Draw pile and count
    private val drawPile = Button(
        posX = 311.87, posY = 366.24,
        width = 323.16, height = 323.16,
        visual = ImageVisual("tiles/tile_back.png")
    )
    private val drawPileCount = Label(
        text = "",
        alignment = Alignment.CENTER,
        font = Font(size = 60, Color(red = 162, green = 179,blue = 246), "Just Me Again Down Here"),
        posX = 459, posY = 460,
        width = 52, height = 96,
    ).apply {
        onMouseClicked = {
            // TODO: show tiles of draw pile (eg displayed in overlay)
            // TODO: show number of elements and refresh after every refill of the wheel
        }
    }

    // TODO: add "discard area" for current player -> CameraPane bgw

    // Current player's name
    private val currentPlayerLabel = Label(
        text = "",
        posX = 895, posY = 31,
        width = 92*2, height = 60,
        alignment = Alignment.CENTER,
        font = Font(size = 40, Color("#FFFFFF"), "Just Me Again Down Here")
    )

    // TODO: add 3 buttons to display the other players tiles (1-3 visible depending on number of players)


    // This button is used to refill the slots around the moon wheel
    private val refillButton = Button(
        posX = 66, posY = 953,
        width = 104, height = 67,
        visual = ImageVisual("gameScene/refillButton.png")
    ).apply {
        onMouseClicked = {
            // TODO: logic + nice to have: button = isInvisible as long as there are 3+ tiles around the moon wheel
        }
    }

    // Undo Button
    // TODO: only visible for hotseat
    private val undoButton = Button(
        posX = 1441, posY = 31,
        width = 45, height = 45,
        visual = ImageVisual("gameScene/undoButton.png")
    ).apply {
        onMouseClicked = {
            rootService.playerActionService.undo()
            // TODO drop last from game log
        }
    }

    // Redo Button
    // TODO: only visible for hotseat
    private val redoButton = Button(
        posX = 1509, posY = 31,
        width = 45, height = 45,
        visual = ImageVisual("gameScene/redoButton.png")
    ).apply {
        onMouseClicked = {
            rootService.playerActionService.redo()
            // TODO: update players tile map
        }
    }

    // Save game Button
    // TODO: only visible for hotseat
    private val saveGameButton = Button(
        posX = 1577, posY = 31,
        width = 45, height = 45,
        visual = ImageVisual("gameScene/saveGameButton.png")
    ).apply {
        onMouseClicked = {
            rootService.gameService.saveGame()
        }
    }

    // Simulation speed slow button
    private val simulationSpeedSlowButton = Button(
        posX = 1645, posY = 31,
        width = 45, height = 45,
        visual = ImageVisual("gameScene/1x.png")
    ).apply {
        onMouseClicked = {
            // TODO: logic
        }
    }

    // Simulation speed normal button
    private val simulationSpeedNormalButton = Button(
        posX = 1713, posY = 31,
        width = 45, height = 45,
        visual = ImageVisual("gameScene/2x.png")
    ).apply {
        onMouseClicked = {
            // TODO: logic
        }
    }

    // Simulation speed fast button
    private val simulationSpeedFastButton = Button(
        posX = 1781, posY = 31,
        width = 45, height = 45,
        visual = ImageVisual("gameScene/3x.png")
    ).apply {
        onMouseClicked = {
            // TODO: logic
        }
    }

    // Initialise the scene with all its components
    init {
        background = ImageVisual("background_transparent.png", width = 1920, height = 1080)
        // TODO: always add components
        addComponents(refillButton, undoButton, redoButton, saveGameButton, simulationSpeedSlowButton,
            simulationSpeedNormalButton, simulationSpeedFastButton, drawPile, drawPileCount, currentPlayerLabel)
    }

    override fun refreshAfterGameStart() {
        // Get current game and players
        val game = rootService.currentGame ?: return
        val currentPlayer = game.players[game.currentPlayer]
        val otherPlayers = game.players.filter { it != currentPlayer }

        // Draw pile count and current player label
        drawPileCount.text = game.drawPile.size.toString()
        currentPlayerLabel.text = currentPlayer.name

        // TODO: implement everything else (lost motivation)
    }

    override fun refreshAfterRedo() {
        // TODO
    }

    override fun refreshAfterUndo() {
        // TODO
    }

    override fun refreshAfterSwitchTurn() {
        // Get current game and players
        val game = rootService.currentGame ?: return
        val currentPlayer = game.players[game.currentPlayer]
        val otherPlayers = game.players.filter { it != currentPlayer }

        // Draw pile count and current player label
        drawPileCount.text = game.drawPile.size.toString()
        currentPlayerLabel.text = currentPlayer.name

        // TODO implement everything else (lost motivation)
    }

    override fun refreshAfterTileChosen(chosenTile: Tile) {
        // TODO
    }

    override fun refreshAfterTilePlaced(chosenTile: Tile) {
        // TODO
    }

    override fun refreshAfterSelectionTrackFilled() {
        // TODO
    }

}
