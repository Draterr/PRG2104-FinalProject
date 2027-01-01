// Poon Chun Lok, 24134157
package foodrescue.service

import foodrescue.model.{Listing, Status}

// ai-assisted: #14
// why: counts are worked out from the listings each time and never stored, so they can't get out of date
/** Counts listings for the dashboard charts. Each count is a name and a number, in alphabetical order. */
class AnalyticsService(listingService: ListingService):

  /** How many listings there are in each food category. */
  def countByCategory(): List[(String, Int)] =
    countNames(allListings.map(listing => listing.food.category.label))

  /** How many listings have each status. */
  def countByStatus(): List[(String, Int)] =
    countNames(allListings.map(listing => listing.status.name))

  /** How many listings each charity has claimed or collected. */
  def countByCharity(): List[(String, Int)] =
    countNames(allListings.flatMap(listing => acceptedBy(listing)))

  /** Runs `refresh` every time the listings change, so the charts stay live. */
  def onUpdate(refresh: () => Unit): Unit =
    listingService.listings.onChange(refresh())

  private def allListings: List[Listing] = listingService.listings.toList

  private def acceptedBy(listing: Listing): Option[String] = listing.status match
    case Status.Claimed(pickup) => Some(pickup.charity.name)
    case Status.Collected(pickup) => Some(pickup.charity.name)
    case Status.Available | Status.Expired => None

  private def countNames(names: List[String]): List[(String, Int)] =
    names.distinct.sorted.map(name => (name, names.count(other => other == name)))
