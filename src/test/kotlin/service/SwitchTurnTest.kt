package service

import entity.PlayerColor
import kotlin.test.*

/**
 * class that provides tests for the chooseTile function in [GameService]
 */
class SwitchTurnTest {
    private lateinit var rootService: RootService

    /**
     * Starts a new game before each test with 4 players (P1, P2, P3, P4) with a newly created [RootService].
     */
    @BeforeTest
    fun setUpGame() {
        rootService = RootService()
        rootService.gameService.startGame(listOf("P1", "P2", "P3", "P4"),
            listOf(PlayerColor.BLUE, PlayerColor.ORANGE, PlayerColor.BLACK, PlayerColor.WHITE),
            listOf(0,0,0,0),
            false,
            false,
            50,
            false
        )
    }

    /** Test for choosing the next player by the minimum travelled distance*/
    @Test
    fun testSwitchTurnCurrentPlayerChanges(){
        val game = rootService.currentGame
        checkNotNull(game)

        game.players[0].travelledDistance = 5
        game.players[1].travelledDistance = 4
        game.players[2].travelledDistance = 3
        game.players[3].travelledDistance = 2

        game.currentPlayer = 0

        rootService.gameService.switchTurn()

        assertEquals(game.players[game.currentPlayer], game.players[3])
    }

    /** Test for choosing the next player with two players having the same minimum travelled distance
     * by the maximum height*/
    @Test
    fun testSwitchTurnCurrentPlayerChangesSameDistance(){
        val game = rootService.currentGame
        checkNotNull(game)

        game.players[0].travelledDistance = 5
        game.players[1].travelledDistance = 4
        game.players[2].travelledDistance = 2
        game.players[3].travelledDistance = 2

        game.players[2].height = 1
        game.players[3].height = 0

        game.currentPlayer = 0

        rootService.gameService.switchTurn()

        assertEquals(game.players[game.currentPlayer], game.players[2])
    }

    /** Test for calling method with no current game*/
    @Test
    fun testWithNoGame() {

        rootService.currentGame = null

        assertFails { rootService.gameService.switchTurn() }
    }

    /** Test for calling method with empty Moon Wheel*/
    @Test
    fun testWithEmptyMoonWheel() {
        val game = rootService.currentGame
        checkNotNull(game)

        game.moonWheel.slots.replaceAll{null}

        assertTrue { game.moonWheel.slots.all { it == null } }
        assertFalse { game.drawPile.isEmpty() }

        rootService.gameService.switchTurn()

        assertFalse { game.moonWheel.slots.all { it == null } }

    }

    /** Test for calling method with empty Moon Wheel and empty draw pile*/
    @Test
    fun testWithEmptyMoonWheelAndEmptyDrawPile() {
        val game = rootService.currentGame
        checkNotNull(game)

        game.moonWheel.slots.replaceAll{null}
        game.drawPile.clear()

        assertTrue { game.moonWheel.slots.all { it == null } }
        assertTrue { game.drawPile.isEmpty() }

        rootService.gameService.switchTurn()

        assertNull(rootService.currentGame)

    }

    /** Test for calling with last player having no tokens left*/
    @Test
    fun testLastPlayerHasNoTokenLeft() {
        val game = rootService.currentGame
        checkNotNull(game)

        game.currentPlayer = 0
        game.players[0].tokens = 0

        rootService.gameService.switchTurn()

        assertNull(rootService.currentGame)
    }

}