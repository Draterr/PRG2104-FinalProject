// Poon Chun Lok, 24134157
package foodrescue.service.csv

import foodrescue.model.{Charity, Donor, User}
import foodrescue.model.AppError.FileError
import java.nio.file.{Files, Path}

// ai-assisted: #9
// why: every test gets its own temporary folder, so tests can't affect each other or the real data
/** Checks saving and loading users, and what happens when the file is unusable. */
class CsvUserRepositorySuite extends munit.FunSuite:

  private val users: List[User] =
    List(Charity(1, "Food For All", "REG-001"), Donor(2, "Corner Bakery", "1 Main Street"))

  private def tempFile(): Path = Files.createTempDirectory("foodrescue").resolve("users.csv")

  test("saved users come back the same"):
    val repository = CsvUserRepository(tempFile().toString)
    assertEquals(repository.saveAll(users), Right(()))
    assertEquals(repository.loadAll(), Right(users))

  test("commas, quotes, new lines and accents survive"):
    val tricky: List[User] = List(Donor(3, "Café \"Ren\", 面包店", "12, Main Street\nKuala Lumpur"))
    val repository = CsvUserRepository(tempFile().toString)
    assertEquals(repository.saveAll(tricky), Right(()))
    assertEquals(repository.loadAll(), Right(tricky))

  test("a missing file means no users yet"):
    assertEquals(CsvUserRepository(tempFile().toString).loadAll(), Right(Nil))

  test("saving creates the folder if it doesn't exist"):
    val nested = tempFile().resolveSibling("data").resolve("users.csv")
    assertEquals(CsvUserRepository(nested.toString).saveAll(users), Right(()))
    assert(Files.exists(nested))

  test("saving again replaces the old users"):
    val repository = CsvUserRepository(tempFile().toString)
    assertEquals(repository.saveAll(users), Right(()))
    assertEquals(repository.saveAll(users.take(1)), Right(()))
    assertEquals(repository.loadAll(), Right(users.take(1)))

  test("a damaged row refuses the whole file and leaves it alone"):
    val file = tempFile()
    val text = "type,id,name,regNoOrAddress\nCharity,1,Food For All,REG-001\nDonor,abc,Corner Bakery,1 Main Street\n"
    Files.writeString(file, text)
    assertEquals(CsvUserRepository(file.toString).loadAll(), Left(FileError(file.toString)))
    assertEquals(Files.readString(file), text)

  test("a path that can't be used is an error, not a crash"):
    val folder = Files.createTempDirectory("foodrescue").toString
    assertEquals(CsvUserRepository(folder).loadAll(), Left(FileError(folder)))
    assertEquals(CsvUserRepository(folder).saveAll(users), Left(FileError(folder)))
