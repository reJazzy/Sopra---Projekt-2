package service

import entity.PlayerColor
import entity.Tile
import entity.TileColor
import entity.TileTask
import tools.aqua.bgw.util.Coordinate
import kotlin.test.*

/**
 * class that provides tests for the placeTile function in [PlayerActionService]
 */
class PlaceTileTest {

    private lateinit var rootService: RootService

    /**
     * create a test game
     */
    @BeforeTest
    fun setUpGame() {
        rootService = RootService()
        rootService.gameService.startGame(
            listOf("P1", "P2", "P3", "P4"),
            listOf(PlayerColor.WHITE, PlayerColor.BLUE, PlayerColor.BLACK, PlayerColor.ORANGE),
            listOf(0, 0, 0, 0),
            false,
            false,
            10,
            false,
        )
    }

    /**
     * tests if tile was correct placed and if the one task was fulfilled
     */
    @Test
    fun testPlaceTileValidPlacement() {
        val game = rootService.currentGame
        checkNotNull(game)

        //saves current player
        val player = game.players[game.currentPlayer]

        //places a start tile in the tile board of the current player
        val startCoordinate = Coordinate(0, 0)
        val startTile = Tile(
            0,
            1,
            TileTask(false, mutableListOf(TileColor.RED)),
            null,
            null,
            TileColor.YELLOW
        )
        player.playerTileBoard[startCoordinate] = startTile

        //create a neighbor
        val neighborCoordinate = Coordinate(1, 0)
        val neighborTile = Tile(
            1,
            2,
            TileTask(false, mutableListOf(TileColor.BLUE, TileColor.BLUE, TileColor.RED)),
            null,
            null,
            TileColor.RED
        )

        //place the neighbor
        rootService.playerActionService.placeTile(neighborCoordinate, neighborTile, player.playerTileBoard)

        assertEquals(neighborTile, player.playerTileBoard[neighborCoordinate])
        assertEquals(startTile, player.playerTileBoard[startCoordinate])
        assertEquals(2, player.playerTileBoard.size)
    }

    /** test if the placement is not valid  */
    @Test
    fun testPlaceTileNotValidPlacement() {
        val game = rootService.currentGame
        checkNotNull(game)

        val player = game.players[game.currentPlayer]

        val startCoordinate = Coordinate(0, 0)
        val startTile = Tile(
            0,
            1,
            TileTask(false, mutableListOf(TileColor.RED)),
            null,
            null,
            TileColor.YELLOW
        )
        player.playerTileBoard[startCoordinate] = startTile

        val neighborCoordinate = Coordinate(1, 1)
        val neighborTile = Tile(
            1,
            2,
            TileTask(false, mutableListOf(TileColor.BLUE, TileColor.BLUE, TileColor.RED)),
            null,
            null,
            TileColor.RED
        )

        assertFails {
            rootService.playerActionService.placeTile(
                neighborCoordinate,
                neighborTile,
                player.playerTileBoard
            )
        }

    }

    /** test if no game is running */
    @Test
    fun testPlaceTileWithNoGame() {
        val game = rootService.currentGame

        val player = game!!.players[game.currentPlayer]

        val startCoordinate = Coordinate(0, 0)
        val startTile = Tile(
            0,
            1,
            TileTask(false, mutableListOf(TileColor.RED)),
            null,
            null,
            TileColor.YELLOW
        )
        player.playerTileBoard[startCoordinate] = startTile

        val neighborCoordinate = Coordinate(1, 0)
        val neighborTile = Tile(
            1,
            2,
            TileTask(false, mutableListOf(TileColor.BLUE, TileColor.BLUE, TileColor.RED)),
            null,
            null,
            TileColor.RED
        )

        rootService.currentGame = null

        assertFails {
            rootService.playerActionService.placeTile(
                neighborCoordinate,
                neighborTile,
                player.playerTileBoard
            )
        }
    }

