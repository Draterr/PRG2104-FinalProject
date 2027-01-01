// Poon Chun Lok, 24134157
package foodrescue.controller

import foodrescue.service.AnalyticsService
import javafx.fxml.FXML
import javafx.scene.chart.{BarChart, XYChart}
import javafx.scene.control.Label
import scala.compiletime.uninitialized
import scalafx.Includes.*

// ai-assisted: #20
// why: AnalyticsService says when something changed, so no other screen needs to know the charts exist
/** Runs Dashboard.fxml, which shows live counts of every listing. */
class DashboardController(analytics: AnalyticsService):
  import DashboardController.*

  @FXML private var totalLabel: Label = uninitialized
  @FXML private var availableLabel: Label = uninitialized
  @FXML private var claimedLabel: Label = uninitialized
  @FXML private var collectedLabel: Label = uninitialized
  @FXML private var expiredLabel: Label = uninitialized
  @FXML private var categoryChart: BarChart[String, Number] = uninitialized
  @FXML private var charityChart: BarChart[String, Number] = uninitialized

  // A series is the set of bars in one chart
  private val categoryBars = XYChart.Series[String, Number]()
  private val charityBars = XYChart.Series[String, Number]()

  /** FXMLLoader runs this once, after it has filled in the fields above. */
  @FXML def initialize(): Unit =
    categoryChart.data.value.add(categoryBars)
    charityChart.data.value.add(charityBars)
    refresh()
    analytics.onUpdate(() => refresh())

  private def refresh(): Unit =
    val statusCounts = analytics.countByStatus()
    val total = statusCounts.map((_, count) => count).sum
    totalLabel.text.value = if total == 0 then NoListings else s"Listings so far: $total"
    showStatusNumbers(statusCounts.toMap)
    showCounts(categoryChart, categoryBars, analytics.countByCategory())
    showCounts(charityChart, charityBars, analytics.countByCharity())

  // ai-assisted: #22
  // why: a status with no listings is missing from the counts, so it is shown as 0
  private def showStatusNumbers(counts: Map[String, Int]): Unit =
    availableLabel.text.value = counts.getOrElse(AvailableName, 0).toString
    claimedLabel.text.value = counts.getOrElse(ClaimedName, 0).toString
    collectedLabel.text.value = counts.getOrElse(CollectedName, 0).toString
    expiredLabel.text.value = counts.getOrElse(ExpiredName, 0).toString

  // why: the number is part of each bar's name, so people can read it without guessing from the height
  private def showCounts(
      chart: BarChart[String, Number], bars: XYChart.Series[String, Number], counts: List[(String, Int)]): Unit =
    val newBars = counts.map((name, count) => XYChart.Data[String, Number](s"$name: $count", count))
    bars.data.value.setAll(newBars*)
    // why: the bars share a fixed amount of empty space, because JavaFX makes one or two bars very wide
    chart.categoryGap.value = TotalGap / counts.size.max(1)

/** The words and numbers this screen uses. The status names must match each status's `name`. */
object DashboardController:
  private val TotalGap = 140.0
  private val NoListings = "No listings yet. The numbers fill in when a donor posts food."
  private val AvailableName = "Available"
  private val ClaimedName = "Claimed"
  private val CollectedName = "Collected"
  private val ExpiredName = "Expired"
