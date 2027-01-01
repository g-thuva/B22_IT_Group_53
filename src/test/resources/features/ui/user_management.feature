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
