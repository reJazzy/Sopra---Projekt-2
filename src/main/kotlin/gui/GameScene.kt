package gui

import entity.Player
import entity.Tile
import entity.PlayerType
import service.Refreshable
import service.RootService

import tools.aqua.bgw.components.ComponentView
import tools.aqua.bgw.components.container.Area
import tools.aqua.bgw.components.gamecomponentviews.GameComponentView
import tools.aqua.bgw.components.gamecomponentviews.TokenView
import tools.aqua.bgw.components.layoutviews.CameraPane
import tools.aqua.bgw.components.layoutviews.GridPane
import tools.aqua.bgw.components.uicomponents.Button
import tools.aqua.bgw.components.uicomponents.Label
import tools.aqua.bgw.core.Alignment
import tools.aqua.bgw.core.BoardGameScene
import tools.aqua.bgw.core.Color
import entity.PlayerColor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import service.ConnectionState
import tools.aqua.bgw.animation.DelayAnimation
import kotlin.collections.mapOf
import tools.aqua.bgw.util.BidirectionalMap
import tools.aqua.bgw.util.Coordinate
import tools.aqua.bgw.util.Font
import tools.aqua.bgw.visual.ColorVisual
import tools.aqua.bgw.visual.ImageVisual
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin
import tools.aqua.bgw.visual.CompoundVisual
import tools.aqua.bgw.visual.SingleLayerVisual
import kotlin.coroutines.cancellation.CancellationException

// Constant values used
const val PLAYER_TILE_BOARD_SIZE_W = 981.0
const val PLAYER_TILE_BOARD_SIZE_H = 719.0
private val MOON_WHEEL_CENTER = Coordinate(xCoord = 393, yCoord = 446)
const val MOON_WHEEL_RADIUS = 290
const val MOON_WHEEL_IMAGE_SIZE = 600
const val TILE_SIZE = 85
const val TOKEN_SIZE = 30.0
private val opponentButtonPositions = listOf(
    Coordinate(xCoord = 895, yCoord = 930),
    Coordinate(xCoord = 1242, yCoord = 930),
    Coordinate(xCoord = 1589, yCoord = 930)
)
const val DRAW_PILE_SIZE = 94.8
const val SLOW_SIMULATION_SPEED = 5000
const val NORMAL_SIMULATION_SPEED = 1000
const val FAST_SIMULATION_SPEED = 500

const val TWO_PLAYER_BOARD = 34
const val THREE_PLAYER_BOARD = 23
const val FOUR_PLAYER_BOARD = 17
const val OPACITY = 0.9
const val NO_COLUMNS = 10
const val MOON_WHEEL_OFFSET = 10
const val DEGREE_PER_POSITION = 30.0
const val FIRST_POSITION = 90.0
const val MOON_FACE_OFFSET = 107
const val THREE_PLAYERS = 3
const val FOUR_PLAYERS = 4
const val GRID_WIDTH = 1520.0
const val GRID_HEIGHT = 880.0

/**
 * [BoardGameScene] which is the central scene of the NovaLunaGame. It displays the moon wheel, draw stack as well as
 * the meeple. Depending on the game mode, the following buttons are visible: undo, redo, save game, 1x / 2x / 3x
 * simulation speed. In case of 0-2 tiles around the wheel, a refill button is available. The scene also shows the
 * current players "discard area" and allows him/her to click on the other players names to look at their tiles.
 *
 * @param rootService The [RootService] that manages the game state.
 */
class GameScene(private val rootService: RootService) : BoardGameScene(width = 1920, height = 1080), Refreshable {

    private var simulationSpeed: Int = NORMAL_SIMULATION_SPEED // [ms]; default = normal speed

    // Tiles
    private val tileViews: BidirectionalMap<Tile, TokenView> = BidirectionalMap()

    // Player token visuals
    private val playerTokenViews = mutableListOf<TokenView>()
    private val playerTokenSlots = mutableListOf<Int>()
    private val tokenVisuals = mapOf(
        PlayerColor.WHITE  to ImageVisual("gameScene/whiteToken.png"),
        PlayerColor.ORANGE to ImageVisual("gameScene/orangeToken.png"),
        PlayerColor.BLUE   to ImageVisual("gameScene/blueToken.png"),
        PlayerColor.BLACK  to ImageVisual("gameScene/blackToken.png")
    )

    private var lastChosenWheelSlot = -1
    private var selectedTile: Tile? = null

    //Save states of the wheel
    private val wheelViews = mutableListOf<TokenView>()

    // Moon wheel
    private val moonWheelView = TokenView(
        posX = MOON_WHEEL_CENTER.xCoord - MOON_WHEEL_IMAGE_SIZE / 2,
        posY = MOON_WHEEL_CENTER.yCoord - MOON_WHEEL_IMAGE_SIZE / 2,
        width = MOON_WHEEL_IMAGE_SIZE, height = MOON_WHEEL_IMAGE_SIZE,
        // moonwheel needs to be lowercase on linux and Mac systems
        visual = ImageVisual("gameScene/moonwheel.png")
    )

