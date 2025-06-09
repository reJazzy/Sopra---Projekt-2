package service

import entity.*
import tools.aqua.bgw.util.Coordinate

/**
 * This class provides functionality related to possible player actions.
 *
 * @constructor Creates a new PlayerActionService instance.
 *
 * @param [rootService] The [RootService] that manages the game state.
 */
class PlayerActionService(private val rootService: RootService) : AbstractRefreshingService() {

    /**
     *  Allows the [Player] to fill the 11 spaces where the [MoonWheel.meeplePosition] is not located with [Tile]s from
     *  the [NovaLunaGame.drawPile], when only one or two tiles are left on [MoonWheel.slots].
     *  When the [NovaLunaGame.drawPile] has fewer [Tile]s than needed,
     *  only the remaining [Tile]s are placed and slots can remain empty
     *  If the track is empty, it happens automatically.
     *
     *  Precondition:
     *  - 0-2 Tiles are left on [MoonWheel.slots]
     *  - [NovaLunaGame] is running
     *
     *  Postcondition:
     *  - All needed [Tile]s are removed from the [NovaLunaGame.drawPile] until the drawPile is empty
     *  - All [Tile]s drawn are placed on the [MoonWheel.slots] until all slots are full or the drawPile is empty
     *
     *  @throws IllegalStateException when the preconditions are not fulfilled
     */
    fun fillSelectionTrack() {
        // TODO
    }

    /**
     *  Allows the [Player] to choose one of the next three [Tile]s clockwise in front of the [MoonWheel.meeplePosition]
     *  Then the [Player]s Token is moved clockwise on the moon track as many spaces
     *  as the chosen [Tile.cost] indicates.
     *
     *  Precondition:
     *  - [MoonWheel.slots] is not empty
     *  - [NovaLunaGame] is running
     *
     *  Postconditions:
     *  - [chosenSlot] is between 0-11, and it is only one to three slots behind the [MoonWheel.meeplePosition]
     *  - Selected [Tile] from the next three tiles clockwise in front of the [MoonWheel.meeplePosition] is removed
     *  - [MoonWheel.meeplePosition] is placed at the selected tiles slot
     *  - [Player.travelledDistance] is increased by selected tiles distance to player token
     *
     *  @param chosenSlot Specifies which of the first three [Tile]s is selected
     *
     *  @throws IllegalStateException if the Preconditions are not fulfilled
     *  @throws IllegalArgumentException if return is not a [Tile]
     */
    fun chooseTile(chosenSlot: Int){
        // TODO
    }

    /**
     *  Allows the [Player] to place his selected Tile to exactly one [Tile]
     *  horizontally or vertically adjacent to a tile in his [Player.playerTileBoard]
     *  Additionally checks if a [TileTask] is solved and placing a [Token] onto the [TileTask]
     *
     *  @param selectedPlace Indicates on which tile and on which side the [Tile] is placed
     *
     *  Precondition:
     *  - [NovaLunaGame] is running
     *  - [selectedPlace] must be horizontally or vertically to an adjacent tile and a [Tile] must not already be there
     *
     *  Postcondition:
     *  - With [selectedPlace] a [Tile] is played into the [Player.playerTileBoard]
     *  - Solved [TileTask] are marked and player tokens are reduced by amount of solved [TileTask]s
     *
     *  @throws IllegalStateException [NovaLunaGame] is not null
     *  @throws IllegalArgumentException [selectedPlace] is not valid
     */
    fun placeTile(selectedPlace : Map<Coordinate, Tile>) {
        // TODO
    }

    /**
     * Allows the [Player] to undo an action ([chooseTile] or [placeTile]).
     * Therefore, the [NovaLunaGame.currentState] will be reduced by one, so it now points to the previous action
     * in [NovaLunaGame.gameLog]. Deactivated in network mode.
     *
     *  @throws IllegalStateException if there is no action to undo
     *  @throws IllegalStateException if [NovaLunaGame] is null
     */
    fun undo() {
        // TODO
    }

    /**
     * Allows the [Player] to redo an action ([chooseTile] or [placeTile]).
     * Therefore, the [NovaLunaGame.currentState] will be increased by one, so it now points to the action,
     * which was undone most recently. Deactivated in network mode.
     *
     * @throws IllegalStateException if there is no action to redo
     * @throws IllegalStateException if [NovaLunaGame] is null
     */
    fun redo() {
        // TODO
    }
}