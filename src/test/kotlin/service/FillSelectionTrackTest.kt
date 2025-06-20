package service

import entity.PlayerColor
import kotlin.test.*

/**
 * class that provides tests for the fillSelectionTrack function in [FillSelectionTrackTest]
 */
class FillSelectionTrackTest {
    private lateinit var rootService: RootService

    /**
     * creating a normal 4 player game
     */
    @BeforeTest
    fun setUp() {
        val playerNames = listOf("Elias", "Jesse", "Lisa", "Marcel")
        val playerColors = listOf(PlayerColor.BLUE, PlayerColor.BLACK, PlayerColor.ORANGE, PlayerColor.WHITE)
        val playerBotTypes = listOf(0, 0, 0, 0)
        rootService = RootService()
        rootService.gameService.startGame(
            playerNames = playerNames, playerColors = playerColors, playerBotType = playerBotTypes, firstGame = false,
            orderIsRandom = false, simulationSpeed = 50, isNetwork = false
        )
    }

    /**
     * test to fill a completely empty track when the draw pile is full.
     */
    @Test
    fun testSelectionTrackEmpty() {
        val currentGame = rootService.currentGame
        checkNotNull(currentGame)

        currentGame.moonWheel.slots.replaceAll { null }

        assertEquals(57, currentGame.drawPile.size)

        rootService.playerActionService.fillSelectionTrack()
        assertNull(currentGame.moonWheel.slots[currentGame.moonWheel.meeplePosition])
        for (i in currentGame.moonWheel.slots.indices) {
            if (i != currentGame.moonWheel.meeplePosition) {
                assertNotNull(currentGame.moonWheel.slots[i])
            }
        }
        assertEquals(46, currentGame.drawPile.size)
    }

    /**
     * test to fill a selection track, with one tile left, when the draw pile is full.
     */
    @Test
    fun testSelectionTrackOneTileLeft() {
        val currentGame = rootService.currentGame
        checkNotNull(currentGame)

        currentGame.moonWheel.slots.replaceAll { null }
        currentGame.moonWheel.slots.removeLast()
        currentGame.moonWheel.slots.add(currentGame.drawPile.removeFirst())

        assertEquals(56, currentGame.drawPile.size)

        rootService.playerActionService.fillSelectionTrack()
        assertNull(currentGame.moonWheel.slots[currentGame.moonWheel.meeplePosition])
        for (i in currentGame.moonWheel.slots.indices) {
            if (i != currentGame.moonWheel.meeplePosition) {
                assertNotNull(currentGame.moonWheel.slots[i])
            }
        }
        assertEquals(46, currentGame.drawPile.size)
    }

    /**
     * test to fill a selection track, with two tiles left, when the draw pile is full.
     */
    @Test
    fun testSelectionTrackTwoTilesLeft() {
        val currentGame = rootService.currentGame
        checkNotNull(currentGame)

        currentGame.moonWheel.slots.replaceAll { null }
        currentGame.moonWheel.slots.removeLast()
        currentGame.moonWheel.slots.removeLast()
        currentGame.moonWheel.slots.add(currentGame.drawPile.removeFirst())
        currentGame.moonWheel.slots.add(currentGame.drawPile.removeFirst())

        assertEquals(55, currentGame.drawPile.size)

        rootService.playerActionService.fillSelectionTrack()
        assertNull(currentGame.moonWheel.slots[currentGame.moonWheel.meeplePosition])
        for (i in currentGame.moonWheel.slots.indices) {
            if (i != currentGame.moonWheel.meeplePosition) {
                assertNotNull(currentGame.moonWheel.slots[i])
            }
        }
        assertEquals(46, currentGame.drawPile.size)
    }

    /**
     * test to fill a selection track, with three tiles left, when the draw pile is full.
     * Should fail.
     */
    @Test
    fun testSelectionTrackThreeTilesLeft() {
        val currentGame = rootService.currentGame
        checkNotNull(currentGame)

        currentGame.moonWheel.slots.replaceAll { null }
        currentGame.moonWheel.slots.removeLast()
        currentGame.moonWheel.slots.removeLast()
        currentGame.moonWheel.slots.removeLast()
        currentGame.moonWheel.slots.add(currentGame.drawPile.removeFirst())
        currentGame.moonWheel.slots.add(currentGame.drawPile.removeFirst())
        currentGame.moonWheel.slots.add(currentGame.drawPile.removeFirst())

        assertEquals(54, currentGame.drawPile.size)

        assertFails { rootService.playerActionService.fillSelectionTrack() }
        assertNull(currentGame.moonWheel.slots[currentGame.moonWheel.meeplePosition])
        for (i in currentGame.moonWheel.slots.indices) {
            if (i != currentGame.moonWheel.meeplePosition) {
                if (i > 8) {
                    assertNotNull(currentGame.moonWheel.slots[i])
                } else assertNull(currentGame.moonWheel.slots[i])
            }
        }
        assertEquals(54, currentGame.drawPile.size)
    }
    /**
     * test to fill a completely empty track when the draw pile is full, and we have a different meeple position
     * than the initialized position. Slot at Meeple Position should remain null.
     */
    @Test
    fun testSelectionTrackNewMeeplePos() {
        val currentGame = rootService.currentGame
        checkNotNull(currentGame)

        currentGame.moonWheel.slots.replaceAll { null }
        currentGame.moonWheel.meeplePosition = 6

        assertEquals(57, currentGame.drawPile.size)

        rootService.playerActionService.fillSelectionTrack()
        assertNull(currentGame.moonWheel.slots[currentGame.moonWheel.meeplePosition])
        for (i in currentGame.moonWheel.slots.indices) {
            if (i != currentGame.moonWheel.meeplePosition) {
                assertNotNull(currentGame.moonWheel.slots[i])
            }
        }
        assertEquals(46, currentGame.drawPile.size)
    }

    /**
     * test to fill a completely empty track when the draw pile does not contain enough tiles.
     */
    @Test
    fun testSelectionTrackInsufficientDrawPile() {
        val currentGame = rootService.currentGame
        checkNotNull(currentGame)

        currentGame.moonWheel.slots.replaceAll { null }
        repeat(56) { currentGame.drawPile.removeLast() }
        assertEquals(1, currentGame.drawPile.size)

        rootService.playerActionService.fillSelectionTrack()
        assertNull(currentGame.moonWheel.slots[currentGame.moonWheel.meeplePosition])
        assertNotNull(currentGame.moonWheel.slots[1])
        assertEquals(0, currentGame.drawPile.size)
    }

    /**
     * test to fill a completely empty track when the draw pile is empty.
     */
    @Test
    fun testDrawPileEmpty() {
        val currentGame = rootService.currentGame
        checkNotNull(currentGame)

        currentGame.moonWheel.slots.replaceAll { null }
        currentGame.drawPile.clear()

        assertEquals(0, currentGame.drawPile.size)

        rootService.playerActionService.fillSelectionTrack()
        currentGame.moonWheel.slots.forEach { slot ->
            assertNull(slot)
        }
        assertEquals(0, currentGame.drawPile.size)
    }

    /**
     * attempts to execute fillSelectionTrack() while no game is running.
     * Should fail.
     */
    @Test
    fun testFillTrackWithNoGame() {
        rootService.currentGame = null
        assertFails { rootService.playerActionService.fillSelectionTrack() }
    }
}