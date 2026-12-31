//Poon Chun Lok, 24134157
package foodrescue.model

/** different action type */
enum ListingAction(val label: String):
  case Claim extends ListingAction("claim")
  case Cancel extends ListingAction("cancel")
  case Collect extends ListingAction("collect")
  case Expire extends ListingAction("expire")
