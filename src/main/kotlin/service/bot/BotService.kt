package service.bot

import entity.*
import service.RootService
import tools.aqua.bgw.util.Coordinate
import kotlin.random.Random


/**
 * This class provides functionality related to bot actions.
 *
 * @constructor Creates a new BotService instance.
 *
 * @param [rootService] The [service.RootService] that manages the game state.
 */

const val COST_WEIGHT = 1
const val GOAL_WEIGHT = 1

class BotService (private val rootService: RootService) {

    fun doBotTurn(player: PlayerType) {
        if (player == PlayerType.RANDOM_BOT)  {
            doRandomTurn()
        }
        else if (player == PlayerType.HARD_BOT)  {
            doHardTurn()
        }
    }

    private fun doRandomTurn() {
        val currentGame = rootService.currentGame
        checkNotNull(currentGame){"No game is currently running."}

        if (canRefill()){
            if (Random.nextBoolean()){
                rootService.playerActionService.fillSelectionTrack()
            }
        }

        val availableSlots = nextThreeTiles().shuffled()
        rootService.playerActionService.chooseTile(availableSlots.first())
        val chosenTile = currentGame.moonWheel.slots[availableSlots.first()]
        checkNotNull(chosenTile){"Chosen cannot be null."}

        if (currentGame.players[currentGame.currentPlayer].playerTileBoard.isEmpty()){
            rootService.playerActionService.placeTile(Coordinate(0,0), chosenTile)
        }
        else {
            val availableCoordinates = getAvailableCoordinates().shuffled()
            rootService.playerActionService.placeTile(availableCoordinates.first(), chosenTile)
        }
    }

    private fun doHardTurn() {
        val currentGame = rootService.currentGame
        checkNotNull(currentGame){"No game is currently running."}

        val availableTilesNoRefill = nextThreeTiles()
        val availableTilesWithRefill = mutableListOf<Tile?>()

        if (canRefill()){
            val drawPile = mutableListOf<Tile>()
            drawPile.addAll(currentGame.drawPile)

            var i = currentGame.moonWheel.meeplePosition + 1 % 12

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

        val scoreNoRefill = mutableListOf<Triple<Tile,Coordinate,Int>>()
        val scoreWithRefill = mutableListOf<Triple<Tile,Coordinate,Int>>()

        for (slot in availableTilesNoRefill) {
            val tile = currentGame.moonWheel.slots[slot]
            checkNotNull(tile)
            scoreNoRefill.add(Triple(tile,evaluateTileGain(tile).first,evaluateTileGain(tile).second))
        }
        for (tile in availableTilesWithRefill) {
            checkNotNull(tile)
            scoreWithRefill.add(Triple(tile,evaluateTileGain(tile).first,evaluateTileGain(tile).second))
        }

        val maxScoreNoRefill = scoreNoRefill.maxBy { it.third }
        val maxScoreWithRefill = scoreWithRefill.maxBy { it.third }

        if (maxScoreWithRefill.third > maxScoreNoRefill.third) {
            rootService.playerActionService.fillSelectionTrack()
            rootService.playerActionService.chooseTile(currentGame.moonWheel.slots.indexOf(maxScoreWithRefill.first))
            //TODO: placeTile(maxScoreWithRefill.second, maxScoreWithRefill.first,playerTileBoard)
        }
        else {
            rootService.playerActionService.chooseTile(currentGame.moonWheel.slots.indexOf(maxScoreNoRefill.first))
            //TODO: placeTile(maxScoreNoRefill.second, maxScoreNoRefill.first,playerTileBoard)
        }

    }

    private fun canRefill(): Boolean {
        val currentGame = rootService.currentGame
        checkNotNull(currentGame){"No game is currently running."}

        var tileCounter = 0
        currentGame.moonWheel.slots.forEach { tile ->
            if (tile != null) tileCounter++
        }
        return tileCounter < 3
    }

    private fun nextThreeTiles(): MutableList<Int>{
        val currentGame = rootService.currentGame
        checkNotNull(currentGame){"No game is currently running."}
        val availableSlots: MutableList<Int> = mutableListOf()
        var countTiles = 0
        var i = (currentGame.moonWheel.meeplePosition + 1) % 12
        repeat(11) {
            if (currentGame.moonWheel.slots[i] != null) {
                availableSlots.add(i)
                countTiles++
            }
            if (countTiles == 3) return availableSlots
            i = (i + 1) % 12
        }
        return availableSlots
    }

    private fun getAvailableCoordinates(): MutableList<Coordinate>{
        val currentGame = rootService.currentGame
        checkNotNull(currentGame){"No game is currently running."}

        val directionList = listOf(
            Coordinate(0,-1),
            Coordinate(0,1),
            Coordinate(1,0),
            Coordinate(-1,0),
        )

        val tileBoardCoordinates = currentGame.players[currentGame.currentPlayer].playerTileBoard.keys
        val availableCoordinates: MutableList<Coordinate> = mutableListOf()

        for (coordinate in tileBoardCoordinates){
            for (direction in directionList){
                val availableCoord = coordinate + direction

                if (!availableCoordinates.contains(availableCoord)){
                    availableCoordinates.add(availableCoord)
                }
            }
        }
        availableCoordinates.removeAll(tileBoardCoordinates)
        return availableCoordinates
    }

    private fun evaluateTileGain(tile: Tile): Pair<Coordinate,Int>{
        var score = 0
        val optimalPair = simulatePlaceTile(tile)
        val taskScore = optimalPair.second
        score += taskScore * GOAL_WEIGHT
        score -= tile.cost * COST_WEIGHT

        return Pair(optimalPair.first, score)
    }

    private fun simulatePlaceTile(tile: Tile): Pair<Coordinate,Int>{
        val currentGame = rootService.currentGame
        checkNotNull(currentGame){"No game is currently running."}

        val availableCoords = getAvailableCoordinates()
        val gainPerCoordinate: MutableMap<Coordinate, Int> = mutableMapOf()

        for (coordinate in availableCoords){
            val simulatedBoard = mutableMapOf<Coordinate, Tile>()
            simulatedBoard.putAll(currentGame.players[currentGame.currentPlayer].playerTileBoard)

            val solvedTasksBefore = countSolvedTasks(simulatedBoard)
            //TODO: simulate placeTile(coordinate,tile,simulatedBoard)
            val solvedTasksAfter = countSolvedTasks(simulatedBoard)

            gainPerCoordinate.put(coordinate, solvedTasksAfter - solvedTasksBefore)
        }
        val maxCoordinate = gainPerCoordinate.maxBy { it.value }.key
        val maxGain = gainPerCoordinate[maxCoordinate]
        checkNotNull(maxGain)

        return Pair(maxCoordinate,maxGain)
    }

    private fun countSolvedTasks(tileBoard: MutableMap<Coordinate, Tile>): Int{
        var countSolvedTasks = 0
        tileBoard.values.forEach{tile ->
            if (tile.task1 != null && tile.task1.isSolved) countSolvedTasks++
            if (tile.task2 != null && tile.task2.isSolved) countSolvedTasks++
            if (tile.task3 != null && tile.task3.isSolved) countSolvedTasks++
        }
        return countSolvedTasks
    }

}