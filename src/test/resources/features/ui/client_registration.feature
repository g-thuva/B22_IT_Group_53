@ui @client-registration @224014B @student224014B @registration
Feature: Client Registration page
  Guests can create an account. Logged-in clients return to the catalog.

  Background:
    Given a fresh valid registration

  @REG-UI-01 @registration-smoke
  Scenario: REG-UI-01 Verify the page displays all required fields, guidance and login link
    When a guest opens registration
    Then the registration page shows "Create an account" and five mandatory fields
    And the registration page offers "Already have an account? Log in"

  @REG-UI-02 @registration-smoke
  Scenario: REG-UI-02 Verify a successful signup redirects to Login without signing in
    Given a guest opens registration
    And the registration field "fullName" is "Nadee Fernando"
    And the registration field "username" is "nadee_20_{{id}}"
    And the registration field "email" is "nadee20_{{id}}@test.com"
    And both registration passwords are "Nadee@123"
    When the guest submits the registration form
    Then the guest reaches login with "Registration successful. Please log in."

  @REG-UI-03
  Scenario: REG-UI-03 Verify the page shows all five required messages on an empty form
    Given a guest opens registration
    When the guest submits the blank registration form
    Then the visible registration errors are exactly
      | fullName        | Full name is required        |
      | email           | Email is required            |
      | username        | Username is required         |
      | password        | Password is required         |
      | confirmPassword | Please confirm your password |

  Scenario Outline: REG-UI-<id> Verify the application rejects <condition> with one field error
    Given a guest opens registration
    And the registration field "<field>" is "<value>"
    When the guest submits the registration form
    Then the only visible registration error is "<field>" with "<message>"
    @REG-UI-04
    Examples: Full name maximum
      | id | condition            | field    | value | message                                       |
      | 04 | a 51-character name  | fullName | A*51  | Full name must be between 2 and 50 characters |
    @REG-UI-05
    Examples: Username maximum
      | id | condition               | field    | value | message                                      |
      | 05 | a 21-character username | username | u*21  | Username must be between 4 and 20 characters |
    @REG-UI-08
    Examples: Short top-level domain
      | id | condition          | field | value        | message                            |
      | 08 | a one-letter TLD   | email | kasun@test.c | Please enter a valid email address |
    @REG-UI-15
    Examples: Length must take precedence over character validation
      | id | condition                         | field    | value | message                                      |
      | 15 | a short username with a hyphen    | username | a-    | Username must be between 4 and 20 characters |

  @REG-UI-06
  Scenario: REG-UI-06 Verify the page accepts a unique username exactly 20 characters long
    Given a guest opens registration
    And the registration field "username" is "u*12{{id}}"
    And the registration field "email" is "u20_{{id}}@test.com"
    When the guest submits the registration form
    Then the guest reaches login with "Registration successful. Please log in."

  @REG-UI-07
  Scenario: REG-UI-07 Verify the page trims spaces surrounding a valid email
    Given a guest opens registration
    And the registration field "email" is " tharu21_{{id}}@test.com "
    And the registration field "username" is "tharu_21_{{id}}"
    When the guest submits the registration form
    Then the guest reaches login with "Registration successful. Please log in."

  Scenario Outline: REG-UI-<id> Verify the application rejects a password <condition>
    Given a guest opens registration
    And both registration passwords are "<value>"
    When the guest submits the registration form
    Then the only visible registration error is "password" with "<message>"
    @REG-UI-09
    Examples: Password complexity
      | id | condition        | value    | message                                                                                 |
      | 09 | without a number | Password | Password must contain at least one uppercase letter, one lowercase letter and one number |
    @REG-UI-10
    Examples: Password length
      | id | condition             | value                 | message                                      |
      | 10 | of 21 characters      | Pass1234aaaaaaaaaaaaa | Password must be between 8 and 20 characters |

  @REG-UI-11
  Scenario: REG-UI-11 Verify the form requires confirmation of a valid password
    Given a guest opens registration
    And the registration field "password" is "Dilan@123"
    And the registration field "confirmPassword" is ""
    When the guest submits the registration form
    Then the only visible registration error is "confirmPassword" with "Please confirm your password"

  @REG-UI-12
  Scenario: REG-UI-12 Verify the form masks only the two password fields
    Given a guest opens registration
    And both registration passwords are "Dilan@123"
    When the guest fills in the registration form
    Then registration masks both passwords and shows the other values as text

  @REG-UI-13
  Scenario: REG-UI-13 Verify the application retains the username of a deactivated client
    Given a separate active registration exists
    And the administrator deactivates that test account
    And the registration uses its inactive username
    And a guest opens registration
    When the guest submits the registration form
    Then the only visible registration error is "username" with "Username is already taken"

  @REG-UI-14
  Scenario: REG-UI-14 Verify a signed-in client opening registration is redirected to the catalog
    Given the configured existing client is signed in
    When the signed-in client requests registration
    Then the catalog is shown instead of the registration form
