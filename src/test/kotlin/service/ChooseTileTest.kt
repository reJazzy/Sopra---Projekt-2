package service

import kotlin.test.*
import entity.*
import org.junit.jupiter.api.assertDoesNotThrow

/**
 * class that provides tests for the chooseTile function in [PlayerActionService]
 */

class ChooseTileTest {
    private lateinit var rootService: RootService

    /**
     * Starts a new game before each test with 2 players (Alice, Bob) with a newly created [RootService].
     */
    @BeforeTest
    fun setUpGame() {

        rootService = RootService()

        rootService.gameService.startGame(listOf("Alice", "Bob"),
            listOf(PlayerColor.BLUE, PlayerColor.ORANGE),
            listOf(0,0),
            false,
            false,
            50,
            false
        )
    }

    /** Test for choosing a valid tile*/
    @Test
    fun testChooseValidTile() {

        val currentGame = rootService.currentGame
        assertNotNull(currentGame)

        currentGame.moonWheel.meeplePosition = 0

        assertDoesNotThrow { rootService.playerActionService.chooseTile(1) }
    }

    /** Test for choosing tile from empty Moon Wheel*/
    @Test
    fun testChoseTileFromEmptyMoonWheel() {

        val currentGame = rootService.currentGame
        assertNotNull(currentGame)

        currentGame.moonWheel.slots.replaceAll{null}

        assertFails { rootService.playerActionService.chooseTile(1) }
    }

    /** Test for choosing tile from Meeple position*/
    @Test
    fun testChoseTileFromMeeplePosition() {

        val currentGame = rootService.currentGame
        assertNotNull(currentGame)

        currentGame.moonWheel.meeplePosition = 5

        assertFails { rootService.playerActionService.chooseTile(5) }
    }

    /** Test for choosing tile with invalid Meeple position*/
    @Test
    fun testChoseTileWithInvalidMeeplePosition() {

        val currentGame = rootService.currentGame
        assertNotNull(currentGame)

        currentGame.moonWheel.meeplePosition = -1

        assertFails { rootService.playerActionService.chooseTile(1) }
    }

    /** Test for choosing tile from invalid position*/
    @Test
    fun testChoseTileFromInvalidPosition() {

        val currentGame = rootService.currentGame
        assertNotNull(currentGame)

        currentGame.moonWheel.meeplePosition = 1

        assertFails { rootService.playerActionService.chooseTile(-1) }
        assertFails { rootService.playerActionService.chooseTile(12) }

        assertFails { rootService.playerActionService.chooseTile(5) }
    }

    /** Test for updating the players travelled distance*/
    @Test
    fun testUpdatingPlayersTravelledDistance() {

        val currentGame = rootService.currentGame
        assertNotNull(currentGame)

        currentGame.moonWheel.meeplePosition = 0
        currentGame.moonWheel.slots[1] = Tile(1, 1, null, null, null, TileColor.CYAN)
        currentGame.currentPlayer = 0

        rootService.playerActionService.chooseTile(1)
        assertEquals(currentGame.players[currentGame.currentPlayer].travelledDistance, 1)
    }

    /** Test for updating the players height*/
    @Test
    fun testUpdatingPlayersHeight() {

        val currentGame = rootService.currentGame
        assertNotNull(currentGame)

        currentGame.moonWheel.meeplePosition = 0
        currentGame.moonWheel.slots[1] = Tile(1, 1, null, null, null, TileColor.CYAN)
        currentGame.players[0].travelledDistance = 1
        currentGame.currentPlayer = 1

        rootService.playerActionService.chooseTile(1)
        assertEquals(currentGame.players[currentGame.currentPlayer].height, 1)
    }

    /** Test for calling method with no current game*/
    @Test
    fun testWithNoGame() {

        rootService.currentGame = null

        assertFails { rootService.playerActionService.chooseTile(1) }
    }
}