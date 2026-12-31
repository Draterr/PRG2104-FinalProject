// Poon Chun Lok, 24134157
package foodrescue.model

import foodrescue.model.AppError.InvalidOperation
import foodrescue.model.Status.*
import foodrescue.model.ListingAction.*
import java.time.LocalDateTime

// ai-assisted: #6
// why: one test per cell of the State table in design.md, so the code and the design can't drift apart
/** Checks all 16 moves in the State table. */
class StatusSuite extends munit.FunSuite:

  private val charity = Charity(1, "Food For All", "REG-001")
  private val pickup = Pickup(charity, LocalDateTime.of(2027, 1, 5, 18, 0))
  private val otherPickup = Pickup(charity, LocalDateTime.of(2027, 1, 6, 9, 0))

  test("Available can be claimed, and keeps the pickup"):
    assertEquals(Available.claim(pickup), Right(Claimed(pickup)))

  test("Available can expire"):
    assertEquals(Available.expire(), Right(Expired))

  test("Available refuses cancel and collect"):
    assertEquals(Available.cancel(), Left(InvalidOperation(Cancel, "Available")))
    assertEquals(Available.collect(), Left(InvalidOperation(Collect, "Available")))

  test("Claimed can be cancelled, which makes it available again"):
    assertEquals(Claimed(pickup).cancel(), Right(Available))

  test("Claimed can be collected, and keeps the pickup"):
    assertEquals(Claimed(pickup).collect(), Right(Collected(pickup)))

  test("Claimed can expire"):
    assertEquals(Claimed(pickup).expire(), Right(Expired))

  test("Claimed refuses a second claim"):
    assertEquals(Claimed(pickup).claim(otherPickup), Left(InvalidOperation(Claim, "Claimed")))

  test("Collected refuses every move"):
    assertRefusesEverything(Collected(pickup))

  test("Expired refuses every move"):
    assertRefusesEverything(Expired)

  test("a refused move has a friendly message"):
    val message = Collected(pickup).cancel().left.map(_.message)
    assertEquals(message, Left("You can't cancel a listing that is Collected."))

  private def assertRefusesEverything(status: Status): Unit =
    assertEquals(status.claim(pickup), Left(InvalidOperation(Claim, status.name)))
    assertEquals(status.cancel(), Left(InvalidOperation(Cancel, status.name)))
    assertEquals(status.collect(), Left(InvalidOperation(Collect, status.name)))
    assertEquals(status.expire(), Left(InvalidOperation(Expire, status.name)))
