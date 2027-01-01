// Poon Chun Lok, 24134157
package foodrescue.service

import foodrescue.model.{AppError, Repository}

// ai-assisted: #11
// why: services only need a Repository, so tests can use this one and never touch a file
/** Keeps items in memory for tests. Set `failure` to make every load and save fail with that error. */
class InMemoryRepository[T](private var items: List[T] = Nil) extends Repository[T]:
  var failure: Option[AppError] = None

  override def loadAll(): Either[AppError, List[T]] = failure.toLeft(items)

  override def saveAll(newItems: List[T]): Either[AppError, Unit] =
    failure.toLeft(newItems).map(saved => items = saved)
