// Poon Chun Lok, 24134157
package foodrescue.service.csv

import foodrescue.model.{Charity, Donor, User}

// ai-assisted: #9
// why: both kinds of user share one file, so the first column says which kind to rebuild
/** Keeps charities and donors in a CSV file. */
class CsvUserRepository(path: String) extends CsvRepository[User](path):
  import CsvUserRepository.*

  override protected def header: List[String] = List("type", "id", "name", "regNoOrAddress")

  override protected def toRow(user: User): List[String] = user match
    case Charity(id, name, regNo) => List(CharityType, id.toString, name, regNo)
    case Donor(id, name, address) => List(DonorType, id.toString, name, address)

  override protected def fromRow(row: List[String]): Option[User] = row match
    case List(CharityType, id, name, regNo) => id.toIntOption.map(Charity(_, name, regNo))
    case List(DonorType, id, name, address) => id.toIntOption.map(Donor(_, name, address))
    case _ => None

/** The words used in the type column. */
object CsvUserRepository:
  private val CharityType = "Charity"
  private val DonorType = "Donor"
