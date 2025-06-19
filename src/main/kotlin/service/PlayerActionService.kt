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
     *  Allows the [Player] to fill up to 11 free spaces on the [MoonWheel] with [Tile]s from
     *  the [NovaLunaGame.drawPile]. The [MoonWheel.meeplePosition] should not be filled.
     *  This can only be executed when 0-2 tiles are left on the wheel.
     *  When the [NovaLunaGame.drawPile] has fewer [Tile]s than needed,
     *  the [MoonWheel] will be filled as much as possible. Remaining slots will remain empty.
     *
     *  Precondition:
     *  - 0-2 Tiles are left on [MoonWheel.slots]
     *  - [NovaLunaGame] is running
     *
     *  Postcondition:
     *  - All needed [Tile]s are removed from the [NovaLunaGame.drawPile]
     *  - All [Tile]s drawn are placed on the [MoonWheel.slots] until all slots are full or the drawPile is empty
     *
     * @throws IllegalArgumentException when more than 2 tiles are left on the Moon Wheel.
     * @throws IllegalStateException when no game is currently running.
     */
    fun fillSelectionTrack() {
        val currentGame = rootService.currentGame
        checkNotNull(currentGame) { "No game is currently running!" }

        // MoonWheel always has to have 12 Slots which are either filled with a tile or null
        require(currentGame.moonWheel.slots.size == 12) { "Moon Wheel is not set correctly!" }

        // count how many slots contain tiles and not null
        var tileCounter = 0
        currentGame.moonWheel.slots.forEach { tile ->
            if (tile != null) {
                tileCounter++
            }
        }
        require(tileCounter < 3) {
            "Selection Track may only be filled when only 0-2 tiles remain!"
        }

        // go through every slot in the moon wheel, starting from the meeple position + 1
        var i = (currentGame.moonWheel.meeplePosition + 1) % 12
        repeat(11) {
            if (currentGame.moonWheel.slots[i] == null && currentGame.drawPile.size > 0) {
                currentGame.moonWheel.slots.removeAt(i)
                currentGame.moonWheel.slots.add(i, currentGame.drawPile.removeFirst())
            }
            i = (i + 1) % 12
        }

        // TODO: Game Log

        onAllRefreshables {
            refreshAfterSelectionTrackFilled()
        }
    }

    /**
     *  Allows the [Player] to choose one of the next three Tiles clockwise in front of the [MoonWheel.meeplePosition]
     *  Then the [Player]s Token is moved clockwise on the moon track as many spaces
     *  as the chosen Tile's cost indicates.
     *
     *  Precondition:
     *  - [MoonWheel.slots] is not empty
     *  - [NovaLunaGame] is running
     *
     *  Postconditions:
     *  - The valid tile at [chosenSlot] was removed from the Moon Wheel.
     *  - [MoonWheel.meeplePosition] was moved to [chosenSlot]
     *  - [Player.travelledDistance] was increased by the cost of the tile that was in the [chosenSlot] position.
     *
     *  @param chosenSlot The index in [MoonWheel.slots] of the Tile the player wants to choose.
     *
     *  @throws IllegalStateException if the Preconditions are not fulfilled
     */
    fun chooseTile(chosenSlot: Int){

        val game = rootService.currentGame
        checkNotNull(game) { "No game started yet." }

        require(game.moonWheel.slots.size == 12) {"Moon Wheel must have 12 slots."}
        require(game.moonWheel.meeplePosition in 0..11) {"Meeple position is not valid"}
        require(chosenSlot in 0..11) {"Chosen slot is not valid"}
        require(chosenSlot != game.moonWheel.meeplePosition) {"Chosen slot must be different from Meeple position"}

        val currentPlayer = game.players[game.currentPlayer]
        //Checks if chosen tile is valid
        if (isInNextThreeTiles(game.moonWheel.slots, game.moonWheel.meeplePosition, chosenSlot)) {

            val chosenTile = game.moonWheel.slots[chosenSlot]
            checkNotNull(chosenTile) {"Chosen tile must not be empty"}

            game.moonWheel.slots[chosenSlot] = null
            game.moonWheel.meeplePosition = chosenSlot
            //Update players travelled distance
            currentPlayer.travelledDistance += chosenTile.cost
            currentPlayer.height = 0
            //Update players height
            for (player in game.players) {
                if (player != currentPlayer) {
                    if (player.travelledDistance % 24 == currentPlayer.travelledDistance % 24) {
                        currentPlayer.height++
                    }
                }
            }

            //TODO update GameLog
            onAllRefreshables { refreshAfterTileChosen(chosenTile) }
        }
        //Chosen tile is not valid
        else { throw IllegalArgumentException("Chosen tile is not valid.") }

    }

    /**
     *  Allows the [Player] to place a Tile horizontally or vertically adjacent to
     *  another tile in his [Player.playerTileBoard].
     *  Additionally, checks if a [TileTask] is solved and if it is subtracting a token from [Player.tokens] and
     *  setting the [TileTask.isSolved] attribute to true.
     *
     *  Precondition:
     *  - [NovaLunaGame] is running
     *  - [selectedPlace] must be horizontally or vertically to an adjacent tile (or the first tile placed)
     *      and a [Tile] must not already be there
     *
     *  Postcondition:
     *  - [selectedTile] was placed into the [Player.playerTileBoard] at the specified coordinates [selectedPlace]
     *  - Solved [TileTask] are marked and player tokens are reduced by amount of solved [TileTask]s
     *
     *  @param selectedPlace The coordinates where the tile should be placed.
     *  @param selectedTile The tile that should be placed.
     *
     *  @throws IllegalStateException When no game is currently running
     *  @throws IllegalArgumentException When the [selectedPlace] is already occupied by another tile.
     *  @throws IllegalArgumentException When no other tiles are adjacent to [selectedPlace],
     *  unless the [Player.playerTileBoard] is completely empty before.
     */
    fun placeTile(selectedPlace: Coordinate, selectedTile: Tile) {
        // TODO
    }

    /**
     * Allows the [Player] to their turn.
     * [NovaLunaGame.currentState] will be reduced by one, so it now points
     *  to the previous turn in [NovaLunaGame.gameLog].
     *  Deactivated in network mode.
     *
     *  @throws IllegalStateException if there is no action to undo
     *  @throws IllegalStateException if [NovaLunaGame] is null
     */
    fun undo() {
        // TODO
    }

    /**
     * Allows the [Player] to a turn that was previously undone by undo().
     * [NovaLunaGame.currentState] will be increased by one, so it now points to the previously undone turn
     * in the [NovaLunaGame.gameLog].
     * Deactivated in network mode.
     *
     * @throws IllegalStateException if there is no action to redo
     * @throws IllegalStateException if [NovaLunaGame] is null
     */
    fun redo() {
        // TODO
    }

    private fun isInNextThreeTiles(slots: MutableList<Tile?>, meeplePosition: Int, chosenSlot: Int): Boolean {

        var currentSlot = (meeplePosition + 1) % 12
        var notEmptySlots = 0
        //Loop ends if there are 3 not empty slots before the chosen slot or if [currentSlot] reached the [meeplePosition]
        while (notEmptySlots < 3 && currentSlot != meeplePosition) {
            //Chosen slot is valid
            if (currentSlot == chosenSlot) {
                return true
            }
            if (slots[currentSlot] != null) {
                notEmptySlots++
            }
            currentSlot = (currentSlot + 1) % 12
        }
        //Chosen slot is not valid
        return false
    }
}