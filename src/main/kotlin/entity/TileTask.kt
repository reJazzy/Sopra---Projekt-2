package entity

/**
 * Represents a task on a tile.
 *
 * @property isSolved indicates whether the task is solved.
 */
data class TileTask(
    var isSolved: Boolean = false,
    val tileDots: MutableList<TileColor> = mutableListOf()
)