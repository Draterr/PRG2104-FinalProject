// Poon Chun Lok, 24134157
package foodrescue.service.csv

import com.github.tototoshi.csv.{CSVReader, CSVWriter}
import foodrescue.model.{AppError, Repository}
import foodrescue.model.AppError.FileError
import java.io.StringWriter
import java.nio.file.{Files, Path}
import scala.util.{Try, Using}

// ai-assisted: #9
// why: reading and writing files is the same for users and listings, so subclasses only describe their rows
/** Keeps items in a CSV file, one row each, below a header row. Files are UTF-8 on every computer. */
abstract class CsvRepository[T](path: String) extends Repository[T]:
  private val file = Path.of(path)

  /** The column names. */
  protected def header: List[String]

  /** Turns an item into a row. */
  protected def toRow(item: T): List[String]

  /** Turns a row back into an item, or `None` if the row is damaged. */
  protected def fromRow(row: List[String]): Option[T]

  // why: there is no file the first time the app runs, and that isn't an error
  override def loadAll(): Either[AppError, List[T]] =
    if Files.notExists(file) then Right(Nil)
    else
      Using(CSVReader.open(Files.newBufferedReader(file)))(_.all()).toEither.left
        .map(_ => FileError(path))
        .flatMap(rows => readItems(rows.drop(1)))

  // why: the text is finished before the file is touched, so a bad item can't wipe the saved data
  override def saveAll(items: List[T]): Either[AppError, Unit] =
    val result = Try:
      val text = StringWriter()
      Using.resource(CSVWriter.open(text))(_.writeAll(header :: items.map(toRow)))
      Files.createDirectories(file.toAbsolutePath.getParent)
      Files.writeString(file, text.toString)
    result.toEither.left.map(_ => FileError(path)).map(_ => ())

  // why: skipping a damaged row would delete it for good at the next save, so the whole file is refused
  private def readItems(rows: List[List[String]]): Either[AppError, List[T]] =
    val items = rows.flatMap(fromRow)
    if items.size == rows.size then Right(items) else Left(FileError(path))
