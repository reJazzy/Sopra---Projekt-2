package service

import edu.udo.cs.sopra.ntf.messages.InitMessage
import edu.udo.cs.sopra.ntf.messages.TurnMessage
import entity.PlayerType
import tools.aqua.bgw.net.client.BoardGameClient
import tools.aqua.bgw.net.client.NetworkLogging
import tools.aqua.bgw.net.common.annotations.GameActionReceiver
import tools.aqua.bgw.net.common.notification.PlayerJoinedNotification
import tools.aqua.bgw.net.common.notification.PlayerLeftNotification
import tools.aqua.bgw.net.common.response.*
import kotlin.system.exitProcess

/**
 * [BoardGameClient] implementation for network communication.
 *
 * @param playerName the name of the player using this client.
 * @param host the host to connect to.
 * @param secret the secret to use for the connection.
 * @property networkService the [NetworkService] to potentially forward received messages to.
 */
class NovaLunaNetworkClient(
    playerName: String,
    host: String,
    secret: String,
    var networkService: NetworkService,
): BoardGameClient(playerName, host, secret, networkLoggingBehavior = NetworkLogging.VERBOSE) {

    /** the identifier of this game session; can be null if no session started yet. */
    var sessionID: String? = null

    /** the name of the opponent player; can be null if no message from the opponent received yet */
    var otherPlayers: List<String>? = null

    var playerType : PlayerType? = null

    /**
     * Handle a [CreateGameResponse] sent by the server. Will await the guest player when its
     * status is [CreateGameResponseStatus.SUCCESS]. As recovery from network problems is not
     * implemented in NetWar, the method disconnects from the server and throws an
     * [IllegalStateException] otherwise.
     *
     * @throws IllegalStateException if status != success or currently not waiting for a game creation response.
     */
    override fun onCreateGameResponse(response: CreateGameResponse) {
        check(networkService.connectionState == ConnectionState.WAITING_FOR_HOST_CONFIRMATION)
        { "unexpected CreateGameResponse" }

        when (response.status) {
            CreateGameResponseStatus.SUCCESS -> {
                networkService.updateConnectionState(ConnectionState.WAITING_FOR_GUEST)
                sessionID = response.sessionID
            }
            else -> disconnectAndError(response.status)
        }
    }

    /**
     * Handle a [JoinGameResponse] sent by the server. Will await the init message when its
     * status is [JoinGameResponseStatus.SUCCESS]. As recovery from network problems is not
     * implemented in NetWar, the method disconnects from the server and throws an
     * [IllegalStateException] otherwise.
     *
     * @throws IllegalStateException if status != success or currently not waiting for a join game response.
     */
    override fun onJoinGameResponse(response: JoinGameResponse) {
        check(networkService.connectionState == ConnectionState.WAITING_FOR_JOIN_CONFIRMATION)
        { "unexpected JoinGameResponse" }

        when (response.status) {
            JoinGameResponseStatus.SUCCESS -> {
                otherPlayers = response.opponents
                sessionID = response.sessionID
                networkService.updateConnectionState(ConnectionState.WAITING_FOR_INIT)
            }
            else -> disconnectAndError(response.status)
        }
    }

    /**
     * Handle a [PlayerLeftNotification] sent by the server.
     *
     * @throws IllegalStateException if not currently expecting any guests to join.
     */
    override fun onPlayerJoined(notification: PlayerJoinedNotification) {
        check(networkService.connectionState == ConnectionState.WAITING_FOR_GUEST ||
                networkService.connectionState == ConnectionState.WAITING_FOR_INIT)

        otherPlayers = (otherPlayers ?: emptyList()) + notification.sender
        networkService.refreshHostMenuScene()
    }

    /**
     * Handle a [PlayerLeftNotification] sent by the server.
     *
     * @throws IllegalStateException if not currently expecting any guests to leave.
     */
    override fun onPlayerLeft(notification: PlayerLeftNotification) {
        check(networkService.connectionState == ConnectionState.WAITING_FOR_GUEST ||
                networkService.connectionState == ConnectionState.WAITING_FOR_INIT)
        { "not awaiting any guests" }

        if(playerName == notification.sender) {
            exitProcess(1)
        } else {
            otherPlayers = otherPlayers?.filter { it != notification.sender }
        }

        networkService.refreshHostMenuScene()
    }

    /**
     * Handle a [GameActionResponse] sent by the server. Does nothing when its
     * status is [GameActionResponseStatus.SUCCESS]. As recovery from network problems is not
     * implemented in NetWar, the method disconnects from the server and throws an
     * [IllegalStateException] otherwise.
     */
    override fun onGameActionResponse(response: GameActionResponse) {
        println(">>> onGameActionResponse has been called!!!")
        check(networkService.connectionState == ConnectionState.MY_TURN ||
                networkService.connectionState == ConnectionState.OPPONENT)
        { "not currently playing in a network game."}

        when (response.status) {
            GameActionResponseStatus.SUCCESS -> {} // do nothing in this case
            else -> disconnectAndError(response.status)
        }
    }

    /**
     * handle a [edu.udo.cs.sopra.ntf.messages.InitMessage] sent by the server
     */
    @GameActionReceiver
    fun onInitReceived(message: InitMessage, sender: String) {
        println("<<< InitMessage received!")
        networkService.startNewJoinedGame(message)
    }

    /**
     * handle a [edu.udo.cs.sopra.ntf.messages.TurnMessage] sent by the server
     */
    @GameActionReceiver
    fun onTurnReceived(message: TurnMessage, sender: String) {
        println("<<< TurnMessage received!")
        networkService.receiveTurn(message = message)
    }

    private fun disconnectAndError(message: Any) {
        networkService.disconnect()
        error(message)
    }
}