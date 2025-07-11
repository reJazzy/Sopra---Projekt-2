package service

import entity.Player
import entity.NovaLunaGame
import entity.MoonWheel
import entity.Tile
import entity.TileColor
import entity.TileTask
import service.bot.THREE_TILES
import tools.aqua.bgw.util.Coordinate

const val MOON_WHEEL_SLOTS = 12
const val MOON_FACE_SLOTS = 24

/**
 * This class provides functionality related to possible player actions.
 *
 * @constructor Creates a new PlayerActionService instance.
 *
 * @param [rootService] The [RootService] that manages the game state.
 */
class PlayerActionService(private val rootService: RootService) : AbstractRefreshingService() {

    /**
     *  Allows the [Player] to fill up to 11 free spaces on the [MoonWheel] with [Tile]s from
     *  the [NovaLunaGame.drawPile]. The [MoonWheel.meeplePosition] should not be filled.
     *  This can only be executed when 0-2 tiles are left on the wheel.
     *  When the [NovaLunaGame.drawPile] has fewer [Tile]s than needed,
     *  the [MoonWheel] will be filled as much as possible. Remaining slots will remain empty.
     *
     *  Precondition:
     *  - 0-2 Tiles are left on [MoonWheel.slots]
     *  - [NovaLunaGame] is running
     *
     *  Postcondition:
     *  - All needed [Tile]s are removed from the [NovaLunaGame.drawPile]
     *  - All [Tile]s drawn are placed on the [MoonWheel.slots] until all slots are full or the drawPile is empty
     *
     * @throws IllegalArgumentException when more than 2 tiles are left on the Moon Wheel.
     * @throws IllegalStateException when no game is currently running.
     */
    fun fillSelectionTrack() {
        val currentGame = rootService.currentGame
        checkNotNull(currentGame) { "No game is currently running!" }

        // MoonWheel always has to have 12 Slots which are either filled with a tile or null
        require(currentGame.moonWheel.slots.size == MOON_WHEEL_SLOTS) { "Moon Wheel is not set correctly!" }

        // count how many slots contain tiles and not null
        var tileCounter = 0
        currentGame.moonWheel.slots.forEach { tile ->
            if (tile != null) {
                tileCounter++
            }
        }
        require(tileCounter < THREE_TILES) {
            "Selection Track may only be filled when only 0-2 tiles remain!"
        }

        // go through every slot in the moon wheel, starting from the meeple position + 1
        var i = (currentGame.moonWheel.meeplePosition + 1) % MOON_WHEEL_SLOTS
        repeat(times = 11) {
            if (currentGame.moonWheel.slots[i] == null && currentGame.drawPile.isNotEmpty()) {
                currentGame.moonWheel.slots.removeAt(i)
                currentGame.moonWheel.slots.add(i, currentGame.drawPile.removeLast())
                if (rootService.networkService.connectionState == ConnectionState.MY_TURN) {
                    currentGame.trackRefilled = true
                }
            }
            i = (i + 1) % MOON_WHEEL_SLOTS
        }

        // TODO Game Log

        onAllRefreshables {
            refreshAfterSelectionTrackFilled()
        }
    }

    /**
     *  Allows the [Player] to choose one of the next three Tiles clockwise in front of the [MoonWheel.meeplePosition]
     *  Then the [Player]s Token is moved clockwise on the moon track as many spaces
     *  as the chosen Tile's cost indicates.
     *
     *  Precondition:
     *  - [MoonWheel.slots] is not empty
     *  - [NovaLunaGame] is running
     *
     *  Postconditions:
     *  - The valid tile at [chosenSlot] was removed from the Moon Wheel.
     *  - [MoonWheel.meeplePosition] was moved to [chosenSlot]
     *  - [Player.travelledDistance] was increased by the cost of the tile that was in the [chosenSlot] position.
     *
     *  @param chosenSlot The index in [MoonWheel.slots] of the Tile the player wants to choose.
     *
     *  @throws IllegalStateException if the Preconditions are not fulfilled
     */
    fun chooseTile(chosenSlot: Int) {

        val game = rootService.currentGame
        checkNotNull(game) { "No game started yet." }

        validateMoonWheelState(chosenSlot)

        val currentPlayer = game.players[game.currentPlayer]
        //Checks if chosen tile is valid
        if (isInNextThreeTiles(game.moonWheel.slots, game.moonWheel.meeplePosition, chosenSlot)) {

            val chosenTile = game.moonWheel.slots[chosenSlot]
            checkNotNull(chosenTile) { "Chosen tile must not be empty" }

            game.moonWheel.slots[chosenSlot] = null
            game.moonWheel.meeplePosition = chosenSlot
            //Update players travelled distance
            currentPlayer.travelledDistance += chosenTile.cost
            currentPlayer.height = 0
            //Update players height
            updatePlayerHeight(currentPlayer)

            //TODO update GameLog
            onAllRefreshables { refreshAfterTileChosen(chosenTile) }
        }
        //Chosen tile is not valid
        //else { throw IllegalArgumentException("Chosen tile is not valid.") }

    }