    // Meeple
    private val meepleView = TokenView(
        posX = 0.0, posY = 0.0,
        width = 85, height = 85,
        visual = ImageVisual("gameScene/meeple.png")
    )

    // Moon Wheel slots
    private val moonWheelSlots: List<Coordinate> = List(size = 12) { i ->
        val moonWheelAngle = Math.toRadians(i * DEGREE_PER_POSITION - FIRST_POSITION)
        val r = MOON_WHEEL_RADIUS + MOON_WHEEL_OFFSET
        Coordinate(
            xCoord = (MOON_WHEEL_CENTER.xCoord + r * cos(x = moonWheelAngle)).toInt(),
            yCoord = (MOON_WHEEL_CENTER.yCoord + r * sin(x = moonWheelAngle)).toInt()
        )
    }

    // Moon face slots
    private val moonFaceSlots: List<Coordinate> = List(size = 24) { i ->
        // each step is 360/24 = 15°
        val angle = Math.toRadians(i * DEGREE_PER_POSITION/2 - FIRST_POSITION)
        // pull in from the big tile ring
        val r = MOON_WHEEL_RADIUS - MOON_FACE_OFFSET
        Coordinate(
            xCoord = (MOON_WHEEL_CENTER.xCoord + r * cos(angle)).toInt(),
            yCoord = (MOON_WHEEL_CENTER.yCoord + r * sin(angle)).toInt()
        )
    }

    // Draw pile and count
    private val drawPile = Button(
        posX = MOON_WHEEL_CENTER.xCoord - DRAW_PILE_SIZE/2, posY = MOON_WHEEL_CENTER.yCoord - DRAW_PILE_SIZE/2,
        width = 94.8, height = 94.8,
        visual = ImageVisual("tiles/tile_back.png")
    )
    private val drawPileCount = Label(
        text = "",
        alignment = Alignment.CENTER,
        font = Font(size = 60, Color(hex = "#000000"), family = "Just Me Again Down Here"),
        posX = MOON_WHEEL_CENTER.xCoord - DRAW_PILE_SIZE/2, posY = MOON_WHEEL_CENTER.yCoord - DRAW_PILE_SIZE/2,
        width = 94.8, height = 94.8,
    ).apply {
        onMouseClicked = {
            showDrawPilePane()
        }
    }

    // Current player tile board
    private var playerTileGrid: GridPane<TokenView>
    private var playerTileBoard: CameraPane<GridPane<TokenView>>

    // Current player's name and remaining number of tokens
    // Label that displays the currentConnectionState
    private val displayNetworkState = Label(
        text = rootService.networkService.connectionState.toString(),
        posX = MOON_WHEEL_CENTER.xCoord - MOON_WHEEL_RADIUS + 10, posY = 39,
        width = 515, height = 45,
        font = Font(size = 36, Color("#FFFFFF"), "Just Me Again Down Here"),
        visual = ImageVisual("gameScene/networkStateGame2.png"),
        alignment = Alignment.CENTER
    )

    // Current player's name and remaining number of tiles
    private val currentPlayerLabel = Label(
        text = "",
        posX = 895, posY = 31,
        width = 543, height = 60,
        alignment = Alignment.CENTER_LEFT,
        font = Font(size = 40, Color("#FFFFFF"), "Just Me Again Down Here")
    )

    // Buttons displaying the opponent's names (clickable -> show their tile boards)
    private val opponentButtons = mutableListOf<Pair<Button, Label>>()

    // Switch turn button
    private val switchTurnButton = Button(
        posX = 30, posY = 958,
        width = 192, height = 67,
        visual = ImageVisual("gameScene/switchTurnButton.png")
    ).apply {
        onMouseClicked = {
            rootService.gameService.switchTurn()
        }
    }

    // This button is used to refill the slots around the moon wheel
    private val refillButton = Button(
        posX = 30, posY = 889,
        width = 192, height = 67,
        visual = ImageVisual("gameScene/refillButton.png")
    ).apply {
        onMouseClicked = {
            rootService.playerActionService.fillSelectionTrack()
        }
    }

    // Undo Button
    // Undo Button
    private val undoButton = Button(
        posX = 1441, posY = 31,
        width = 45, height = 45,
        visual = ImageVisual("gameScene/undoButton.png")
    ).apply {
        onMouseClicked = {
            try {
                rootService.playerActionService.undo()
                showStatusMessage("Last action undone")
                refreshAfterUndo()
            } catch (_: IllegalArgumentException){
                showStatusMessage("Nothing to undo")
            }
        }
    }

    // Redo Button
    private val redoButton = Button(
        posX = 1509, posY = 31,
        width = 45, height = 45,
        visual = ImageVisual("gameScene/redoButton.png")
    ).apply  {
        onMouseClicked = { _ /* MouseEvent */ ->
            val game = rootService.currentGame
            if (game == null || !game.undoneTurn) {
                showStatusMessage("Nothing to redo")
            } else {
                try {
                    rootService.playerActionService.redo()
                    showStatusMessage("Last action redone")
                    refreshAfterRedo()
                } catch (_: IllegalStateException) {
                    showStatusMessage("Nothing to redo")
                }
            }
        }
    }

