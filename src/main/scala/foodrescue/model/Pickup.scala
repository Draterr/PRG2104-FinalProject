// Poon Chun Lok, 24134157
package foodrescue.model

import java.time.LocalDateTime

// ai-assisted: #6
// why: charity and time always travel together, so a claim can't have one without the other
/** Which charity is collecting a listing, and when. */
final case class Pickup(charity: Charity, time: LocalDateTime)
