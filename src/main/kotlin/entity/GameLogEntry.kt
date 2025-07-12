package entity
/**
 * Represents the contents that get logged at the end of each turn during the game.
 */
data class GameLogEntry(
    val savedState: Int,
    val currentState: Int,
    val currentPlayer: Int,
    val undoneTurn: Boolean,
    val players: List<Player>,
    val moonWheel: MoonWheel,
    val drawPile: List<Tile>
)
