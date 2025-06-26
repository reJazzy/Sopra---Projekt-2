package service

import edu.udo.cs.sopra.ntf.messages.InitMessage
import edu.udo.cs.sopra.ntf.messages.TurnMessage
import edu.udo.cs.sopra.ntf.subtypes.Color
import entity.Player
import entity.PlayerColor
import entity.PlayerType
import entity.Tile
import tools.aqua.bgw.util.Coordinate

/**
 * Service layer class that realizes the necessary logic for sending and receiving messages
 * in multiplayer network games.
 *
 * @param rootService The [RootService] instance to access the other service methods and entity layer
 */
class NetworkService(private val rootService: RootService) : AbstractRefreshingService() {
    var joinPlayerType = PlayerType.NETWORK
    var joinName = "default_name"

    companion object {
        /** URL of the BGW net server hosted for SoPra participants */
        const val SERVER_ADDRESS = "sopra.cs.tu-dortmund.de:80/bgw-net/connect"

        /** Name of the game as registered with the server */
        const val GAME_ID = "NovaLuna"
    }

    /** Network client. Nullable for offline games. */
    var client: NovaLunaNetworkClient? = null
        private set

    /**
     * current state of the connection in a network game.
     */
    var connectionState: ConnectionState = ConnectionState.DISCONNECTED
        private set

    /**
     * Connects to server and creates a new game session.
     *
     * @param secret Server secret.
     * @param name Player name.
     * @param sessionID identifier of the hosted session (to be used by guest on join)
     *
     * @throws IllegalStateException if already connected to another game or connection attempt fails
     */
    // TODO: Wird in der GUI aufgerufen, wenn in HostMenuScene der Host Button angeklickt wird
    fun hostGame(secret: String, name: String, sessionID: String?) {
        if (!connect(secret, name, true)) {
            error("Connection failed $secret $name")
        }
        updateConnectionState(ConnectionState.CONNECTED)

        if (sessionID.isNullOrBlank()) {
            client?.createGame(GAME_ID, "Welcome!")
        } else {
            client?.createGame(GAME_ID, sessionID, "Welcome!")
        }
        updateConnectionState(ConnectionState.WAITING_FOR_HOST_CONFIRMATION)
        // TODO: Hier fehlt ein refresh nach jedem Spieler, der gejoined ist
    }

    /**
     * Connects to server and joins a game session as guest player.
     *
     * @param secret Server secret.
     * @param name Player name.
     * @param sessionID identifier of the joined session (as defined by host on create)
     *
     * @throws IllegalStateException if already connected to another game or connection attempt fails
     */
    // TODO: Wird in der GUI aufgerufen, wenn in JoinMenuScene der join Button angeklickt wird
    fun joinGame(secret: String, name: String, playerType: PlayerType, sessionID: String) {
        if (!connect(secret, name, false)) {
            error("Connection failed $secret $name")
        }
        updateConnectionState(ConnectionState.CONNECTED)

        client?.joinGame(sessionID, "Hello!")

        joinPlayerType = playerType
        joinName = name

        updateConnectionState(ConnectionState.WAITING_FOR_JOIN_CONFIRMATION)
    }

    /**
     * Connects to server, sets the [NetworkService.client] if successful and returns `true` on success.
     *
     * @param secret Network secret. Must not be blank (i.e. empty or only whitespaces)
     * @param name Player name. Must not be blank
     *
     * @throws IllegalArgumentException if secret or name is blank
     * @throws IllegalStateException if already connected to another game
     */
    private fun connect(secret: String, name: String, isHost : Boolean): Boolean {
        require(connectionState == ConnectionState.DISCONNECTED && client == null)
        { "already connected to another game" }

        require(secret.isNotBlank()) { "server secret must be given" }
        require(name.isNotBlank()) { "player name must be given" }

        val newClient =
            NovaLunaNetworkClient(
                playerName = name,
                host = SERVER_ADDRESS,
                secret = secret,
                isHost = isHost,
                networkService = this
            )

        return if (newClient.connect()) {
            this.client = newClient
            true
        } else {
            false
        }
    }

    /**
     * Disconnects the [client] from the server, nulls it and updates the
     * [connectionState] to [ConnectionState.DISCONNECTED]. Can safely be called
     * even if no connection is currently active.
     */
    fun disconnect() {
        client?.apply {
            if (sessionID != null) leaveGame("Goodbye!")
            if (isOpen) disconnect()
        }
        client = null
        updateConnectionState(ConnectionState.DISCONNECTED)
    }

