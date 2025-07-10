package service.bot

import entity.PlayerType
import entity.Tile
import entity.Player
import entity.TileColor
import service.MOON_WHEEL_SLOTS
import service.RootService
import tools.aqua.bgw.util.Coordinate
import kotlin.random.Random

const val THREE_TILES = 3

/**Weights to adjust the behaviour of the hard bot.
 * A higher COST_WEIGHT will make the bot more likely to choose tiles with a low cost.
 * A higher GOAL_WEIGHT will make the bot choose tiles that solve tasks.
 * A higher COLOR_WEIGHT will make the bot more likely to pick a tile
 *          of a color that appears often in their tasks
 */
const val COST_WEIGHT= 1.0/7
const val GOAL_WEIGHT = 2
const val COLOR_WEIGHT = 1.0/10

/**
 * This class provides functionality related to bot actions.
 *
 * @constructor Creates a new BotService instance.
 *
 * @param [rootService] The [service.RootService] that manages the game state.
 */
class BotService(private val rootService: RootService) {

    /**
     * Checks if the [player] is a bot or not. For [PlayerType.RANDOM_BOT] the method [doRandomTurn]
     * and for [PlayerType.HARD_BOT] the method [doHardTurn] is called.
     */
    fun doBotTurn(player: PlayerType) {
        if (player == PlayerType.RANDOM_BOT) {
            doRandomTurn()
        } else if (player == PlayerType.HARD_BOT) {
            doHardTurn()
        }
    }

    /**
     * Makes a random turn for [PlayerType.RANDOM_BOT].
     * Therefor the method decides randomly which [Tile] will be chosen
     * and at which [Coordinate]s on the [Player.playerTileBoard] it wil be placed.
     * Prior to that it checks if it is possible to call [service.PlayerActionService.fillSelectionTrack].
     * If it is possible, it decides randomly whether to call it or not.
     */
    private fun doRandomTurn() {
        val currentGame = rootService.currentGame
        checkNotNull(currentGame) { "No game is currently running." }

        // checks if wheel is refillable and refills randomly
        if (canRefill()) {
            if (Random.nextBoolean()) {
                rootService.playerActionService.fillSelectionTrack()
            }
        }

        // randomly chooses a viable tile to place
        val chosenTile = nextThreeTiles().shuffled().first()
        checkNotNull(chosenTile) { "Chosen cannot be null." }
        // randomly chooses a viable coordinate
        val randomCoordinate = getAvailableCoordinates().shuffled().first()

        rootService.playerActionService.chooseTile(currentGame.moonWheel.slots.indexOf(chosenTile))

        // does not place tile if it's at (0, 0) cause placement is already done in refreshAfterTileChosen()
        if(randomCoordinate != Coordinate(0,0)) {
            rootService.playerActionService.placeTile(
                randomCoordinate,
                chosenTile
            )
        }
        rootService.gameService.switchTurn()
    }