    /**
     * test if a placed tile fulfilled his task if placed
     */
    @Test
    fun testPlaceTileTaskFulfilledPlacedTile() {
        val game = rootService.currentGame
        checkNotNull(game)

        //saves current player
        val player = game.players[game.currentPlayer]

        //places a start tile in the tile board of the current player
        val startCoordinate = Coordinate(0, 0)
        val startTile = Tile(
            0,
            1,
            TileTask(false, mutableListOf(TileColor.RED)),
            null,
            null,
            TileColor.YELLOW
        )
        player.playerTileBoard[startCoordinate] = startTile

        //create a neighbor
        val neighborCoordinate = Coordinate(1, 0)
        val neighborTile = Tile(
            1,
            2,
            TileTask(false, mutableListOf(TileColor.YELLOW)),
            null,
            null,
            TileColor.BLUE
        )

        //place the neighbor
        rootService.playerActionService.placeTile(neighborCoordinate, neighborTile, player.playerTileBoard)

        assertEquals(neighborTile, player.playerTileBoard[neighborCoordinate])
        assertEquals(2, player.playerTileBoard.size)
        assertEquals(19, player.tokens)
        assertEquals(true, player.playerTileBoard[neighborCoordinate]!!.task1!!.isSolved)
    }

    /**
     * test if a placed tile fulfilled a task from an other tile
     */
    @Test
    fun testPlaceTileTaskFulfilledFromNotPlacedTile() {
        val game = rootService.currentGame
        checkNotNull(game)

        //saves current player
        val player = game.players[game.currentPlayer]

        //places a start tile in the tile board of the current player
        val startCoordinate = Coordinate(0, 0)
        val startTile = Tile(
            0,
            1,
            TileTask(false, mutableListOf(TileColor.RED)),
            null,
            null,
            TileColor.YELLOW
        )
        player.playerTileBoard[startCoordinate] = startTile

        //create a neighbor
        val neighborCoordinate = Coordinate(1, 0)
        val neighborTile = Tile(
            1,
            2,
            TileTask(false, mutableListOf(TileColor.BLUE, TileColor.BLUE, TileColor.RED)),
            null,
            null,
            TileColor.RED
        )

        //place the neighbor
        rootService.playerActionService.placeTile(neighborCoordinate, neighborTile, player.playerTileBoard)

        assertEquals(neighborTile, player.playerTileBoard[neighborCoordinate])
        assertEquals(2, player.playerTileBoard.size)
        assertEquals(19, player.tokens)
        assertEquals(true, player.playerTileBoard[startCoordinate]!!.task1!!.isSolved)
    }

    /**
     * test if a task with multiple colors gets fulfilled
     */
    @Test
    fun testPlaceTileMoreColors() {
        val game = rootService.currentGame
        checkNotNull(game)

        val player = game.players[game.currentPlayer]

        val startCoordinate = Coordinate(0, 0)
        val startTile = Tile(
            0,
            1,
            TileTask(false, mutableListOf(TileColor.RED, TileColor.BLUE, TileColor.YELLOW, TileColor.CYAN)),
            null,
            null,
            TileColor.YELLOW
        )
        player.playerTileBoard[startCoordinate] = startTile

        val neighborCoordinate1 = Coordinate(1, 0)
        val neighborTile1 = Tile(
            1,
            1,
            TileTask(false, mutableListOf()),
            null,
            null,
            TileColor.RED
        )
        player.playerTileBoard[neighborCoordinate1] = neighborTile1

        val neighborCoordinate2 = Coordinate(-1, 0)
        val neighborTile2 = Tile(
            2,
            1,
            TileTask(false, mutableListOf()),
            null,
            null,
            TileColor.BLUE
        )
        player.playerTileBoard[neighborCoordinate2] = neighborTile2

        val neighborCoordinate3 = Coordinate(0, 1)
        val neighborTile3 = Tile(
            3,
            1,
            TileTask(false, mutableListOf()),
            null,
            null,
            TileColor.YELLOW
        )
        player.playerTileBoard[neighborCoordinate3] = neighborTile3

        val neighborCoordinate4 = Coordinate(0, -1)
        val neighborTile4 = Tile(
            4,
            1,
            TileTask(false, mutableListOf()),
            null,
            null,
            TileColor.CYAN
        )
        rootService.playerActionService.placeTile(neighborCoordinate4, neighborTile4, player.playerTileBoard)

        assertEquals(5, player.playerTileBoard.size)
        assertEquals(19, player.tokens)
        assertEquals(true, player.playerTileBoard[startCoordinate]!!.task1!!.isSolved)
    }

