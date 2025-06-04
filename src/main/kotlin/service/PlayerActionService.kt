package service

import entity.*

/**
 * This class provides functionality related to possible player actions.
 *
 * @constructor Creates a new PlayerActionService instance.
 *
 * @param [rootService] The [RootService] that manages the game state.
 */
class PlayerActionService(private val rootService: RootService) : AbstractRefreshingService() {

    /**
     * TODO
     */
    fun fillSelectionTrack() {
        // TODO
    }

    /**
     * TODO (anm. hier fehlt auch noch ":  Tile", aber gibt fehlermeldung wegen missing return)
     */
    fun chooseTile()  {
        // TODO
    }

    /**
     * TODO
     */
    fun placeTile(chosenTile: Tile) {
        // TODO
    }

    /**
     * TODO
     */
    fun undo() {
        // TODO
    }

    /**
     * TODO
     */
    fun redo() {
        // TODO
    }
}