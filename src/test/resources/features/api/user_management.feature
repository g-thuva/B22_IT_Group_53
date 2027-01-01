@api @user-management @225007N
Feature: Admin User Management API
  As the store admin
  I want to list, search and filter client accounts through the API
  So that I can see and manage who uses the Client App

  Background:
    Given the following client accounts exist with password "Pass@1234":
      | username  | email             | fullName       | status   |
      | nimal_01  | nimal01@test.com  | Nimal Perera   | ACTIVE   |
      | kamala_02 | kamala02@test.com | Kamala Silva   | ACTIVE   |
      | sunil_03  | sunil03@test.com  | Sunil Fernando | INACTIVE |

  @UM-API-01
  Scenario: Verify the admin can list client users and the admin account is not included
    Given the admin is authenticated through the API
    When the admin sends a GET request to "/api/admin/users"
    Then the response status code should be 200
    And the response message should be "Users retrieved successfully"
    And every user in the response should have the role "CLIENT"
    And the user list across all pages should include "nimal_01, kamala_02, sunil_03, user"
    But the user list across all pages should not include "admin"

  @UM-API-02
  Scenario: Verify the user list is refused when no token is sent
    When a guest sends a GET request to "/api/admin/users"
    Then the response status code should be 401
    And the response message should be "Authentication required"
    And the response should not contain a data field

  @UM-API-03
  Scenario: Verify a client token cannot list the client users
    Given the client "user" with password "User@123" is authenticated through the API
    When the client sends a GET request to "/api/admin/users"
    Then the response status code should be 403
    And the response message should be "You do not have permission to access this resource"
    And the response should not contain a data field

  @UM-API-04
  Scenario: Verify the admin can search users by a partial email without matching case
    Given the admin is authenticated through the API
    When the admin sends a GET request to "/api/admin/users" with the query parameters:
      | search | KAMALA02@TEST |
    Then the response status code should be 200
    And the response message should be "Users retrieved successfully"
    And the returned users should be exactly "kamala_02"
    And the returned user "kamala_02" should have the email "kamala02@test.com"

  @UM-API-05
  Scenario: Verify the admin can filter the user list to Inactive users only
    Given the admin is authenticated through the API
    When the admin sends a GET request to "/api/admin/users" with the query parameters:
      | status | INACTIVE |
    Then the response status code should be 200
    And the response message should be "Users retrieved successfully"
    And every user in the response should have the status "INACTIVE"
    And the returned users should include "sunil_03"
    But the returned users should not include "nimal_01, kamala_02"

  Scenario Outline: Verify the user list rejects an invalid <parameter> value
    Given the admin is authenticated through the API
    When the admin sends a GET request to "/api/admin/users" with the query parameters:
      | <parameter> | <value> |
    Then the response status code should be 400
    And the response message should be "<message>"
    And the response should not contain a data field

    @UM-API-06
    Examples: page size above the maximum of 100
      | parameter | value | message                        |
      | size      | 101   | Size must be between 1 and 100 |

    @UM-API-07
    Examples: sorting by a field that is not allowed
      | parameter | value | message                                                 |
      | sortBy    | email | Invalid sortBy value. Allowed: registeredDate, username |

  @UM-API-08
  Scenario: Verify the admin can deactivate an Active client
    Given the admin is authenticated through the API
    When the admin deactivates the client "nimal_01"
    Then the response status code should be 200
    And the response message should be "User deactivated successfully."
    And the response should show the client "nimal_01" with the status "INACTIVE"
    And the client "nimal_01" should now have the status "INACTIVE" in the user list

  Scenario Outline: Verify the admin cannot give a client the status it already has
    Given the admin is authenticated through the API
    When the admin <action> the client "<username>"
    Then the response status code should be 409
    And the response message should be "<message>"
    And the response should not contain a data field
    And the client "<username>" should now have the status "<status>" in the user list

    @UM-API-09
    Examples: deactivating a client who is already Inactive
      | action      | username | message                  | status   |
      | deactivates | sunil_03 | User is already inactive | INACTIVE |

    @UM-API-11
    Examples: activating a client who is already Active
      | action    | username  | message                | status |
      | activates | kamala_02 | User is already active | ACTIVE |

  @UM-API-10
  Scenario: Verify the admin can activate an Inactive client
    Given the admin is authenticated through the API
    When the admin activates the client "sunil_03"
    Then the response status code should be 200
    And the response message should be "User activated successfully."
    And the response should show the client "sunil_03" with the status "ACTIVE"
    And the client "sunil_03" should now have the status "ACTIVE" in the user list

  @UM-API-12
  Scenario: Verify the admin account cannot be deactivated through User Management
    Given the admin is authenticated through the API
    When the admin tries to deactivate its own admin account
    Then the response status code should be 404
    And the response message should be "User not found"
    And the response should not contain a data field
    And the admin account should still be active and able to use the Admin API

  # Expected to fail until bug G53-B-14 is fixed: a newly registered client
  # cannot log in (404 "User not found"), so kamala_02 never gets a token.
  @UM-API-13 @bug @G53-B-14
  Scenario: Verify a deactivated client's existing token is rejected
    Given the client "kamala_02" with password "Pass@1234" has logged in and can open "/api/client/me"
    When the admin deactivates the client "kamala_02"
    And the client sends a GET request to "/api/client/me"
    Then the response status code should be 401
    And the response message should be "Your account is inactive. Please contact support."