    /**
     * test if a task with multiple colors, where the needed color consists of several branches
     */
    @Test
    fun testPlaceTileBranchedNeighboringPath() {
        val game = rootService.currentGame
        checkNotNull(game)

        val player = game.players[game.currentPlayer]

        val startCoordinate = Coordinate(0, 0)
        val startTile = Tile(
            0,
            1,
            TileTask(false, mutableListOf(TileColor.RED, TileColor.RED, TileColor.RED, TileColor.RED)),
            null,
            null,
            TileColor.YELLOW
        )
        player.playerTileBoard[startCoordinate] = startTile

        val neighborCoordinate1 = Coordinate(1, 0)
        val neighborTile1 = Tile(
            1,
            1,
            TileTask(false, mutableListOf()),
            null,
            null,
            TileColor.RED
        )
        player.playerTileBoard[neighborCoordinate1] = neighborTile1

        val neighborCoordinate2 = Coordinate(2, 0)
        val neighborTile2 = Tile(
            2,
            1,
            TileTask(false, mutableListOf()),
            null,
            null,
            TileColor.RED
        )
        player.playerTileBoard[neighborCoordinate2] = neighborTile2

        val neighborCoordinate3 = Coordinate(1, 1)
        val neighborTile3 = Tile(
            3,
            1,
            TileTask(false, mutableListOf()),
            null,
            null,
            TileColor.RED
        )
        player.playerTileBoard[neighborCoordinate3] = neighborTile3

        val neighborCoordinate4 = Coordinate(1, -1)
        val neighborTile4 = Tile(
            4,
            1,
            TileTask(false, mutableListOf()),
            null,
            null,
            TileColor.RED
        )
        rootService.playerActionService.placeTile(neighborCoordinate4, neighborTile4, player.playerTileBoard)

        assertEquals(5, player.playerTileBoard.size)
        assertEquals(19, player.tokens)
        assertEquals(true, player.playerTileBoard[startCoordinate]!!.task1!!.isSolved)
    }

    /**
     * test if multiple task at once gets solved
     */
    @Test
    fun testPlaceTileMoreTaskSolvedAtOnce() {
        val game = rootService.currentGame
        checkNotNull(game)

        val player = game.players[game.currentPlayer]

        val startCoordinate = Coordinate(0, 0)
        val startTile = Tile(
            0,
            1,
            TileTask(false, mutableListOf(TileColor.BLUE, TileColor.BLUE)),
            null,
            null,
            TileColor.YELLOW
        )
        player.playerTileBoard[startCoordinate] = startTile

        val neighborCoordinate1 = Coordinate(1, 0)
        val neighborTile1 = Tile(
            1,
            1,
            TileTask(false, mutableListOf()),
            null,
            null,
            TileColor.BLUE
        )
        player.playerTileBoard[neighborCoordinate1] = neighborTile1

        val neighborCoordinate2 = Coordinate(3, 0)
        val neighborTile2 = Tile(
            2,
            1,
            TileTask(false, mutableListOf(TileColor.BLUE, TileColor.RED)),
            null,
            null,
            TileColor.RED
        )
        player.playerTileBoard[neighborCoordinate2] = neighborTile2

        val neighborCoordinate3 = Coordinate(4, 0)
        val neighborTile3 = Tile(
            3,
            1,
            TileTask(false, mutableListOf()),
            null,
            null,
            TileColor.RED
        )
        player.playerTileBoard[neighborCoordinate3] = neighborTile3

        val neighborCoordinate4 = Coordinate(2, 0)
        val neighborTile4 = Tile(
            4,
            1,
            TileTask(false, mutableListOf()),
            null,
            null,
            TileColor.BLUE
        )
        rootService.playerActionService.placeTile(neighborCoordinate4, neighborTile4, player.playerTileBoard)

        assertEquals(5, player.playerTileBoard.size)
        assertEquals(18, player.tokens)
        assertEquals(true, player.playerTileBoard[startCoordinate]!!.task1!!.isSolved)
        assertEquals(true, player.playerTileBoard[neighborCoordinate2]!!.task1!!.isSolved)
    }