    // Save game Button
    private val saveGameButton = Button(
        posX = 1577, posY = 31,
        width = 45, height = 45,
        visual = ImageVisual("gameScene/saveGameButton.png")
    ).apply {
        isVisible = false
        onMouseClicked = {
            rootService.gameService.saveGame()
            showStatusMessage("Game Saved")
        }
    }

    // Simulation speed slow button
    private val simulationSpeedSlowButton = Button(
        posX = 1645, posY = 31,
        width = 45, height = 45,
        visual = ImageVisual("gameScene/1x.png")
    ).apply {
        onMouseClicked = {
            simulationSpeed = SLOW_SIMULATION_SPEED
            showStatusMessage("New Simulation Speed: $SLOW_SIMULATION_SPEED ms")
        }
    }

    // Simulation speed normal button
    private val simulationSpeedNormalButton = Button(
        posX = 1713, posY = 31,
        width = 45, height = 45,
        visual = ImageVisual("gameScene/2x.png")
    ).apply {
        onMouseClicked = {
            simulationSpeed = NORMAL_SIMULATION_SPEED
            showStatusMessage("New Simulation Speed: $NORMAL_SIMULATION_SPEED ms")

        }
    }

    // Simulation speed fast button
    private val simulationSpeedFastButton = Button(
        posX = 1781, posY = 31,
        width = 45, height = 45,
        visual = ImageVisual("gameScene/3x.png")
    ).apply {
        onMouseClicked = {
            simulationSpeed = FAST_SIMULATION_SPEED
            showStatusMessage("New Simulation Speed: $FAST_SIMULATION_SPEED ms")

        }
    }

    // Label to display changes in simulation speed / undo, redo, save
    private val promptLabel = Label(
        posX = 1441, posY = 85,
        width = 400, height = 60,
        alignment = Alignment.CENTER_LEFT,
        font = Font(size = 40, color = Color("#FFFFFF"), family = "Just Me Again Down Here")
    ).apply {
        isVisible = false
    }

    // Overlay with opponents tiles / draw pile
    private val overlayComponents = mutableListOf<ComponentView>()

    // Initialise the scene with all its components
    init {
        background = ImageVisual("background_transparent.jpg")

        // Dummys for player tile board (-> initialised in refreshAfterGameStart)
        playerTileGrid = GridPane<TokenView>(
            posX = 0, posY = 0,
            columns = 1, rows = 1,
        )
        playerTileBoard = CameraPane(
            posX = 0, posY = 0,
            width = 1.0, height = 1.0,
            target = playerTileGrid
        )

        addComponents(
            refillButton, undoButton, redoButton, saveGameButton, simulationSpeedSlowButton,
            simulationSpeedNormalButton, simulationSpeedFastButton, currentPlayerLabel,
            switchTurnButton, moonWheelView, drawPile, drawPileCount, promptLabel
        )

        refreshAfterGameStart()
    }

    private fun initPlayerTileBoard(noOfPlayers: Int): CameraPane<GridPane<TokenView>> {
        val gridSize = getGridSize(noOfPlayers)
        playerTileGrid = buildPlayerTileGrid(gridSize)
        return createCameraPane(gridSize)
    }

    private fun getGridSize(noOfPlayers: Int): Int = when (noOfPlayers) {
        2 -> TWO_PLAYER_BOARD
        THREE_PLAYERS -> THREE_PLAYER_BOARD
        FOUR_PLAYERS -> FOUR_PLAYER_BOARD
        else -> error("Only 2–4 players supported, but was $noOfPlayers")
    }

    private fun buildPlayerTileGrid(gridSize: Int): GridPane<TokenView> {
        val grid = GridPane<TokenView>(
            posX = 0, posY = 0,
            columns = gridSize, rows = gridSize,
            spacing = 2.0,
            layoutFromCenter = true
        )

        for (x in 0 until gridSize) {
            for (y in 0 until gridSize) {
                grid[x, y] = createTileView(x, y, gridSize)
            }
        }

        return grid
    }

    private fun createTileView(x: Int, y: Int, gridSize: Int): TokenView =
        TokenView(
            width = TILE_SIZE.toDouble(), height = TILE_SIZE.toDouble(),
            visual = ColorVisual(Color("#181929"))
        ).apply {
            onMouseClicked = {
                selectedTile?.let { tile ->
                    val coord = Coordinate(
                        x - gridSize / 2,
                        y - gridSize / 2
                    )
                    rootService.playerActionService.placeTile(coord, tile)
                    selectedTile = null
                }
            }
        }

