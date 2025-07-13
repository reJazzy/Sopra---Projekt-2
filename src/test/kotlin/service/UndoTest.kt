package service

import kotlin.test.*
import entity.PlayerColor
import tools.aqua.bgw.util.Coordinate

/**
 * tests for the undo function
 */
class UndoTest {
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
     * test for undoing at the beginning of the game
     */
    @Test
    fun testUndoAtTheBeginning(){
        val game = rootService.currentGame
        checkNotNull(game)

        val chosenTile = game.moonWheel.slots[3]
        checkNotNull(chosenTile)
        rootService.playerActionService.chooseTile(3)
        rootService.playerActionService.placeTile(
            Coordinate(0,0),
            chosenTile,
            game.players[game.currentPlayer].playerTileBoard,
            false
            )
        rootService.gameService.switchTurn()

        rootService.playerActionService.undo()

        assertEquals(0,game.currentState)
        assertTrue { game.players[game.currentPlayer].playerTileBoard.isEmpty() }
        assertTrue { game.drawPile.size == 57 }
        assertTrue { game.moonWheel.slots.filter { it!=null }.size == 11 }
        assertTrue { game.undoneTurn }
    }

    @Test
    fun testUndoAtTheMiddleOfTheGame(){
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

        val chosenTile2 = game.moonWheel.slots[2]
        checkNotNull(chosenTile2)
        rootService.playerActionService.chooseTile(2)
        rootService.playerActionService.placeTile(
            Coordinate(0,0),
            chosenTile2,
            game.players[game.currentPlayer].playerTileBoard,
            false
        )
        rootService.gameService.switchTurn()

        val chosenTile3 = game.moonWheel.slots[3]
        checkNotNull(chosenTile3)
        rootService.playerActionService.chooseTile(3)
        rootService.playerActionService.placeTile(
            Coordinate(1,0),
            chosenTile3,
            game.players[game.currentPlayer].playerTileBoard,
            false
        )
        rootService.gameService.switchTurn()

        rootService.playerActionService.undo()

        assertEquals(2,game.currentState)
        assertTrue { game.players[0].playerTileBoard.size == 1 }
        assertTrue { game.players[1].playerTileBoard.size == 1 }
        assertTrue { game.moonWheel.slots.filter { it!=null }.size == 9 }
        assertTrue { game.undoneTurn }
    }

    /**
     * testing if everything is correct after making another turn after undoing a turn
     */
    @Test
    fun testPlayAnotherTurnAfterUndo(){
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

        val chosenTile2 = game.moonWheel.slots[2]
        checkNotNull(chosenTile2)
        rootService.playerActionService.chooseTile(2)
        rootService.playerActionService.placeTile(
            Coordinate(0,0),
            chosenTile2,
            game.players[game.currentPlayer].playerTileBoard,
            false
        )
        rootService.gameService.switchTurn()

        assertEquals(2,game.currentState)
        assertTrue { game.moonWheel.slots.filter { it!=null }.size == 9 }
        assertFalse { game.undoneTurn }

        rootService.playerActionService.undo()

        assertEquals(1,game.currentState)
        assertTrue { game.moonWheel.slots.filter { it!=null }.size == 10 }
        assertTrue { game.undoneTurn }

        val chosenTile3 = game.moonWheel.slots[3]
        checkNotNull(chosenTile3)
        rootService.playerActionService.chooseTile(3)
        rootService.playerActionService.placeTile(
            Coordinate(0,0),
            chosenTile3,
            game.players[game.currentPlayer].playerTileBoard,
            false
        )

        rootService.gameService.switchTurn()

        assertEquals(2,game.currentState)
        assertTrue { game.moonWheel.slots.filter { it!=null }.size == 9 }
        assertFalse { game.undoneTurn }
    }
}