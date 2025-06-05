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
     *  Allows the [Player] to fill the 11 spaces where the [MoonWheel.meeplePosition] is not located with [Tile] from the [NovaLunaGame.drawPile],
     *  when only one or two tiles are left on [MoonWheel.slots].
     *  If the track is empty, it happens automatically.
     *
     *  Precondition:
     *  - 0-2 Tiles are left on [MoonWheel.slots]
     *  - [NovaLunaGame] is running
     *  - [Player] to execute this, must be the [NovaLunaGame.currentPlayer]
     *  - [NovaLunaGame.drawPile] is not empty
     *
     *  Postcondition:
     *  - All needed [Tile]s are removed from the [NovaLunaGame.drawPile]
     *  - [Tile]s are placed on the [MoonWheel.slots] until all slots are full
     *
     *  @throws IllegalStateException when the preconditions are not fulfilled
     */
    fun fillSelectionTrack() {
        // TODO
    }

    /**
     *  Allows the [Player] to choose the next three [Tile]s clockwise in front of the [MoonWheel.meeplePosition]
     *  Then the [Player]s Token is moved clockwise on the moon track as many spaces
     *  as the chosen [Tile.cost] indicates.
     *  And then the [Player] is executing [placeTile]
     *  If [NovaLunaGame.drawPile] is empty, execute [GameService.endGame]
     *
     *  Precondition:
     *  - [MoonWheel.slots] is not empty
     *  - The executing [Player] is the [NovaLunaGame.currentPlayer]
     *  - [NovaLunaGame] is running
     *
     *  Postconditions:
     *  - If [NovaLunaGame.drawPile] is empty, game ends
     *  - Selected [Tile] of the next three tiles clockwise in front of the [MoonWheel.meeplePosition] is removed
     *  - Selected [Tile] is placed onto [Player.playerTileBoard]
     *  - [MoonWheel.meeplePosition] is placed at the selected tiles slot
     *  - [Player.travelledDistance] is increased by selected tiles distance to player token
     *  - After all that [placeTile] is executed
     *
     *  @return chosen tile
     *
     *  @throws IllegalStateException if the Preconditions are not fulfilled
     *  @throws IllegalArgumentException if return is not a [Tile]
     */
    fun chooseTile() : Tile {
        // TODO
        val test : Tile = Tile(5,5,null,null,null, TileColor.BLUE)
        return test
    }

    /**
     *  Allows the [Player] to place his [chosenTile] in [chosenTile] to exactly one [Tile]
     *  horizontally or vertically adjacent to a tile in his [Player.playerTileBoard]
     *  Additionally checks if a [TileTask] is solved and placing a [Token] onto the [TileTask]
     *  Additionally checks if the [Player.playerTokens] is zero, when yes [GameService.endGame] is executed
     *
     *  @param chosenTile is a [Tile], that was chosen in [chosenTile] to place onto the [Player.playerTileBoard]
     *
     *  Precondition:
     *  - [chosenTile] is a [Tile] and not null
     *  - The executing [Player] is the [NovaLunaGame.currentPlayer]
     *  - [NovaLunaGame] is running
     *
     *  Postcondition:
     *  - [chosenTile] is played into the [Player.playerTileBoard]
     *  - Solved [TileTask] are marked and [Player.playerTokens] are reduced by amount of solved [TileTask]s
     *  - If [Player.playerTokens] are zero, [GameService.endGame] is executed
     *
     *  @throws IllegalStateException if executing [Player] is the [NovaLunaGame.currentPlayer]
     *  and [NovaLunaGame] is not null
     *  @throws IllegalArgumentException if the [chosenTile] is not a [Tile] or null
     */
    fun placeTile(chosenTile: Tile) {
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