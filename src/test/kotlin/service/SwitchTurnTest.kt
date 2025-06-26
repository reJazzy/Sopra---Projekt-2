package service

import entity.PlayerColor
import kotlin.test.*

class SwitchTurnTest {
    private lateinit var rootService: RootService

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
}