    private fun createCameraPane(gridSize: Int): CameraPane<GridPane<TokenView>> =
        CameraPane(
            posX = 895, posY = 146,
            width = PLAYER_TILE_BOARD_SIZE_W, height = PLAYER_TILE_BOARD_SIZE_H,
            visual = ColorVisual(Color("#A2B3F6")),
            limitBounds = false,
            target = playerTileGrid
        ).apply {
            interactive = true
            zoom = 1.0
            pan(gridSize / 2.0, gridSize / 2.0, smooth = false)
        }

    private fun hidePane() {
        if (overlayComponents.isEmpty()) return
        //removeComponents(*overlayComponents.toTypedArray())
        for(component in overlayComponents) { removeComponents(component) }
        overlayComponents.clear()
    }
    private fun showDrawPilePane() {
        if (overlayComponents.isNotEmpty()) return
        val game = rootService.currentGame ?: return

        val paneBackground = Area<GameComponentView>(
            posX = 0.0, posY = 0.0,
            width = this.width, height = this.height,
            visual = ColorVisual(Color(0, 0, 0, alpha = 200))
        )
        overlayComponents.add(paneBackground)

        val rows = ceil(game.drawPile.size / NO_COLUMNS.toDouble()).toInt().coerceAtLeast(1)
        val grids = GridPane<TokenView>(
            posX = 200.0, posY = 100.0, columns = NO_COLUMNS, rows = rows, spacing = 8.0,
            layoutFromCenter = false
        ).apply {
            width = GRID_WIDTH
            height = GRID_HEIGHT
        }
        overlayComponents.add(grids)

        game.drawPile.forEachIndexed { idx,
                                       tile ->
            val tokenView = TokenView(
                0.0, 0.0, TILE_SIZE, TILE_SIZE,
                ImageVisual("tiles/%02d.png".format(tile.id))
            ).apply {
                isDisabled = true
            }
            grids[idx % NO_COLUMNS, idx / NO_COLUMNS] = tokenView
        }
        val closeButtonOverlay = Button(
            posX = width - 70.0, posY = 20.0, width = 50, height = 50,
            visual = ImageVisual("gameScene/closeButton.png"),
        ).apply { onMouseClicked = { hidePane() } }
        overlayComponents.add(closeButtonOverlay)

        //addComponents(*overlayComponents.toTypedArray())
        for (component in overlayComponents) { addComponents(component) }
    }

    private fun clearPreviousUIState() {
        selectedTile = null
        lastChosenWheelSlot = -1
        //removeComponents(*tileViews.entries.map { it.second }.toTypedArray())
        for (entry in tileViews.entries) { removeComponents(entry.second) }
        tileViews.clear()
        playerTokenSlots.clear()
        //removeComponents(*playerTokenViews.toTypedArray())
        for(view in playerTokenViews){ removeComponents(view) }
        playerTokenViews.clear()
        //removeComponents(*wheelViews.toTypedArray())
        for(view in wheelViews) { removeComponents(view) }
        wheelViews.clear()
        removeComponents(meepleView)
    }

