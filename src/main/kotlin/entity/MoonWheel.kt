package entity

/**
 * Represents the moon wheel, which holds the available tiles and current meeple position.
 *
 * @property slots The circular list of tile slots on the wheel.
 * @property meeplePosition The current position of the meeple.
 */
class MoonWheel(
    val slots: MutableList<Tile?>,
    var meeplePosition: Int = 0
)