    /**
     * test if placeTile works when no tokens are left
     */
    @Test
    fun testPlaceTileNoTokensLeft() {
        val game = rootService.currentGame
        checkNotNull(game)

        val player = game.players[game.currentPlayer]

        player.tokens = 0

        val startCoordinate = Coordinate(0, 0)
        val startTile = Tile(
            0,
            1,
            TileTask(false, mutableListOf(TileColor.RED)),
            null,
            null,
            TileColor.YELLOW
        )
        player.playerTileBoard[startCoordinate] = startTile

        val neighborCoordinate = Coordinate(1, 0)
        val neighborTile = Tile(
            1,
            2,
            TileTask(false, mutableListOf(TileColor.BLUE, TileColor.BLUE, TileColor.RED)),
            null,
            null,
            TileColor.RED
        )

        rootService.playerActionService.placeTile(neighborCoordinate, neighborTile, player.playerTileBoard)

        assertEquals(2, player.playerTileBoard.size)
        assertEquals(0, player.tokens)
        //when tasks get fulfilled with zero tokens left they stay unsolved
        assertEquals(false, player.playerTileBoard[startCoordinate]!!.task1!!.isSolved)
    }

    /**
     * test if placeTile works when there are no tokens in the player board
     * and if the first Tile is placed at Coordinate (0,0)
     */
    @Test
    fun testPlaceTileNoTileInPlayersBoard() {
        val game = rootService.currentGame
        checkNotNull(game)

        val player = game.players[game.currentPlayer]

        val startCoordinate = Coordinate(2, 2)
        val startTile = Tile(
            0,
            1,
            TileTask(false, mutableListOf(TileColor.RED)),
            null,
            null,
            TileColor.YELLOW
        )
        rootService.playerActionService.placeTile(startCoordinate, startTile, player.playerTileBoard)

        assertEquals(1, player.playerTileBoard.size)
        assertEquals(startTile, player.playerTileBoard[Coordinate(0, 0)])
    }

    /**
     * test if multiple tasks gets solved but only one token is remaining
     */
    @Test
    fun testPlaceTileMultipleTasksButOnlyOneToken() {
        val game = rootService.currentGame
        checkNotNull(game)

        val player = game.players[game.currentPlayer]

        player.tokens = 1

        val coordinate1 = Coordinate(0, 0)
        val tile1 = Tile(
            0,
            1,
            TileTask(false, mutableListOf(TileColor.RED)),
            null,
            null,
            TileColor.YELLOW
        )
        player.playerTileBoard[coordinate1] = tile1

        val coordinate2 = Coordinate(1, 0)
        val tile2 = Tile(
            1,
            1,
            TileTask(false, mutableListOf(TileColor.RED)),
            null,
            null,
            TileColor.YELLOW
        )
        player.playerTileBoard[coordinate2] = tile2

        val coordinate3 = Coordinate(0, 1)
        val tile3 = Tile(
            2,
            1,
            TileTask(false, mutableListOf()),
            null,
            null,
            TileColor.RED
        )
        rootService.playerActionService.placeTile(coordinate3, tile3, player.playerTileBoard)

        val solved = listOf(
            player.playerTileBoard[coordinate1]!!.task1!!.isSolved,
            player.playerTileBoard[coordinate2]!!.task1!!.isSolved
        )
        var solvedCount = 0
        for (task in solved) {
            if (task) {
                solvedCount++
            }
        }

        assertEquals(1, solvedCount)
        assertEquals(0, player.tokens)
    }

