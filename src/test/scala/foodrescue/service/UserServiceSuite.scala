// Poon Chun Lok, 24134157
package foodrescue.service

import foodrescue.model.{AppError, Charity, Donor, User}
import foodrescue.model.AppError.{FieldError, FileError}

// ai-assisted: #11
// why: each test starts its own service on an in-memory repository, so tests can't affect each other
/** Checks registering, logging in, and what happens when loading or saving fails. */
class UserServiceSuite extends munit.FunSuite:

  private val charity = Charity(1, "Food For All", "REG-001")
  private val donor = Donor(2, "Corner Bakery", "1 Main Street")
  private val fileError = FileError("users.csv")

  private def openWith(repository: InMemoryRepository[User]): UserService =
    UserService.open(repository).fold(error => fail(error.message), service => service)

  private def serviceWithUsers(): UserService = openWith(InMemoryRepository(List(charity, donor)))

  test("saved users are there when the service opens"):
    assertEquals(serviceWithUsers().users.toList, List[User](charity, donor))

  test("the service doesn't open if the users can't be read"):
    val repository = InMemoryRepository[User]()
    repository.failure = Some(fileError)
    assertEquals(UserService.open(repository).left.toOption, Some(fileError))

  test("login finds a user, ignoring capitals and spaces"):
    assertEquals(serviceWithUsers().login("  corner BAKERY "), Some(donor))

  test("login finds nobody for an unknown or blank name"):
    assertEquals(serviceWithUsers().login("Nobody"), None)
    assertEquals(serviceWithUsers().login(""), None)

  test("findById finds the right user"):
    assertEquals(serviceWithUsers().findById(2), Some(donor))
    assertEquals(serviceWithUsers().findById(7), None)

  test("the first user gets id 1, and the next gets id 2"):
    val service = openWith(InMemoryRepository())
    assertEquals(service.registerCharity("Food For All", "REG-001"), Right(charity))
    assertEquals(service.registerDonor("Corner Bakery", "1 Main Street"), Right(donor))

  test("a new user is still there after a restart"):
    val repository = InMemoryRepository[User]()
    openWith(repository).registerDonor("Corner Bakery", "1 Main Street")
    assertEquals(openWith(repository).login("Corner Bakery").map(_.name), Some("Corner Bakery"))

  test("spaces around the details are removed"):
    val service = openWith(InMemoryRepository())
    assertEquals(service.registerCharity(" Food For All ", " REG-001 "), Right(charity))

  test("blank details are refused, naming the field"):
    val service = serviceWithUsers()
    assertEquals(service.registerDonor("  ", "1 Main Street"), Left(FieldError("Name", "can't be empty")))
    assertEquals(service.registerDonor("New Cafe", ""), Left(FieldError("Address", "can't be empty")))
    assertEquals(service.registerCharity("New Charity", " "), Left(FieldError("Registration number", "can't be empty")))

  test("a taken name is refused, even for the other kind of user"):
    val taken: Either[AppError, User] = Left(FieldError("Name", "is already taken"))
    assertEquals(serviceWithUsers().registerCharity("corner bakery", "REG-002"), taken)

  test("if saving fails, the user isn't added"):
    val repository = InMemoryRepository[User](List(charity))
    val service = openWith(repository)
    repository.failure = Some(fileError)
    assertEquals(service.registerDonor("Corner Bakery", "1 Main Street"), Left(fileError))
    assertEquals(service.users.toList, List[User](charity))

  test("screens watching the users hear about a new one"):
    val service = openWith(InMemoryRepository())
    var changes = 0
    service.users.onChange { changes += 1 }
    service.registerDonor("Corner Bakery", "1 Main Street")
    assertEquals(changes, 1)

  test("screens can't change the users"):
    val service = serviceWithUsers()
    intercept[UnsupportedOperationException]:
      service.users.clear()
