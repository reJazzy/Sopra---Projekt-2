package service

import com.google.gson.Gson
import com.google.gson.JsonParser
import entity.GameLogEntry
import entity.NovaLunaGame
import entity.PlayerColor
import tools.aqua.bgw.util.Coordinate
import kotlin.test.*

/**
 * class that provides tests for the saveGame and loadGame functions in [GameService]
 */
class SaveLoadTest {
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
     * test if the savedState gets logged correctly and if the savedState can be recovered with loadGame()
     */
    @Test
    fun testSaveAndLoad() {
        val game = rootService.currentGame
        checkNotNull(game)

        // changing some values to be saved
        game.currentState = 1
        game.currentPlayer = 1
        game.moonWheel.slots.replaceAll { null }
        game.moonWheel.meeplePosition = 7
        assertEquals(57, game.drawPile.size)
        val exampleTile = game.drawPile.removeLast()
        assertEquals(56, game.drawPile.size)
        game.players[0].tokens = 15
        game.players[0].height = 0
        game.players[0].travelledDistance = 4
        game.players[0].playerTileBoard.put(Coordinate(0, 0), exampleTile)

        rootService.gameService.saveGame()

        val gson = Gson()
        val file = game.gameLog.saveFile
        val fileString = file.readText()

        val index = fileString.lastIndexOf("startMarker 1")
        val indexEnd = fileString.lastIndexOf("endMarker 1")
        val singleStateString = fileString.substring((index + 13), indexEnd).trim()
        val loadedJson = JsonParser.parseString(singleStateString)
        val entry: GameLogEntry = gson.fromJson(loadedJson, GameLogEntry::class.java)

        assertGameStateEqualsLogState(game, entry)
        assertEquals(game.players[0].playerTileBoard.keys, setOf(Coordinate(0, 0)))
        assertEquals(
            game.players[0].playerTileBoard.getValue(Coordinate(0, 0)),
            exampleTile
        )

        // changing some values
        game.currentState = 2
        game.currentPlayer = 0
        game.moonWheel.meeplePosition = 9
        rootService.playerActionService.fillSelectionTrack()
        game.players[1].tokens = 17
        game.players[1].height = 1
        game.players[1].travelledDistance = 4

        // loading game
        rootService.gameService.loadGame()
        val loadedGame = rootService.currentGame
        checkNotNull(loadedGame)
        // now everything should be back to state 1 (so the same as our already saved entry)
        assertGameStateEqualsLogState(loadedGame, entry)
        assertEquals(loadedGame.players[0].playerTileBoard.keys, setOf(Coordinate(0, 0)))
        assertEquals(
            loadedGame.players[0].playerTileBoard.getValue(Coordinate(0, 0)),
            exampleTile
        )

    }

    /**
     * saving a network game shouldn't change savedState as saving is only for local games
     */
    @Test
    fun saveNetworkGame() {
        val game = rootService.currentGame
        checkNotNull(game)
        game.networkGame = true

        rootService.gameService.saveGame()
        assertEquals(-1, game.savedState)
    }

    /**
     * Trying to save while no game is running should not work
     */
    @Test
    fun saveNoRunningGame() {
        rootService.currentGame = null
        assertFails { rootService.gameService.saveGame() }
    }

    /**
     * trying to load without saving should fail
     */
    @Test
    fun loadWithoutSave() {
        val game = rootService.currentGame
        checkNotNull(game)
        assertFails { rootService.gameService.loadGame() }
    }

    /**
     * trying to use loadState with no running game
     */
    @Test
    fun loadStateWithoutGame() {
        rootService.currentGame = null
        assertFails { rootService.gameService.loadState(0) }
    }

    /**
     * trying to load when the json is empty
     */
    @Test
    fun loadWithoutJson() {
        val game = rootService.currentGame
        checkNotNull(game)
        val file = game.gameLog.saveFile
        file.writeText("")
        assertFails { rootService.gameService.loadGame() }
    }

    /**
     * trying to use loadState when the json is empty
     */
    @Test
    fun loadStateWithoutJson() {
        val game = rootService.currentGame
        checkNotNull(game)
        val file = game.gameLog.saveFile
        file.writeText("")
        assertFails { rootService.gameService.loadState(3) }
    }

    private fun assertGameStateEqualsLogState(game: NovaLunaGame, entry: GameLogEntry) {
        assertEquals(game.savedState, entry.savedState)
        assertEquals(game.currentState, entry.currentState)
        assertEquals(game.undoneTurn, entry.undoneTurn)
        assertEquals(game.moonWheel.meeplePosition, entry.moonWheel.meeplePosition)
        for (i in game.moonWheel.slots.indices) {
            assertEquals(game.moonWheel.slots[i], entry.moonWheel.slots[i])
        }
        for (i in game.drawPile.indices) {
            assertEquals(game.drawPile[i], entry.drawPile[i])
        }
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