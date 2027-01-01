// Poon Chun Lok, 24134157
package foodrescue.controller

import javafx.scene.control.Label
import scalafx.Includes.*

// ai-assisted: #15
// why: every screen shows results the same way, so the style names are written once here
/** Shows the result of an action in a label. The colours are in style.css. */
object Feedback:
  private val SuccessStyle = "success"
  private val ErrorStyle = "error"

  /** Shows a message in the success colour. */
  def showSuccess(label: Label, message: String): Unit = show(label, message, SuccessStyle)

  /** Shows a message in the error colour. */
  def showError(label: Label, message: String): Unit = show(label, message, ErrorStyle)

  private def show(label: Label, message: String, style: String): Unit =
    label.styleClass --= List(SuccessStyle, ErrorStyle)
    label.styleClass += style
    label.text.value = message
