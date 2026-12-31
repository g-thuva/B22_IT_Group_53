@api @smoke
Feature: API smoke check
  Confirms the project is set up correctly and the application is reachable
  before the module test cases run.

  Scenario: Verify the application health endpoint reports that it is running
    When a guest sends a GET request to "/api/health"
    Then the response status code should be 200
    And the response message should be "Application is running"
