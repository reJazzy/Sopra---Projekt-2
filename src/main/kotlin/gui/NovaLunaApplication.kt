package gui

import entity.Player
import service.RootService
import service.Refreshable

import tools.aqua.bgw.core.BoardGameApplication
import tools.aqua.bgw.core.WindowMode
import tools.aqua.bgw.util.Font

/**
 * Represents the main application for the SoPra board game.
 * The application initializes the [RootService] and displays the scenes.
 */
object NovaLunaApplication : BoardGameApplication("Nova Luna",
    //windowMode = WindowMode.FULLSCREEN
),
    Refreshable {

    /**
     * The root service instance. This is used to call service methods and access the entity layer.
     */
    val rootService: RootService = RootService()
    var sessionID: String = ""

    /**
     * The scenes displayed in the application.
     */
    private val selectGameModeMenuScene = SelectGameModeMenuScene(rootService)
    private val hostMenuScene1 = HostMenuScene1(rootService)
    private val hostMenuScene2 = HostMenuScene2(rootService, sessionID)
    private val joinMenuScene = JoinMenuScene(rootService)
    private val waitingMenuScene = WaitingMenuScene(rootService)
    private val localMenuScene1 = LocalMenuScene1(rootService)
    private val localMenuScene2 = LocalMenuScene2(rootService)
    private val gameScene = GameScene(rootService)
    private val finishedMenuScene = FinishedMenuScene(rootService)

    /**
     * Initializes the application by loading fonts, adding refreshables and setting the initial scene.
     */
    init {
        // Load font from resources
        loadFont("JustMeAgainDownHere-Regular.ttf", "Just Me Again Down Here",
            Font.FontWeight.NORMAL)

        // Register refreshables for the application and every scene
        rootService.addRefreshables(
            this,
            selectGameModeMenuScene,
            hostMenuScene1,
            hostMenuScene2,
            joinMenuScene,
            waitingMenuScene,
            localMenuScene1,
            localMenuScene2,
            gameScene,
            finishedMenuScene
        )

        // Set the initial scene to the title menu scene
        this.showGameScene(gameScene)
        this.showMenuScene(selectGameModeMenuScene)
    }

    /**
     * The refreshAfterGameStart method is called by the service layer after a game has started. It hides the
     * NamePlayerScene, when one player started the game.
     */
    override fun refreshAfterGameStart() {
        hideMenuScene(0)
        showGameScene(gameScene)
    }

    /**
     * The refreshAfterGameEnd method is called by the service layer after a game has ended. It shoes the
     * finishedMenuScene.
     *
     * @param [placementList] The final player placement consisting of names and scores.
     */
    override fun refreshAfterGameEnd(placementList: List<Player>) {
        showMenuScene(finishedMenuScene)
    }

}
