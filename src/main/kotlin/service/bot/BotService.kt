package service.bot

import entity.*
import service.RootService
import tools.aqua.bgw.util.Coordinate
import kotlin.random.Random

const val COST_WEIGHT = 1
const val GOAL_WEIGHT = 1
const val COLOR_WEIGHT = 1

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
     * Makes a random turn for [PlayerType.RANDOM_BOT]. Therefor the method decides randomly which [Tile] will be chosen
     * and at which [Coordinate]s on the [Player.playerTileBoard] it wil be placed. Prior to that it checks if it is possible to call
     * [service.PlayerActionService.fillSelectionTrack]. If it is possible, it decides randomly whether to call it or not.
     */
    private fun doRandomTurn() {
        val currentGame = rootService.currentGame
        checkNotNull(currentGame) { "No game is currently running." }

        val activePlayer = currentGame.players[currentGame.currentPlayer]

        if (canRefill()) {
            if (Random.nextBoolean()) {
                rootService.playerActionService.fillSelectionTrack()
            }
        }

        val chosenTile = nextThreeTiles().shuffled().first()
        checkNotNull(chosenTile) { "Chosen cannot be null." }

        rootService.playerActionService.chooseTile(currentGame.moonWheel.slots.indexOf(chosenTile))

        if (currentGame.players[currentGame.currentPlayer].playerTileBoard.isEmpty()) {
            rootService.playerActionService.placeTile(
                Coordinate(0, 0),
                chosenTile, activePlayer.playerTileBoard
            )
        } else {
            val availableCoordinates = getAvailableCoordinates().shuffled()
            rootService.playerActionService.placeTile(
                availableCoordinates.first(),
                chosenTile, activePlayer.playerTileBoard
            )
        }
        rootService.gameService.switchTurn()
    }

    /**
     * Makes a hard turn for [PlayerType.HARD_BOT]. Therefor the method simulates placing all reachable [Tile]s with calling
     * [service.PlayerActionService.fillSelectionTrack] if possible and without calling it at all possible [Coordinate]s
     * on the [Player.playerTileBoard] with [simulatePlaceTile]. Then it evaluates which was the best option and execute it.
     */
    private fun doHardTurn() {
        val currentGame = rootService.currentGame
        checkNotNull(currentGame) { "No game is currently running." }

        val activePlayer = currentGame.players[currentGame.currentPlayer]

        val availableTilesNoRefill = nextThreeTiles()
        val availableTilesWithRefill = mutableListOf<Tile?>()
        val wheelRefillable = canRefill()

        if (wheelRefillable) {
            val drawPile = mutableListOf<Tile>()
            drawPile.addAll(currentGame.drawPile)

            var i = (currentGame.moonWheel.meeplePosition + 1) % 12

            repeat(3) {
                availableTilesWithRefill.add(currentGame.moonWheel.slots[i])
                i = (i + 1) % 12
            }
            for (j in availableTilesWithRefill.indices) {
                if (availableTilesWithRefill[j] == null) {
                    if (drawPile.isNotEmpty()) availableTilesWithRefill[j] = drawPile.removeLast()
                }
            }
            availableTilesWithRefill.removeAll { it == null }
        }

        val scoreNoRefill = mutableListOf<Triple<Tile, Coordinate, Int>>()
        val scoreWithRefill = mutableListOf<Triple<Tile, Coordinate, Int>>()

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

        val maxScoreNoRefill = scoreNoRefill.maxBy { it.third }

        if (wheelRefillable) {
            val maxScoreWithRefill = scoreWithRefill.maxBy { it.third }
            if (maxScoreWithRefill.third > maxScoreNoRefill.third) {
                rootService.playerActionService.fillSelectionTrack()
                rootService.playerActionService.chooseTile(currentGame.moonWheel.slots.indexOf(maxScoreWithRefill.first))
                if (maxScoreWithRefill.second != Coordinate(0, 0)) {
                    rootService.playerActionService.placeTile(
                        maxScoreWithRefill.second,
                        maxScoreWithRefill.first, activePlayer.playerTileBoard
                    )
                }
            }
        } else {
            rootService.playerActionService.chooseTile(currentGame.moonWheel.slots.indexOf(maxScoreNoRefill.first))
            if (maxScoreNoRefill.second != Coordinate(0, 0)) {
                rootService.playerActionService.placeTile(
                    maxScoreNoRefill.second,
                    maxScoreNoRefill.first, activePlayer.playerTileBoard
                )
            }
        }
        rootService.gameService.switchTurn()
    }

    private fun canRefill(): Boolean {
        val currentGame = rootService.currentGame
        checkNotNull(currentGame) { "No game is currently running." }

        var tileCounter = 0
        currentGame.moonWheel.slots.forEach { tile ->
            if (tile != null) tileCounter++
        }
        return tileCounter < 3
    }

    private fun nextThreeTiles(): MutableList<Tile?> {
        val currentGame = rootService.currentGame
        checkNotNull(currentGame) { "No game is currently running." }

        val availableTiles: MutableList<Tile?> = mutableListOf()
        var countTiles = 0
        var i = (currentGame.moonWheel.meeplePosition + 1) % 12

        repeat(11) {
            if (currentGame.moonWheel.slots[i] != null) {
                availableTiles.add(currentGame.moonWheel.slots[i])
                countTiles++
            }
            if (countTiles == 3) return availableTiles
            i = (i + 1) % 12
        }
        return availableTiles
    }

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

    private fun evaluateTileGain(tile: Tile): Pair<Coordinate, Int> {
        var score = 0
        val optimalPair = simulatePlaceTile(tile)

        val colorScore = evaluateColor(tile)
        val taskScore = optimalPair.second
        val tileScore = tile.cost

        score += taskScore * GOAL_WEIGHT
        score += colorScore * COLOR_WEIGHT
        score -= tileScore * COST_WEIGHT
        return Pair(optimalPair.first, score)
    }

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

    private fun countSolvedTasks(tileBoard: MutableMap<Coordinate, Tile>): Int {
        var countSolvedTasks = 0
        tileBoard.values.forEach { tile ->
            if (tile.task1 != null && tile.task1.isSolved) countSolvedTasks++
            if (tile.task2 != null && tile.task2.isSolved) countSolvedTasks++
            if (tile.task3 != null && tile.task3.isSolved) countSolvedTasks++
        }
        return countSolvedTasks
    }

    private fun evaluateColor(tile: Tile): Int {
        val game = rootService.currentGame
        checkNotNull(game)
        val playerTileBoard = game.players[game.currentPlayer].playerTileBoard
        val tileColor = tile.tileColor
        return countColor(playerTileBoard, tileColor)
    }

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