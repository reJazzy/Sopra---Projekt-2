package gui

import entity.*
import service.RootService
import service.Refreshable

import tools.aqua.bgw.core.BoardGameApplication
import tools.aqua.bgw.core.WindowMode
import tools.aqua.bgw.util.Font

/**
 * Represents the main application for the SoPra board game.
 * The application initializes the [RootService] and displays the scenes.
 */
object NovaLunaApplication : BoardGameApplication("Nova Luna", windowMode = WindowMode.FULLSCREEN), Refreshable {

    /**
     * The root service instance. This is used to call service methods and access the entity layer.
     */
    val rootService: RootService = RootService()

    /**
     * The scenes displayed in the application.
     */
    private val mainMenuScene = NovaLunaMainMenuScene(rootService)
    private val setGameScene = NovaLunaSetGameScene(rootService)
    private val gameScene = NovaLunaGameScene(rootService)
    private val finishedMenuScene = NovaLunaFinishedMenuScene(rootService)

    /**
     * Initializes the application by loading fonts, adding refreshables and setting the initial scene.
     */
    init {
        // Load the "Staatliches" and "JetBrains Mono" fonts from the resources (-> MauMau example)
        loadFont("Staatliches-Regular.ttf", "Staatliches", Font.FontWeight.NORMAL)
        loadFont("JetBrainsMono-ExtraBold.ttf", "JetBrains Mono ExtraBold", Font.FontWeight.EXTRA_BOLD)

        // Register refreshables for the application and every scene
        rootService.addRefreshables(
            this,
            mainMenuScene,
            setGameScene,
            gameScene,
            finishedMenuScene,
        )

        // Set the initial scene to the title menu scene
        this.showGameScene(gameScene)
        this.showMenuScene(mainMenuScene)
    }

    /**
     * The refreshAfterGameStart method is called by the service layer after a game has started. It hides the
     * NamePlayerScene, when one player started the game.
     */
    override fun refreshAfterGameStart() {
        hideMenuScene(0)
        showGameScene(gui.NovaLunaApplication.gameScene)
    }

    /**
     * The refreshAfterGameEnd method is called by the service layer after a game has ended. It shoes the
     * finishedMenuScene.
     *
     * @param [placementList] The final player placement consisting of names and scores.
     */
    override fun refreshAfterGameEnd(placementList: List<Player>) {
        showMenuScene(gui.NovaLunaApplication.finishedMenuScene)
    }
}