// Poon Chun Lok, 24134157
package foodrescue.service

import foodrescue.model.{AppError, Category, Charity, Donor, Listing, ListingAction, Pickup, Status}
import foodrescue.model.AppError.{FieldError, FileError, ListingNotFound, NotYourListing}
import java.time.LocalDateTime

// ai-assisted: #12
// why: each test has its own clock that it can move, so expiry is tested without waiting
/** Checks posting, browsing, every move, and when listings expire. */
class ListingServiceSuite extends munit.FunSuite:

  private val donor = Donor(1, "Corner Bakery", "1 Main Street")
  private val otherDonor = Donor(4, "City Market", "9 Market Road")
  private val charity = Charity(2, "Food For All", "REG-001")
  private val otherCharity = Charity(3, "Soup Kitchen", "REG-002")
  private val noon = LocalDateTime.of(2027, 1, 5, 12, 0)
  private val pickupTime = noon.plusHours(2)
  private val collectBy = noon.plusHours(6)
  private val fileError = FileError("listings.csv")

  /** A service with one listing (id 1, 10 loaves of bread), its storage, and a clock that starts at noon. */
  private class Setup:
    var time: LocalDateTime = noon
    val repository = InMemoryRepository[Listing]()
    val service: ListingService = openAgain()
    post("Bread", 10, Category.Bakery)

    def openAgain(): ListingService =
      ListingService.open(repository, () => time).fold(error => fail(error.message), opened => opened)

    def post(name: String, quantity: Int, category: Category): Either[AppError, Listing] =
      service.post(donor, name, quantity, category, "1 Main Street", collectBy)

    def statuses: List[Status] = service.listings.toList.map(_.status)

  test("posting adds an available listing, with ids counting up"):
    val setup = Setup()
    assertEquals(setup.post("Apples", 5, Category.Produce).map(_.id), Right(2))
    assertEquals(setup.statuses, List[Status](Status.Available, Status.Available))

  test("posting bad details is refused and adds nothing"):
    val setup = Setup()
    assertEquals(setup.post("", 5, Category.Produce), Left(FieldError("Food name", "can't be empty")))
    assertEquals(setup.service.listings.size, 1)

  test("browse with no filters shows every available listing"):
    val setup = Setup()
    setup.post("Apples", 5, Category.Produce)
    assertEquals(setup.service.browse("", 0, None).map(_.food.name), List("Bread", "Apples"))

  test("browse applies all the filters together"):
    val setup = Setup()
    setup.post("Banana bread", 3, Category.Bakery)
    setup.post("Breadfruit", 20, Category.Produce)
    assertEquals(setup.service.browse(" BREAD ", 5, Some(Category.Bakery)).map(_.food.name), List("Bread"))

  test("browse hides a claimed listing"):
    val setup = Setup()
    setup.service.claim(1, charity, pickupTime)
    assertEquals(setup.service.browse("", 0, None), Nil)

  test("claim, cancel, claim again, then collect"):
    val setup = Setup()
    val claimedStatus = Status.Claimed(Pickup(charity, pickupTime))
    assertEquals(setup.service.claim(1, charity, pickupTime).map(_.status), Right(claimedStatus))
    assertEquals(setup.service.cancel(1, charity).map(_.status), Right(Status.Available))
    assertEquals(setup.service.claim(1, otherCharity, pickupTime).isRight, true)
    assertEquals(setup.service.collect(1, donor).map(_.status), Right(Status.Collected(Pickup(otherCharity, pickupTime))))

  test("a second charity can't claim a claimed listing"):
    val setup = Setup()
    setup.service.claim(1, charity, pickupTime)
    val result = setup.service.claim(1, otherCharity, pickupTime)
    assertEquals(result.left.map(_.message), Left("You can't claim a listing that is Claimed."))

  test("a pickup time that has already passed is refused"):
    val setup = Setup()
    val expected = Left(FieldError("Pickup time", "must be in the future"))
    assertEquals(setup.service.claim(1, charity, noon.minusMinutes(1)), expected)
    assertEquals(setup.statuses, List[Status](Status.Available))

  test("an unknown id is an error"):
    assertEquals(Setup().service.cancel(99, charity), Left(ListingNotFound(99)))

  // ai-assisted: #13
  // why: each test also checks the status, so a refused action can't quietly change the listing
  test("only the charity that claimed a listing can cancel it"):
    val setup = Setup()
    setup.service.claim(1, charity, pickupTime)
    assertEquals(setup.service.cancel(1, otherCharity), Left(NotYourListing(ListingAction.Cancel)))
    assertEquals(setup.statuses, List[Status](Status.Claimed(Pickup(charity, pickupTime))))

  test("only the donor who posted a listing can mark it collected"):
    val setup = Setup()
    setup.service.claim(1, charity, pickupTime)
    assertEquals(setup.service.collect(1, otherDonor), Left(NotYourListing(ListingAction.Collect)))
    assertEquals(setup.statuses, List[Status](Status.Claimed(Pickup(charity, pickupTime))))

  test("cancelling an unclaimed listing says it isn't claimed, not that it belongs to someone else"):
    val result = Setup().service.cancel(1, charity)
    assertEquals(result.left.map(_.message), Left("You can't cancel a listing that is Available."))

  test("nothing expires before the collect-by time"):
    val setup = Setup()
    setup.time = collectBy.minusMinutes(1)
    assertEquals(setup.service.expireOverdue(), Right(()))
    assertEquals(setup.statuses, List[Status](Status.Available))

  test("available and claimed listings expire at the collect-by time, but collected ones don't"):
    val setup = Setup()
    setup.post("Apples", 5, Category.Produce)
    setup.post("Soup", 8, Category.CookedMeal)
    setup.service.claim(2, charity, pickupTime)
    setup.service.claim(3, charity, pickupTime)
    setup.service.collect(3, donor)
    setup.time = collectBy
    assertEquals(setup.service.expireOverdue(), Right(()))
    val collected = Status.Collected(Pickup(charity, pickupTime))
    assertEquals(setup.statuses, List[Status](Status.Expired, Status.Expired, collected))

  test("an overdue listing can't be claimed, even before the next check"):
    val setup = Setup()
    setup.time = collectBy
    val result = setup.service.claim(1, charity, pickupTime)
    assertEquals(result.left.map(_.message), Left("You can't claim a listing that is Expired."))

  test("changes are still there after a restart"):
    val setup = Setup()
    setup.service.claim(1, charity, pickupTime)
    assertEquals(setup.openAgain().listings.toList, setup.service.listings.toList)

  test("if saving fails, nothing changes on screen"):
    val setup = Setup()
    setup.repository.failure = Some(fileError)
    assertEquals(setup.service.claim(1, charity, pickupTime), Left(fileError))
    assertEquals(setup.statuses, List[Status](Status.Available))

  test("the service doesn't open if the listings can't be read"):
    val repository = InMemoryRepository[Listing]()
    repository.failure = Some(fileError)
    assertEquals(ListingService.open(repository).left.toOption, Some(fileError))

  test("screens can watch the listings but not change them"):
    val setup = Setup()
    var changes = 0
    setup.service.listings.onChange { changes += 1 }
    setup.service.claim(1, charity, pickupTime)
    assertEquals(changes, 1)
    intercept[UnsupportedOperationException]:
      setup.service.listings.clear()