    override fun refreshAfterGameStart() {
        // Get information about current game and players
        val game = rootService.currentGame ?: return
        val currentPlayer = game.players[game.currentPlayer]

        // Reset all selections and clear collections
        clearPreviousUIState()

        // Reinitialise player tile board (general set up!)
        removeComponents(playerTileBoard)
        playerTileBoard = initPlayerTileBoard(game.players.size)
        addComponents(playerTileBoard)

        // Draw pile count and current player label
        drawPileCount.text = game.drawPile.size.toString()
        currentPlayerLabel.text = "${currentPlayer.name} (${currentPlayer.tokens} Tokens Left)"

        // Opponent buttons
        updateOpponentButtons(game.players.filter { it != currentPlayer })

        if(game.networkGame) { addComponents(displayNetworkState)
            displayNetworkState.isVisible = false }

        // Create tile objects once (-> bidirectional map with tile views)
        val allTiles = buildSet {
            addAll(game.drawPile)
            addAll(game.moonWheel.slots.filterNotNull())
            // For loaded games
            game.players.forEach { player ->
                addAll(player.playerTileBoard.values)
            }
        }
        for(tile in allTiles) { tileViews[tile] = TokenView(posX = 0.0, posY = 0.0, width = TILE_SIZE, height =
            TILE_SIZE, visual = ImageVisual(path = "tiles/%02d.png".format(tile.id)))
        }

        // Fill player tile board from loaded state
        val playerBoard = currentPlayer.playerTileBoard
        val gridSize = getGridSize(game.players.size)
        for (x in -gridSize / 2 until gridSize / 2) {
            for (y in -gridSize / 2 until gridSize / 2) {
                val coord = Coordinate(x, y)
                val tile = playerBoard[coord]
                if (tile != null) {
                    val gridX = x + gridSize / 2
                    val gridY = y + gridSize / 2
                    tileViews[tile].isDisabled = true
                    playerTileGrid[gridX, gridY] =  tileViews[tile]
                }
            }
        }
        game.players.forEach { player -> updatePlayerTileBoardGrid(player) }

        // Place 12 tiles around the moon wheel
        game.moonWheel.slots.forEachIndexed { index, tile -> tile?.let { actualTile ->
                val slot = moonWheelSlots[index]
                val tv = tileViews[actualTile].apply {
                    posX = slot.xCoord - width / 2
                    posY = slot.yCoord - height / 2

                    // Only next three clickable
                    if (index in getNextThreeTiles()) {
                        isDisabled = false
                        onMouseClicked = {
                            lastChosenWheelSlot = index
                            selectedTile = actualTile
                            rootService.playerActionService.chooseTile(index)
                        }
                    } else {
                        isDisabled = true
                        onMouseClicked = {}
                    }
                }
                addComponents(tv)
                wheelViews += tv
            }
        }

        // Place meeple
        val meeplePos = game.moonWheel.meeplePosition
        meepleView.posX = moonWheelSlots[meeplePos].xCoord - meepleView.width / 2
        meepleView.posY = moonWheelSlots[meeplePos].yCoord - meepleView.height / 2
        addComponents(meepleView)

        // Place player tokens
        val tokenVis = game.players.mapIndexed { index, player ->
            val base = moonFaceSlots[player.travelledDistance]
            TokenView(posX = base.xCoord - TOKEN_SIZE/2 + index * 3.0, posY = base.yCoord - TOKEN_SIZE/2 + index * 3.0,
                width = TOKEN_SIZE, height = TOKEN_SIZE, visual = tokenVisuals[player.playerColor] ?: return
            ).apply { isDisabled = true }.also { playerTokenSlots += player.travelledDistance }
        }
        tokenVis.asReversed().forEach { addComponents(it) }
        playerTokenViews += tokenVis

        // Visibility of buttons (top right) depending on game mode / player types
        val isNetworkGame = rootService.currentGame?.players?.any { it.playerType == PlayerType.NETWORK } == true
        listOf(undoButton, redoButton, saveGameButton).forEach { it.isVisible = !isNetworkGame }

        val hasBot = game.players.any { it.playerType != PlayerType.LOCAL }
        listOf(simulationSpeedSlowButton, simulationSpeedNormalButton, simulationSpeedFastButton)
            .forEach { it.isVisible = hasBot }


        // Other buttons (bottom left)
        refillButtonVisibility()
        switchTurnButton.isVisible = false

        // Disable elements for network games
        updateInteractionState()
    }

    private fun showPlayerPane(playerIdx: Int){
        if (overlayComponents.isNotEmpty()) return
        val game = rootService.currentGame ?: return
        val opponent = game.players[playerIdx]

        val backgroundPlayerPane = Area<GameComponentView>(
            posX = 0.0, posY = 0.0, width = this.width, height = this.height,
            visual = ColorVisual(Color(0,0,0, alpha = 200))
        )
        overlayComponents.add(backgroundPlayerPane)

        val boardName = Label(
            text = "${opponent.name}'s Board", posX = width/2 - 200, posY = 40.0, width = 400.0, height = 50.0,
            alignment = Alignment.CENTER, font = Font(size = 32, Color.WHITE, "Just  Me Again Down Here")
        )
        overlayComponents.add(boardName)

        // build a grid the same size as your main playerTileGrid
        val boardGrids = GridPane<TokenView>(
            posX = width/2 - PLAYER_TILE_BOARD_SIZE_W/2, posY = 120.0,
            columns = playerTileGrid.columns, rows = playerTileGrid.columns, spacing = 2.0, layoutFromCenter = false
        ).apply {
            width = PLAYER_TILE_BOARD_SIZE_W
            height = PLAYER_TILE_BOARD_SIZE_H
        }
        overlayComponents.add(boardGrids)

        // center-offset = half of the grid
        val center = playerTileGrid.columns / 2
        for ((coord, tile) in opponent.playerTileBoard) {
            // translate from your stored (–center...+center) coords into 0...gridSize-1
            val gridPosX = coord.xCoord.toInt() + center
            val gridPosY = coord.yCoord.toInt() + center
            if (gridPosX in 0 until playerTileGrid.columns && gridPosY in 0 until playerTileGrid.columns) {
                val tokVis = TokenView(0.0, 0.0, TILE_SIZE, TILE_SIZE,
                    ImageVisual("tiles/%02d.png".format(tile.id))
                ).apply { isDisabled = true }
                boardGrids[gridPosX, gridPosY] = tokVis
            }
        }


        val closeButton = Button(
            posX = width - 70.0, posY = 20.0, width = 50.0, height = 50.0,
            visual = ImageVisual("gameScene/closeButton.png")
        ).apply { onMouseClicked = {hidePane()} }
        overlayComponents.add(closeButton)

        //addComponents(*overlayComponents.toTypedArray())
        for (component in overlayComponents){ addComponents(component) }
    }

