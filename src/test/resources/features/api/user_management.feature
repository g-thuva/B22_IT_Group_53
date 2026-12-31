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
