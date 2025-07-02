package service

import entity.Player
import entity.Tile

/**
 * This interface provides a mechanism for the service layer classes to communicate
 * (usually to the GUI classes) that certain changes have been made to the entity
 * layer, so that the user interface can be updated accordingly.
 *
 * Default (empty) implementations are provided for all methods, so that implementing
 * GUI classes only need to react to events relevant to them.
 *
 * @see AbstractRefreshingService
 */
interface Refreshable {
    /**
     * Called after a new game has started to display the game setup.
     */
    fun refreshAfterGameStart() {}

    /**
     * Called after a player has switched turns to display the components for the new current player.
     */
    fun refreshAfterSwitchTurn() {}

    /**
     * Called after an undo action has been performed to show the previous game state.
     */
    fun refreshAfterUndo() {}

    /**
     * Called after a redo action has been performed to re-show the previously undone game state.
     */
    fun refreshAfterRedo() {}

    /**
     * Called when the game has ended to show the final placement.
     *
     * @param placementList The list of players in their final order.
     */
    fun refreshAfterGameEnd(placementList: List<Player>) {}

    /**
     * Called when the selection track has been filled.
     */
    fun refreshAfterSelectionTrackFilled() {}

    /**
     * Called when a tile has been chosen by the player.
     *
     * @param chosenTile The tile that has been chosen (one of the moon wheel tiles).
     */
    fun refreshAfterTileChosen(chosenTile: Tile) {}

    /**
     * Caller after a tile has been placed on the current player's tile board.
     *
     * @param chosenTile The tile that was previously chosen and now placed.
     */
    fun refreshAfterTilePlaced(chosenTile: Tile) {}

    /**
     * Called after a player joins or leaves the host menu scene
     * TODO: Implementierung in GUI fehlt noch
     */
    fun refreshHostMenuScene() {}

    /**
     * Called after the state of a running network game has changed
     *
     * @param state the information to show
     */
    fun refreshConnectionState(state: ConnectionState) {}
}