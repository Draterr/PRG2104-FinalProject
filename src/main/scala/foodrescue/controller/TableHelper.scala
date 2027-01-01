// Poon Chun Lok, 24134157
package foodrescue.controller

import foodrescue.model.Listing
import javafx.scene.control.TableColumn
import scalafx.Includes.*
import scalafx.beans.property.StringProperty

// ai-assisted: #18
// why: both the donor and the charity screen have listing tables, so this is written once
/** Sets up columns in the listing tables. */
object TableHelper:

  /** Tells a column which text to show for each listing. */
  def fillColumn(column: TableColumn[Listing, String], text: Listing => String): Unit =
    column.cellValueFactory = row => StringProperty(text(row.value))
