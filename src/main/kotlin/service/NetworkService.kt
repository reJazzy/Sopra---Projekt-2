package service

import edu.udo.cs.sopra.ntf.messages.InitMessage
import edu.udo.cs.sopra.ntf.messages.TurnMessage
import edu.udo.cs.sopra.ntf.subtypes.Color
import entity.NovaLunaGame
import entity.Player
import entity.PlayerColor
import entity.PlayerType
import entity.Tile
import tools.aqua.bgw.util.Coordinate
import java.lang.Thread.sleep

/**
 * Service layer class that realizes the necessary logic for sending and receiving messages
 * in multiplayer network games.
 *
 * @param rootService The [RootService] instance to access the other service methods and entity layer
 */
class NetworkService(private val rootService: RootService) : AbstractRefreshingService() {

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
    fun hostGame(secret: String, name: String, sessionID: String) {
        if (!connect(secret, name)) {
            error("Connection failed $secret $name")
        }
        updateConnectionState(ConnectionState.CONNECTED)

        client?.createGame(GAME_ID, sessionID, "Welcome!")

        updateConnectionState(ConnectionState.WAITING_FOR_HOST_CONFIRMATION)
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
    fun joinGame(secret: String, name: String, sessionID: String) {
        if (!connect(secret, name)) {
            error("Connection failed $secret $name")
        }
        updateConnectionState(ConnectionState.CONNECTED)

        client?.joinGame(sessionID, "Hello!")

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
    private fun connect(secret: String, name: String): Boolean {
        require(connectionState == ConnectionState.DISCONNECTED && client == null)
        { "already connected to another game" }

        require(secret.isNotBlank()) { "server secret must be given" }
        require(name.isNotBlank()) { "player name must be given" }

        val newClient =
            NovaLunaNetworkClient(
                playerName = name,
                host = SERVER_ADDRESS,
                secret = secret,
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
     * @param playerList list of all player the game will be hosted with
     * @param isFirstGame indicator if played game is the first game
     * @param randomOrder indicator if playerList should be shuffled before start
     * @param speed sets the speed of the bots, if some are in the game
     *
     * @throws IllegalStateException if [connectionState] != [ConnectionState.WAITING_FOR_GUEST]
     */
    fun startNewHostedGame(playerList: List<Player>, isFirstGame: Boolean, randomOrder: Boolean, speed: Int) {
        check(connectionState == ConnectionState.WAITING_FOR_GUEST)
        { "currently not prepared to start a new hosted game." }

        rootService.gameService.startGame(
            playerNames = playerList.map { it.name },
            playerColors = playerList.map { it.playerColor },
            playerBotType = playerList.map {
                println(client?.playerType)
                when (it.playerType) {
                    PlayerType.RANDOM_BOT -> 1
                    PlayerType.HARD_BOT -> 2
                    else -> 0
                }
            },
            firstGame = isFirstGame,
            orderIsRandom = randomOrder,
            simulationSpeed = speed,
            isNetwork = true
        )

        val game = rootService.currentGame

        checkNotNull(game) { "game should not be null right after starting it." }

        val networkPlayerList = game.players.map { player ->
            edu.udo.cs.sopra.ntf.subtypes.Player(
                player.name,
                convertColor(player.playerColor)
            )
        }

        val message = InitMessage(
            game.drawPile.map{ it.id },
            isFirstGame,
            networkPlayerList
        )

        rootService.playerActionService.fillSelectionTrack()
        game.trackRefilled = false

        updateStateAfterTurn(game)

        client?.sendGameActionMessage(message)

        if(rootService.networkService.client?.playerType == PlayerType.RANDOM_BOT ||
            rootService.networkService.client?.playerType == PlayerType.HARD_BOT) {
            rootService.botService.doBotTurn(game.players[game.currentPlayer].playerType)
        }

        println(">>> InitMessage sent to all players!")
    }

    /**
     * Initializes the entity structure with the data given by the [InitMessage] sent by the host.
     * [connectionState] needs to be [ConnectionState.WAITING_FOR_INIT].
     * This method should be called from the [NovaLunaNetworkClient] when the host sends the init message.
     * See [NovaLunaNetworkClient.onInitReceived].
     *
     * @param message [InitMessage] (please look up yourself what data it contains)
     *
     * @throws IllegalStateException if not currently waiting for an init message
     */
    fun startNewJoinedGame(message: InitMessage) {
        check(connectionState == ConnectionState.WAITING_FOR_INIT)
        { "not waiting for game init message. " }

        rootService.gameService.startGame(
            message.players.map { it.name },
            message.players.map { reverseConvertColor(it.color) },
            message.players.map {
                if(it.name == client?.playerName) {
                    println("<<< Playertype is: ${client?.playerType}")
                    when (client?.playerType) {
                        PlayerType.RANDOM_BOT -> 1
                        PlayerType.HARD_BOT -> 2
                        else -> 0
                    }
                } else {
                    0
                }
            },
            message.isFirstGame,
            orderIsRandom = false,
            500,
            true
        )

        val game = rootService.currentGame
        checkNotNull(game) { "game should not be null right after starting it." }

        copyDrawPile(game.drawPile, message.drawPile)

        rootService.playerActionService.fillSelectionTrack()
        game.trackRefilled = false

        updateStateAfterTurn(game)

        if(rootService.networkService.client?.playerType == PlayerType.RANDOM_BOT ||
            rootService.networkService.client?.playerType == PlayerType.HARD_BOT) {
            rootService.botService.doBotTurn(game.players[game.currentPlayer].playerType)
        }
    }

    /**
     * Creates the [TurnMessage] that will be sent to all players, that are not currently on their move.
     * [connectionState] needs to be [ConnectionState.MY_TURN].
     * This method should be called from [GameService.switchTurn] when the player made his full turn.
     *
     * @param tileID contains the [Tile.id] of the placed card (the card, that the currentPlayer placed on his board)
     * @param x coordinate of the placed tile
     * @param y coordinate of the placed tile
     * @param refillTrack indicator if the currentPlayer refilled the track OR the track was refilled automatically
     *
     * @throws IllegalStateException if player made this turn himself (sendTurn should only be received by OPPONENT)
     */
    fun sendTurn(tileID: Int, x: Int, y: Int, refillTrack: Boolean) {
        check(connectionState == ConnectionState.MY_TURN) { "Not your turn!" }

        val game = checkNotNull(rootService.currentGame) {
            "Game is null during network playthrough – this shouldn't happen."
        }
        println("The currentPlayer is: ${game.players[game.currentPlayer].name}")

        val message = TurnMessage(tileID, x, y, refillTrack)
        client?.sendGameActionMessage(message)

        updateStateAfterTurn(game)
    }

    /**
     * Updates the currentGame by the data given by the [TurnMessage] sent by the last currentPlayer.
     * [connectionState] needs to be [ConnectionState.OPPONENT].
     * This method should be called from [NovaLunaNetworkClient.onTurnReceived] when the currentPlayer made his turn.
     *
     * @param message [TurnMessage] (please look up yourself what data it contains)
     */
    fun receiveTurn(message: TurnMessage) {
        println(">>> receiveTurn called for ${client?.playerName}")

        check(connectionState == ConnectionState.OPPONENT) {
            "Currently not expecting an opponent's turn."
        }

        val game = checkNotNull(rootService.currentGame) {
            "Game is null during network playthrough – this shouldn't happen."
        }

        val index = game.moonWheel.slots.indexOfFirst { it?.id == message.tileId }
        require(index != -1) {
            "Tile with ID ${message.tileId} not found on moon wheel."
        }

        val tile = game.moonWheel.slots[index]!!
        rootService.playerActionService.chooseTile(index)
        if(!(message.x == 0 && message.y == 0)) {
            rootService.playerActionService.placeTile(Coordinate(message.x, message.y), tile)
        }

        if (message.refillTrack) {
            rootService.playerActionService.fillSelectionTrack()
        }

        println(">>> old currentPlayer = ${game.players[game.currentPlayer].name}")

        rootService.gameService.switchTurn()

        println(">>> new currentPlayer = ${game.players[game.currentPlayer].name}")

        updateStateAfterTurn(game)
    }


    /**
     * Updates the [connectionState] to [newState] and notifies
     * all refreshable via [Refreshable.refreshConnectionState]
     */
    fun updateConnectionState(newState: ConnectionState) {
        this.connectionState = newState
        onAllRefreshables {
            refreshConnectionState(newState)
        }
    }

    /**
     * Function that will be called, if a player joins or leave while the host is in
     * [ConnectionState.WAITING_FOR_GUEST]. It calls the updateHostMenuScene which should update the HostMenuScene
     * and display all players, that are connected to the given session (before actually starting the game).
     */
    fun updateHostMenuScene() {
        println("UpdateHost wurde gecallt")
        onAllRefreshables {
            refreshHostMenuScene()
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

    private fun updateStateAfterTurn(game: NovaLunaGame) {
        println(">>> currentPlayer name is ${game.players[game.currentPlayer].name}")
        println(">>> checking state for player ${client?.playerName}")

        if(game.players[game.currentPlayer].name == client?.playerName) {
            println(">>> I am the current player. Setting MY_TURN")

            updateConnectionState(ConnectionState.MY_TURN)
        } else {
            println(">>> I am not the current player. Setting OPPONENT")

            updateConnectionState(ConnectionState.OPPONENT)
        }
    }

    private fun waitForState(state: ConnectionState, timeout: Int = 10000) {
        var timePassed = 0
        while (timePassed < timeout) {
            if (connectionState == state)
                return
            else {
                sleep(100)
                timePassed += 100
            }
        }
        error("Did not arrive at state $state after waiting $timeout ms")
    }


    /** contains the Server Address and the game id */
    companion object {
        /** URL of the BGW net server hosted for SoPra participants */
        const val SERVER_ADDRESS = "sopra.cs.tu-dortmund.de:80/bgw-net/connect"

        /** Name of the game as registered with the server */
        const val GAME_ID = "NovaLuna"
    }

}