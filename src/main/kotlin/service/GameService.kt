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
     * - it has been determined how many [Token]s each player should get.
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
        repeat(11) {
            moonWheelTiles.add(tilePile.removeLast())
        }
        val moonWheel = MoonWheel(moonWheelTiles)

        // Initializing the game.
        val game = NovaLunaGame(
            players = playerList, currentPlayer = 0, simulationSpeed = simulationSpeed,
            currentState = 0, moonWheel = moonWheel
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
        } else task1.isSolved = true // unsure if empty tasks start as solved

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
        } else task2.isSolved = true // unsure if empty tasks start as solved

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
        } else task3.isSolved = true // unsure if empty tasks start as solved

        return Tile(id, cost, task1, task2, task3, color)
    }

    /**
     * Allows the [Player] to save the current state of a game to continue it later.
     * Therefore, the [NovaLunaGame.gameLog] and [NovaLunaGame.currentState] are saved to a save file.
     * Deactivated in network mode.
     *
     *  @throws IllegalStateException if [NovaLunaGame] is null
     */
    fun saveGame() {
        // TODO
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
     * - a [entity.NovaLunaGame] is currently running.
     *
     * Postcondition:
     * - if the [entity.MoonWheel.slots] is empty -> fill the track
     * - if A endGame Condition is triggered, [endGame] will be called
     *  1. if the [entity.NovaLunaGame.drawPile] and [entity.MoonWheel.slots] is empty => endGame call
     *  2. if a player has played all his [entity.Player.tokens] is 0 (all tokens are played)
     * - if no endGame Condition is triggered =>
     *  set the [entity.NovaLunaGame.currentPlayer] to the player with the lowest [entity.Player.travelledDistance]
     *  => if the travelled distance is equal to another player, the player with the highest [entity.Player.height] is
     *      the current player
     *
     * @throws IllegalStateException if no game is currently running.
     */
    fun switchTurn() {
        // TODO
    }

    /**
     * @param isFirstGame Indicates whether this is the first game, which determines whether the tokens
     *  are reduced according to the rules and number of players
     *
     * Precondition:
     * - There must be a game running
     *   (only technically, because this methode should never be called in a truly running game)
     *
     * Postcondition:
     * - The tokens have been set correctly (if first: 3 player = 18, for 4 player = 16, otherwise 21)
     *
     * @throws IllegalStateException If there is no game running
     *
     * @sample setTokenAmount(true)
     */
    fun setTokenAmount(isFirstGame: Boolean) {
        val game = rootService.currentGame
        // Precondition
        check(game != null) { "There is no game running!" }

        // Postcondition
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
    fun endGame() {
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