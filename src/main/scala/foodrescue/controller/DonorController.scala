// Poon Chun Lok, 24134157
package foodrescue.controller

import foodrescue.model.{Category, Donor, Listing}
import foodrescue.service.ListingService
import javafx.fxml.FXML
import javafx.scene.control.{ComboBox, DatePicker, Label, TableColumn, TableView, TextField}
import scala.compiletime.uninitialized
import scalafx.Includes.*
import scalafx.beans.property.StringProperty
import scalafx.collections.ObservableBuffer
import scalafx.collections.transformation.FilteredBuffer

// ai-assisted: #17
// why: the table watches the service's listings, so no handler has to refresh it
/** Runs Donor.fxml, where a donor posts food and marks it collected. */
class DonorController(donor: Donor, listingService: ListingService, logOutAction: () => Unit):
  import DonorController.*

  @FXML private var greetingLabel: Label = uninitialized
  @FXML private var statusLabel: Label = uninitialized
  @FXML private var foodNameField: TextField = uninitialized
  @FXML private var quantityField: TextField = uninitialized
  @FXML private var categoryBox: ComboBox[Category] = uninitialized
  @FXML private var addressField: TextField = uninitialized
  @FXML private var collectByDate: DatePicker = uninitialized
  @FXML private var collectByTime: TextField = uninitialized
  @FXML private var listingTable: TableView[Listing] = uninitialized
  @FXML private var foodColumn: TableColumn[Listing, String] = uninitialized
  @FXML private var quantityColumn: TableColumn[Listing, String] = uninitialized
  @FXML private var collectByColumn: TableColumn[Listing, String] = uninitialized
  @FXML private var statusColumn: TableColumn[Listing, String] = uninitialized
  @FXML private var charityColumn: TableColumn[Listing, String] = uninitialized

  /** FXMLLoader runs this once, after it has filled in the fields above. */
  @FXML def initialize(): Unit =
    greetingLabel.text.value = s"Hello, ${donor.name}"
    addressField.text.value = donor.address
    categoryBox.converter = CategoryConverter()
    categoryBox.items = ObservableBuffer.from(Category.values)
    categoryBox.value = Category.values.head
    setUpTable()

  /** Runs when Post is clicked. */
  @FXML def post(): Unit =
    val result =
      for
        quantity <- FormText.readNumber(QuantityName, quantityField.text.value)
        collectBy <- FormText.readDateTime(CollectByName, Option(collectByDate.value.value), collectByTime.text.value)
        listing <- listingService.post(
          donor, foodNameField.text.value, quantity, categoryBox.value.value, addressField.text.value, collectBy)
      yield listing
    result match
      case Right(listing) => Feedback.showSuccess(statusLabel, s"${listing.food.name} is posted.")
      case Left(error) => Feedback.showError(statusLabel, error.message)

  /** Runs when Mark as collected is clicked. */
  @FXML def markCollected(): Unit =
    Option(listingTable.selectionModel.value.getSelectedItem) match
      case None => Feedback.showError(statusLabel, NothingSelected)
      case Some(selected) =>
        listingService.collect(selected.id, donor) match
          case Right(listing) => Feedback.showSuccess(statusLabel, s"${listing.food.name} is collected. Thank you!")
          case Left(error) => Feedback.showError(statusLabel, error.message)

  /** Runs when Log out is clicked. */
  @FXML def logOut(): Unit = logOutAction()

  private def setUpTable(): Unit =
    fillColumn(foodColumn, listing => listing.food.name)
    fillColumn(quantityColumn, listing => listing.food.quantity.toString)
    fillColumn(collectByColumn, listing => FormText.showDateTime(listing.collectBy))
    fillColumn(statusColumn, listing => listing.status.name)
    fillColumn(charityColumn, listing => listing.pickup.map(_.charity.name).getOrElse(""))
    listingTable.items = new FilteredBuffer(listingService.listings, (listing: Listing) => listing.donor == donor)

  private def fillColumn(column: TableColumn[Listing, String], text: Listing => String): Unit =
    column.cellValueFactory = row => StringProperty(text(row.value))

/** The words this screen uses. */
object DonorController:
  private val QuantityName = "Quantity"
  private val CollectByName = "Collect-by time"
  private val NothingSelected = "Choose a listing in the table first."
