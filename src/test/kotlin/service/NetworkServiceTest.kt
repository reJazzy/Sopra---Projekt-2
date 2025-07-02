package service

import kotlin.test.*
import edu.udo.cs.sopra.ntf.messages.InitMessage
import edu.udo.cs.sopra.ntf.messages.TurnMessage
import entity.Player
import entity.PlayerColor
import entity.PlayerType
import tools.aqua.bgw.util.Coordinate
import java.lang.Thread.sleep

/**
 * Integration tests for the network functionality of the Nova Luna game using multiple simulated clients.
 *
 * Verifies correct behavior for:
 * - Hosting and joining a game session
 * - Initial game setup via InitMessage
 * - Turn progression via TurnMessage
 * - Player disconnects before and after game start
 * - State synchronization across all connected clients
 *
 * Requires an active connection to the BGW network server.
 */
class NetworkServiceTest {
    private lateinit var rootServiceHost: RootService
    private lateinit var rootServiceGuest: RootService
    private lateinit var rootServiceGuest2: RootService
    private lateinit var rootServiceGuest3: RootService

    /**
     * Initialize both connections and start the game, so that the players of both games
     * (represented by [rootServiceHost] and [rootServiceGuest]) are in their turns.
     */
    private fun initConnections() {
        rootServiceHost = RootService()
        rootServiceHost.networkService.disconnect()

        rootServiceGuest = RootService()
        rootServiceGuest2 = RootService()
        rootServiceGuest3 = RootService()

        val uniqueSessionID = System.currentTimeMillis().toString()
        rootServiceHost.networkService.hostGame(NETWORK_SECRET, "Test Host", uniqueSessionID)
        rootServiceHost.waitForState(ConnectionState.WAITING_FOR_GUEST)
        val sessionID = rootServiceHost.networkService.client?.sessionID
        assertNotNull(sessionID)

        rootServiceGuest.networkService.joinGame(NETWORK_SECRET, "Test Guest", sessionID)
        rootServiceGuest.waitForState(ConnectionState.WAITING_FOR_INIT)

        rootServiceGuest2.networkService.joinGame(NETWORK_SECRET, "Test Guest2", sessionID)
        rootServiceGuest2.waitForState(ConnectionState.WAITING_FOR_INIT)

        rootServiceGuest3.networkService.joinGame(NETWORK_SECRET, "Test Guest3", sessionID)
        rootServiceGuest3.waitForState(ConnectionState.WAITING_FOR_INIT)

    }

    private fun setGame() {
        val host = Player(
            name = "Test Host",
            height = 0,
            playerType = PlayerType.NETWORK,
            playerColor = PlayerColor.BLACK
        )

        val player1 = Player(
            name = "Test Guest",
            height = 1,
            playerType = PlayerType.NETWORK,
            playerColor = PlayerColor.WHITE
        )

        val player2 = Player(
            name = "Test Guest2",
            height = 2,
            playerType = PlayerType.NETWORK,
            playerColor = PlayerColor.BLUE
        )

        val player3 = Player(
            name = "Test Guest3",
            height = 3,
            playerType = PlayerType.RANDOM_BOT,
            playerColor = PlayerColor.ORANGE
        )

        // start game
        rootServiceHost.networkService.startNewHostedGame(
            listOf(player3, player2, player1, host),
            isFirstGame = true,
            randomOrder = false,
            speed = 1
        )
    }

    /**
     * test that the players are correctly connected after joining
     */
    @Test
    fun testHostAndJoinGame() {
        initConnections()

        assertTrue(rootServiceHost.networkService.client?.isOpen == true)
        assertTrue(rootServiceGuest.networkService.client?.isOpen == true)

        val hostClient = rootServiceHost.networkService.client!!
        val guestClient = rootServiceGuest.networkService.client!!

        assertEquals(listOf("Test Guest", "Test Guest2", "Test Guest3"), hostClient.otherPlayers)
        assertEquals(listOf("Test Host", "Test Guest2", "Test Guest3"), guestClient.otherPlayers)

        assertEquals(ConnectionState.WAITING_FOR_GUEST, rootServiceHost.networkService.connectionState)
        assertEquals(ConnectionState.WAITING_FOR_INIT, rootServiceGuest.networkService.connectionState)
        assertEquals(ConnectionState.WAITING_FOR_INIT, rootServiceGuest2.networkService.connectionState)
        assertEquals(ConnectionState.WAITING_FOR_INIT, rootServiceGuest3.networkService.connectionState)
    }

