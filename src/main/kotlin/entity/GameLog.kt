package entity

import java.io.File

/**
 * Represents the log of events that occurred during the game.
 */
class GameLog {
    val saveDir = File(System.getProperty("user.home"), ".nova-luna")
    val saveFile = File(saveDir, "savegame.json")
}