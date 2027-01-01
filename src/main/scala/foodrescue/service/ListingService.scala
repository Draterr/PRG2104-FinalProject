// Poon Chun Lok, 24134157
package foodrescue.service

import foodrescue.model.{AppError, Category, Charity, Donor, Food, Listing, ListingAction, Repository, Status}
import foodrescue.model.AppError.{FieldError, ListingNotFound, NotYourListing}
import java.time.LocalDateTime
import javafx.collections.FXCollections
import scalafx.collections.ObservableBuffer

// ai-assisted: #12
// why: the service asks `now` for the time instead of reading the clock itself, so tests can choose the time
/** Posts listings and moves them through their statuses. Screens can watch `listings` for changes. */
class ListingService private (
    repository: Repository[Listing],
    now: () => LocalDateTime,
    savedListings: List[Listing]
):
  import ListingService.*

  private val allListings: ObservableBuffer[Listing] = ObservableBuffer.from(savedListings)

  /** Every listing, for screens to watch but not change. */
  val listings: ObservableBuffer[Listing] =
    new ObservableBuffer(FXCollections.unmodifiableObservableList(allListings.delegate))

  /** The available listings that fit every filter. A blank name or no category matches everything. */
  def browse(name: String, minQuantity: Int, category: Option[Category]): List[Listing] =
    val wantedName = name.trim.toLowerCase
    allListings.toList.filter: listing =>
      listing.status == Status.Available
        && listing.food.name.toLowerCase.contains(wantedName)
        && listing.food.quantity >= minQuantity
        && category.forall(wanted => listing.food.category == wanted)

  /** Adds a new listing, or says which field is wrong. */
  def post(
      donor: Donor,
      foodName: String,
      quantity: Int,
      category: Category,
      address: String,
      collectBy: LocalDateTime
  ): Either[AppError, Listing] =
    for
      food <- Food.create(foodName, quantity, category)
      listing <- Listing.create(nextId, donor, food, address, collectBy, now())
      _ <- save(allListings.toList :+ listing)
    yield listing

  // why: the every-minute check can be up to a minute late, so overdue food is expired before anyone can claim it
  /** Reserves a listing for a charity. */
  def claim(id: Int, charity: Charity, time: LocalDateTime): Either[AppError, Listing] =
    for
      _ <- expireOverdue()
      listing <- find(id)
      claimed <- listing.claim(charity, time)
      _ <- checkInFuture(time)
      _ <- replace(claimed)
    yield claimed

  // why: the rule is checked here and not by hiding buttons, so no screen can get around it
  /** Gives up a claim, so other charities can claim the listing. Only the charity that claimed it can do this. */
  def cancel(id: Int, charity: Charity): Either[AppError, Listing] =
    for
      listing <- find(id)
      cancelled <- listing.cancel()
      _ <- checkOwner(isClaimedBy(listing, charity), ListingAction.Cancel)
      _ <- replace(cancelled)
    yield cancelled

  /** Records that the food was picked up. Only the donor who posted it can do this. */
  def collect(id: Int, donor: Donor): Either[AppError, Listing] =
    for
      listing <- find(id)
      collected <- listing.collect()
      _ <- checkOwner(listing.donor == donor, ListingAction.Collect)
      _ <- replace(collected)
    yield collected

  /** Expires every listing past its collect-by time. The app calls this at startup and every minute. */
  def expireOverdue(): Either[AppError, Unit] =
    val before = allListings.toList
    val after = before.map(listing => if isOverdue(listing) then expireIfAllowed(listing) else listing)
    if after == before then Right(()) else save(after)

  private def isOverdue(listing: Listing): Boolean = !listing.collectBy.isAfter(now())

  // why: Collected and Expired refuse to expire, so those listings stay as they are
  private def expireIfAllowed(listing: Listing): Listing = listing.expire().getOrElse(listing)

  private def isClaimedBy(listing: Listing, charity: Charity): Boolean = listing.status match
    case Status.Claimed(pickup) => pickup.charity == charity
    case _ => false

  // ai-assisted: #18
  // why: this check needs the clock, which the service has and Listing doesn't
  private def checkInFuture(time: LocalDateTime): Either[AppError, Unit] =
    if time.isAfter(now()) then Right(()) else Left(FieldError(PickupTimeField, "must be in the future"))

  private def checkOwner(isOwner: Boolean, action: ListingAction): Either[AppError, Unit] =
    if isOwner then Right(()) else Left(NotYourListing(action))

  private def nextId: Int = allListings.map(_.id).maxOption.getOrElse(NoId) + 1

  private def find(id: Int): Either[AppError, Listing] =
    allListings.find(listing => listing.id == id).toRight(ListingNotFound(id))

  /** Saves the list with this listing swapped in for the old one that has the same id. */
  private def replace(changed: Listing): Either[AppError, Unit] =
    save(allListings.toList.map(other => if other.id == changed.id then changed else other))

  // why: the file is saved first, so if that fails the screen still shows what is really saved
  private def save(updated: List[Listing]): Either[AppError, Unit] =
    repository.saveAll(updated).map(_ => allListings.setAll(updated*))

/** Starts the service from saved data. */
object ListingService:
  private val NoId = 0
  private val PickupTimeField = "Pickup time"

  /** Loads the saved listings, or gives the error if they can't be read. `now` is the clock the service uses. */
  def open(
      repository: Repository[Listing],
      now: () => LocalDateTime = () => LocalDateTime.now()
  ): Either[AppError, ListingService] =
    repository.loadAll().map(savedListings => ListingService(repository, now, savedListings))
