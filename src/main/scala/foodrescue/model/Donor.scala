// Poon Chun Lok, 24134157
package foodrescue.model

// ai-assisted: #8
// why: a case class compares by value, so a donor reloaded from CSV still equals the original
/** A restaurant or market that posts surplus food. The address is where it is based. */
final case class Donor(override val id: Int, override val name: String, address: String) extends User