    private fun validateMoonWheelState(chosenSlot: Int) {
        val game = rootService.currentGame
        checkNotNull(game) { "No game started yet." }

        require(game.moonWheel.slots.size == MOON_WHEEL_SLOTS) { "Moon Wheel must have 12 slots." }
        require(game.moonWheel.meeplePosition in 0..MOON_WHEEL_SLOTS - 1) { "Meeple position is not valid" }
        require(chosenSlot in 0..MOON_WHEEL_SLOTS - 1) { "Chosen slot is not valid" }
        require(chosenSlot != game.moonWheel.meeplePosition) { "Chosen slot must be different from Meeple position" }
    }

    private fun updatePlayerHeight(currentPlayer: Player) {
        val game = rootService.currentGame
        checkNotNull(game) { "No game started yet." }

        for (player in game.players) {
            if (player != currentPlayer) {
                if (player.travelledDistance % MOON_FACE_SLOTS == currentPlayer.travelledDistance % MOON_FACE_SLOTS) {
                    currentPlayer.height++
                }
            }
        }
    }

    /**
     *  Allows the [Player] to place a Tile horizontally or vertically adjacent to
     *  another tile in his [Player.playerTileBoard].
     *  Additionally, checks if a [TileTask] is solved and if it is subtracting a token from [Player.tokens] and
     *  setting the [TileTask.isSolved] attribute to true.
     *
     *  Precondition:
     *  - [NovaLunaGame] is running
     *  - [selectedPlace] must be horizontally or vertically to an adjacent tile (or the first tile placed)
     *      and a [Tile] must not already be there
     *
     *  Postcondition:
     *  - [selectedTile] was placed into the [Player.playerTileBoard] at the specified coordinates [selectedPlace]
     *  - Solved [TileTask] are marked and player tokens are reduced by amount of solved [TileTask]s
     *
     *  @param selectedPlace The coordinates where the tile should be placed.
     *  @param selectedTile The tile that should be placed.
     *  @param board The player tile board where the tile should be placed on
     *
     *  @throws IllegalStateException When no game is currently running
     *  @throws IllegalArgumentException When the [selectedPlace] is already occupied by another tile.
     *  @throws IllegalArgumentException When no other tiles are adjacent to [selectedPlace],
     *  unless the [Player.playerTileBoard] is completely empty before.
     */
    fun placeTile(
        selectedPlace: Coordinate, selectedTile: Tile, board: MutableMap<Coordinate,
                Tile> = getCurrentPlayerBoard(), isSimulation: Boolean = false
    ) {

        // Get current game and check if it is running
        val game = rootService.currentGame
        checkNotNull(game) { "No game is currently running" }

        selectedTile.task1?.isSolved = false
        selectedTile.task2?.isSolved = false
        selectedTile.task3?.isSolved = false

        //Check if place is already occupied
        if (selectedPlace in board.keys) {
            throw IllegalArgumentException("Selected place already has a tile")
        }

        if (board.isNotEmpty() && !hasOrthogonalNeighbor(selectedPlace, board)) {
            throw IllegalArgumentException("Selected place is not adjacent to another tile")
        }

        // placing the tile in players board
        // if it is the first one place it always on (0,0)
        if (board.isEmpty()) {
            board[Coordinate(0, 0)] = selectedTile
        } else {
            board[selectedPlace] = selectedTile
        }

        //Go through every tile and checks if they are solved, when not try to solve them
        for ((coordinate, tile) in board) {
            //For task 1
            if (tile.task1 != null && !tile.task1.isSolved) {
                solveTask(tile.task1, coordinate, board, isSimulation)
            }
            //For task 2
            if (tile.task2 != null && !tile.task2.isSolved) {
                solveTask(tile.task2, coordinate, board, isSimulation)
            }
            //For task 3
            if (tile.task3 != null && !tile.task3.isSolved) {
                solveTask(tile.task3, coordinate, board, isSimulation)
            }
        }

        game.lastPlacedTile = Pair(selectedTile, selectedPlace)

        //TODO
        // game log

        if (!isSimulation) onAllRefreshables { refreshAfterTilePlaced(selectedTile) }

    }

