// Poon Chun Lok, 24134157
package foodrescue.model

import foodrescue.model.AppError.InvalidOperation

// ai-assisted: #6
// why: every move is refused here by default, so each state only writes the moves it allows
/** The stage a listing is at (State pattern). A move returns the next status, or an error if refused. */
sealed trait Status:
  private val claimedStatus = "claim"
  private val cancelStatus = "cancel"
  private val collectStatus= "collect"
  private val expireStatus = "expire"
  /** Name shown to users and used in error messages. */
  def name: String

  /** A charity reserves the listing. */
  def claim(pickup: Pickup): Either[AppError, Status] = refuse(claimedStatus)

  /** The charity gives up its claim. */
  def cancel(): Either[AppError, Status] = refuse(cancelStatus)

  /** The food has been picked up. */
  def collect(): Either[AppError, Status] = refuse(collectStatus)

  /** The collect-by time has passed. */
  def expire(): Either[AppError, Status] = refuse(expireStatus)

  private def refuse(action: String): Either[AppError, Status] =
    Left(InvalidOperation(action, name))

/** The four states a listing can be in. */
object Status:

  /** Posted and waiting for a charity. */
  case object Available extends Status:
    override def name: String = "Available"
    override def claim(pickup: Pickup): Either[AppError, Status] = Right(Claimed(pickup))
    override def expire(): Either[AppError, Status] = Right(Expired)

  /** Reserved by a charity, but not collected yet. */
  final case class Claimed(pickup: Pickup) extends Status:
    override def name: String = "Claimed"
    override def cancel(): Either[AppError, Status] = Right(Available)
    override def collect(): Either[AppError, Status] = Right(Collected(pickup))
    override def expire(): Either[AppError, Status] = Right(Expired)

  /** Picked up. Final, so every move is refused. */
  final case class Collected(pickup: Pickup) extends Status:
    override def name: String = "Collected"

  /** Not collected in time. Final, so every move is refused. */
  case object Expired extends Status:
    override def name: String = "Expired"
