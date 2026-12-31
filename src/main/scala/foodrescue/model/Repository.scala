// Poon Chun Lok, 24134157
package foodrescue.model

// ai-assisted: #9
// why: services depend on this trait and not on CSV, so tests can use memory and the storage can be swapped
/** Somewhere items of type `T` are kept between runs of the app. */
trait Repository[T]:
  /** Every saved item, or an error if they can't be read. */
  def loadAll(): Either[AppError, List[T]]

  /** Replaces everything saved with these items, or gives an error if they can't be written. */
  def saveAll(items: List[T]): Either[AppError, Unit]
