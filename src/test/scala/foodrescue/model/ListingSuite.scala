// Poon Chun Lok, 24134157
package foodrescue.model

import foodrescue.model.AppError.{FieldError, InvalidOperation}
import java.time.LocalDateTime

// ai-assisted: #8
// why: StatusSuite already covers every move, so these check what Listing adds: its own rules and keeping its details
/** Checks creating a listing and moving it between statuses. */
class ListingSuite extends munit.FunSuite:

  private val now = LocalDateTime.of(2027, 1, 5, 9, 0)
  private val collectBy = now.plusHours(8)
  private val pickupTime = now.plusHours(2)
  private val donor = Donor(1, "Corner Bakery", "1 Main Street")
  private val charity = Charity(2, "Food For All", "REG-001")
  private val otherCharity = Charity(3, "Helping Hands", "REG-002")

  private def createListing(address: String, deadline: LocalDateTime): Either[AppError, Listing] =
    Food.create("Bread rolls", 50, Category.Bakery)
      .flatMap(food => Listing.create(1, donor, food, address, deadline, now))

  private def available: Either[AppError, Listing] = createListing("Back door", collectBy)
  private def claimed: Either[AppError, Listing] = available.flatMap(_.claim(charity, pickupTime))

  test("a new listing is available and keeps its donor"):
    assertEquals(available.map(_.status), Right(Status.Available))
    assertEquals(available.map(_.donor), Right(donor))

  test("spaces around the address are removed"):
    assertEquals(createListing("  Back door ", collectBy).map(_.address), Right("Back door"))

  test("a blank address is refused"):
    assertEquals(createListing("  ", collectBy), Left(FieldError("Pickup address", "can't be empty")))

  test("a collect-by time that isn't in the future is refused"):
    val expected = Left(FieldError("Collect-by time", "must be in the future"))
    assertEquals(createListing("Back door", now), expected)
    assertEquals(createListing("Back door", now.minusMinutes(1)), expected)

  test("claiming records the charity and time"):
    assertEquals(claimed.map(_.status), Right(Status.Claimed(Pickup(charity, pickupTime))))

  test("a pickup at or after the collect-by time is refused"):
    val expected = Left(FieldError("Pickup time", "must be before the collect-by time"))
    assertEquals(available.flatMap(_.claim(charity, collectBy)), expected)
    assertEquals(available.flatMap(_.claim(charity, collectBy.plusMinutes(1))), expected)

  test("a second charity can't claim a claimed listing"):
    val second = claimed.flatMap(_.claim(otherCharity, pickupTime))
    assertEquals(second, Left(InvalidOperation(ListingAction.Claim, "Claimed")))

  test("cancelling puts the listing back exactly as it was"):
    assertEquals(claimed.flatMap(_.cancel()), available)

  test("collecting keeps the pickup"):
    assertEquals(claimed.flatMap(_.collect()).map(_.status), Right(Status.Collected(Pickup(charity, pickupTime))))

  test("an expired listing can't be claimed"):
    val late = available.flatMap(_.expire()).flatMap(_.claim(charity, pickupTime))
    assertEquals(late, Left(InvalidOperation(ListingAction.Claim, "Expired")))

  test("a move doesn't change the original listing"):
    val original = available
    assert(original.flatMap(_.claim(charity, pickupTime)).isRight)
    assertEquals(original.map(_.status), Right(Status.Available))
