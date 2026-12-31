// Poon Chun Lok, 24134157
package foodrescue.model

// ai-assisted: #6
// why: one sealed type for every failure, so a match that misses a case gets a compiler warning
/** Something that went wrong, with a message that is safe to show to the user. */
sealed trait AppError:
  /** Friendly text for the screen, never a stack trace. */
  def message: String

/** The four kinds of failure in the app. */
object AppError:

  /** The data file at `path` could not be used. */
  final case class FileError(path: String) extends AppError:
    override def message: String =
      s"Could not use the data file $path. Please check the file permission or path."

  /** No listing has this `id`. */
  final case class ListingNotFound(id: Int) extends AppError:
    override def message: String = s"Listing $id doesn't exist. Please try again."

  /** One form field was filled in wrongly. */
  final case class FieldError(field: String, reason: String) extends AppError:
    override def message: String = s"$field: $reason"

  /** The listing's current status does not allow this action. */
  final case class InvalidOperation(action: ListingAction, statusName: String) extends AppError:
    override def message: String = s"You can't ${action.label} a listing that is $statusName."