    /**
     * set up the game using [GameService.startGame] and send the game init message
     * to the guest player. [connectionState] needs to be [ConnectionState.WAITING_FOR_GUEST].
     * This method should be called from the [NovaLunaNetworkClient] when for every guests the joined notification
     * arrived. See [NovaLunaNetworkClient.onPlayerJoined].
     *
     * @param hostPlayerName player name of the host player
     * @param guestPlayerName player name of the guest player
     *
     * @throws IllegalStateException if [connectionState] != [ConnectionState.WAITING_FOR_GUEST]
     */
    fun startNewHostedGame(playerList: List<Player>, isFirstGame: Boolean, randomOrder: Boolean, speed: Int) {
        check(connectionState == ConnectionState.WAITING_FOR_GUEST)
        { "currently not prepared to start a new hosted game." }

        rootService.gameService.startGame(
            playerList.map { it.name },
            playerList.map { it.playerColor },
            playerList.map {
                when (it.playerType) {
                    PlayerType.RANDOM_BOT -> 1
                    PlayerType.HARD_BOT -> 2
                    else -> 0
                }
            },
            isFirstGame,
            randomOrder,
            speed,
            true
        )

        val game = rootService.currentGame
        checkNotNull(game) { "game should not be null right after starting it." }

        val networkPlayerList = playerList.map { player ->
            edu.udo.cs.sopra.ntf.subtypes.Player(
                player.name,
                convertColor(player.playerColor)
            )
        }

        game.moonWheel.slots.add(null)
        repeat(11) {
            game.moonWheel.slots.add(game.drawPile.removeLast())
        }

        val message = InitMessage(
            game.drawPile.map{ it.id },
            isFirstGame,
            networkPlayerList
        )
        updateConnectionState(ConnectionState.MY_TURN)
        client?.sendGameActionMessage(message)
    }

    /**
     * Initializes the entity structure with the data given by the [InitMessage] sent by the host.
     * [connectionState] needs to be [ConnectionState.WAITING_FOR_INIT].
     * This method should be called from the [NovaLunaNetworkClient] when the host sends the init message.
     * See [NovaLunaNetworkClient.onInitReceived].
     *
     * @throws IllegalStateException if not currently waiting for an init message
     */
    fun startNewJoinedGame(message: InitMessage, speed: Int) {
        check(connectionState == ConnectionState.WAITING_FOR_INIT)
        { "not waiting for game init message. " }

        rootService.gameService.startGame(
            message.players.map { it.name },
            message.players.map { reverseConvertColor(it.color) },
            message.players.map {
                if(it.name == joinName) {
                    when (joinPlayerType) {
                        PlayerType.RANDOM_BOT -> 1
                        PlayerType.HARD_BOT -> 2
                        else -> 0
                    }
                } else {
                    0
                }
            },
            message.isFirstGame,
            false,
            speed,
            true
        )

        val game = rootService.currentGame
        checkNotNull(game) { "game should not be null right after starting it." }

        copyDrawPile(game.drawPile, message.drawPile)

        game.moonWheel.slots.add(null)

        repeat(11) {
            game.moonWheel.slots.add(game.drawPile.removeLast())
        }

        updateConnectionState(ConnectionState.MY_TURN)
    }

    // TODO: Wird in der GUI aufgerufen, wenn switchTurn angeklickt wird
    // TODO: Die GUI muss sich dann entsprechend beim placen, den Ort merken, die id vom tile und ob gerefilled wurde
    fun sendTurn(tileID: Int, x: Int, y: Int, refillTrack: Boolean) {
        check(connectionState == ConnectionState.MY_TURN) { "Not your turn!" }

        val message = TurnMessage(tileID, x, y, refillTrack)
        client?.sendGameActionMessage(message)
        updateConnectionState(ConnectionState.OPPONENT)
    }

    // Die Methode sollte automatisiert durch den Client gecallt werden
    fun receiveTurn(message: TurnMessage) {
        check(connectionState == ConnectionState.OPPONENT) { "currently not expecting an opponent's turn."}

        val game = rootService.currentGame
        checkNotNull(game) { "This is weird, the game is null in a network playthrough"}

        var takenTile: Tile? = null
        // take the tile given in the TurnMessage
        game.moonWheel.slots.forEachIndexed { index, tile ->
            if(tile != null && tile.id == message.tileId) {
                takenTile = tile
                rootService.playerActionService.chooseTile(index)
            }
        }

        checkNotNull(takenTile) { "The tile that was taken, is null, don't ask me why idfk"}
        rootService.playerActionService.placeTile(Coordinate(message.x, message.y), takenTile)

        if(message.refillTrack) { rootService.playerActionService.fillSelectionTrack() }
    }


    /**
     * Updates the [connectionState] to [newState] and notifies
     * all refreshables via [Refreshable.refreshConnectionState]
     */
    private fun updateConnectionState(newState: ConnectionState) {
        this.connectionState = newState
        onAllRefreshables {
            refreshConnectionState(newState)
        }
    }

    private fun convertColor(playerColor: PlayerColor): Color {
        return when (playerColor) {
            PlayerColor.ORANGE -> Color.ORANGE
            PlayerColor.BLUE -> Color.BLUE
            PlayerColor.BLACK -> Color.BLACK
            PlayerColor.WHITE -> Color.WHITE
        }
    }

    private fun reverseConvertColor(playerColor: Color): PlayerColor {
        return when (playerColor) {
            Color.ORANGE -> PlayerColor.ORANGE
            Color.BLUE -> PlayerColor.BLUE
            Color.BLACK -> PlayerColor.BLACK
            Color.WHITE -> PlayerColor.WHITE
        }
    }

    private fun copyDrawPile(drawPile: MutableList<Tile>, hostDrawPile: List<Int>) {
        val reordered = hostDrawPile.mapNotNull { id ->
            drawPile.find { it.id == id }
        }

        drawPile.clear()
        drawPile.addAll(reordered)
    }

}