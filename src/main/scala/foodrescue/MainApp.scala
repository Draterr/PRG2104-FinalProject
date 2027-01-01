// Poon Chun Lok, 24134157
package foodrescue

import foodrescue.controller.LoginController
import foodrescue.model.AppError
import foodrescue.service.UserService
import foodrescue.service.csv.CsvUserRepository
import javafx.fxml.FXMLLoader
import javafx.scene.Parent
import javafx.scene.layout.BorderPane
import scalafx.Includes.*
import scalafx.application.{JFXApp3, Platform}
import scalafx.scene.Scene
import scalafx.scene.control.Alert
import scalafx.scene.control.Alert.AlertType

// ai-assisted: #15
// why: this is the only place that creates the CSV repositories, so changing the storage means changing this file
/** Starts the app, connects the layers, and moves between screens. */
object MainApp extends JFXApp3:
  private val AppTitle = "Surplus Food Rescue Matcher"
  private val UsersFile = "data/users.csv"

  /** The main window. Each screen is shown in its centre. */
  private lazy val rootLayout: BorderPane = loadRootLayout()

  override def start(): Unit =
    UserService.open(CsvUserRepository(UsersFile)) match
      case Right(userService) => showWindow(userService)
      case Left(error) => showStartupError(error)

  /** Shows a screen from the view folder, using the given controller to run it. */
  def showScreen(name: String, controller: Object): Unit =
    val loader = FXMLLoader(getClass.getResource(s"view/$name.fxml"))
    // why: FXML can only create a controller with no parameters, and ours need their services passed in
    loader.setControllerFactory(_ => controller)
    rootLayout.setCenter(loader.load[Parent]())

  private def showWindow(userService: UserService): Unit =
    stage = new JFXApp3.PrimaryStage:
      title = AppTitle
      scene = new Scene(rootLayout)
    showScreen("Login", LoginController(userService))

  private def loadRootLayout(): BorderPane =
    FXMLLoader.load[BorderPane](getClass.getResource("view/RootLayout.fxml"))

  // why: running without the saved users could overwrite them, so the app closes after showing the message
  private def showStartupError(error: AppError): Unit =
    new Alert(AlertType.Error, error.message).showAndWait()
    Platform.exit()