    private fun hasOrthogonalNeighbor(targetCoordinate: Coordinate, board: Map<Coordinate, Tile>): Boolean {
        val directionList = listOf(
            Coordinate(0, -1), //up
            Coordinate(1, 0),   //right
            Coordinate(0, 1),   //down
            Coordinate(-1, 0)   //left
        )
        var isThereANeighbor = false
        for (direction in directionList) {
            val neighbor = targetCoordinate + direction
            if (neighbor in board.keys) {
                isThereANeighbor = true
                break
            }
        }

        return isThereANeighbor
    }

    /**
     *  Checks if the [TileTask]s in a [Tile] can be solved
     *
     *  @param task one of the three tasks on a tile
     *  @param solveCoordinate the Coordinate of the tiel to solve
     */
    private fun solveTask(
        task: TileTask, solveCoordinate: Coordinate, board: MutableMap<Coordinate,
                Tile> = getCurrentPlayerBoard(), isSimulation: Boolean = false
    ) {

        // Get current game and check if it is running
        val game = rootService.currentGame
        checkNotNull(game) { "No game is currently running" }

        //counts all dots from each Color
        val colorCounts = task.tileDots.groupingBy { it }.eachCount()
        val redDotsAmount = colorCounts[TileColor.RED] ?: 0
        val yellowDotsAmount = colorCounts[TileColor.YELLOW] ?: 0
        val cyanDotsAmount = colorCounts[TileColor.CYAN] ?: 0
        val blueDotsAmount = colorCounts[TileColor.BLUE] ?: 0

        // initialize already visited coordinates, grouped by color.
        val visitedCoordinates = initializeVisitedNeighbors(solveCoordinate, board)

        //Counts all adjacent neighbors in one color
        val counts = countNeighborsByColor(solveCoordinate, visitedCoordinates)
        val redCount = counts.getValue(TileColor.RED)
        val yellowCount = counts.getValue(TileColor.YELLOW)
        val cyanCount = counts.getValue(TileColor.CYAN)
        val blueCount = counts.getValue(TileColor.BLUE)

        val taskIsFulfilled =
            redCount >= redDotsAmount && yellowCount >= yellowDotsAmount && cyanCount >= cyanDotsAmount &&
                    blueCount >= blueDotsAmount

        //Check if you have the amount of all dots in each color in a task
        if ((redDotsAmount + blueDotsAmount + yellowDotsAmount + cyanDotsAmount) > 0 &&
            taskIsFulfilled && game.players[game.currentPlayer].tokens > 0
        ) {
            //Set task to solved
            task.isSolved = true
            //Reduce player token by 1
            if (!isSimulation) game.players[game.currentPlayer].tokens--
        }
    }

    private fun initializeVisitedNeighbors(
        solveCoordinate: Coordinate, board: Map<Coordinate, Tile>
    ): MutableMap<TileColor, MutableSet<Coordinate>> {
        val visited = mutableMapOf<TileColor, MutableSet<Coordinate>>()

        // adding the current tile to the already visited coordinates
        val currentTile = board[solveCoordinate]
        if (currentTile != null) {
            visited[currentTile.tileColor] = mutableSetOf(solveCoordinate)
        }

        // all other colors have not been visited yet and the set is empty
        for (color in TileColor.entries) {
            if (visited[color] == null) visited[color] = mutableSetOf()
        }
        return visited
    }

    private fun countNeighborsByColor(
        solveCoordinate: Coordinate,
        visitedCoordinates: Map<TileColor, MutableSet<Coordinate>>
    ): Map<TileColor, Int> {
        val game = rootService.currentGame
        checkNotNull(game)

        val counts = mutableMapOf<TileColor, Int>().withDefault { 0 }

        val directionList = listOf(
            Coordinate(0, -1), //up
            Coordinate(1, 0),   //right
            Coordinate(0, 1),   //down
            Coordinate(-1, 0)   //left
        )

        for (direction in directionList) {

            val neighborCoordinate = solveCoordinate + direction

            // skip this direction if there is no tile
            val tile = game.players[game.currentPlayer].playerTileBoard[neighborCoordinate] ?: continue


            val color = tile.tileColor
            val visitedCoordinatesByColor = visitedCoordinates[color]
            checkNotNull(visitedCoordinatesByColor)

            if(!visitedCoordinatesByColor.contains(neighborCoordinate)) {
                val count = countNeighbors(neighborCoordinate, color, visitedCoordinatesByColor)
                counts[color] = counts.getValue(color) + count
            }

        }
        for (color in TileColor.entries) {
            counts.putIfAbsent(color, 0)
        }
        return counts
    }

