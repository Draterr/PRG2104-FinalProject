// Poon Chun Lok, 24134157
package foodrescue.service

import foodrescue.model.{AppError, Category, Charity, Donor, Food, Listing, Repository, Status}
import foodrescue.model.AppError.ListingNotFound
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
    expireOverdue().flatMap(_ => change(id, listing => listing.claim(charity, time)))

  /** Gives up a claim, so other charities can claim the listing. */
  def cancel(id: Int): Either[AppError, Listing] = change(id, listing => listing.cancel())

  /** Records that the food was picked up. */
  def collect(id: Int): Either[AppError, Listing] = change(id, listing => listing.collect())

  /** Expires every listing past its collect-by time. The app calls this at startup and every minute. */
  def expireOverdue(): Either[AppError, Unit] =
    val before = allListings.toList
    val after = before.map(listing => if isOverdue(listing) then expireIfAllowed(listing) else listing)
    if after == before then Right(()) else save(after)

  private def isOverdue(listing: Listing): Boolean = !listing.collectBy.isAfter(now())

  // why: Collected and Expired refuse to expire, so those listings stay as they are
  private def expireIfAllowed(listing: Listing): Listing = listing.expire().getOrElse(listing)

  private def nextId: Int = allListings.map(_.id).maxOption.getOrElse(NoId) + 1

  private def find(id: Int): Either[AppError, Listing] =
    allListings.find(listing => listing.id == id).toRight(ListingNotFound(id))

  private def change(id: Int, move: Listing => Either[AppError, Listing]): Either[AppError, Listing] =
    for
      listing <- find(id)
      changed <- move(listing)
      _ <- save(allListings.toList.map(other => if other.id == id then changed else other))
    yield changed

  // why: the file is saved first, so if that fails the screen still shows what is really saved
  private def save(updated: List[Listing]): Either[AppError, Unit] =
    repository.saveAll(updated).map(_ => allListings.setAll(updated*))

/** Starts the service from saved data. */
object ListingService:
  private val NoId = 0

  /** Loads the saved listings, or gives the error if they can't be read. `now` is the clock the service uses. */
  def open(
      repository: Repository[Listing],
      now: () => LocalDateTime = () => LocalDateTime.now()
  ): Either[AppError, ListingService] =
    repository.loadAll().map(savedListings => ListingService(repository, now, savedListings))
