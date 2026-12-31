// Poon Chun Lok, 24134157
package foodrescue.model

// ai-assisted: #6
// why: a case class compares by value, so a charity reloaded from CSV still equals the original
/** A registered charity that claims surplus food. */
final case class Charity(override val id: Int, override val name: String, regNo: String) extends User