    /**
     * Makes a hard turn for [PlayerType.HARD_BOT].
     * Therefor the method simulates placing all reachable [Tile]s with calling
     * [service.PlayerActionService.fillSelectionTrack] if possible and without calling it at all possible [Coordinate]s
     * on the [Player.playerTileBoard] with [simulatePlaceTile].
     * Then it evaluates which was the best option and execute it.
     */
    private fun doHardTurn() {
        val currentGame = rootService.currentGame
        checkNotNull(currentGame) { "No game is currently running." }

        // contains all valid tiles the bot can choose
        val availableTilesNoRefill = nextThreeTiles()
        // will contain all valid tiles the bot can choose AFTER refilling the wheel.
        val availableTilesWithRefill = mutableListOf<Tile?>()

        if (canRefill()) {
            // create deep copy of drawPile so we don't influence the game state
            val drawPile = mutableListOf<Tile>()
            drawPile.addAll(currentGame.drawPile)

            // simulate the refilling of the moonWheel
            var i = (currentGame.moonWheel.meeplePosition + 1) % MOON_WHEEL_SLOTS

            repeat(times = 3) {
                availableTilesWithRefill.add(currentGame.moonWheel.slots[i])
                i = (i + 1) % MOON_WHEEL_SLOTS
            }
            for (j in availableTilesWithRefill.indices) {
                if (availableTilesWithRefill[j] == null) {
                    if (drawPile.isNotEmpty()) availableTilesWithRefill[j] = drawPile.removeLast()
                }
            }
            // remove empty tiles if the drawPile does not have enough tiles to refill the entire wheel.
            availableTilesWithRefill.removeAll { it == null }
        }
        // scores are lists of triple that contain (Placed tile, optimal coordinate for tile, score of tile at coord).
        val scoreNoRefill = mutableListOf<Triple<Tile, Coordinate, Double>>()
        val scoreWithRefill = mutableListOf<Triple<Tile, Coordinate, Double>>()

        // evaluate the scores for both availableTile lists
        for (tile in availableTilesNoRefill) {
            checkNotNull(tile)
            val tileGainNoRefill = evaluateTileGain(tile)
            scoreNoRefill.add(Triple(tile, tileGainNoRefill.first, tileGainNoRefill.second))
        }
        for (tile in availableTilesWithRefill) {
            checkNotNull(tile)
            val tileGainWithRefill = evaluateTileGain(tile)
            scoreWithRefill.add(Triple(tile, tileGainWithRefill.first, tileGainWithRefill.second))
        }

        // extract the triple with the highest score among our score lists
        val maxScoreNoRefill = scoreNoRefill.maxBy { it.third }
        val maxScoreWithRefill = scoreWithRefill.maxByOrNull { it.third }
        // refill the moonWheel if we get access to a better tile with it, otherwise don't
        if (maxScoreWithRefill != null && (maxScoreWithRefill.third > maxScoreNoRefill.third)) {
            rootService.playerActionService.fillSelectionTrack()
            rootService.playerActionService.chooseTile(currentGame.moonWheel.slots.indexOf(maxScoreWithRefill.first))
            // check to not place the first tile twice as it is already placed in refreshAfterTileChosen
            if (maxScoreWithRefill.second != Coordinate(0, 0)) {
                rootService.playerActionService.placeTile(
                    maxScoreWithRefill.second,
                    maxScoreWithRefill.first
                )
            }
        } else {
            rootService.playerActionService.chooseTile(currentGame.moonWheel.slots.indexOf(maxScoreNoRefill.first))
            // check to not place the first tile twice as it is already placed in refreshAfterTileChosen
            if (maxScoreNoRefill.second != Coordinate(0, 0)) {
                rootService.playerActionService.placeTile(
                    maxScoreNoRefill.second,
                    maxScoreNoRefill.first
                )
            }
        }
        rootService.gameService.switchTurn()
    }

    /**
     * returns if the current moonWheel is refillable or not
     */
    private fun canRefill(): Boolean {
        val currentGame = rootService.currentGame
        checkNotNull(currentGame) { "No game is currently running." }

        var tileCounter = 0
        currentGame.moonWheel.slots.forEach { tile ->
            if (tile != null) tileCounter++
        }
        return tileCounter < THREE_TILES
    }

    /**
     * returns up to the next three tiles after the meeple
     */
    private fun nextThreeTiles(): MutableList<Tile?> {
        val currentGame = rootService.currentGame
        checkNotNull(currentGame) { "No game is currently running." }

        val availableTiles: MutableList<Tile?> = mutableListOf()
        var countTiles = 0
        var i = (currentGame.moonWheel.meeplePosition + 1) % MOON_WHEEL_SLOTS

        repeat(times = 11) {
            if (currentGame.moonWheel.slots[i] != null) {
                availableTiles.add(currentGame.moonWheel.slots[i])
                countTiles++
            }
            if (countTiles == THREE_TILES) return availableTiles
            i = (i + 1) % MOON_WHEEL_SLOTS
        }
        return availableTiles
    }

    /**
     * Returns a list of [Coordinate]s containing all valid coordinates you can place a tile at
     */
    private fun getAvailableCoordinates(): MutableList<Coordinate> {
        val currentGame = rootService.currentGame
        checkNotNull(currentGame) { "No game is currently running." }

        val directionList = listOf(
            Coordinate(0, -1),
            Coordinate(0, 1),
            Coordinate(1, 0),
            Coordinate(-1, 0),
        )

        val tileBoardCoordinates = currentGame.players[currentGame.currentPlayer].playerTileBoard.keys
        val availableCoordinates: MutableList<Coordinate> = mutableListOf()
        availableCoordinates.add(Coordinate(0,0))

        for (coordinate in tileBoardCoordinates) {
            for (direction in directionList) {
                val availableCoord = coordinate + direction

                if (!availableCoordinates.contains(availableCoord)) {
                    availableCoordinates.add(availableCoord)
                }
            }
        }
        availableCoordinates.removeAll(tileBoardCoordinates)
        return availableCoordinates
    }

