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
     * TODO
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
     * TODO
     */
    fun switchTurn() {
        // TODO
    }

    /**
     * TODO
     */
    fun chooseOrder(player: List<String>) {
        // TODO
    }

    /**
     * TODO
     */
    fun setSimulationSpeed(simulationSpeed: Int) {
        // TODO
    }

    /**
     * TODO
     */
    fun chooseTokenAmount(isFirstGame: Boolean) {
        // TODO
    }

    /**
     * TODO
     */
    fun setPlayer(playerName: String, color: PlayerColor, playerType: PlayerType) {
        // TODO
    }

    /**
     * TODO
     */
    fun endGame() {
        // TODO
    }
}