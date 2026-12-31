@ui @smoke
Feature: UI smoke check
  Confirms the browser opens and the default Admin can sign in
  before the module test cases run.

  Scenario: Verify the default admin can sign in to the Admin App
    Given the admin is logged in to the Admin App
    Then the browser should be on "/admin/dashboard"
    And "Dashboard" should be highlighted in the Admin navigation menu
