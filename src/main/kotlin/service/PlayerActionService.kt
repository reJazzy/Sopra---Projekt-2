package service

import entity.*
import tools.aqua.bgw.util.Coordinate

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
        require(currentGame.moonWheel.slots.size == 12) { "Moon Wheel is not set correctly!" }

        // count how many slots contain tiles and not null
        var tileCounter = 0
        currentGame.moonWheel.slots.forEach { tile ->
            if (tile != null) {
                tileCounter++
            }
        }
        require(tileCounter < 3) {
            "Selection Track may only be filled when only 0-2 tiles remain!"
        }

        // go through every slot in the moon wheel, starting from the meeple position + 1
        var i = (currentGame.moonWheel.meeplePosition + 1) % 12
        repeat(11) {
            if (currentGame.moonWheel.slots[i] == null && currentGame.drawPile.isNotEmpty()) {
                currentGame.moonWheel.slots.removeAt(i)
                currentGame.moonWheel.slots.add(i, currentGame.drawPile.removeLast())
                currentGame.trackRefilled = true
            }
            i = (i + 1) % 12
        }

        // TODO: Game Log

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
    fun chooseTile(chosenSlot: Int){

        val game = rootService.currentGame
        checkNotNull(game) { "No game started yet." }

        require(game.moonWheel.slots.size == 12) {"Moon Wheel must have 12 slots."}
        require(game.moonWheel.meeplePosition in 0..11) {"Meeple position is not valid"}
        require(chosenSlot in 0..11) {"Chosen slot is not valid"}
        require(chosenSlot != game.moonWheel.meeplePosition) {"Chosen slot must be different from Meeple position"}

        val currentPlayer = game.players[game.currentPlayer]
        //Checks if chosen tile is valid
        if (isInNextThreeTiles(game.moonWheel.slots, game.moonWheel.meeplePosition, chosenSlot)) {

            val chosenTile = game.moonWheel.slots[chosenSlot]
            checkNotNull(chosenTile) {"Chosen tile must not be empty"}

            game.moonWheel.slots[chosenSlot] = null
            game.moonWheel.meeplePosition = chosenSlot
            //Update players travelled distance
            currentPlayer.travelledDistance += chosenTile.cost
            currentPlayer.height = 0
            //Update players height
            for (player in game.players) {
                if (player != currentPlayer) {
                    if (player.travelledDistance % 24 == currentPlayer.travelledDistance % 24) {
                        currentPlayer.height++
                    }
                }
            }

            //TODO update GameLog
            onAllRefreshables { refreshAfterTileChosen(chosenTile) }
        }
        //Chosen tile is not valid
        else { throw IllegalArgumentException("Chosen tile is not valid.") }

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
    fun placeTile(selectedPlace: Coordinate, selectedTile: Tile, board: MutableMap<Coordinate,
            Tile> = getCurrentPlayerBoard(), isSimulation: Boolean = false) {

        // Get current game and check if it is running
        val game = rootService.currentGame
        checkNotNull(game) {"No game is currently running"}

        selectedTile.task1?.isSolved = false
        selectedTile.task2?.isSolved = false
        selectedTile.task3?.isSolved = false

        //Some short save
        //val activePlayer = game.players[game.currentPlayer]

        //Check if selectedPlace orthogonal to another Tile
        val boardCoordinates = board.keys
        val directionList = listOf(
            Coordinate(0, -1), //up
            Coordinate(1,0),   //right
            Coordinate(0,1),   //down
            Coordinate(-1,0)   //left
        )
        var isThereANeighbor = false
        for(direction in directionList){
            val neighbor = Coordinate(
                selectedPlace.xCoord + direction.xCoord,
                selectedPlace.yCoord + direction.yCoord
            )
            if (neighbor in boardCoordinates){
                isThereANeighbor = true
                break
            }
        }
        if (!isThereANeighbor && board.isNotEmpty()){
            throw IllegalArgumentException("Selected place is not orthogonal to an existing tile")
        }

        //Check if place is already forgiven
        if (selectedPlace in boardCoordinates){
            throw IllegalArgumentException("Selected place has already a tile")
        }

        // placing the tile in players board
        // if it is the first one place it always on (0,0)
        if (board.isEmpty()){
            board[Coordinate(0,0)] = selectedTile
        }
        else{
           board[selectedPlace] = selectedTile
        }

        //Go through every tile and checks if they are solved, when not try to solve them
        for ((coordinate,tile) in board){
            //For task 1
            if (tile.task1!=null){
                if (!tile.task1.isSolved){
                    solveTask(tile.task1, coordinate, board, isSimulation)
                }
            }
            //For task 2
            if (tile.task2!=null){
                if (!tile.task2.isSolved){
                    solveTask(tile.task2, coordinate, board, isSimulation)
                }
            }
            //For task 3
            if (tile.task3!=null){
                if (!tile.task3.isSolved){
                    solveTask(tile.task3, coordinate, board, isSimulation)
                }
            }
        }

        game.lastPlacedTile = Pair(selectedTile, selectedPlace)

        //TODO game log

        if(!isSimulation) onAllRefreshables { refreshAfterTilePlaced(selectedTile) }

    }

    /**
     *  Checks if the [TileTask]s in a [Tile] can be solved
     *
     *  @param task one of the three tasks on a tile
     *  @param solveCoordinate the Coordinate of the tiel to solve
     */
    private fun solveTask(task: TileTask, solveCoordinate: Coordinate, board: MutableMap<Coordinate,
            Tile> = getCurrentPlayerBoard(), isSimulation: Boolean = false){

        // Get current game and check if it is running
        val game = rootService.currentGame
        checkNotNull(game) {"No game is currently running"}

        val directionList = listOf(
            Coordinate(0, -1), //up
            Coordinate(1,0),   //right
            Coordinate(0,1),   //down
            Coordinate(-1,0)   //left
        )

        //counts all dots from each Color
        var redDotsAmount = 0
        var blueDotsAmount = 0
        var cyanDotsAmount = 0
        var yellowDotsAmount = 0
        for (dot in task.tileDots) {
            if (dot == TileColor.RED) {
                redDotsAmount++
            }
            if (dot == TileColor.BLUE) {
                blueDotsAmount++
            }
            if (dot == TileColor.CYAN) {
                cyanDotsAmount++
            }
            if (dot == TileColor.YELLOW) {
                yellowDotsAmount++
            }
        }

        //List of all Colors
        val colorList = listOf(
            TileColor.RED,
            TileColor.YELLOW,
            TileColor.CYAN,
            TileColor.BLUE
        )

        //Saves all visited neighbors
        val visitedRed = mutableSetOf<Coordinate>()
        val visitedYellow = mutableSetOf<Coordinate>()
        val visitedCyan = mutableSetOf<Coordinate>()
        val visitedBlue = mutableSetOf<Coordinate>()

        // adding the current tile to the already visited coordinates
        when (board[solveCoordinate]?.tileColor) {
            TileColor.RED -> visitedRed.add(solveCoordinate)
            TileColor.BLUE -> visitedBlue.add(solveCoordinate)
            TileColor.CYAN -> visitedCyan.add(solveCoordinate)
            TileColor.YELLOW -> visitedYellow.add(solveCoordinate)
            null -> {}
        }

        //Counts all adjacent neighbors in one color
        var redCount = 0
        var yellowCount = 0
        var cyanCount = 0
        var blueCount = 0

        //Go through each of the four colors
        for (color in colorList){

            //Now start [countNeighbors] on a Neighbor, because the start tiel does not count
            for (direction in directionList){

                val neighborCoordinate = Coordinate(
                    solveCoordinate.xCoord + direction.xCoord,
                    solveCoordinate.yCoord + direction.yCoord
                )

                //For every color, recursive call for countNeighbors and add a count to each color count
                if (color == TileColor.RED){
                    if (neighborCoordinate !in visitedRed && game.players[game.currentPlayer].playerTileBoard[neighborCoordinate]?.tileColor == color){
                        redCount += countNeighbors(neighborCoordinate, color, visitedRed)
                    }
                }
                if (color == TileColor.YELLOW){
                    if (neighborCoordinate !in visitedYellow && game.players[game.currentPlayer].playerTileBoard[neighborCoordinate]?.tileColor == color){
                        yellowCount += countNeighbors(neighborCoordinate, color, visitedYellow)
                    }
                }
                if (color == TileColor.CYAN){
                    if (neighborCoordinate !in visitedCyan && game.players[game.currentPlayer].playerTileBoard[neighborCoordinate]?.tileColor == color){
                        cyanCount += countNeighbors(neighborCoordinate, color, visitedCyan)
                    }
                }
                if (color == TileColor.BLUE){
                    if (neighborCoordinate !in visitedBlue && game.players[game.currentPlayer].playerTileBoard[neighborCoordinate]?.tileColor == color){
                        blueCount += countNeighbors(neighborCoordinate, color, visitedBlue)
                    }
                }
            }
        }

        //Check if you have the amount of all dots in each color in a task
        if ((redDotsAmount+blueDotsAmount+yellowDotsAmount+cyanDotsAmount)>0 &&
            redCount>=redDotsAmount &&
            yellowCount>=yellowDotsAmount &&
            cyanCount>=cyanDotsAmount &&
            blueCount>=blueDotsAmount &&
            game.players[game.currentPlayer].tokens > 0
        ) {
            //Set task to solved
            task.isSolved = true
            //Reduce player token by 1
            if(!isSimulation) game.players[game.currentPlayer].tokens--
        }
    }

    //Helper method to enable recursion
    //Counts each neighbor of the tile and adds one if it is the same color as the specified one
    private fun countNeighbors(
        coordinate: Coordinate,
        color: TileColor,
        visited: MutableSet<Coordinate>
    ): Int{

        // Get current game and check if it is running
        val game = rootService.currentGame
        checkNotNull(game) {"No game is currently running"}

        //Termination condition:

        //If Tile was visited recursion will end (for every color)
        if(coordinate in visited) return 0

        //If tile is null recursion will end
        val currentTile = game.players[game.currentPlayer].playerTileBoard[coordinate]
        if (currentTile == null) {
            return 0
        }

        //If tile is not given color, recursion will end
        if (currentTile.tileColor != color){
            return 0
        }

        //coordinate was visited so it goes to the visited list for each color
       visited.add(coordinate)

        //Count yourself
        var count = 1

        //for each direction

        val directionList = listOf(
            Coordinate(0, -1), //up
            Coordinate(1,0),   //right
            Coordinate(0,1),   //down
            Coordinate(-1,0)   //left
        )

        for(direction in directionList) {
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

        var currentSlot = (meeplePosition + 1) % 12
        var notEmptySlots = 0
        //Loop ends if there are 3 not empty slots before the chosen slot or if [currentSlot] reached the [meeplePosition]
        while (notEmptySlots < 3 && currentSlot != meeplePosition) {
            //Chosen slot is valid
            if (currentSlot == chosenSlot) {
                return true
            }
            if (slots[currentSlot] != null) {
                notEmptySlots++
            }
            currentSlot = (currentSlot + 1) % 12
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