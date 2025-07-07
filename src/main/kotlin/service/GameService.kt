package service

import entity.*
import java.io.File

/**
 * Service layer class that provides the logic for actions not directly related to a single player.
 *
 * @constructor Creates a new GameService instance.
 *
 * @param [rootService] The [RootService] instance to access the other service methods and entity layer.
 */
class GameService(private val rootService: RootService) : AbstractRefreshingService() {

    /**
     * Creates [Player]s with the given list of names and starts a [NovaLunaGame]
     *
    Precondition:
     * - 2-4 player names have been entered
     * - [playerNames] and [playerColors] need to have the same size
     * - there is not already a game running
     *
     * Postcondition:
     * - a new [NovaLunaGame] has been created and set in the [rootService].
     * - a [MoonWheel] was created and the Meeple was placed.
     * - a draw pile with all 68 tiles was created.
     * - 11 tiles were put from the draw pile onto the [MoonWheel] slots.
     * - it has been determined how many [Player.tokens] each player should get.
     * - all [Player]s were correctly initialized.
     * - the starting order has been set or was randomized.
     * - the simulation speed has been set.
     * - the game log has been initialized with all of our starting values.
     *
     *
     * @param playerNames The names of the players.
     * @param playerColors The colors of the players. playerNames[0] will get playerColor[0] and so on.
     * @param playerBotType A list of integers to determine bot type of the players: 0-> no bot, 1-> random, 2-> hard
     * @param firstGame if firstGame is set to true, Players will start with fewer tokens.
     * @param orderIsRandom if orderIsRandom is true, the starting order will be randomized. Otherwise, the same order
     *                      as playerNames and playerColors will be used.
     * @param simulationSpeed the starting simulation speed.
     * @param isNetwork if isNetwork is true, the players will be network players. Otherwise, local or bots.
     *
     * @return This function has no return value.
     *
     * @throws IllegalStateException if another game is already running.
     * @throws IllegalArgumentException if player number is not between 2 and 4.
     * @throws IllegalArgumentException if we have a different amount of names, colors and bot types
     */
    fun startGame(
        playerNames: List<String>, playerColors: List<PlayerColor>, playerBotType: List<Int>, firstGame: Boolean,
        orderIsRandom: Boolean, simulationSpeed: Int, isNetwork: Boolean
    ) {
        require(playerNames.size in 2..4) { "Amount of players need to be in between 2-4" }
        require((playerNames.size == playerColors.size)) { "Number of player names should be equal to colors" }
        require((playerNames.size == playerBotType.size)) { "Number of player names should be equal to bot types" }

        // Creating player objects with given names and colors. Height and playerType will be updated later.
        val playerList: MutableList<Player> = mutableListOf()
        for (i in playerNames.indices) {
            val player = Player(
                name = playerNames[i], playerColor = playerColors[i],
                height = 0, playerType = PlayerType.LOCAL
            )
            playerList.add(player)
        }

        // Initializing tiles from given resource file.
        val tilePile: MutableList<Tile> = mutableListOf()
        val tileFile = File("src/main/resources/nl_tiles.csv")
        tileFile.forEachLine { line ->
            val tileInformation = line.split(",")
            require(tileInformation.size == 6) { "Incorrect number of parameters detected in resource file." }

            val tileId = tileInformation[0]
            val tileColor = tileInformation[1]
            val tileCost = tileInformation[2]
            val tileTask1 = tileInformation[3]
            val tileTask2 = tileInformation[4]
            val tileTask3 = tileInformation[5]
            if (tileId != "ID") tilePile.add(createTile(tileId, tileColor, tileCost, tileTask1, tileTask2, tileTask3))
        }
        tilePile.shuffle()

        // Initializing the Moon Wheel.
        val moonWheelTiles: MutableList<Tile?> = mutableListOf()
        // 0 should be empty at start because it's always the starting meeplePosition
        moonWheelTiles.add(null)
        // Only adds tiles to the moonWheel if it's a local game. In a network game the drawPile needs to be
        // synced up first.
        if (!isNetwork) {
            repeat(11) {
                moonWheelTiles.add(tilePile.removeLast())
            }
        } else {
            repeat(11) {
                moonWheelTiles.add(null)
            }
        }

        val moonWheel = MoonWheel(moonWheelTiles)

        // Initializing the game.
        val game = NovaLunaGame(
            players = playerList, currentPlayer = 0, simulationSpeed = simulationSpeed,
            currentState = 0, moonWheel = moonWheel, networkGame = isNetwork
        )
        rootService.currentGame = game

        tilePile.forEach { tile ->
            game.drawPile.add(tile)
        }

        // update token amount and playerType for each player.
        setTokenAmount(firstGame)
        for (i in game.players.indices) {
            // -1 because one token is placed on the moon wheel.
            game.players[i].tokens = game.tokenAmount - 1
            if (playerBotType[i] == 1) game.players[i].playerType = PlayerType.RANDOM_BOT
            else if (playerBotType[i] == 2) game.players[i].playerType = PlayerType.HARD_BOT
            else if (isNetwork) game.players[i].playerType = PlayerType.NETWORK
        }

        // determine the starting order and update the height variables
        if (orderIsRandom) {
            game.players.shuffle()
        }
        // highest height is the starting player
        for (i in game.players.indices) {
            game.players[i].height = game.players.size - 1 - i
        }

        // TODO adding starting metadata to gameLog
        onAllRefreshables {
            refreshAfterGameStart()
        }
        rootService.botService.doBotTurn(game.players[game.currentPlayer].playerType)
    }

