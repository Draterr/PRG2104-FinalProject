// Poon Chun Lok, 24134157
package foodrescue

import foodrescue.controller.{CharityController, DonorController, LoginController}
import foodrescue.model.{AppError, Charity, Donor, User}
import foodrescue.service.{ListingService, UserService}
import foodrescue.service.csv.{CsvListingRepository, CsvUserRepository}
import javafx.fxml.FXMLLoader
import javafx.scene.Parent
import javafx.scene.layout.BorderPane
import javafx.util.Duration
import scalafx.Includes.*
import scalafx.animation.{KeyFrame, Timeline}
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
  private val ListingsFile = "data/listings.csv"
  private val TimeBetweenExpiryChecks = Duration.minutes(1)

  /** The main window. Each screen is shown in its centre. */
  private lazy val rootLayout: BorderPane = loadRootLayout()

  override def start(): Unit =
    // why: a listing's row only has user ids, so the users must be loaded first
    val services =
      for
        userService <- UserService.open(CsvUserRepository(UsersFile))
        listingService <- ListingService.open(CsvListingRepository(ListingsFile, userService.findById))
        _ <- listingService.expireOverdue()
      yield (userService, listingService)
    services match
      case Right((userService, listingService)) => showWindow(userService, listingService)
      case Left(error) => showStartupError(error)

  /** Shows a screen from the view folder, using the given controller to run it. */
  def showScreen(name: String, controller: Object): Unit =
    val loader = FXMLLoader(getClass.getResource(s"view/$name.fxml"))
    // why: FXML can only create a controller with no parameters, and ours need their services passed in
    loader.setControllerFactory(_ => controller)
    rootLayout.setCenter(loader.load[Parent]())

  private def showWindow(userService: UserService, listingService: ListingService): Unit =
    stage = new JFXApp3.PrimaryStage:
      title = AppTitle
      scene = new Scene(rootLayout)
    showLogin(userService, listingService)
    startExpiryCheck(listingService)

  private def showLogin(userService: UserService, listingService: ListingService): Unit =
    val logOut = () => showLogin(userService, listingService)
    showScreen("Login", LoginController(userService, user => showHome(user, listingService, logOut)))

  private def showHome(user: User, listingService: ListingService, logOut: () => Unit): Unit = user match
    case donor: Donor => showScreen("Donor", DonorController(donor, listingService, logOut))
    case charity: Charity => showScreen("Charity", CharityController(charity, listingService, logOut))

  // why: if saving fails, nothing changes and the next check tries again, so the error doesn't need showing
  private def startExpiryCheck(listingService: ListingService): Unit =
    val check = KeyFrame(TimeBetweenExpiryChecks, onFinished = _ => listingService.expireOverdue())
    new Timeline(Timeline.Indefinite, Seq(check)).play()

  private def loadRootLayout(): BorderPane =
    FXMLLoader.load[BorderPane](getClass.getResource("view/RootLayout.fxml"))

  // why: running without the saved users could overwrite them, so the app closes after showing the message
  private def showStartupError(error: AppError): Unit =
    new Alert(AlertType.Error, error.message).showAndWait()
    Platform.exit()
