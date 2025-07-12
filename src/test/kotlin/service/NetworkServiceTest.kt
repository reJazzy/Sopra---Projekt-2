package service

import kotlin.test.*
import edu.udo.cs.sopra.ntf.messages.InitMessage
import edu.udo.cs.sopra.ntf.messages.TurnMessage
import entity.Player
import entity.PlayerColor
import entity.PlayerType
import org.junit.jupiter.api.assertThrows
import tools.aqua.bgw.net.common.notification.PlayerLeftNotification
import tools.aqua.bgw.net.common.response.CreateGameResponse
import tools.aqua.bgw.net.common.response.CreateGameResponseStatus
import tools.aqua.bgw.net.common.response.Errors
import tools.aqua.bgw.net.common.response.GameActionResponse
import tools.aqua.bgw.net.common.response.GameActionResponseStatus
import tools.aqua.bgw.net.common.response.JoinGameResponse
import tools.aqua.bgw.net.common.response.JoinGameResponseStatus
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
    private lateinit var rootServiceHost2: RootService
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
            playerType = PlayerType.HARD_BOT,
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
            playerType = PlayerType.HARD_BOT,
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
            randomOrder = false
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
        sleep(500) // kurze Wartezeit, um Server-Update zu erlauben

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
        rootServiceGuest3.gameService.switchTurn()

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
     * afterward and the [NetworkService.client]s must be null.
     */
    @Test
    fun testDisconnect() {

        assertThrows <UninitializedPropertyAccessException> { rootServiceHost.networkService.disconnect() }

        initConnections()

        rootServiceHost.networkService.disconnect()
        rootServiceGuest.networkService.disconnect()

        rootServiceHost.waitForState(ConnectionState.DISCONNECTED)
        rootServiceGuest.waitForState(ConnectionState.DISCONNECTED)

        assertNull(rootServiceHost.networkService.client)
        assertNull(rootServiceGuest.networkService.client)
    }

    ///////////////////// FALSE CASE TESTING ///////////////////////////////

    /**
     * Test if host and game does not work if the secret or the name is false
     */
    @Test
    fun testFalseHostAndJoinGame() {
        rootServiceHost = RootService()
        rootServiceHost.networkService.disconnect()

        rootServiceGuest = RootService()
        rootServiceGuest.networkService.disconnect()

        val uniqueSessionID = System.currentTimeMillis().toString()
        // wrong secret
        assertThrows<IllegalStateException> {
            rootServiceHost.networkService.hostGame(
                "neumond24",
                "Test Host",
                uniqueSessionID
            )
        }

        rootServiceHost.networkService.hostGame(NETWORK_SECRET, "Test Host", uniqueSessionID)
        rootServiceHost.waitForState(ConnectionState.WAITING_FOR_GUEST)
        val sessionID = rootServiceHost.networkService.client?.sessionID
        assertNotNull(sessionID)

        // wrong secret
        assertThrows<java.lang.IllegalStateException> {
            rootServiceGuest.networkService.joinGame(
                "neumond34",
                "Test Guest",
                uniqueSessionID
            )
        }
    }

    /**
     * Test if connect fails, if a player is already connected
     */
    @Test
    fun testFailConnect() {
        initConnections()

        rootServiceHost2 = RootService()
        rootServiceHost2.networkService.disconnect()

        val uniqueSessionID2 = System.currentTimeMillis().toString()
        rootServiceHost2.networkService.hostGame(NETWORK_SECRET, "Test Host", uniqueSessionID2)
        rootServiceHost2.waitForState(ConnectionState.WAITING_FOR_GUEST)
        val sessionID2 = rootServiceHost.networkService.client?.sessionID
        assertNotNull(sessionID2)

        // Already connected to host while trying to connect to host2
        assertThrows<IllegalArgumentException> {
            rootServiceGuest.networkService.joinGame(NETWORK_SECRET, "Test Guest", uniqueSessionID2)
        }
    }

    /**
     * Test if hostGame throws exception when the host is in the wrong state
     */
    @Test
    fun testFailStartNewHostedGame() {
        initConnections()

        setGame()

        val host = Player(
            name = "Test Host",
            height = 0,
            playerType = PlayerType.HARD_BOT,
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
            playerType = PlayerType.HARD_BOT,
            playerColor = PlayerColor.BLUE
        )

        val player3 = Player(
            name = "Test Guest3",
            height = 3,
            playerType = PlayerType.RANDOM_BOT,
            playerColor = PlayerColor.ORANGE
        )

        assertThrows <java.lang.IllegalStateException> {
            rootServiceHost.networkService.startNewHostedGame(
                listOf(player3, player2, player1, host),
                isFirstGame = true,
                randomOrder = false
            )
        }
    }

    /**
     * Test if receivedTurn throws the correct exceptions
     */
    @Test
    fun testFailReceivedTurn() {
        initConnections()
        setGame()

        val testTurnMessage = TurnMessage(
            tileId = 69,
            x = 0,
            y = 0,
            refillTrack = false
        )

        // Player in State MY_TURN should not receive messages
        assertThrows <IllegalStateException> {
            rootServiceGuest3.networkService.receiveTurn(testTurnMessage)
        }

        rootServiceGuest3.currentGame = null
        // Player with game = null should not receive messages
        assertThrows <IllegalStateException> {
            rootServiceGuest3.networkService.receiveTurn(testTurnMessage)
        }

        // wait for states (gives players enough time to update their game)
        rootServiceGuest.waitForState(ConnectionState.OPPONENT)
        // A TurnMessage with a wrong Tile ID should throw an exception
        assertThrows <IllegalArgumentException> {
            rootServiceGuest.networkService.receiveTurn(testTurnMessage)
        }

    }

    /**
     * Test if onCreateGameResponse throws correct exceptions
     */
    @Test
    fun onCreateGameResponseFail() {
        initConnections()

        setGame()

        val dummyResponse = CreateGameResponse(
            status = CreateGameResponseStatus.SESSION_WITH_ID_ALREADY_EXISTS,
            sessionID = "dummy-session-id"
        )

        assertThrows <IllegalStateException> {
            rootServiceHost.networkService.client?.onCreateGameResponse(dummyResponse)
        }

        rootServiceHost.networkService.disconnect()

        rootServiceHost.networkService.hostGame(NETWORK_SECRET, "Test Host", "uniqueSessionID2")

        assertThrows <IllegalStateException> {
            rootServiceHost.networkService.client?.onCreateGameResponse(dummyResponse)
        }
    }

    /**
     * Test if onJoinGameResponse throws correct exceptions
     */
    @Test
    fun onJoinGameResponseFail() {
        initConnections()

        setGame()

        val dummyJoinGameResponse = JoinGameResponse(
            status = JoinGameResponseStatus.INVALID_SESSION_ID,
            sessionID = "dummy-session-id",
            opponents = listOf("Player1", "Player2"),
            message = "Welcome to the game!"
        )

        assertThrows <IllegalStateException> {
            rootServiceHost.networkService.client?.onJoinGameResponse(dummyJoinGameResponse)
        }

        rootServiceHost.networkService.disconnect()
        rootServiceGuest.networkService.disconnect()

        rootServiceHost.networkService.hostGame(NETWORK_SECRET, "Test Host", "uniqueSessionID2")
        rootServiceGuest.networkService.joinGame(NETWORK_SECRET, "Test Guest", "uniqueSessionID2")

        assertThrows <IllegalStateException> {
            rootServiceGuest.networkService.client?.onJoinGameResponse(dummyJoinGameResponse)
        }
    }

    /**
     * Test if onPlayerLeftResponse works
     */
    @Test
    fun onPlayerLeftFail() {
        rootServiceHost = RootService()
        rootServiceHost.networkService.disconnect()

        rootServiceHost.networkService.hostGame(NETWORK_SECRET, "Test Host", "uniqueSessionID2")

        val dummyPlayerLeftNotification = PlayerLeftNotification(
            message = "Player has left the game.",
            sender = "Test Host"
        )

        assertThrows <IllegalStateException> {
            rootServiceHost.networkService.client?.onPlayerLeft(dummyPlayerLeftNotification)
        }
    }


    /**
     * Test if onActionGameResponse throws correct exception if failed
     */
    @Test
    fun onActionGameResponseFail() {
        initConnections()

        val dummyGameActionResponse = GameActionResponse(
            status = GameActionResponseStatus.NO_ASSOCIATED_GAME,
            errorMessages = Errors(emptyMap()) // keine Fehler
        )

        assertThrows <IllegalStateException> {
            rootServiceHost.networkService.client?.onGameActionResponse(dummyGameActionResponse)
        }

        setGame()

        assertThrows <IllegalStateException> {
            rootServiceHost.networkService.client?.onGameActionResponse(dummyGameActionResponse)
        }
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