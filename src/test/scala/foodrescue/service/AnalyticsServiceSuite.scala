// Poon Chun Lok, 24134157
package foodrescue.service

import foodrescue.model.{Category, Charity, Donor, Listing}
import java.time.LocalDateTime

// ai-assisted: #14
// why: the listings go through the real ListingService, so this also proves the two services work together
/** Checks the numbers behind each chart, and that they follow changes to the listings. */
class AnalyticsServiceSuite extends munit.FunSuite:

  private val donor = Donor(1, "Corner Bakery", "1 Main Street")
  private val charity = Charity(2, "Food For All", "REG-001")
  private val otherCharity = Charity(3, "Soup Kitchen", "REG-002")
  private val noon = LocalDateTime.of(2027, 1, 5, 12, 0)
  private val pickupTime = noon.plusHours(2)
  private val collectBy = noon.plusHours(6)

  private def emptyService(): ListingService =
    ListingService.open(InMemoryRepository[Listing](), () => noon).fold(error => fail(error.message), service => service)

  /** Four listings: bread (1) and cake (2) from the bakery category, apples (3), and soup (4). */
  private def serviceWithListings(): ListingService =
    val service = emptyService()
    List(("Bread", Category.Bakery), ("Cake", Category.Bakery), ("Apples", Category.Produce), ("Soup", Category.CookedMeal))
      .foreach((name, category) => service.post(donor, name, 10, category, "1 Main Street", collectBy))
    service

  test("with no listings, every chart is empty"):
    val analytics = AnalyticsService(emptyService())
    assertEquals(analytics.countByCategory(), Nil)
    assertEquals(analytics.countByStatus(), Nil)
    assertEquals(analytics.countByCharity(), Nil)

  test("counts listings in each category"):
    val analytics = AnalyticsService(serviceWithListings())
    assertEquals(analytics.countByCategory(), List(("Bakery", 2), ("Cooked meal", 1), ("Produce", 1)))

  test("counts listings with each status"):
    val listings = serviceWithListings()
    listings.claim(1, charity, pickupTime)
    assertEquals(AnalyticsService(listings).countByStatus(), List(("Available", 3), ("Claimed", 1)))

  test("counts both claimed and collected listings for each charity"):
    val listings = serviceWithListings()
    listings.claim(1, charity, pickupTime)
    listings.claim(2, charity, pickupTime)
    listings.claim(3, otherCharity, pickupTime)
    listings.collect(1, donor)
    assertEquals(AnalyticsService(listings).countByCharity(), List(("Food For All", 2), ("Soup Kitchen", 1)))

  test("a cancelled claim no longer counts for the charity"):
    val listings = serviceWithListings()
    listings.claim(1, charity, pickupTime)
    listings.cancel(1, charity)
    assertEquals(AnalyticsService(listings).countByCharity(), Nil)

  test("charts are told to refresh, and see the new numbers, when a listing changes"):
    val listings = serviceWithListings()
    val analytics = AnalyticsService(listings)
    var shown: List[(String, Int)] = Nil
    analytics.onUpdate(() => shown = analytics.countByCharity())
    listings.claim(1, charity, pickupTime)
    assertEquals(shown, List(("Food For All", 1)))