    private fun refillButtonVisibility(){
        val game = rootService.currentGame ?: return
        val countTiles = game.moonWheel.slots.count{it != null}

        refillButton.isVisible = countTiles in 1..2 && game.drawPile.isNotEmpty() &&
                game.players[game.currentPlayer].playerType == PlayerType.LOCAL
    }

    override fun refreshAfterRedo() {
        val last = rootService.currentGame?.lastPlacedTile?.first
        if (last != null) {
            refreshAfterTilePlaced(last)
        }
        reorderPlayerTokens()
    }

    override fun refreshAfterUndo() {
        reorderPlayerTokens()

    }

    override fun refreshAfterSwitchTurn() {
        // Get information about current game and players
        val game = rootService.currentGame ?: return
        val currentPlayer = game.players[game.currentPlayer]
        val opponents = game.players.filter { it != currentPlayer }

        // Draw pile count and current player label
        drawPileCount.text = game.drawPile.size.toString()
        currentPlayerLabel.text = "${currentPlayer.name} (${currentPlayer.tokens} Tokens Left)"

        // Refill and switch turn button
        refillButtonVisibility()
        switchTurnButton.isVisible = false

        // Only save games at the start of a turn
        saveGameButton.isVisible = true

        // Refresh the current player's tile board
        refreshPlayerTileBoard(currentPlayer)

        // Player token slots
        playerTokenSlots.clear()
        game.players.forEach { player ->
            playerTokenSlots += player.travelledDistance
        }

        // Update opponent buttons
        updateOpponentButtons(opponents)

        // Next three tiles around the moon wheel clickable
        game.moonWheel.slots.forEachIndexed { idx, tile ->
            tile?.let { actualTile ->
                val view = tileViews[actualTile]
                if (idx in getNextThreeTiles()) {
                    view.isDisabled = false
                    view.onMouseClicked = {
                        lastChosenWheelSlot = idx
                        rootService.playerActionService.chooseTile(idx)
                    }
                } else {
                    view.isDisabled = true
                    view.onMouseClicked = {}
                }
            }
        }

        // Bot setup
        if (currentPlayer.playerType != PlayerType.LOCAL) {
            val delay = DelayAnimation(simulationSpeed)
            delay.onFinished = {
                rootService.botService.doBotTurn(currentPlayer.playerType)
            }
            this.playAnimation(delay)
        }

        selectedTile = null

        // Disable elements for network games
        updateInteractionState()
    }

    private fun refreshPlayerTileBoard(currentPlayer: Player) {
        // Reset all fields
        for (x in 0 until playerTileGrid.columns) {
            for (y in 0 until playerTileGrid.columns) {
                playerTileGrid[x, y]?.visual = ColorVisual(Color("#181929"))
                playerTileGrid[x, y]?.isDisabled = false
            }
        }

        // Fill in player tiles (with solved tasks)
        updatePlayerTileBoardGrid(currentPlayer)

        // Disable elements for network games
        updateInteractionState()


    }

    override fun refreshAfterTileChosen(chosenTile: Tile) {
        val game = rootService.currentGame ?: return
        val currentPlayer = game.players[game.currentPlayer]
        saveGameButton.isVisible = false

        currentPlayerLabel.text = "test"

        // Initialise player token slots
        playerTokenSlots.clear()
        game.players.forEach { player -> playerTokenSlots += player.travelledDistance }

        // 1) Always move the meeple to wherever the service put it
        val meeplePos = game.moonWheel.meeplePosition
        meepleView.posX = moonWheelSlots[meeplePos].xCoord - meepleView.width  / 2
        meepleView.posY = moonWheelSlots[meeplePos].yCoord - meepleView.height / 2
        run {
            val activePlayerIndex = game.currentPlayer

            // Place player token
            val tokenView = playerTokenViews[activePlayerIndex]
            val faceSlot = moonFaceSlots[playerTokenSlots[activePlayerIndex] % moonFaceSlots.size]
            tokenView.posX = faceSlot.xCoord - tokenView.width / 2 + (activePlayerIndex * THREE_PLAYERS)
            tokenView.posY = faceSlot.yCoord - tokenView.height / 2 + (activePlayerIndex * THREE_PLAYERS)
            removeComponents(tokenView)
            addComponents(tokenView)
        }

        // 2) For first tile: place directly
        if(currentPlayer.playerTileBoard.isEmpty()){
            rootService.playerActionService.placeTile(Coordinate(0,0), chosenTile)
            saveGameButton.isVisible = false
        } else{
            // we’re in the “place a non-first tile” case
            selectedTile = chosenTile

            // fetch only *this* player's occupied coords
            val placed = currentPlayer.playerTileBoard.keys

            // generate exactly the four neighbours of every placed tile
            val candidates: Set<Coordinate> = placed.flatMap { p ->
                listOf(
                    Coordinate(p.xCoord + 1, p.yCoord),
                    Coordinate(p.xCoord - 1, p.yCoord),
                    Coordinate(p.xCoord, p.yCoord + 1),
                    Coordinate(p.xCoord, p.yCoord - 1)
                )
            }.toSet()

            for (x in 0 until playerTileGrid.columns) {
                for (y in 0 until playerTileGrid.rows) {
                    val coord = Coordinate(x - playerTileGrid.columns / 2,y - playerTileGrid.rows / 2)
                    // enable exactly those cells which are not already occupied by *this* player,
                    // but *are* one of our `candidates`
                    playerTileGrid[x, y]?.isDisabled = !(coord !in placed && coord in candidates)
                }
            }
        }

        // 4) Now remove **all** the old wheel‐tile views and rebuild from the service state:
        removeComponents(meepleView)
        //removeComponents(*wheelViews.toTypedArray())
        for(view in wheelViews){ removeComponents(view) }
        wheelViews.clear()

        game.moonWheel.slots.forEachIndexed { idx, tile ->
            tile?.let { actualTile ->
                val slot = moonWheelSlots[idx]
                val tv = tileViews[actualTile].apply {
                    posX = slot.xCoord - width / 2
                    posY = slot.yCoord - height / 2

                    // No tile clickable
                    isDisabled = true
                    onMouseClicked = {}
                }
                addComponents(tv)
                wheelViews += tv
            }
        }

        // 5) Re-add the meeple **after** the tiles so it stays on top
        addComponents(meepleView)

        // Refill and save game button
        refillButton.isVisible = false

        // Disable elements for network games
        updateInteractionState()


    }

