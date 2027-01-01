// Poon Chun Lok, 24134157
package foodrescue.controller

import foodrescue.model.User
import foodrescue.service.UserService
import javafx.fxml.FXML
import javafx.scene.control.{Label, RadioButton, TextField}
import scala.compiletime.uninitialized
import scalafx.Includes.*

// ai-assisted: #15
// why: the controller only reads the form and shows the result, so every rule stays in UserService
/** Runs Login.fxml, where users log in or register. */
class LoginController(userService: UserService, openHome: User => Unit):
  import LoginController.*

  @FXML private var loginNameField: TextField = uninitialized
  @FXML private var charityRadio: RadioButton = uninitialized
  @FXML private var newNameField: TextField = uninitialized
  @FXML private var regNoField: TextField = uninitialized
  @FXML private var addressField: TextField = uninitialized
  @FXML private var statusLabel: Label = uninitialized

  /** Runs when Log in is clicked. */
  @FXML def login(): Unit =
    userService.login(loginNameField.text.value) match
      case Some(user) =>
        Feedback.showSuccess(statusLabel, s"Welcome, ${user.name}!")
        openHome(user)
      case None => Feedback.showError(statusLabel, UnknownUser)

  /** Runs when Register is clicked. */
  @FXML def register(): Unit =
    val name = newNameField.text.value
    val result =
      if charityRadio.selected.value then userService.registerCharity(name, regNoField.text.value)
      else userService.registerDonor(name, addressField.text.value)
    result match
      case Right(user) => Feedback.showSuccess(statusLabel, s"${user.name} is registered. You can log in now.")
      case Left(error) => Feedback.showError(statusLabel, error.message)

/** The messages this screen shows. */
object LoginController:
  private val UnknownUser = "Nobody has that name. Check the spelling, or register below."
