package service

import entity.PlayerColor
import entity.PlayerType
import kotlin.test.*

/**
 * class that provides tests for the startGame function in [GameService]
 */
class StartGameTest {
    private lateinit var rootService: RootService

    /**
     * testing if a normal game with 4 players starts properly
     */
    @Test
    fun testNormalGame() {
        val playerNames = listOf("Elias", "Jesse", "Lisa", "Marcel")
        val playerColors = listOf(PlayerColor.BLUE, PlayerColor.BLACK, PlayerColor.ORANGE, PlayerColor.WHITE)
        val playerBotTypes = listOf(0,0,0,0)
        rootService = RootService()
        rootService.gameService.startGame(
            playerNames = playerNames, playerColors = playerColors, playerBotType = playerBotTypes, firstGame = false,
            orderIsRandom = false, simulationSpeed = 50, isNetwork = false
        )

        val currentGame = rootService.currentGame
        assertNotNull(currentGame)

        // check if draw pile has the correct amount of tiles
        assertEquals(57, currentGame.drawPile.size)

        // check if moon wheel has the correct amount of tiles and the meeple position does not contain a tile.
        assertEquals(12, currentGame.moonWheel.slots.size)
        assertNull(currentGame.moonWheel.slots[currentGame.moonWheel.meeplePosition])

        // check if simulationSpeed is initialized correctly
        assertEquals(50, currentGame.simulationSpeed)

        // check if players are initialized with the correct names and colors
        assertEquals("Elias", currentGame.players[0].name)
        assertEquals(PlayerColor.BLUE, currentGame.players[0].playerColor)
        assertEquals("Jesse", currentGame.players[1].name)
        assertEquals(PlayerColor.BLACK, currentGame.players[1].playerColor)
        assertEquals("Lisa", currentGame.players[2].name)
        assertEquals(PlayerColor.ORANGE, currentGame.players[2].playerColor)
        assertEquals("Marcel", currentGame.players[3].name)
        assertEquals(PlayerColor.WHITE, currentGame.players[3].playerColor)

        // check for correct amount of tokens
        currentGame.players.forEach { player ->
            assertEquals(21, player.tokens)
        }

        // check that all players are local
        currentGame.players.forEach { player ->
            assertEquals(PlayerType.LOCAL, player.playerType)
        }

        // test if player height is set correctly
        assertEquals(3, currentGame.players[0].height)
        assertEquals(2, currentGame.players[1].height)
        assertEquals(1, currentGame.players[2].height)
        assertEquals(0, currentGame.players[3].height)
    }

    /**
     * testing if a network game with 4 players starts properly
     */
    @Test
    fun testNetworkGame() {
        // TODO
    }

    /**
     * testing if a normal game with 2 players starts properly
     */
    @Test
    fun test2PlayerGame() {
        // TODO
    }

    /**
     * testing if a normal game with 3 players starts properly
     */
    @Test
    fun test3PlayerGame() {
        // TODO
    }

    /**
     * testing if a normal game with 2 players starts properly with isFirst = true
     */
    @Test
    fun test2PlayerFirstGame() {
        // TODO
    }

    /**
     * testing if a normal game with 3 players starts properly with isFirst = true
     */
    @Test
    fun test3PlayerFirstGame() {
        // TODO
    }

    /**
     * testing if a normal game with 4 players starts properly with isFirst = true
     */
    @Test
    fun test4PlayerFirstGame() {
        // TODO
    }

    /**
     * testing if a game with only 1 player fails to start
     */
    @Test
    fun test1PlayerGame() {
        // TODO
    }

    /**
     * testing if a game with 5 players fails to start
     */
    @Test
    fun test5PlayerGame() {
        // TODO
    }

    /**
     * testing if a game with 3 players, but only 2 colors fails to start
     */
    @Test
    fun testMismatchedPlayerColorsGame() {
        // TODO
    }
}