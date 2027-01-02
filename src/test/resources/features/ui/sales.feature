@ui @sales @224165L
Feature: Admin sales and stock management
  As an admin I want to review sales and keep inventory accurate when selling or deleting a sale.

  # The guest case deliberately starts without the Admin login.
  @SALE-UI-15
  Scenario: Verify a guest opening Sell Plant is redirected to Admin Login
    When the browser opens "/admin/sales/new"
    Then the browser should be on "/admin/login"
    And the admin login form should be visible to the sales guest

  Rule: An authenticated admin manages sales
    Background:
      Given the admin is logged in to the Admin App
      And the sales inventory contains these plants:
        | name               | price | quantity |
        | Aloe Vera          | 12.50 | 4        |
        | Monstera Deliciosa | 45.00 | 8        |
        | Dry Bonsai         | 30.00 | 0        |

    @SALE-UI-01
    Scenario: Verify the first ten sales, customer labels, dates, prices and newest-first pagination
      Given the sales inventory contains these plants:
        | name       | price   | quantity |
        | Date Palm  | 1500.00 | 12       |
      And 12 alternating Admin and Client sales of "Date Palm" exist
      When the browser opens "/admin/sales"
      Then the sales columns should be "Plant, Quantity, Total price, Sold date, Customer, Actions"
      And the latest 10 sales should match the recorded sales in descending order with local dates and formatted totals
      And the second sales page should contain the remaining 2 recorded sales

    @SALE-UI-02
    Scenario: Verify search by admin finds sales entered by the admin
      Given an Admin sale and a Client purchase exist for "Monstera Deliciosa"
      When the browser opens "/admin/sales"
      And the admin searches sales for "admin"
      Then the matching sales should show only "Admin" badges

    @SALE-UI-03
    Scenario: Verify a search with no matches clears the rows and summary
      Given the admin sells 1 of the plant "Monstera Deliciosa"
      When the browser opens "/admin/sales"
      And the admin searches sales for "NoSaleMatch99"
      Then the sales list should show "No sales found" with no records or summary

    @SALE-UI-04
    Scenario: Verify selecting Client immediately filters sales to client purchases
      Given an Admin sale and a Client purchase exist for "Monstera Deliciosa"
      When the browser opens "/admin/sales"
      And the admin chooses "Client" from the customer types "All, Admin, Client"
      Then only client purchases with customer usernames should appear

    @SALE-UI-05
    Scenario: Verify both Sri Lanka date boundaries are inclusive on the Sales list
      Given the following sales exist at UTC times for "Monstera Deliciosa":
        | instant              | displayed in range |
        | 2026-11-19T18:29:00Z | excluded           |
        | 2026-11-19T18:30:00Z | 20 Nov 2026, 00:00 |
        | 2026-11-21T08:00:00Z | 21 Nov 2026, 13:30 |
        | 2026-11-22T18:29:00Z | 22 Nov 2026, 23:59 |
        | 2026-11-22T18:30:00Z | excluded           |
      When the browser opens "/admin/sales"
      And the admin filters sales from "2026-11-20" to "2026-11-22"
      Then only the prepared sales within the inclusive local dates should appear

    @SALE-UI-06
    Scenario: Verify an inverted sales date range preserves the current results
      Given the admin sells 1 of the plant "Monstera Deliciosa"
      When the browser opens "/admin/sales"
      And the admin filters sales from "2026-11-25" to "2026-11-20"
      Then the Sold to error should read '"Sold to" must be on or after "Sold from"' and preserve the results

    @SALE-UI-07
    Scenario: Verify changing a plant price preserves the historical sale total
      Given the sales inventory contains these plants:
        | name         | price | quantity |
        | Rubber Plant | 30.00 | 10       |
      And the admin sells 2 of the plant "Rubber Plant"
      When the admin edits the price of "Rubber Plant" to "50.00" in the Plants form
      And the browser opens "/admin/sales"
      Then the existing sale for "Rubber Plant" should still show a total of "60.00"

    @SALE-UI-08
    Scenario: Verify the sell form lists only available plants in name order
      When the browser opens "/admin/sales/new"
      Then the sales plant options should start with "Select a plant" and list all available plants alphabetically
      And the sale quantity should start empty

    @SALE-UI-09
    Scenario: Verify selling a plant previews the total and deducts inventory
      When the browser opens "/admin/sales/new"
      And the admin selects "Monstera Deliciosa" and enters sale quantity "3"
      Then the sale preview should read "Unit price 45.00 × 3 = Total 135.00"
      When the admin submits the sale
      Then the browser should be on "/admin/sales"
      And the page alert should show "Sale completed successfully"
      And the newest Admin sale should show "Monstera Deliciosa" with quantity 3 and total "135.00"
      And the stock of sales plant "Monstera Deliciosa" should be 5

    @SALE-UI-10
    Scenario: Verify submitting an empty Sell Plant form displays both mandatory errors
      When the browser opens "/admin/sales/new"
      And the admin submits the sale
      Then the sale form should show "Plant is required" and "Quantity is required"
      And the browser should be on "/admin/sales/new"

    Scenario Outline: Verify Sell Plant rejects <reason> and preserves stock
      When the browser opens "/admin/sales/new"
      And the admin selects "<plant>" and enters sale quantity "<quantity>"
      And the admin submits the sale
      Then the sale quantity error should be "<error>"
      And the browser should be on "/admin/sales/new"
      And the stock of sales plant "<plant>" should be <stock>

      @SALE-UI-11
      Examples: Decimal quantity
        | reason             | plant     | quantity | error                           | stock |
        | a decimal quantity | Aloe Vera | 1.5      | Quantity must be a whole number | 4     |

      @SALE-UI-12
      Examples: Insufficient stock
        | reason         | plant     | quantity | error                           | stock |
        | excess stock   | Aloe Vera | 5        | Only 4 items available in stock | 4     |

    @SALE-UI-13
    Scenario: Verify cancelling a sale preserves inventory and the sales count
      Given the sales count is recorded
      When the browser opens "/admin/sales/new"
      And the admin selects "Monstera Deliciosa" and enters sale quantity "2"
      And the admin cancels the sale form
      Then the browser should be on "/admin/sales"
      And the sales count should be unchanged
      And the stock of sales plant "Monstera Deliciosa" should be 8

    @SALE-UI-14
    Scenario: Verify confirming sale deletion removes the row and restores stock
      Given the admin sells 3 of the plant "Monstera Deliciosa"
      And the stock of sales plant "Monstera Deliciosa" should be 5
      When the browser opens "/admin/sales"
      And the admin requests deletion of the sale for "Monstera Deliciosa"
      Then the sale confirmation for "Monstera Deliciosa" should ask 'Are you sure you want to delete the sale of 3 × "{plant}" to Admin? The quantity will be returned to stock.'
      And the dialog should offer the buttons "Cancel" and "Delete"
      When the admin confirms the dialog
      Then the page alert should show "Sale deleted successfully"
      And the deleted sale should disappear and "Monstera Deliciosa" should show stock 8 on the Plants page
