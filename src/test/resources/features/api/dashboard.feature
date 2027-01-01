@api @dashboard @225007N
Feature: Admin Dashboard summary API
  As the store admin
  I want the dashboard summary to show correct counts
  So that I can see the state of the store at a glance

  # The database is shared by the whole group, so these scenarios compare the
  # dashboard with the list APIs, or check how much a count changed, instead
  # of expecting fixed totals such as "4 users".

  Background:
    Given the following client accounts exist with password "Pass@1234":
      | username  | email             | fullName       | status   |
      | nimal_01  | nimal01@test.com  | Nimal Perera   | ACTIVE   |
      | kamala_02 | kamala02@test.com | Kamala Silva   | ACTIVE   |
      | sunil_03  | sunil03@test.com  | Sunil Fernando | INACTIVE |
    And the admin is authenticated through the API

  @DB-API-01
  Scenario: Verify the dashboard client user counts match the user list and exclude the admin
    When the admin sends a GET request to "/api/admin/dashboard/summary"
    Then the response status code should be 200
    And the response message should be "Dashboard summary retrieved successfully"
    And the dashboard "users.total" should equal the number of users in the user list with the status "ALL"
    And the dashboard "users.active" should equal the number of users in the user list with the status "ACTIVE"
    And the dashboard "users.inactive" should equal the number of users in the user list with the status "INACTIVE"
    And the dashboard "users.total" should equal "users.active" plus "users.inactive"

  @DB-API-02
  Scenario: Verify the dashboard counts only plants with quantity below 5 as low stock
    Given the current dashboard summary has been noted
    And the following plants are added to the sub-category "StockSub" under the main category "StockMain":
      | name           | price | quantity |
      | Stock Check 0  | 100   | 0        |
      | Stock Check 4  | 100   | 4        |
      | Stock Check 5  | 100   | 5        |
      | Stock Check 10 | 100   | 10       |
    When the admin sends a GET request to "/api/admin/dashboard/summary"
    Then the response status code should be 200
    And the response message should be "Dashboard summary retrieved successfully"
    And the dashboard "plants.total" should have increased by 4
    And the dashboard "plants.lowStock" should have increased by 2
