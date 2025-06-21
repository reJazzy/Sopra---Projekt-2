package service

import entity.*
import tools.aqua.bgw.util.Coordinate
import kotlin.random.Random


/**
 * This class provides functionality related to bot actions.
 *
 * @constructor Creates a new BotService instance.
 *
 * @param [rootService] The [RootService] that manages the game state.
 */

class BotService (private val rootService: RootService) {

    fun doBotTurn(player: PlayerType) {
        if (player == PlayerType.RANDOM_BOT)  {
            doRandomTurn()
        }
        else if (player == PlayerType.HARD_BOT)  {
            //TODO: Hard Bot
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

}