    /**
     * Creates a tile from String parameters. Does all type conversions and error handling.
     */
    private fun createTile(
        tileId: String, tileColor: String, tileCost: String, tileTask1: String,
        tileTask2: String, tileTask3: String
    ): Tile {
        val id = tileId.toInt()
        val color = when (tileColor) {
            "cyan" -> TileColor.CYAN
            "blue" -> TileColor.BLUE
            "red" -> TileColor.RED
            "yellow" -> TileColor.YELLOW
            else -> null
        }
        checkNotNull(color) { "Not a supported tile color." }
        val cost = tileCost.toInt()

        val task1 = TileTask()
        if (tileTask1 != "") {
            tileTask1.toList().forEach { char ->
                val taskColor = when (char) {
                    'c' -> TileColor.CYAN
                    'b' -> TileColor.BLUE
                    'r' -> TileColor.RED
                    'y' -> TileColor.YELLOW
                    else -> null
                }
                checkNotNull(taskColor) { "Not a supported task color" }
                task1.tileDots.add(taskColor)
            }
        } else task1.isSolved = false

        val task2 = TileTask()
        if (tileTask2 != "") {
            tileTask2.toList().forEach { char ->
                val taskColor = when (char) {
                    'c' -> TileColor.CYAN
                    'b' -> TileColor.BLUE
                    'r' -> TileColor.RED
                    'y' -> TileColor.YELLOW
                    else -> null
                }
                checkNotNull(taskColor) { "Not a supported task color" }
                task2.tileDots.add(taskColor)
            }
        } else task2.isSolved = false

        val task3 = TileTask()
        if (tileTask3 != "") {
            tileTask3.toList().forEach { char ->
                val taskColor = when (char) {
                    'c' -> TileColor.CYAN
                    'b' -> TileColor.BLUE
                    'r' -> TileColor.RED
                    'y' -> TileColor.YELLOW
                    else -> null
                }
                checkNotNull(taskColor) { "Not a supported task color" }
                task3.tileDots.add(taskColor)
            }
        } else task3.isSolved = false

        return Tile(id, cost, task1, task2, task3, color)
    }

    /**
     * Logs the current state of the game into [GameLog.saveFile].
     */
    fun log() {
        val game = rootService.currentGame
        checkNotNull(game) { "There is no game currently running" }

        if (!game.networkGame) {

            game.currentState++

            val file = game.gameLog.saveFile
            val lines = file.readLines().toMutableList()

            //Update current state in save file
            lines[0] = "${game.currentState}"

            //Delete all undone turns
            if (game.undoneTurn) {
                var i = lines.size - 1
                while (i > game.currentState) {
                    lines.removeLast()
                    i--
                }
            }

            //Add new game state to the save file
            lines.add("")//TODO Neuen Gamestate serialisiert hinzufügen

            file.bufferedWriter().use { writer ->
                lines.forEach { line ->
                    writer.write(line)
                    writer.newLine()
                }
            }
            game.undoneTurn = false
        }
    }

    /**
     * Allows the [Player] to save the current state of a game to continue it later.
     * Therefore, the [NovaLunaGame.gameLog] and [NovaLunaGame.currentState] are saved to a save file.
     * Deactivated in network mode.
     *
     *  @throws IllegalStateException if [NovaLunaGame] is null
     */
    fun saveGame() {
        val game = rootService.currentGame
        checkNotNull(game) { "There is no game currently running" }

        if (!game.networkGame) {
            //TODO
        }
    }

