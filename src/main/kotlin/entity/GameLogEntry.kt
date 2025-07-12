package entity

/**
 * Represents the contents that get logged at the end of each turn during the game.
 */
data class GameLogEntry(
    val savedState: Int,
    val currentState: Int,
    val currentPlayer: Int,
    val undoneTurn: Boolean,
    val moonWheel: MoonWheel,
    val drawPile: List<Tile>
) {
    var playerNames: MutableList<String> = mutableListOf()
    var playerDistances: MutableList<Int> = mutableListOf()
    var playerHeights: MutableList<Int> = mutableListOf()
    var playerTypes: MutableList<PlayerType> = mutableListOf()
    var playerColors: MutableList<PlayerColor> = mutableListOf()
    var playerTokens: MutableList<Int> = mutableListOf()
    var playerTileBoards: MutableList<MutableMap<String, Tile>> = mutableListOf()


    /**
     * sets all attributes from a given list of players onto the correct [GameLogEntry] attributes
     */
    fun playersSetter(players: List<Player>) {
        // reset everything before setting new values
        playerNames = mutableListOf()
        playerDistances = mutableListOf()
        playerHeights = mutableListOf()
        playerTypes = mutableListOf()
        playerColors = mutableListOf()
        playerTokens = mutableListOf()
        playerTileBoards = mutableListOf()

        players.forEach { player ->
            //setting each attribute
            playerNames.add(player.name)
            playerDistances.add(player.travelledDistance)
            playerHeights.add(player.height)
            playerTypes.add(player.playerType)
            playerColors.add(player.playerColor)
            playerTokens.add(player.tokens)
            playerTileBoards.add(
                player.getTileBoardAsString(player.playerTileBoard)
            )
        }
    }
}