    /**
     * test that the players are correctly disconnected after leaving
     */
    @Test
    fun testGuestLeavesBeforeGameStarts() {
        initConnections()

        val hostClient = rootServiceHost.networkService.client!!
        val guest3Client = rootServiceGuest3.networkService.client!!

        // Precondition: alle 3 Gäste sind drin
        assertEquals(listOf("Test Guest", "Test Guest2", "Test Guest3"), hostClient.otherPlayers)

        // Guest3 verlässt das Spiel
        rootServiceGuest3.networkService.disconnect()
        Thread.sleep(500) // kurze Wartezeit, um Server-Update zu erlauben

        // Guest3-Client sollte nicht mehr offen sein
        assertFalse(guest3Client.isOpen)

        // Host sollte aktualisierte Liste sehen (je nachdem, wie du onPlayerLeft implementierst)
        val remainingPlayers = rootServiceHost.networkService.client?.otherPlayers
        assertNotNull(remainingPlayers)
        assertEquals(listOf("Test Guest", "Test Guest2"), remainingPlayers)
    }

    /**
     * test if creating a game and sending/receiving the [InitMessage] works
     */
    @Test
    fun testInitMessage() {
        initConnections()

        setGame()

        // wait for states (gives players enough time to update their game)
        rootServiceGuest.waitForState(ConnectionState.OPPONENT)
        rootServiceGuest2.waitForState(ConnectionState.OPPONENT)
        rootServiceGuest3.waitForState(ConnectionState.MY_TURN)

        // check if all states are correctly set after receiving InitMessage
        assertEquals(ConnectionState.OPPONENT, rootServiceHost.networkService.connectionState)
        assertEquals(ConnectionState.OPPONENT, rootServiceGuest.networkService.connectionState)
        assertEquals(ConnectionState.OPPONENT, rootServiceGuest2.networkService.connectionState)
        assertEquals(ConnectionState.MY_TURN, rootServiceGuest3.networkService.connectionState)

        // check if the drawPile is identical set in all games
        assertEquals(rootServiceHost.currentGame?.drawPile, rootServiceGuest.currentGame?.drawPile)
        assertEquals(rootServiceGuest.currentGame?.drawPile, rootServiceGuest2.currentGame?.drawPile)

        // check if the moonWheel is identical set in all games
        assertEquals(rootServiceHost.currentGame?.moonWheel?.slots, rootServiceGuest.currentGame?.moonWheel?.slots)
        assertEquals(rootServiceGuest.currentGame?.moonWheel?.slots, rootServiceGuest2.currentGame?.moonWheel?.slots)

        val hostPlayers = rootServiceHost.currentGame?.players?.map { it.name to it.playerColor }
        val guestPlayers = rootServiceGuest.currentGame?.players?.map { it.name to it.playerColor }
        val guest3Players = rootServiceGuest3.currentGame?.players?.map { it.name to it.playerColor }

        // check if all colors and names are identical in all games
        assertEquals(hostPlayers, guestPlayers)
        assertEquals(guest3Players, guestPlayers)

        // check if in all games, the currentPlayer is the same
        assertEquals(rootServiceHost.currentGame?.currentPlayer, rootServiceGuest.currentGame?.currentPlayer)
        assertEquals(rootServiceGuest2.currentGame?.currentPlayer, rootServiceGuest3.currentGame?.currentPlayer)

        // check if in all games, the tokenAmount is the same
        assertEquals(rootServiceHost.currentGame?.tokenAmount, rootServiceGuest.currentGame?.tokenAmount)
        assertEquals(rootServiceGuest2.currentGame?.tokenAmount, rootServiceGuest3.currentGame?.tokenAmount)
    }

