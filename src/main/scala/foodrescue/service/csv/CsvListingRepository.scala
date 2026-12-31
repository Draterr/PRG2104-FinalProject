// Poon Chun Lok, 24134157
package foodrescue.service.csv

import foodrescue.model.{Category, Charity, Donor, Food, Listing, Pickup, Status, User}
import java.time.LocalDateTime
import scala.util.Try

// ai-assisted: #9
// why: rows store only user ids, so a donor's details live in one file; `findUser` turns an id back into the user
/** Keeps listings in a CSV file. */
class CsvListingRepository(path: String, findUser: Int => Option[User]) extends CsvRepository[Listing](path):

  override protected def header: List[String] =
    List("id", "donorId", "food", "quantity", "category", "address", "collectBy", "status", "charityId", "pickupTime")

  override protected def toRow(listing: Listing): List[String] =
    val pickup = pickupOf(listing.status)
    List(
      listing.id.toString,
      listing.donor.id.toString,
      listing.food.name,
      listing.food.quantity.toString,
      listing.food.category.toString,
      listing.address,
      listing.collectBy.toString,
      listing.status.name,
      pickup.map(_.charity.id.toString).getOrElse(""),
      pickup.map(_.time.toString).getOrElse("")
    )

  override protected def fromRow(row: List[String]): Option[Listing] = row match
    case List(id, donorId, foodName, quantity, category, address, collectBy, statusName, charityId, pickupTime) =>
      for
        listingId <- id.toIntOption
        donor <- readUser(donorId).collect { case donor: Donor => donor }
        amount <- quantity.toIntOption
        foodCategory <- Category.values.find(_.toString == category)
        food <- Food.create(foodName, amount, foodCategory).toOption
        deadline <- readTime(collectBy)
        status <- readStatus(statusName, readPickup(charityId, pickupTime))
        listing <- Listing.restore(listingId, donor, food, address, deadline, status).toOption
      yield listing
    case _ => None

  private def pickupOf(status: Status): Option[Pickup] = status match
    case Status.Claimed(pickup) => Some(pickup)
    case Status.Collected(pickup) => Some(pickup)
    case Status.Available | Status.Expired => None

  // why: Claimed and Collected are only offered when there is a pickup, so a claimed row without one is refused
  private def readStatus(name: String, pickup: Option[Pickup]): Option[Status] =
    val withPickup = pickup.toList.flatMap(found => List(Status.Claimed(found), Status.Collected(found)))
    (List(Status.Available, Status.Expired) ++ withPickup).find(_.name == name)

  private def readPickup(charityId: String, time: String): Option[Pickup] =
    for
      charity <- readUser(charityId).collect { case charity: Charity => charity }
      pickupTime <- readTime(time)
    yield Pickup(charity, pickupTime)

  private def readUser(id: String): Option[User] = id.toIntOption.flatMap(findUser)

  private def readTime(text: String): Option[LocalDateTime] = Try(LocalDateTime.parse(text)).toOption
