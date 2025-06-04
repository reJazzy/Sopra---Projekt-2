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
     * TODO
     */
    fun saveGame() {
        // TODO
    }

    /**
     * TODO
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