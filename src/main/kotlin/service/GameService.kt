package service

import entity.*

/**
 * Service layer class that provides the logic for actions not directly related to a single player.
 *
 * @constructor Creates a new GameService instance.
 *
 * @param [rootService] The [RootService] instance to access the other service methods and entity layer.
 */
class GameService(private val rootService: RootService) : AbstractRefreshingService() {

    /**
     * Creates [Player]s with the given list of names and starts a [NovaLunaGame]
     *
     * Precondition:
     * - 2-4 player names have been entered
     * - there is not already a game running.
     *
     * Postcondition:
     * - a new [NovaLunaGame] has been created and set in the [rootService].
     * - a [MoonWheel] was created and the Meeple was placed.
     * - a draw pile with all 68 tiles was created.
     * - 11 tiles were put from the draw pile onto the [MoonWheel] slots.
     * - it has been determined how many [Token]s each player should get.
     * - all [Player]s were correctly initialized.
     * - the starting order has been set or was randomized.
     * - the simulation speed has been set if at least one player is a bot.
     * - the game log has been initialized with all of our starting values.
     *
     * @return This function has no return value.
     *
     * @throws IllegalStateException if another game is already running.
     * @throws IllegalArgumentException if player number is not between 2 and 4.
     */
    fun startGame(playerNames: List<String>) {
        // TODO
    }

    /**
     * Allows the [Player] to save the current state of a game to continue it later.
     * Therefore, the [NovaLunaGame.gameLog] and [NovaLunaGame.currentState] are saved to a save file.
     * Deactivated in network mode.
     *
     *  @throws IllegalStateException if [NovaLunaGame] is null
     */
    fun saveGame() {
        // TODO
    }

    /**
     * Allows the [Player] to load a previous saved game.
     * Therefore, the [NovaLunaGame.gameLog] and [NovaLunaGame.currentState] are loaded from a save file.
     * Deactivated in network mode.
     *
     *  @throws IllegalStateException if [NovaLunaGame] is not null
     *  @throws IllegalStateException if save file is empty
     */
    fun loadGame() {
        // TODO
    }

    /**
     * Switches control to the next player.
     *
     * Precondition:
     * - a game is currently running.
     *
     * Postcondition:
     * - the control has been switched to the next player.
     *
     * @throws IllegalStateException if no game is currently running.
     */
    fun switchTurn() {
        // TODO
    }

    /**
     * @param isFirstGame Indicates whether this is the first game, which determines whether the tokens
     *  are reduced according to the rules and number of players
     *
     * Precondition:
     * - There must be a game running
     *   (only technically, because this methode should never be called in a truly running game)
     *
     * Postcondition:
     * - The tokens have been set correctly (if first: 3 player = 18, for 4 player = 16, otherwise 21)
     *
     * @throws IllegalStateException If there is no game running
     *
     * @sample setTokenAmount(true)
     */
    fun setTokenAmount(isFirstGame: Boolean) {
        val game = rootService.currentGame
        // Precondition
        check(game != null) {"There is no game running!"}

        // Postcondition
        if(isFirstGame) {
            if (game.players.size == 4) {
                game.tokenAmount = 16
            } else if(game.players.size == 3) {
                game.tokenAmount = 18
            }
        }
    }

    /**
     * Ends the current [NovaLunaGame].
     *
     * Precondition:
     * - a game is currently running.
     *
     * Postcondition:
     * - determine the placement: 1. the least amount of token, 2. the least traveled distance (3. highest height)
     * - the currentGame in [rootService] is set to null
     *
     * @throws IllegalStateException if no game is currently running
     */
    fun endGame() {
        val game = rootService.currentGame
        // Precondition
        check(game != null) {"There is no game running!"}

        val placement = game.players.sortedWith(
            compareBy<Player> { it.playerTokens.size }
                .thenBy { it.travelledDistance }
                .thenByDescending { it.height }
        )

        rootService.currentGame = null

        onAllRefreshables { refreshAfterGameEnd(placement) }
    }
}