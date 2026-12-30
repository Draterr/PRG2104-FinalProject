# Design Doc

## Architecture
### Model
- Code that interacts with the csv file
### View
- Code that alters how the UI changes and look
### Controller
- Code that sits between the model and view, the middleman between the two

## Features
- Analytics dashboard - shows the food type that is most common, the stages most food are in and which charity has accepted the most food
- post surplus food - fill in a short form with the food type, name , quantity, category, pickup address and collect by line
- browse and filter - users can browse the food surplus listings, and they can filter by different criteria like name, quantity, category, etc
- claim and schedule pickup - charity can claim a food surplus and schedule with the supplier
- status tracking - users can track the status of a listing, available → Claimed → Collected or Expired

## Key classes and Abstractions
- User Abstract Class
- Charity sub Class (User)
- Donor sub Class (User)
- Admin sub Class (User)
- Food Case class
- Pickup Case Class
- Listing Case Class
- Status Sealed trait
- Category sealed trait

## State Pattern
- Available (When the listing is available to be claimed)
- Claimed (When the listing has been claimed by a charity)
- Collected (When the claimed listing has been collected)
- Expired (When a listing has expired)
- By using a sealed trait, this ensures the compiler know the states that are available and when a new state is added minimal lines of code  need to be changed

## Trade off
- Right now since the listing can only be claimed or unclaimed, a charity might only need 20 units but have to take all 50 now
- Pick up is now stored in status not listing, so we have to pattern match on the status before we can find the pickup