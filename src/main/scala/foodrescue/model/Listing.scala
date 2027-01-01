// Poon Chun Lok, 24134157
package foodrescue.model

import foodrescue.model.AppError.FieldError
import java.time.LocalDateTime

// ai-assisted: #8
// why: a move returns a new listing instead of changing this one, so a refused move can't leave it half updated
/** Food posted by a donor. The address is where to collect it, which may differ from the donor's own. */
final case class Listing private (
    id: Int,
    donor: Donor,
    food: Food,
    address: String,
    collectBy: LocalDateTime,
    status: Status
):

  /** Reserves this listing for a charity. The pickup time must be before the collect-by time. */
  def claim(charity: Charity, time: LocalDateTime): Either[AppError, Listing] =
    for
      claimed <- status.claim(Pickup(charity, time))
      _ <- checkPickupTime(time)
    yield copy(status = claimed)

  /** Gives up the claim, so other charities can claim it. */
  def cancel(): Either[AppError, Listing] = moveTo(status.cancel())

  /** Records that the food was picked up. */
  def collect(): Either[AppError, Listing] = moveTo(status.collect())

  // ai-assisted: #17
  // why: the file, the charts and the screens all need the pickup, so the match on the status is written once here
  /** Who is collecting this and when, if a charity has claimed or collected it. */
  def pickup: Option[Pickup] = status match
    case Status.Claimed(pickup) => Some(pickup)
    case Status.Collected(pickup) => Some(pickup)
    case Status.Available | Status.Expired => None

  /** Records that the collect-by time passed. */
  def expire(): Either[AppError, Listing] = moveTo(status.expire())

  private def moveTo(next: Either[AppError, Status]): Either[AppError, Listing] =
    next.map(newStatus => copy(status = newStatus))

  private def checkPickupTime(time: LocalDateTime): Either[AppError, Unit] =
    if time.isBefore(collectBy) then Right(())
    else Left(FieldError(Listing.PickupTimeField, "must be before the collect-by time"))

/** Checks the details before making a [[Listing]]. */
object Listing:
  private val AddressField = "Pickup address"
  private val CollectByField = "Collect-by time"
  private val PickupTimeField = "Pickup time"

  /** Makes an available listing, or says which field is wrong. `now` is passed in so tests can choose the time. */
  def create(
      id: Int,
      donor: Donor,
      food: Food,
      address: String,
      collectBy: LocalDateTime,
      now: LocalDateTime
  ): Either[AppError, Listing] =
    restore(id, donor, food, address, collectBy, Status.Available).flatMap: listing =>
      if collectBy.isAfter(now) then Right(listing)
      else Left(FieldError(CollectByField, "must be in the future"))

  // ai-assisted: #9
  // why: a saved listing can be past its collect-by time, so reloading must not use the future check in create
  /** Rebuilds a saved listing with the status it had, or says which field is wrong. */
  def restore(
      id: Int,
      donor: Donor,
      food: Food,
      address: String,
      collectBy: LocalDateTime,
      status: Status
  ): Either[AppError, Listing] =
    val trimmedAddress = address.trim
    if trimmedAddress.isEmpty then Left(FieldError(AddressField, "can't be empty"))
    else Right(Listing(id, donor, food, trimmedAddress, collectBy, status))
