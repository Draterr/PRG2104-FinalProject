// Poon Chun Lok, 24134157
package foodrescue.controller

import foodrescue.model.AppError.FieldError
import java.time.{LocalDate, LocalDateTime}

// ai-assisted: #17
// why: this is where typed text first enters the app, so every kind of bad input is tried here
/** Checks reading numbers and times that users type. */
class FormTextSuite extends munit.FunSuite:

  private val day = LocalDate.of(2027, 1, 5)

  test("reads a whole number, ignoring spaces"):
    assertEquals(FormText.readNumber("Quantity", " 50 "), Right(50))

  test("refuses words, decimals and blanks as a number"):
    val refused = Left(FieldError("Quantity", "must be a whole number"))
    List("fifty", "2.5", "").foreach(text => assertEquals(FormText.readNumber("Quantity", text), refused))

  test("joins a date and a time"):
    assertEquals(FormText.readDateTime("Time", Some(day), "18:00"), Right(LocalDateTime.of(2027, 1, 5, 18, 0)))

  test("accepts an hour with one digit or two"):
    val expected = Right(LocalDateTime.of(2027, 1, 5, 1, 0))
    List("1:00", "01:00").foreach(text => assertEquals(FormText.readDateTime("Time", Some(day), text), expected))

  test("refuses a missing date"):
    assertEquals(FormText.readDateTime("Time", None, "18:00"), Left(FieldError("Time", "needs a date")))

  test("refuses a time that doesn't exist or isn't a time"):
    val refused = Left(FieldError("Time", "must look like 18:00"))
    List("25:00", "24:00", "1:5", "6pm", "").foreach(text => assertEquals(FormText.readDateTime("Time", Some(day), text), refused))
