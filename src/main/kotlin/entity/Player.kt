package entity

import tools.aqua.bgw.util.Coordinate

/**
 * Represents a player in the game.
 *
 * @property name The name of the player.
 * @property travelledDistance The distance the player has moved.
 * @property height The height of the player's token stack.
 * @property playerType The type of the player (i.e. bot or not).
 * @property playerColor The assigned / chosen color of the player.
 * @property tokens The amount of tokens the player has left.
 * @property playerTileBoard The personal board containing tiles collected by the player.
 */
class Player(
    val name: String,
    var travelledDistance: Int = 0,
    var height: Int,
    var playerType: PlayerType,
    val playerColor: PlayerColor,
    var tokens: Int = 21,
    val playerTileBoard: MutableMap<Coordinate, Tile> = mutableMapOf()
) {
    /**
     * function that transforms the playerTileBoard into a String, Tile map which is needed for purpose of the GameLog
     */
    fun getTileBoardAsString (playerTileBoard: MutableMap<Coordinate, Tile>): MutableMap<String, Tile> {
        val stringMap = mutableMapOf<String, Tile>()
        playerTileBoard.keys.forEach { coordinate ->
            stringMap.put(coordinate.toString(), playerTileBoard.getValue(coordinate))
        }
        return stringMap
    }
}