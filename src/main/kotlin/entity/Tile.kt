package entity

/**
 * Represents a tile in the game.
 *
 * @property id Unique identifier of the tile.
 * @property cost Number of time units to place the tile.
 * @property task1 First task on the tile.
 * @property task2 Second task on the tile.
 * @property task3 Third task on the tile.
 * @property tileColor Color of the tile.
 */
data class Tile(
    val id: Int,
    val cost: Int,
    val task1: TileTask?,
    val task2: TileTask?,
    val task3: TileTask?,
    val tileColor: TileColor
)