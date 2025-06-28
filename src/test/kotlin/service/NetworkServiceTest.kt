package service

import kotlin.test.*
import edu.udo.cs.sopra.ntf.messages.InitMessage
import edu.udo.cs.sopra.ntf.messages.TurnMessage
import entity.Player
import entity.PlayerColor
import entity.PlayerType

class NetworkServiceTest {

    private lateinit var rootServiceHost: RootService
    private lateinit var rootServiceGuest: RootService
    private lateinit var rootServiceGuest2: RootService
    private lateinit var rootServiceGuest3: RootService

    companion object {
        const val NETWORK_SECRET = "neumond25"
    }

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

        val host = Player(
            name = "Leon",
            height = 0,
            playerType = PlayerType.NETWORK,
            playerColor = PlayerColor.WHITE
        )

        val player1 = Player(
            name = "Marcel",
            height = 1,
            playerType = PlayerType.NETWORK,
            playerColor = PlayerColor.WHITE
        )

        val player2 = Player(
            name = "Lisa",
            height = 2,
            playerType = PlayerType.NETWORK,
            playerColor = PlayerColor.BLUE
        )

        val player3 = Player(
            name = "Elias",
            height = 3,
            playerType = PlayerType.RANDOM_BOT,
            playerColor = PlayerColor.ORANGE
        )


        rootServiceHost.networkService.startNewHostedGame(
            listOf(player3, player2, player1, host),
            isFirstGame = true,
            randomOrder = false,
            speed = 1
        )

        assertEquals(ConnectionState.OPPONENT, rootServiceHost.networkService.connectionState)
        assertEquals(ConnectionState.OPPONENT, rootServiceGuest.networkService.connectionState)
        assertEquals(ConnectionState.OPPONENT, rootServiceGuest2.networkService.connectionState)
        assertEquals(ConnectionState.MY_TURN, rootServiceGuest3.networkService.connectionState)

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

    /**
     * busy waiting for the game represented by this [RootService] to reach the desired network [state].
     * Polls the desired state every 100 ms until the [timeout] is reached.
     *
     * This is a simplification hack for testing purposes, so that tests can be linearized on
     * a single thread.
     *
     * @param state the desired network state to reach
     * @param timeout maximum milliseconds to wait (default: 100000)
     *
     * @throws IllegalStateException if desired state is not reached within the [timeout]
     */
    private fun RootService.waitForState(state: ConnectionState, timeout: Int = 10000) {
        var timePassed = 0
        while (timePassed < timeout) {
            if (networkService.connectionState == state)
                return
            else {
                Thread.sleep(100)
                timePassed += 100
            }
        }
        error("Did not arrive at state $state after waiting $timeout ms")
    }

}