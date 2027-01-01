// Poon Chun Lok, 24134157
package foodrescue.controller

import foodrescue.model.Category
import javafx.util.StringConverter

// ai-assisted: #17
// why: a ComboBox shows toString by default, which would be "CookedMeal" and not the label "Cooked meal"
/** Tells a ComboBox how to show a category. */
class CategoryConverter extends StringConverter[Category]:

  // why: JavaFX calls this with nothing chosen too, and Option turns that into an empty box
  override def toString(category: Category): String = Option(category).map(_.label).getOrElse("")

  // why: JavaFX only needs this when users can type in the box, and ours only lets them choose
  override def fromString(label: String): Category =
    Category.values.find(_.label == label).getOrElse(Category.values.head)
