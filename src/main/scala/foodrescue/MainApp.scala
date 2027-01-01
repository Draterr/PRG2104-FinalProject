// Poon Chun Lok, 24134157
package foodrescue

import foodrescue.controller.{CharityController, DashboardController, DonorController, LoginController}
import foodrescue.model.{AppError, Charity, Donor, User}
import foodrescue.service.{AnalyticsService, ListingService, UserService}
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
import scalafx.stage.Stage

// ai-assisted: #15
// why: this is the only place that creates the CSV repositories, so changing the storage means changing this file
/** Starts the app, connects the layers, and moves between screens. */
object MainApp extends JFXApp3:
  private val AppTitle = "Surplus Food Rescue Matcher"
  private val DashboardTitle = "Dashboard"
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
    rootLayout.setCenter(loadView(name, controller))

  private def loadView(name: String, controller: Object): Parent =
    val loader = FXMLLoader(getClass.getResource(s"view/$name.fxml"))
    // why: FXML can only create a controller with no parameters, and ours need their services passed in
    loader.setControllerFactory(_ => controller)
    loader.load[Parent]()

  private def showWindow(userService: UserService, listingService: ListingService): Unit =
    stage = new JFXApp3.PrimaryStage:
      title = AppTitle
      scene = new Scene(rootLayout)
    showLogin(userService, listingService, createDashboard(listingService))
    startExpiryCheck(listingService)

  private def showLogin(userService: UserService, listingService: ListingService, dashboard: Stage): Unit =
    val logOut = () => showLogin(userService, listingService, dashboard)
    val openDashboard = () => openWindow(dashboard)
    val openHome = (user: User) =>
      user match
        case donor: Donor => showScreen("Donor", DonorController(donor, listingService, openDashboard, logOut))
        case charity: Charity =>
          showScreen("Charity", CharityController(charity, listingService, openDashboard, logOut))
    showScreen("Login", LoginController(userService, openHome))

  // ai-assisted: #20
  // why: there is one dashboard window for the whole app, so clicking the button twice can't open two
  private def createDashboard(listingService: ListingService): Stage =
    val window = new Stage:
      title = DashboardTitle
      scene = new Scene(loadView("Dashboard", DashboardController(AnalyticsService(listingService))))
    // why: a window with an owner closes with it, so closing the app closes the dashboard too
    window.initOwner(stage)
    window

  private def openWindow(window: Stage): Unit =
    window.show()
    window.toFront()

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
