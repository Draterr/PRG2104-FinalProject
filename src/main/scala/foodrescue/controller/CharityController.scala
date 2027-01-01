// Poon Chun Lok, 24134157
package foodrescue.controller

import foodrescue.controller.TableHelper.fillColumn
import foodrescue.model.{Category, Charity, Listing}
import foodrescue.service.ListingService
import javafx.fxml.FXML
import javafx.scene.control.{ComboBox, DatePicker, Label, Spinner, TableColumn, TableView, TextField}
import scala.compiletime.uninitialized
import scalafx.Includes.*
import scalafx.collections.ObservableBuffer
import scalafx.collections.transformation.FilteredBuffer

// ai-assisted: #18
// why: the search rules stay in ListingService.browse, and this only runs it again when a filter or a listing changes
/** Runs Charity.fxml, where a charity finds food, claims it, and cancels claims. */
class CharityController(
    charity: Charity,
    listingService: ListingService,
    openDashboardAction: () => Unit,
    logOutAction: () => Unit
):
  import CharityController.*

  @FXML private var greetingLabel: Label = uninitialized
  @FXML private var statusLabel: Label = uninitialized
  @FXML private var searchField: TextField = uninitialized
  @FXML private var minQuantitySpinner: Spinner[Int] = uninitialized
  @FXML private var categoryBox: ComboBox[String] = uninitialized
  @FXML private var availableTable: TableView[Listing] = uninitialized
  @FXML private var foodColumn: TableColumn[Listing, String] = uninitialized
  @FXML private var quantityColumn: TableColumn[Listing, String] = uninitialized
  @FXML private var categoryColumn: TableColumn[Listing, String] = uninitialized
  @FXML private var donorColumn: TableColumn[Listing, String] = uninitialized
  @FXML private var addressColumn: TableColumn[Listing, String] = uninitialized
  @FXML private var collectByColumn: TableColumn[Listing, String] = uninitialized
  @FXML private var pickupDate: DatePicker = uninitialized
  @FXML private var pickupTime: TextField = uninitialized
  @FXML private var claimTable: TableView[Listing] = uninitialized
  @FXML private var claimedFoodColumn: TableColumn[Listing, String] = uninitialized
  @FXML private var claimedQuantityColumn: TableColumn[Listing, String] = uninitialized
  @FXML private var claimedAddressColumn: TableColumn[Listing, String] = uninitialized
  @FXML private var pickupColumn: TableColumn[Listing, String] = uninitialized
  @FXML private var statusColumn: TableColumn[Listing, String] = uninitialized

  private val listingUpdates = listingService.listings.onChange(search())

  /** FXMLLoader runs this once, after it has filled in the fields above. */
  @FXML def initialize(): Unit =
    greetingLabel.text.value = s"Hello, ${charity.name}"
    setUpAvailableTable()
    setUpClaimTable()
    setUpFilters()
    search()

  /** Runs when Clear filters is clicked. */
  @FXML def clearFilters(): Unit =
    searchField.clear()
    minQuantitySpinner.getValueFactory.setValue(NoMinimum)
    categoryBox.value = AnyCategory

  /** Runs when Claim is clicked. */
  @FXML def claim(): Unit =
    Option(availableTable.selectionModel.value.getSelectedItem) match
      case None => Feedback.showError(statusLabel, NothingToClaim)
      case Some(selected) =>
        val result =
          for
            time <- FormText.readDateTime(PickupName, Option(pickupDate.value.value), pickupTime.text.value)
            listing <- listingService.claim(selected.id, charity, time)
          yield listing
        result match
          case Right(listing) => Feedback.showSuccess(statusLabel, s"You claimed ${listing.food.name}.")
          case Left(error) => Feedback.showError(statusLabel, error.message)

  /** Runs when Cancel claim is clicked. */
  @FXML def cancelClaim(): Unit =
    Option(claimTable.selectionModel.value.getSelectedItem) match
      case None => Feedback.showError(statusLabel, NothingToCancel)
      case Some(selected) =>
        listingService.cancel(selected.id, charity) match
          case Right(listing) => Feedback.showSuccess(statusLabel, s"Your claim on ${listing.food.name} is cancelled.")
          case Left(error) => Feedback.showError(statusLabel, error.message)

  /** Runs when Dashboard is clicked. */
  @FXML def openDashboard(): Unit = openDashboardAction()

  // why: without the cancel, this screen would keep searching in the background after the charity has left
  /** Runs when Log out is clicked. */
  @FXML def logOut(): Unit =
    listingUpdates.cancel()
    logOutAction()

  private def setUpFilters(): Unit =
    categoryBox.items = ObservableBuffer.from(AnyCategory :: Category.values.toList.map(_.label))
    categoryBox.value = AnyCategory
    searchField.text.onChange(search())
    minQuantitySpinner.value.onChange(search())
    categoryBox.value.onChange(search())

  private def setUpAvailableTable(): Unit =
    fillColumn(foodColumn, listing => listing.food.name)
    fillColumn(quantityColumn, listing => listing.food.quantity.toString)
    fillColumn(categoryColumn, listing => listing.food.category.label)
    fillColumn(donorColumn, listing => listing.donor.name)
    fillColumn(addressColumn, listing => listing.address)
    fillColumn(collectByColumn, listing => FormText.showDateTime(listing.collectBy))

  private def setUpClaimTable(): Unit =
    fillColumn(claimedFoodColumn, listing => listing.food.name)
    fillColumn(claimedQuantityColumn, listing => listing.food.quantity.toString)
    fillColumn(claimedAddressColumn, listing => listing.address)
    fillColumn(pickupColumn, listing => listing.pickup.map(pickup => FormText.showDateTime(pickup.time)).getOrElse(""))
    fillColumn(statusColumn, listing => listing.status.name)
    claimTable.items = new FilteredBuffer(listingService.listings, (listing: Listing) => isMine(listing))

  private def isMine(listing: Listing): Boolean = listing.pickup.exists(pickup => pickup.charity == charity)

  // why: "Any category" matches no label, so find gives None, which browse takes as every category
  /** Shows the available listings that fit the filters. */
  private def search(): Unit =
    val category = Category.values.find(_.label == categoryBox.value.value)
    val found = listingService.browse(searchField.text.value, minQuantitySpinner.value.value, category)
    availableTable.items = ObservableBuffer.from(found)

/** The words and numbers this screen uses. */
object CharityController:
  private val NoMinimum = 0
  private val AnyCategory = "Any category"
  private val PickupName = "Pickup time"
  private val NothingToClaim = "Choose some food in the table first."
  private val NothingToCancel = "Choose one of your claims first."
