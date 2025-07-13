package service

import com.google.gson.Gson
import com.google.gson.JsonParser
import entity.GameLogEntry
import entity.PlayerColor
import kotlin.test.*

/**
 * class that provides tests for the log() function in [GameService]
 */
class LogGameTest {
    private lateinit var rootService: RootService

    /**
     * setting up a test game
     */
    @BeforeTest
    fun setUpGame() {
        rootService = RootService()
        rootService.gameService.startGame(
            listOf("Frodo", "Sam"),
            listOf(PlayerColor.WHITE, PlayerColor.BLUE),
            listOf(0, 0),
            firstGame = false,
            orderIsRandom = false,
            isNetwork = false,
        )
    }

    /**
     * test if the game log logs the correct values
     */
    @Test
    fun testLogGame() {
        val game = rootService.currentGame
        checkNotNull(game)

        val gson = Gson()
        val file = game.gameLog.saveFile
        var fileString = file.readText()
        fileString = fileString.replace("startMarker 0", "").trim()
        fileString = fileString.replace("endMarker 0", "").trim()
        val loadedJson = JsonParser.parseString(fileString)
        val entry: GameLogEntry = gson.fromJson(loadedJson, GameLogEntry::class.java)

        assertEquals(-1, entry.savedState)
        assertEquals(0, entry.currentState)
        assertEquals(0, entry.currentPlayer)
        assertEquals(false, entry.undoneTurn)
        assertEquals(0, entry.moonWheel.meeplePosition)
        for (i in entry.moonWheel.slots.indices) {
            assertEquals(entry.moonWheel.slots[i], game.moonWheel.slots[i])
        }
        assertEquals(game.drawPile, entry.drawPile)
        for (i in game.players.indices) {
            assertEquals(game.players[i].name, entry.playerNames[i])
            assertEquals(game.players[i].travelledDistance, entry.playerDistances[i])
            assertEquals(game.players[i].height, entry.playerHeights[i])
            assertEquals(game.players[i].playerType, entry.playerTypes[i])
            assertEquals(game.players[i].playerColor, entry.playerColors[i])
            assertEquals(game.players[i].tokens, entry.playerTokens[i])
        }
    }
}