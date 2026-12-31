// Poon Chun Lok, 24134157
package foodrescue.model

// ai-assisted: #7
// why: a fixed list means a misspelt category won't compile, and the filter and charts share the same names
/** The kind of food in a listing. The label is the text shown to users. */
enum Category(val label: String):
  case Bakery extends Category("Bakery")
  case Produce extends Category("Produce")
  case CookedMeal extends Category("Cooked meal")
