// Poon Chun Lok, 24134157
package foodrescue.model

// ai-assisted: #6
// why: charities and donors share an id and a name, so both are declared once here
/** Anyone who can log in. */
abstract class User:
  /** Unique number for this user. */
  def id: Int

  /** Name shown on screen. */
  def name: String
