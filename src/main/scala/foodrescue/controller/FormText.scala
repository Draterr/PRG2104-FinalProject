// Poon Chun Lok, 24134157
package foodrescue.controller

import foodrescue.model.AppError
import foodrescue.model.AppError.FieldError
import java.time.{LocalDate, LocalDateTime, LocalTime}
import java.time.format.{DateTimeFormatter, ResolverStyle}
import scala.util.Try

// ai-assisted: #17
// why: users can type anything, so text that isn't a number or time becomes a friendly error and never a crash
/** Turns typed text into values, and times into text. */
object FormText:
  // why: one H accepts both 1:00 and 01:00, and STRICT refuses 24:00, which would become 00:00 on the same day
  private val TimeFormat = DateTimeFormatter.ofPattern("H:mm").withResolverStyle(ResolverStyle.STRICT)
  private val DisplayFormat = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm")

  /** Reads a whole number, or says which field is wrong. */
  def readNumber(field: String, text: String): Either[AppError, Int] =
    text.trim.toIntOption.toRight(FieldError(field, "must be a whole number"))

  /** Joins a date and a typed time such as 18:00, or says what is wrong. The date is `None` if none was chosen. */
  def readDateTime(field: String, date: Option[LocalDate], time: String): Either[AppError, LocalDateTime] =
    for
      day <- date.toRight(FieldError(field, "needs a date"))
      hour <- Try(LocalTime.parse(time.trim, TimeFormat)).toOption.toRight(FieldError(field, "must look like 18:00"))
    yield LocalDateTime.of(day, hour)

  /** Shows a time the way people read it, such as 5 Jan 2027, 18:00. */
  def showDateTime(time: LocalDateTime): String = time.format(DisplayFormat)
