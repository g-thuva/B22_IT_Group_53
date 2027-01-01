@ui @user-management @225007N
Feature: Admin App - User Management page
  As the store admin
  I want to see and manage client accounts on the Users page
  So that I can control who can use the Client App

  # The clients are set up through the API before each scenario, so the
  # page always starts from the same known state.
  Background:
    Given the following client accounts exist with password "Pass@1234":
      | username  | email             | fullName       | status   |
      | nimal_01  | nimal01@test.com  | Nimal Perera   | ACTIVE   |
      | kamala_02 | kamala02@test.com | Kamala Silva   | ACTIVE   |
      | sunil_03  | sunil03@test.com  | Sunil Fernando | INACTIVE |
    And the admin is logged in to the Admin App
    And the admin opens the Users page

  @UM-UI-01
  Scenario: Verify the user list shows only client accounts with the required columns
    Then the user table should have the columns "Username, Full Name, Email, Registered Date, Status, Action"
    And the user table should be sorted by Registered Date with the newest first
    And every Registered Date in the table should be shown in the format "dd MMM yyyy"
    And the user table across all pages should include "nimal_01, kamala_02, sunil_03, user"
    But the user table across all pages should not include "admin"

  @UM-UI-02
  Scenario: Verify each client shows a status badge and the matching action
    Then the user table should show these statuses and actions:
      | username | status   | colour | action     |
      | nimal_01 | Active   | green  | Deactivate |
      | sunil_03 | Inactive | grey   | Activate   |

  @UM-UI-03
  Scenario: Verify the admin can deactivate a client after confirming
    When the admin clicks "Deactivate" for the client "nimal_01"
    Then a confirmation dialog titled "Deactivate user" should ask "Are you sure you want to deactivate nimal_01?"
    And the dialog should offer the buttons "Cancel" and "Deactivate"
    When the admin confirms the dialog
    Then the page alert should show "User deactivated successfully."
    And the client "nimal_01" should show a grey "Inactive" badge with the action "Activate"

  # Expected to fail until bug G53-B-15 is fixed: Cancel closes the dialog
  # but the client is deactivated anyway.
  @UM-UI-04 @bug @G53-B-15
  Scenario: Verify cancelling the deactivation prompt leaves the client Active
    When the admin clicks "Deactivate" for the client "kamala_02"
    And the admin cancels the dialog
    Then the confirmation dialog should be closed
    And no page alert should be shown
    And the client "kamala_02" should show a green "Active" badge with the action "Deactivate"
    And the client "kamala_02" should now have the status "ACTIVE" in the user list

  @UM-UI-05
  Scenario: Verify the admin can activate an Inactive client without a confirmation prompt
    When the admin clicks "Activate" for the client "sunil_03"
    Then no confirmation dialog should be shown
    And the page alert should show "User activated successfully."
    And the client "sunil_03" should show a green "Active" badge with the action "Deactivate"

  @UM-UI-06
  Scenario: Verify the admin can search users by a partial username without matching case
    When the admin searches the user table for "NIMAL"
    Then the user table should list exactly "nimal_01"

  @UM-UI-07
  Scenario: Verify a search with no matching user shows "No users found"
    When the admin searches the user table for "zzqq99"
    Then the user table should show no rows and the message "No users found"

  @UM-UI-08
  Scenario: Verify the admin can filter the user list by status
    Then the status filter should be set to "All"
    And the user table across all pages should include "nimal_01, kamala_02, sunil_03, user"
    When the admin filters the user table by the status "Inactive"
    Then every client in the user table should have the status "Inactive"
    And the user table across all pages should include "sunil_03"
    When the admin filters the user table by the status "Active"
    Then every client in the user table should have the status "Active"
    And the user table across all pages should include "nimal_01, kamala_02, user"
    But the user table across all pages should not include "sunil_03"

  @UM-UI-09
  Scenario: Verify the admin can sort users by Username in both directions
    When the admin sorts the user table by "Username"
    Then the user table should be sorted by Username from "A to Z"
    And the clients "kamala_02, nimal_01, sunil_03, user" should appear in that order
    When the admin sorts the user table by "Username"
    Then the user table should be sorted by Username from "Z to A"
    And the clients "user, sunil_03, nimal_01, kamala_02" should appear in that order

  # Pagination needs a second page, so clients are added until there are at
  # least 12 (the number in the test case). On a fresh database that gives
  # exactly 12: page 1 shows 1-10 and page 2 shows 11-12.
  @UM-UI-10
  Scenario: Verify the user list shows 10 users per page
    Given at least 12 client accounts exist, adding clients named "pager" with password "Pass@1234" if needed
    And the admin opens the Users page
    Then the user table should show users 1 to 10 of all clients
    When the admin goes to page 2 of the user table
    Then the user table should show users 11 to 20 of all clients
    And no client should appear on both page 1 and page 2

  @UM-UI-11
  Scenario: Verify the admin can only activate or deactivate client accounts
    Then every client row should offer exactly one action, either "Activate" or "Deactivate"
    But no client row should offer "Edit, Delete, Reset Password"

  # Expected to fail until bug G53-B-14 is fixed: kamala_02 is a newly
  # registered client, so she cannot log in to the Client App at all.
  @UM-UI-12 @bug @G53-B-14
  Scenario: Verify a logged-in client is logged out after being deactivated
    Given the client "kamala_02" with password "Pass@1234" is logged in to the Client App in a second browser
    When the admin clicks "Deactivate" for the client "kamala_02"
    And the admin confirms the dialog
    Then the page alert should show "User deactivated successfully."
    When the client opens "/client/purchases" in the second browser
    Then the second browser should be on "/client/login"
    And the second browser should show the login message "Your account is inactive. Please contact support."
