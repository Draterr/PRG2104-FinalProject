// Poon Chun Lok, 24134157
package foodrescue.model

import foodrescue.model.AppError.FieldError

// ai-assisted: #7
// why: the constructor is private so Food.create is the only way in, and invalid food can never exist
/** The food being given away. */
final case class Food private (name: String, quantity: Int, category: Category)

/** Checks the details before making a [[Food]]. */
object Food:
  private val MinQuantity = 1
  private val NameField = "Food name"
  private val QuantityField = "Quantity"

  /** Makes a food, or says which field is wrong. Spaces around the name are removed. */
  def create(name: String, quantity: Int, category: Category): Either[AppError, Food] =
    val trimmedName = name.trim
    if trimmedName.isEmpty then Left(FieldError(NameField, "can't be empty"))
    else if quantity < MinQuantity then Left(FieldError(QuantityField, s"must be at least $MinQuantity"))
    else Right(Food(trimmedName, quantity, category))
