package entity

import tools.aqua.bgw.util.Coordinate

/**
 * The main game class for Nova Luna. Holds all relevant game state information.
 *
 * @property currentPlayer Index of the player whose turn it currently is.
 * @property simulationSpeed Simulation speed used when at least one bot is playing.
 * @property tokenAmount Total number of tokens available in the game.
 * @property currentState Indicates the current state of the game.
 * @property trackRefilled Indicates if the track was refilled last turn.
 * @property players The list of all participating players (2-4).
 * @property moonWheel The moon wheel from which tiles are taken.
 * @property drawPile The list of remaining tiles.
 * @property gameLog The log containing all game events.
 * @property lastPlacedTile
 */
class NovaLunaGame(
    var currentPlayer: Int,
    var currentState: Int,
    var trackRefilled: Boolean = false,
    var networkGame: Boolean = false,
    var players: MutableList<Player> = mutableListOf(),
    var moonWheel: MoonWheel,
    var drawPile: MutableList<Tile> = mutableListOf(),
    var lastPlacedTile: Pair<Tile, Coordinate>? = null
) {
    var simulationSpeed = 1000
    var tokenAmount: Int = 21
    var undoneTurn: Boolean = false
    val gameLog: GameLog = GameLog()
    var savedState = -1
}