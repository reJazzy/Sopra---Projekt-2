package entity

/**
 * The main game class for Nova Luna. Holds all relevant game state information.
 *
 * @property currentPlayer Index of the player whose turn it currently is.
 * @property simulationSpeed Simulation speed used when at least one bot is playing.
 * @property tokenAmount Total number of tokens available in the game.
 * @property currentState Indicates the current state of the game.
 * @property players The list of all participating players (2-4).
 * @property moonWheel The moon wheel from which tiles are taken.
 * @property drawPile The list of remaining tiles.
 * @property gameLog The log containing all game events.
 */
class NovaLunaGame(
    var currentPlayer: Int,
    var simulationSpeed: Int,
    var tokenAmount : Int = 21,
    var currentState: Int,
    val players: MutableList<Player> = mutableListOf(),
    val moonWheel: MoonWheel,
    val drawPile: MutableList<Tile?> = mutableListOf(),
    val gameLog: GameLog = GameLog()
) {
    private fun setSimulationSpeed(speed : Int) {
        simulationSpeed = speed
    }
}