    override fun refreshAfterTilePlaced(chosenTile: Tile) {
        val game = rootService.currentGame ?: return
        val currentPlayer = game.players[game.currentPlayer]

        // Update all tiles (in case older ones got solved)
        updatePlayerTileBoardGrid(currentPlayer)

        // Updates
        currentPlayerLabel.text = "${currentPlayer.name} (${currentPlayer.tokens} Tokens Left)"
        selectedTile = null

        // Disable elements for network games
        updateInteractionState()
        refillButton.isVisible = false

        // Switch turn button (local game: always after tile placed; network game: only for current player)
        if(game.players[game.currentPlayer].name == rootService.networkService.client?.playerName) {
            switchTurnButton.isVisible = true
        }
        val isNetworkGame = rootService.networkService.client != null
        val isMyTurn = currentPlayer.name == rootService.networkService.client?.playerName
        switchTurnButton.isVisible = !isNetworkGame || isMyTurn

        // Save game button -> at start of turns
        saveGameButton.isVisible = false
    }

    override fun refreshAfterSelectionTrackFilled() {
        val game = rootService.currentGame ?: return

        //Update the draw pile count
        drawPileCount.text = game.drawPile.size.toString()

        //removeComponents(*wheelViews.toTypedArray())
        for (view in wheelViews){ removeComponents(view) }
        wheelViews.clear()

        game.moonWheel.slots.forEachIndexed { index, tile ->
            tile?.let { t ->
                val tv = tileViews[t]
                val slot = moonWheelSlots[index]
                tv.posX = slot.xCoord - tv.width / 2
                tv.posY = slot.yCoord - tv.height / 2

                // Only next three clickable
                if (index in getNextThreeTiles()) {
                    tv.isDisabled = false
                    tv.onMouseClicked = {
                        lastChosenWheelSlot = index
                        selectedTile        = t
                        rootService.playerActionService.chooseTile(index)
                    }
                } else {
                    tv.isDisabled = true
                    tv.onMouseClicked = {}
                }

                addComponents(tv)
                wheelViews += tv
            }
        }

        // Refill button
        refillButtonVisibility()

        // Disable elements for network games
        updateInteractionState()

    }

    override fun refreshConnectionState(state: ConnectionState) {
        displayNetworkState.text = state.toString()
        displayNetworkState.isVisible = displayNetworkState.text.isNotBlank()
    }

    /**
     * Function to display new simulation speed settings (after button has been clicked) / display that an action has
     * been undone, redone oder the game has been saved.
     */
    private fun showStatusMessage(prompt: String) {
        promptLabel.text = prompt
        promptLabel.isVisible = true

        val showLabel = DelayAnimation(duration = 1500)
        showLabel.onFinished = {
            promptLabel.isVisible = false
        }
        playAnimation(showLabel)
    }

    /**
     * Function to get the next three tiles (starting from the moon figure position).
     */
    private fun getNextThreeTiles(): Set<Int> {
        val game = rootService.currentGame ?: return emptySet()
        val nextIndices = mutableSetOf<Int>()

        var currentIndex = game.moonWheel.meeplePosition
        var count = 0
        while (count < THREE_PLAYERS) {
            currentIndex = (currentIndex + 1) % game.moonWheel.slots.size
            if (game.moonWheel.slots[currentIndex] != null) {
                nextIndices.add(currentIndex)
                count++
            }
        }
        return nextIndices
    }

