// Poon Chun Lok, 24134157
package foodrescue.service

import foodrescue.model.{AppError, Charity, Donor, Repository, User}
import foodrescue.model.AppError.FieldError
import scalafx.collections.ObservableBuffer

// ai-assisted: #11
// why: the constructor is private so UserService.open is the only way in, and an unread file can't be saved over
/** Registers users and logs them in. Screens can watch `users` for changes. */
class UserService private (repository: Repository[User], savedUsers: List[User]):
  import UserService.*

  /** Every registered user. */
  val users: ObservableBuffer[User] = ObservableBuffer.from(savedUsers)

  /** Finds a user by name, ignoring capital letters and spaces around it. */
  def login(name: String): Option[User] =
    users.find(user => user.name.equalsIgnoreCase(name.trim))

  /** Finds a user by id. */
  def findById(id: Int): Option[User] = users.find(user => user.id == id)

  /** Adds a charity, or says which field is wrong. */
  def registerCharity(name: String, regNo: String): Either[AppError, User] =
    for
      newName <- checkNewName(name)
      newRegNo <- checkFilledIn(RegNoField, regNo)
      charity <- add(Charity(nextId, newName, newRegNo))
    yield charity

  /** Adds a donor, or says which field is wrong. */
  def registerDonor(name: String, address: String): Either[AppError, User] =
    for
      newName <- checkNewName(name)
      newAddress <- checkFilledIn(AddressField, address)
      donor <- add(Donor(nextId, newName, newAddress))
    yield donor

  private def nextId: Int = users.map(_.id).maxOption.getOrElse(0) + 1

  // why: login only asks for a name, so two users with the same name couldn't be told apart
  private def checkNewName(name: String): Either[AppError, String] =
    checkFilledIn(NameField, name).flatMap: newName =>
      if login(newName).isEmpty then Right(newName)
      else Left(FieldError(NameField, "is already taken"))

  private def checkFilledIn(field: String, text: String): Either[AppError, String] =
    val trimmed = text.trim
    if trimmed.isEmpty then Left(FieldError(field, "can't be empty")) else Right(trimmed)

  // why: the file is saved first, so if that fails the screen doesn't show a user who would be gone after a restart
  private def add(user: User): Either[AppError, User] =
    repository.saveAll(users.toList :+ user).map: _ =>
      users += user
      user

/** Starts the service from saved data. */
object UserService:
  private val NameField = "Name"
  private val RegNoField = "Registration number"
  private val AddressField = "Address"

  /** Loads the saved users, or gives the error if they can't be read. */
  def open(repository: Repository[User]): Either[AppError, UserService] =
    repository.loadAll().map(savedUsers => UserService(repository, savedUsers))
