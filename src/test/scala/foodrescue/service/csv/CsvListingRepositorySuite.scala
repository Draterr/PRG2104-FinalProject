// Poon Chun Lok, 24134157
package foodrescue.service.csv

import foodrescue.model.{AppError, Category, Charity, Donor, Food, Listing, Pickup, Status, User}
import foodrescue.model.AppError.FileError
import java.nio.file.{Files, Path}
import java.time.LocalDateTime

// ai-assisted: #9
// why: a listing is rebuilt from two files, so these check that its users and status survive the trip
/** Checks saving and loading listings. */
class CsvListingRepositorySuite extends munit.FunSuite:

  private val donor = Donor(1, "Corner Bakery", "1 Main Street")
  private val charity = Charity(2, "Food For All", "REG-001")
  private val users: List[User] = List(donor, charity)
  private val collectBy = LocalDateTime.of(2027, 1, 5, 18, 0)
  private val pickup = Pickup(charity, collectBy.minusHours(2))

  private def tempFile(): Path = Files.createTempDirectory("foodrescue").resolve("listings.csv")

  private def repositoryAt(file: Path): CsvListingRepository =
    CsvListingRepository(file.toString, id => users.find(_.id == id))

  private def listingWith(id: Int, status: Status): Either[AppError, Listing] =
    Food.create("Bread, sliced", 50, Category.CookedMeal)
      .flatMap(food => Listing.restore(id, donor, food, "Back door, Lot 5", collectBy, status))

  private def loadRow(row: String): (Either[AppError, List[Listing]], String) =
    val file = tempFile()
    Files.writeString(file, s"header\n$row\n")
    (repositoryAt(file).loadAll(), file.toString)

  test("a listing in each status comes back the same"):
    val statuses = List(Status.Available, Status.Claimed(pickup), Status.Collected(pickup), Status.Expired)
    val listings = statuses.zipWithIndex.flatMap((status, id) => listingWith(id, status).toOption)
    assertEquals(listings.size, statuses.size)
    val repository = repositoryAt(tempFile())
    assertEquals(repository.saveAll(listings), Right(()))
    assertEquals(repository.loadAll(), Right(listings))

  test("a listing past its collect-by time still loads"):
    val (result, _) = loadRow("1,1,Soup,5,Produce,Back door,2020-01-01T10:00,Available,,")
    assertEquals(result.map(_.map(_.collectBy)), Right(List(LocalDateTime.of(2020, 1, 1, 10, 0))))

  test("a donor id that matches no user is refused"):
    val (result, path) = loadRow("1,99,Soup,5,Produce,Back door,2027-01-05T18:00,Available,,")
    assertEquals(result, Left(FileError(path)))

  test("a charity's id can't be used as the donor"):
    val (result, path) = loadRow("1,2,Soup,5,Produce,Back door,2027-01-05T18:00,Available,,")
    assertEquals(result, Left(FileError(path)))

  test("a claimed listing without a pickup is refused"):
    val (result, path) = loadRow("1,1,Soup,5,Produce,Back door,2027-01-05T18:00,Claimed,,")
    assertEquals(result, Left(FileError(path)))

  test("a wrong date, category or quantity is refused"):
    val rows = List(
      "1,1,Soup,5,Produce,Back door,tomorrow,Available,,",
      "1,1,Soup,5,Drinks,Back door,2027-01-05T18:00,Available,,",
      "1,1,Soup,0,Produce,Back door,2027-01-05T18:00,Available,,"
    )
    rows.foreach: row =>
      val (result, path) = loadRow(row)
      assertEquals(result, Left(FileError(path)))