    private fun updateOpponentButtons(opponents: List<Player>) {
        val game = rootService.currentGame ?: return

        // Remove previous buttons
        opponentButtons.forEach { (btn, lbl) -> removeComponents(btn, lbl) }
        opponentButtons.clear()

        // Create new ones
        opponents.forEachIndexed { index, opponent ->
            if (index < opponentButtonPositions.size) {
                val pos = opponentButtonPositions[index]

                val button = Button(
                    posX = pos.xCoord, posY = pos.yCoord,
                    width = 287, height = 114,
                    visual = ImageVisual("gameScene/opponentBox.png")
                )

                val label = Label(
                    text = opponent.name,
                    posX = pos.xCoord, posY = pos.yCoord,
                    width = 287, height = 114,
                    font = Font(size = 40, color = Color("#FFFFFF"), family = "Just Me Again Down Here"),
                    alignment = Alignment.CENTER
                ).apply {
                    onMouseClicked = {
                        val actualIdx = game.players.indexOf(opponent)
                        showPlayerPane(actualIdx)
                    }
                }

                addComponents(button, label)
                opponentButtons += (button to label)
            }
        }
    }

    private fun updatePlayerTileBoardGrid(player: Player) {
        for ((coord, tile) in player.playerTileBoard) {
            val gridX = coord.xCoord + playerTileGrid.columns / 2
            val gridY = coord.yCoord + playerTileGrid.columns / 2

            if (gridX.toInt() !in 0 until playerTileGrid.columns ||
                gridY.toInt() !in 0 until playerTileGrid.columns) continue

            val visuals = mutableListOf<SingleLayerVisual>()
            visuals += ImageVisual("tiles/%02d.png".format(tile.id))

            // Check which tasks are solved
            val solvedTasks = mutableListOf<String>()
            if (tile.task1?.isSolved == true) solvedTasks += "task1"
            if (tile.task2?.isSolved == true) solvedTasks += "task2"
            if (tile.task3?.isSolved == true) solvedTasks += "task3"

            // Token overlay bei gelösten Aufgaben
            if (solvedTasks.isNotEmpty()) {
                visuals += ImageVisual(
                    "gameScene/tasks/${solvedTasks.joinToString("")}_${player.playerColor.name.lowercase()}.png"
                ).apply {
                    opacity = OPACITY
                }
            }

            playerTileGrid[gridX.toInt(), gridY.toInt()]?.apply {
                visual = CompoundVisual(visuals)
                isDisabled = true
            }
        }
    }

    private fun updateInteractionState() {
        val game = rootService.currentGame ?: return
        val current = game.players[game.currentPlayer]
        val overlayActive = overlayComponents.isNotEmpty()

        // Network Check
        val isNetworkGame = rootService.networkService.client != null

        // Bot and Player Turns
        val isBotTurn = current.playerType == PlayerType.RANDOM_BOT || current.playerType == PlayerType.HARD_BOT
        val isMyOnlineTurn = isNetworkGame && current.name == rootService.networkService.client?.playerName
        val isMyLocalTurn = !isNetworkGame && current.playerType == PlayerType.LOCAL
        val allowInteraction = (isMyOnlineTurn || isMyLocalTurn) && !isBotTurn

        // Update UI elements
        updateControlButtons(allowInteraction, overlayActive)
        updateGridAndViews(allowInteraction, overlayActive)

        // Draw pile
        drawPile.isDisabled = !allowInteraction
        drawPileCount.isDisabled = !allowInteraction

        // Hide refill and switch turn during bot turns
        if (isBotTurn) {
            refillButton.isVisible = false
            switchTurnButton.isVisible = false
        } else {
            refillButtonVisibility()
        }
    }

    private fun updateControlButtons(allowInteraction: Boolean, overlayActive: Boolean) {
        val disable = !allowInteraction || overlayActive
        undoButton.isDisabled = disable
        redoButton.isDisabled = disable
        saveGameButton.isDisabled = disable
        simulationSpeedSlowButton.isDisabled = overlayActive
        simulationSpeedNormalButton.isDisabled = overlayActive
        simulationSpeedFastButton.isDisabled = overlayActive
    }

    private fun updateGridAndViews(allowInteraction: Boolean, overlayActive: Boolean) {
        // Player grid
        for (x in 0 until playerTileGrid.columns)
            for (y in 0 until playerTileGrid.rows)
                playerTileGrid[x, y]?.isDisabled = !allowInteraction || overlayActive

        // Tiles around the wheel
        wheelViews.forEach { it.isDisabled = !allowInteraction || overlayActive }

        // Opponent-board buttons
        opponentButtons.forEach { (btn, lbl) ->
            btn.isDisabled = !allowInteraction || overlayActive
            lbl.isDisabled = !allowInteraction || overlayActive
        }
    }

    private fun reorderPlayerTokens() {
        val game = rootService.currentGame ?: return
        playerTokenViews.forEach { removeComponents(it) }
        val viewWithDistance = game.players.mapIndexed { idx, player ->
            playerTokenViews[idx] to player.travelledDistance
        }
        viewWithDistance
            .sortedBy { it.second }
            .forEach { (tv, _) -> addComponents(tv) }
    }

}
