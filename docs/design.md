# Design Doc
Date: 30/12/2026
Time: 21:05:17
Revised: 31/12/2026


## Architecture
Requests go: View → Controller → Service → Model.
The service then saves through the repository.

### View
- FXML files that define what each screen looks like
- Contains no logic

### Controller
- One controller per FXML view, named after it (`Login.fxml` → `LoginController`)
- Reads user input, calls a service and shows the result or error
- Never touches the CSV files

### Service
- Carries out actions such as posting, claiming and filtering
- Holds the users and listings in an `ObservableBuffer`, so tables and charts update when the data changes
- The `service.csv` package has the only code that reads and writes CSV files

### Model
- The data and its rules, such as `Listing`, `Food` and `Status`
- Contains the `Repository[T]` trait, which says what can be loaded and saved
- No file IO and no UI code

## Features
- **Post surplus food** - donors fill in a short form with the food name, quantity, category, pickup address and collect-by time
- **Browse and filter** - users can browse surplus listings and filter them by name, quantity and category
- **Claim and schedule pickup** - a charity claims a listing and picks a collection time before the collect-by time
- **Status tracking** - users can follow a listing from Available → Claimed → Collected, or see that it Expired
- **Analytics dashboard** - live status counts, and live charts showing listings per food category and listings accepted per charity

## Key Classes and Abstractions
### Model
- `User` - abstract class
- `Charity`, `Donor` - subclasses of `User`
- `Food`, `Pickup`, `Listing` - case classes
- `Status` - sealed trait, implemented by `Available`, `Claimed`, `Collected` and `Expired`
- `Category` - enum
- `Repository[T]` - trait for loading and saving

### Service
- `UserService` - login and registration
- `ListingService` - posting, browsing, claiming, cancelling, collecting and expiring
- `AnalyticsService` - counts for the dashboard charts
- `CsvUserRepository`, `CsvListingRepository` - implement `Repository[T]`

### Controller
- `LoginController`, `DonorController`, `CharityController`, `DashboardController`

## State Pattern
Each state defines its own allowed moves. The `Status` trait refuses everything else by default.

| State | claim | cancel | collect | expire |
|---|---|---|---|---|
| Available | → Claimed | refused | refused | → Expired |
| Claimed | refused | → Available | → Collected | → Expired |
| Collected | refused | refused | refused | refused |
| Expired | refused | refused | refused | refused |

- Cancelling makes the listing available to other charities again
- A claimed listing expires if it is not collected by the collect-by time
- Because `Status` is sealed, the compiler knows every state and can warn us when a pattern match misses one
- Sealed Trait allows the compiler to check at compile time a set number of cases, preventing external implementation

## Trade-offs
- **Claiming a whole listing:** this keeps the logic simple and stops two charities claiming the same food. The cost is that a charity needing 20 units must take all 50.
- **Storing `Pickup` in `Status`:** a listing can't be claimed without a pickup, and an available one can't have a pickup by mistake. The cost is that we must pattern match on the status to reach the pickup.