    /**
     * test if multiple tasks are solved correctly when switching between 2 players
     */
    @Test
    fun testAfterSwitchTurn() {
        rootService.currentGame = null
        rootService.gameService.startGame(
            listOf("P1", "P2"),
            listOf(PlayerColor.WHITE, PlayerColor.BLUE),
            listOf(0, 0),
            false,
            false,
            10,
            false,
        )
        val game = rootService.currentGame
        checkNotNull(game)

        game.moonWheel.slots.forEach { tile ->
            if (tile != null) game.drawPile.add(tile)
        }
        for (i in game.moonWheel.slots.indices) {
            game.moonWheel.slots[i] = null
        }

        game.drawPile.sortByDescending { it.id }

        rootService.playerActionService.fillSelectionTrack()

        val selectedTile = game.moonWheel.slots[1]
        checkNotNull(selectedTile)
        rootService.playerActionService.chooseTile(1)
        rootService.playerActionService.placeTile(Coordinate(0, 0), selectedTile)
        assertEquals(20, game.players[game.currentPlayer].tokens)
        rootService.gameService.switchTurn()

        val selectedTile2 = game.moonWheel.slots[2]
        checkNotNull(selectedTile2)
        rootService.playerActionService.chooseTile(2)
        rootService.playerActionService.placeTile(Coordinate(0, 0), selectedTile2)
        assertEquals(20, game.players[game.currentPlayer].tokens)
        rootService.gameService.switchTurn()

        val selectedTile3 = game.moonWheel.slots[3]
        checkNotNull(selectedTile3)
        rootService.playerActionService.chooseTile(3)
        rootService.playerActionService.placeTile(Coordinate(0, -1), selectedTile3)
        assertEquals(selectedTile3, game.players[game.currentPlayer].playerTileBoard[Coordinate(0, -1)])
        assertEquals(20, game.players[game.currentPlayer].tokens)
        rootService.gameService.switchTurn()
        assertEquals(null, game.players[game.currentPlayer].playerTileBoard[Coordinate(0, -1)])

        val selectedTile4 = game.moonWheel.slots[4]
        checkNotNull(selectedTile4)
        rootService.playerActionService.chooseTile(4)
        rootService.playerActionService.placeTile(Coordinate(0, -1), selectedTile4)
        assertEquals(selectedTile4, game.players[game.currentPlayer].playerTileBoard[Coordinate(0, -1)])
        assertEquals(20, game.players[game.currentPlayer].tokens)
        rootService.gameService.switchTurn()
        assertEquals(selectedTile3, game.players[game.currentPlayer].playerTileBoard[Coordinate(0, -1)])
    }

    /**
     * test if empty tasks are handled correctly
     */
    @Test
    fun testPlaceTileTileWithoutTasks(){
        val game = rootService.currentGame
        checkNotNull(game)

        val player = game.players[game.currentPlayer]

        val coordinate1 = Coordinate(0, 0)
        val tile1 = Tile(
            0,
            1,
            TileTask(false, mutableListOf()),
            null,
            null,
            TileColor.YELLOW
        )
        player.playerTileBoard[coordinate1] = tile1

        val coordinate2 = Coordinate(1, 0)
        val tile2 = Tile(
            1,
            1,
            TileTask(false, mutableListOf()),
            null,
            null,
            TileColor.YELLOW
        )
        rootService.playerActionService.placeTile(coordinate2, tile2)

        val coordinate3 = Coordinate(2, 0)
        val tile3 = Tile(
            1,
            1,
            TileTask(false, mutableListOf(TileColor.YELLOW)),
            null,
            null,
            TileColor.CYAN
        )
        rootService.playerActionService.placeTile(coordinate3, tile3)

        assertEquals(false,tile1.task1!!.isSolved)
        assertEquals(false,tile2.task1!!.isSolved)
        assertEquals(true,tile3.task1!!.isSolved)
        assertEquals(19, player.tokens)
    }

}