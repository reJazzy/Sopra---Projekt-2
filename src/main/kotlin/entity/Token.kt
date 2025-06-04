package entity

/**
 * Represents a token placed by a player on their board.
 *
 * @property playerColor The color of the player who owns this token.
 */
data class Token(
    val playerColor: PlayerColor
)