    /**
     * Returns a pair of the best possible coordinate and the score a tile yields when it is placed there.
     */
    private fun evaluateTileGain(tile: Tile): Pair<Coordinate, Double> {
        var score = 0.0
        val optimalPair = simulatePlaceTile(tile)

        val taskScore = optimalPair.second.toDouble()
        val colorScore = evaluateColor(tile).toDouble()
        val tileScore = tile.cost.toDouble()

        score += (taskScore * GOAL_WEIGHT)
        score += (colorScore * COLOR_WEIGHT)
        score -= (tileScore * COST_WEIGHT)
        return Pair(optimalPair.first, score)
    }

    /**
     * Simulates the placement of a tile into a deep copy of the [Player.playerTileBoard].
     * Returns the best coordinate and it's score.
     */
    private fun simulatePlaceTile(tile: Tile): Pair<Coordinate, Int> {
        val currentGame = rootService.currentGame
        checkNotNull(currentGame) { "No game is currently running." }

        val availableCoords = getAvailableCoordinates()
        val gainPerCoordinate: MutableMap<Coordinate, Int> = mutableMapOf()
        if (currentGame.players[currentGame.currentPlayer].playerTileBoard.isEmpty()) {
            val simulatedBoard = mutableMapOf<Coordinate, Tile>()
            simulatedBoard.putAll(currentGame.players[currentGame.currentPlayer].playerTileBoard)

            val solvedTasksBefore = countSolvedTasks(simulatedBoard)
            rootService.playerActionService.placeTile(Coordinate(0, 0), tile, simulatedBoard, true)
            val solvedTasksAfter = countSolvedTasks(simulatedBoard)
            gainPerCoordinate[Coordinate(0, 0)] = solvedTasksAfter - solvedTasksBefore
        } else {
            for (coordinate in availableCoords) {
                val simulatedBoard = mutableMapOf<Coordinate, Tile>()
                simulatedBoard.putAll(currentGame.players[currentGame.currentPlayer].playerTileBoard)

                val solvedTasksBefore = countSolvedTasks(simulatedBoard)
                rootService.playerActionService.placeTile(coordinate, tile, simulatedBoard, true)
                val solvedTasksAfter = countSolvedTasks(simulatedBoard)
                gainPerCoordinate[coordinate] = solvedTasksAfter - solvedTasksBefore
            }
        }
        val maxCoordinate = gainPerCoordinate.maxBy { it.value }.key
        val maxGain = gainPerCoordinate[maxCoordinate]

        checkNotNull(maxGain)

        return Pair(maxCoordinate, maxGain)
    }

    /**
     * counts the solved tasks of the current tile board
     */
    private fun countSolvedTasks(tileBoard: MutableMap<Coordinate, Tile>): Int {
        var countSolvedTasks = 0
        tileBoard.values.forEach { tile ->
            if (tile.task1 != null && tile.task1.isSolved) countSolvedTasks++
            if (tile.task2 != null && tile.task2.isSolved) countSolvedTasks++
            if (tile.task3 != null && tile.task3.isSolved) countSolvedTasks++
        }
        return countSolvedTasks
    }

    /**
     * returns a score depending on how often the tile's color appears in the tileBoard
     */
    private fun evaluateColor(tile: Tile): Int {
        val game = rootService.currentGame
        checkNotNull(game)
        val playerTileBoard = game.players[game.currentPlayer].playerTileBoard
        val tileColor = tile.tileColor
        return countColor(playerTileBoard, tileColor)
    }

    /**
     * counts how often a color appears in the given tileBoard.
     */
    private fun countColor(tileBoard: MutableMap<Coordinate, Tile>, color: TileColor): Int {
        var count = 0
        tileBoard.values.forEach { tile ->
            if (tile.task1 != null && !tile.task1.isSolved) {
                count += tile.task1.tileDots.count { it == color }
            }
            if (tile.task2 != null && !tile.task2.isSolved) {
                count += tile.task2.tileDots.count { it == color }
            }
            if (tile.task3 != null && !tile.task3.isSolved) {
                count += tile.task3.tileDots.count { it == color }
            }
        }
        return count
    }
}