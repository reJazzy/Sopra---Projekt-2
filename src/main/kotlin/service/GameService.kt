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
     * @param player A list of names (Strings) specifying the playing order (the first one starts)
     *
     * Precondition:
     * - No game must currently be running
     * - The list size must match the number of existing players
     *
     * Postcondition:
     * - The `height` property of each Player has been set according to the order
     *
     * @throws IllegalStateException If a game is already in progress
     * @throws IllegalArgumentException If the list size does not match the number of players
     * @throws IllegalArgumentException If a string is duplicated or does not match any player name
     *
     * @sample chooseOrder(listOf("Manuel", "Paula"))
     */
    fun chooseOrder(player: List<String>) {
        // TODO
    }

    /**
     * @param simulationSpeed An integer that can only be one of three specific values (e.g., 50, 100, 200)
     *
     * Precondition:
     * - No game must currently be running
     * - The simulation speed can only be set if at least one player has a PlayerType ending with ..._BOT
     * - No other integer value besides the three defined ones may be passed
     *
     * Postcondition:
     * - The simulation speed in NovaLunaGame has been set
     *
     * @throws IllegalStateException If a game is already in progress
     * @throws IllegalStateException If no player is a bot
     * @throws IllegalArgumentException If the simulationSpeed is not one of the predefined exact integers
     *
     * @sample setSimulationSpeed(100)
     */
    fun setSimulationSpeed(simulationSpeed: Int) {
        // TODO
    }

    /**
     * @param isFirstGame Indicates whether this is the first game, which determines whether the tokens
     *  are reduced according to the rules and number of players
     *
     * Precondition:
     * - No game must currently be running
     *
     * Postcondition:
     * - The tokens have been set correctly
     *
     * @throws IllegalStateException If a game is already in progress
     *
     * @sample chooseTokenAmount(true)
     */
    fun chooseTokenAmount(isFirstGame: Boolean) {
        // TODO
    }

    /**
     * Creates a new [Player] with the given parameters.
     *
     * @param [playerName] the name of the player in form of a [String].
     * @param [color] the [PlayerColor] of the player.
     * @param [playerType] the [PlayerType] of the player that determines if the player is a bot, etc.
     *
     */
    fun setPlayer(playerName: String, color: PlayerColor, playerType: PlayerType) {
        // TODO
    }

    /**
     * Ends the current [NovaLunaGame].
     *
     * Precondition:
     * - a game is currently running.
     *
     * Postcondition:
     * - the currentGame in [rootService] is set to null
     *
     * @throws IllegalStateException if no game is currently running
     */
    fun endGame() {
        // TODO
    }
}