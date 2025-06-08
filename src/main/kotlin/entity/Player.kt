package entity

/**
 * Represents a player in the game.
 *
 * @property name The name of the player.
 * @property travelledDistance The distance the player has moved.
 * @property height The height of the player's token stack.
 * @property playerType The type of the player (i.e. bot or not).
 * @property playerColor The assigned / chosen color of the player.
 * @property playerTokens List of tokens the player has.
 * @property playerTileBoard The personal board containing tiles collected by the player.
 */
class Player(
    val name: String,
    var travelledDistance: Int = 0,
    var height: Int,
    val playerType: PlayerType,
    val playerColor: PlayerColor,
    val playerTokens: MutableList<Token> = mutableListOf(),
    val playerTileBoard: MutableList<Tile> = mutableListOf(),
)