    /**
     * test if creating a game and sending/receiving the [TurnMessage] works
     */
    @Test
    fun testTurnMessage() {
        initConnections()

        setGame()

        // wait for states (gives players enough time to update their game)
        rootServiceGuest.waitForState(ConnectionState.OPPONENT)
        rootServiceGuest2.waitForState(ConnectionState.OPPONENT)
        rootServiceGuest3.waitForState(ConnectionState.MY_TURN)

        val game3 = rootServiceGuest3.currentGame
        checkNotNull(game3) { "Game is not initialized yet!" }

        println("currentGame = ${rootServiceGuest3.currentGame}")
        println("moonWheel = ${game3.moonWheel}")
        println("slots = ${game3.moonWheel.slots}")
        println("slot[1] = ${game3.moonWheel.slots[1]}")

        val tile = game3.moonWheel.slots[1]
        checkNotNull(tile)

        // choose and place a tile
        rootServiceGuest3.playerActionService.chooseTile(1)
        rootServiceGuest3.playerActionService.placeTile(
            Coordinate(0,0),
            tile
        )

        println(">>> Turn-Reihenfolge Check VORHER:")
        game3.players.forEach {
            println("Player: ${it.name}, Distance: ${it.travelledDistance}, Height: ${it.height}")
        }
        // switch turn
        println(game3.trackRefilled)
        println(rootServiceHost.currentGame?.trackRefilled)
        println(rootServiceGuest.currentGame?.trackRefilled)
        println(rootServiceGuest2.currentGame?.trackRefilled)
        rootServiceGuest3.gameService.switchTurn()
        println(game3.trackRefilled)
        println(rootServiceHost.currentGame?.trackRefilled)
        println(rootServiceGuest.currentGame?.trackRefilled)
        println(rootServiceGuest2.currentGame?.trackRefilled)

        // wait for states (gives players enough time to update their game)
        rootServiceGuest.waitForState(ConnectionState.OPPONENT)
        rootServiceGuest2.waitForState(ConnectionState.OPPONENT)
        rootServiceGuest2.waitForState(ConnectionState.MY_TURN)
        rootServiceGuest3.waitForState(ConnectionState.OPPONENT)

        // check if all states are correctly updated after receiving TurnMessage
        assertEquals(ConnectionState.OPPONENT, rootServiceHost.networkService.connectionState)
        assertEquals(ConnectionState.OPPONENT, rootServiceGuest.networkService.connectionState)
        assertEquals(ConnectionState.MY_TURN, rootServiceGuest2.networkService.connectionState)
        assertEquals(ConnectionState.OPPONENT, rootServiceGuest3.networkService.connectionState)

        // check if the moonWheel is identical updated in all games
        assertEquals(rootServiceHost.currentGame?.moonWheel?.slots, rootServiceGuest.currentGame?.moonWheel?.slots)
        assertEquals(rootServiceGuest.currentGame?.moonWheel?.slots, rootServiceGuest2.currentGame?.moonWheel?.slots)

        // check if the currentPlayer is correctly set to the next currentPlayer in all games
        assertEquals(rootServiceHost.currentGame?.currentPlayer, rootServiceGuest.currentGame?.currentPlayer)
        assertEquals(rootServiceGuest2.currentGame?.currentPlayer, rootServiceGuest3.currentGame?.currentPlayer)
    }

    /**
     * Test disconnecting after starting the game. State expected to be [ConnectionState.DISCONNECTED]
     * afterwards and the [NetworkService.client]s must be null.
     */
    @Test
    fun testDisconnect() {
        initConnections()

        rootServiceHost.networkService.disconnect()
        rootServiceGuest.networkService.disconnect()

        rootServiceHost.waitForState(ConnectionState.DISCONNECTED)
        rootServiceGuest.waitForState(ConnectionState.DISCONNECTED)

        assertNull(rootServiceHost.networkService.client)
        assertNull(rootServiceGuest.networkService.client)
    }

    private fun RootService.waitForState(state: ConnectionState, timeout: Int = 10000) {
        var timePassed = 0
        while (timePassed < timeout) {
            if (networkService.connectionState == state)
                return
            else {
                sleep(100)
                timePassed += 100
            }
        }
        error("Did not arrive at state $state after waiting $timeout ms")
    }

    /** the network secret code */
    companion object {
        const val NETWORK_SECRET = "neumond25"
    }

}