@ui @dashboard @225007N
Feature: Admin App - Dashboard
  As the store admin
  I want the dashboard to show correct summary counts and links
  So that I can see the state of the store and jump to each list

  # The database is shared, so the values are compared with the dashboard
  # summary API or with what was noted before the action, not with fixed numbers.
  Background:
    Given the following client accounts exist with password "Pass@1234":
      | username  | email             | fullName       | status   |
      | nimal_01  | nimal01@test.com  | Nimal Perera   | ACTIVE   |
      | kamala_02 | kamala02@test.com | Kamala Silva   | ACTIVE   |
      | sunil_03  | sunil03@test.com  | Sunil Fernando | INACTIVE |
    And the admin is logged in to the Admin App

  # Expected to fail until bug G53-B-16 is fixed: "View users" opens the
  # Plants page (/admin/plants) instead of /admin/users.
  @DB-UI-01 @bug @G53-B-16
  Scenario: Verify the dashboard shows all summary cards and each card links to its list page
    When the admin opens the Dashboard
    Then the dashboard should show the cards "Categories, Plants, Sales, Client Users"
    And "Dashboard" should be highlighted in the Admin navigation menu
    And each dashboard value should match the dashboard summary API:
      | value           | summary field             |
      | main-categories | categories.mainCategories |
      | sub-categories  | categories.subCategories  |
      | total-plants    | plants.total              |
      | low-stock       | plants.lowStock           |
      | total-sales     | sales.total               |
      | total-users     | users.total               |
      | active-users    | users.active              |
      | inactive-users  | users.inactive            |
    And the dashboard total revenue should match the API with two decimals and a thousands separator
    And each dashboard link should open its list page:
      | card       | label           | page              |
      | categories | View categories | /admin/categories |
      | plants     | View plants     | /admin/plants     |
      | sales      | View sales      | /admin/sales      |
      | users      | View users      | /admin/users      |

  # One Admin sale of 1500 and one Client purchase of 249.50 are made through
  # the API, then removed again after the scenario (sales, plants, categories).
  @DB-UI-02
  Scenario: Verify the dashboard revenue includes both admin sales and client purchases
    Given the current dashboard summary has been noted
    And the following plants are added to the sub-category "SalesSub" under the main category "SalesMain":
      | name           | price  | quantity |
      | Revenue Admin  | 1500   | 5        |
      | Revenue Client | 249.50 | 5        |
    And the admin sells 1 of the plant "Revenue Admin"
    And the client "user" with password "User@123" buys 1 of the plant "Revenue Client"
    When the admin opens the Dashboard
    Then the dashboard "total-sales" should show the noted "sales.total" plus 2
    And the dashboard total revenue should show the noted revenue plus "1749.50"

  @DB-UI-03
  Scenario: Verify the dashboard client counts update after a client is deactivated
    Given the admin opens the Dashboard
    And the Client Users counts on the dashboard have been noted
    When the admin opens the Users page
    And the admin clicks "Deactivate" for the client "nimal_01"
    And the admin confirms the dialog
    Then the page alert should show "User deactivated successfully."
    When the admin opens the Dashboard
    Then the dashboard "total-users" should have changed by 0
    And the dashboard "active-users" should have changed by -1
    And the dashboard "inactive-users" should have changed by 1
    And the dashboard "total-users" should equal the number of clients with the status "ALL"
