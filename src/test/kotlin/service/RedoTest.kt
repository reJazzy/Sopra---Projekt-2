package service

import kotlin.test.*
import entity.PlayerColor
import tools.aqua.bgw.util.Coordinate

/**
 * tests for undo function
 */
class RedoTest {
    private lateinit var rootService: RootService

    /**
     * setting up a test game
     */
    @BeforeTest
    fun setUp(){
        rootService = RootService()
        rootService.gameService.startGame(
            listOf("Player 1","Player 2"),
            listOf(PlayerColor.ORANGE, PlayerColor.BLUE),
            listOf(0,0),
            false,
            false,
            false
        )
    }

    /**
     * test for redoing an undone turn
     */
    @Test
    fun testRedoAtTheBeginning(){
        val game = rootService.currentGame
        checkNotNull(game)

        val chosenTile = game.moonWheel.slots[1]
        checkNotNull(chosenTile)
        rootService.playerActionService.chooseTile(1)
        rootService.playerActionService.placeTile(
            Coordinate(0,0),
            chosenTile,
            game.players[game.currentPlayer].playerTileBoard,
            false
        )
        rootService.gameService.switchTurn()
        assertEquals(1,game.currentState)
        assertTrue { game.moonWheel.slots.filter { it!=null }.size == 10 }
        assertEquals(chosenTile, game.players[0].playerTileBoard[Coordinate(0,0)])
        rootService.playerActionService.undo()
        assertEquals(0,game.currentState)
        assertTrue { game.moonWheel.slots.filter { it!=null }.size == 11 }
        rootService.playerActionService.redo()
        assertEquals(1,game.currentState)
        assertTrue { game.moonWheel.slots.filter { it!=null }.size == 10 }
        assertEquals(chosenTile, game.players[0].playerTileBoard[Coordinate(0,0)])
    }

    /**
     * test for redoing a game when no turn was undone
     */
    @Test
    fun testRedoWhenNoUndo(){
        val game = rootService.currentGame
        checkNotNull(game)

        assertFails { rootService.playerActionService.redo() }

        val chosenTile = game.moonWheel.slots[1]
        checkNotNull(chosenTile)
        rootService.playerActionService.chooseTile(1)
        rootService.playerActionService.placeTile(
            Coordinate(0,0),
            chosenTile,
            game.players[game.currentPlayer].playerTileBoard,
            false
        )

        rootService.gameService.switchTurn()

        assertFails { rootService.playerActionService.redo() }
    }
}