    //Helper method to enable recursion
    //Counts each neighbor of the tile and adds one if it is the same color as the specified one
    private fun countNeighbors(
        coordinate: Coordinate,
        color: TileColor,
        visited: MutableSet<Coordinate>
    ): Int {

        // Get current game and check if it is running
        val game = rootService.currentGame
        checkNotNull(game) { "No game is currently running" }

        //Termination condition:

        //If Tile was visited recursion will end (for every color)
        if (coordinate in visited) return 0

        //If tile is null recursion will end
        val currentTile = game.players[game.currentPlayer].playerTileBoard[coordinate]
        if (currentTile == null) {
            return 0
        }

        //If tile is not given color, recursion will end
        if (currentTile.tileColor != color) {
            return 0
        }

        //coordinate was visited so it goes to the visited list for each color
        visited.add(coordinate)

        //Count yourself
        var count = 1

        //for each direction

        val directionList = listOf(
            Coordinate(0, -1), //up
            Coordinate(1, 0),   //right
            Coordinate(0, 1),   //down
            Coordinate(-1, 0)   //left
        )

        for (direction in directionList) {
            val neighborCoordinate = Coordinate(
                coordinate.xCoord + direction.xCoord,
                coordinate.yCoord + direction.yCoord
            )
            count += countNeighbors(neighborCoordinate, color, visited)
        }
        return count
    }

    /**
     * Allows the [Player] to their turn.
     * [NovaLunaGame.currentState] will be reduced by one, so it now points
     *  to the previous turn in [NovaLunaGame.gameLog].
     *  Deactivated in network mode.
     *
     *  @throws IllegalStateException if there is no action to undo
     *  @throws IllegalStateException if [NovaLunaGame] is null
     */
    fun undo() {
        val game = rootService.currentGame
        checkNotNull(game) {"No game is currently running"}
        require(game.currentState > 1) {"There is no turn to undo"}

        if (!game.networkGame) {

            game.currentState--
            game.undoneTurn = true

            val file = game.gameLog.saveFile
            val lines = file.readLines().toMutableList()

            //Update current state in save file
            lines[0] = "${game.currentState}"

            file.bufferedWriter().use { writer ->
                lines.forEach { line ->
                    writer.write(line)
                    writer.newLine()
                }
            }

            val newState = lines[game.currentState]

            //TODO Gamestate auf newState setzen
        }
    }

    /**
     * Allows the [Player] to a turn that was previously undone by undo().
     * [NovaLunaGame.currentState] will be increased by one, so it now points to the previously undone turn
     * in the [NovaLunaGame.gameLog].
     * Deactivated in network mode.
     *
     * @throws IllegalStateException if there is no action to redo
     * @throws IllegalStateException if [NovaLunaGame] is null
     */
    fun redo() {   val game = rootService.currentGame
        checkNotNull(game) {"No game is currently running"}
        require(game.undoneTurn) {"There is no undone turn to redo"}

        if (!game.networkGame) {

            game.currentState++

            val file = game.gameLog.saveFile
            val lines = file.readLines().toMutableList()

            if (lines.size == game.currentState) {game.undoneTurn = false}

            //Update current state in save file
            lines[0] = "${game.currentState}"

            file.bufferedWriter().use { writer ->
                lines.forEach { line ->
                    writer.write(line)
                    writer.newLine()
                }
            }

            val newState = lines[game.currentState]

            //TODO Gamestate auf newState setzen
        }
    }

    private fun isInNextThreeTiles(slots: MutableList<Tile?>, meeplePosition: Int, chosenSlot: Int): Boolean {

        var currentSlot = (meeplePosition + 1) % MOON_WHEEL_SLOTS
        var notEmptySlots = 0
        //Loop ends if there are 3 not empty slots before the chosen slot or if [currentSlot] reached the [meeplePosition]
        while (notEmptySlots < THREE_TILES && currentSlot != meeplePosition) {
            //Chosen slot is valid
            if (currentSlot == chosenSlot) {
                return true
            }
            if (slots[currentSlot] != null) {
                notEmptySlots++
            }
            currentSlot = (currentSlot + 1) % MOON_WHEEL_SLOTS
        }
        //Chosen slot is not valid
        return false
    }

    private fun getCurrentPlayerBoard(): MutableMap<Coordinate, Tile> {
        val currentGame = rootService.currentGame
        checkNotNull(currentGame)
        return currentGame.players[currentGame.currentPlayer].playerTileBoard
    }
}
