import gui.NovaLunaApplication

/**
 * Main entry point that starts the [NovaLunaApplication]
 *
 * Once the application is closed, it prints a message indicating the end of the application.
 */
fun main() {
    NovaLunaApplication().show()
    println("Application ended. Goodbye")
}