    /**
     * Allows the [Player] to load a previous saved game.
     * Therefore, the [NovaLunaGame.gameLog] and [NovaLunaGame.currentState] are loaded from a save file.
     * Deactivated in network mode.
     *
     *  @throws IllegalStateException if [NovaLunaGame] is not null
     *  @throws IllegalStateException if save file is empty
     */
    fun loadGame() {
        // TODO
    }

    /**
     * Switches control to the next player and checks for endGame Conditions
     *
     * Precondition:
     * - a [NovaLunaGame] is currently running.
     *
     * Postcondition:
     * - if the [MoonWheel.slots] is empty -> fill the track
     * - if a endGame condition is triggered, [endGame] will be called
     *  1. if the [NovaLunaGame.drawPile] and [entity.MoonWheel.slots] are empty => endGame
     *  2. if a player has no [Player.tokens] left => endGame
     * - if no endGame condition is fulfilled =>
     *  set the [NovaLunaGame.currentPlayer] to the player with the lowest [Player.travelledDistance]
     *  => if the travelled distance is equal to another player, the player with the highest [Player.height] is
     *      the current player
     *
     * @throws IllegalStateException if no game is currently running.
     */
    fun switchTurn() {
        //save game state and check if a game is running
        val game = rootService.currentGame
        checkNotNull(game) { "There is no game currently running" }

        //saves current player
        val player = game.players[game.currentPlayer]

        // End Game Conditions:
        // 1. if the draw pile and the moon wheel is empty end the game
        if (game.drawPile.isEmpty() && game.moonWheel.slots.all { it == null }) {
            endGame()
            return
        }
        // 2. when the player who ends his turn has no more tokens the game ends
        if (player.tokens == 0) {
            endGame()
            return
        }

        //if the moon wheel is empty fill it back up from the draw stack
        if (game.moonWheel.slots.all { it == null }) {
            rootService.playerActionService.fillSelectionTrack()
        }

        // saves the least amount of travelled distance
        val minimumTravelled = game.players.minOf { it.travelledDistance }
        // filters all players with the lowest travelled distance
        val playersListOfMinDistance = game.players.filter { it.travelledDistance == minimumTravelled }

        // checks if more than one player has the least travelled Distance
        if (playersListOfMinDistance.size > 1) {
            //if yes set the player with the highest Height to current player
            val highestHeightPlayer = playersListOfMinDistance.maxBy { it.height }
            game.currentPlayer = game.players.indexOf(highestHeightPlayer)
        } else {
            //if no simply set the player with the lowest travelled distance to current player
            val leastTravelledPlayer = game.players.minBy { it.travelledDistance }
            game.currentPlayer = game.players.indexOf(leastTravelledPlayer)
        }
        /* if currentGame is a networkGame and the player that calls the function is on his turn, sendTurn */
        if (game.networkGame && rootService.networkService.connectionState == ConnectionState.MY_TURN) {
            val (tile, coordinate) = game.lastPlacedTile ?: error("No tile was placed yet.")

            rootService.networkService.sendTurn(
                tile.id,
                coordinate.xCoord.toInt(),
                coordinate.yCoord.toInt(),
                game.trackRefilled
            )

            // set trackRefilled to false again
            game.trackRefilled = false
        }
        onAllRefreshables { refreshAfterSwitchTurn() }
    }

    /**
     * Updates [NovaLunaGame.tokenAmount] if [isFirstGame] is true.
     * Sets the tokens according to amount of players (3 players = 18, 4 players = 16, otherwise 21 tokens)
     *
     * @param isFirstGame Indicates whether this is the first game, which determines whether the tokens
     *  are reduced according to the rules and number of players
     *
     * @throws IllegalStateException If there is no game running
     */
    private fun setTokenAmount(isFirstGame: Boolean) {
        val game = rootService.currentGame
        check(game != null) { "There is no game running!" }

        if (isFirstGame) {
            if (game.players.size == 4) {
                game.tokenAmount = 16
            } else if (game.players.size == 3) {
                game.tokenAmount = 18
            }
        }
    }

    /**
     * Ends the current [NovaLunaGame].
     *
     * Precondition:
     * - a game is currently running.
     *
     * Postcondition:
     * - determine the placement: 1. the least amount of token, 2. the least traveled distance (3. highest height)
     * - the currentGame in [rootService] is set to null
     *
     * @throws IllegalStateException if no game is currently running
     */
    private fun endGame() {
        val game = rootService.currentGame
        // Precondition
        check(game != null) { "There is no game running!" }

        val placement = game.players.sortedWith(
            compareBy<Player> { it.tokens }
                .thenBy { it.travelledDistance }
                .thenByDescending { it.height }
        )

        rootService.currentGame = null

        onAllRefreshables { refreshAfterGameEnd(placement) }
    }
}