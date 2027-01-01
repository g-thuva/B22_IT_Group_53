@api @client-registration @224014B @student224014B
Feature: Client registration through the public API
  A guest can register only an active Client. Errors identify the invalid fields.

  Background:
    Given a fresh valid registration

  @REG-API-01 @registration-smoke @registration
  Scenario: REG-API-01 Verify a guest can register a new client with all fields
    When the guest posts the registration
    Then registration returns 201 and "Registration successful. Please log in."
    And the returned account matches the submitted details with role "CLIENT" and status "ACTIVE"

  @REG-API-02 @registration
  Scenario: REG-API-02 Verify the API reports all missing fields for an empty JSON object
    When the guest posts an empty registration object
    Then registration returns 400 and "Validation failed"
    And the registration error map contains exactly
      | fullName        | Full name is required        |
      | email           | Email is required            |
      | username        | Username is required         |
      | password        | Password is required         |
      | confirmPassword | Please confirm your password |

  @registration
  Scenario Outline: REG-API-<id> Verify the application rejects <condition>
    Given the registration field "<field>" is "<value>"
    When the guest posts the registration
    Then registration returns 400 and "Validation failed"
    And the only API registration error is "<field>" with "<message>"

    @REG-API-03
    Examples: Full name
      | id | condition            | field    | value | message                                       |
      | 03 | a one-character name | fullName | A     | Full name must be between 2 and 50 characters |
    @REG-API-04
    Examples: Short username
      | id | condition          | field    | value | message                                      |
      | 04 | a 3-character name | username | ab1   | Username must be between 4 and 20 characters |
    @REG-API-05
    Examples: Character set
      | id | condition                | field    | value    | message                                                         |
      | 05 | a hyphen in the username | username | saman-03 | Username can only contain letters, numbers and underscores |
    @REG-API-06
    Examples: Email format
      | id | condition           | field | value      | message                            |
      | 06 | a missing email TLD | email | kasun@test | Please enter a valid email address |
    @REG-API-07
    Examples: Email length
      | id | condition             | field | value         | message                              |
      | 07 | a 101-character email | email | a*92@test.com | Email must not exceed 100 characters |
    @REG-API-10
    Examples: Password confirmation
      | id | condition           | field           | value      | message                |
      | 10 | a different confirmation | confirmPassword | Amal@12345 | Passwords do not match |

  @registration
  Scenario Outline: REG-API-<id> Verify the application rejects a password <condition>
    Given both registration passwords are "<value>"
    When the guest posts the registration
    Then registration returns 400 and "Validation failed"
    And the only API registration error is "password" with "<message>"
    @REG-API-08
    Examples: Missing uppercase
      | id | condition                  | value     | message                                                                      |
      | 08 | without an uppercase letter | dilan1234 | Password must contain at least one uppercase letter, one lowercase letter and one number |
    @REG-API-09
    Examples: Below minimum length
      | id | condition          | value   | message                                      |
      | 09 | of seven characters | Dil1234 | Password must be between 8 and 20 characters |

  @registration
  Scenario Outline: REG-API-<id> Verify the application rejects duplicate <field> regardless of case
    Given a separate active registration exists
    And its "<field>" is reused in uppercase
    When the guest posts the registration
    Then registration returns 409 and "Validation failed"
    And the only API registration error is "<field>" with "<message>"
    @REG-API-11
    Examples: Duplicate username
      | id | field    | message                   |
      | 11 | username | Username is already taken |
    @REG-API-12
    Examples: Duplicate email
      | id | field | message                     |
      | 12 | email | Email is already registered |

  @REG-API-13 @registration
  Scenario: REG-API-13 Verify the API reserves the existing Admin username
    Given the registration uses the configured Admin username
    When the guest posts the registration
    Then registration returns 409 and "Validation failed"
    And the only API registration error is "username" with "Username is already taken"

  @REG-API-14 @registration
  Scenario: REG-API-14 Verify an extra role field cannot create an Admin
    Given the registration field "role" is "ADMIN"
    When the guest posts the registration
    Then registration returns 201 and "Registration successful. Please log in."
    And the returned account matches the submitted details with role "CLIENT" and status "ACTIVE"

  @REG-API-15 @registration
  Scenario: REG-API-15 Verify the API removes surrounding spaces from the name, email and username
    Given the registration field "fullName" is " Ravi Silva "
    And the registration field "email" is " ravi09_{{id}}@test.com "
    And the registration field "username" is " ravi_09_{{id}} "
    When the guest posts the registration
    Then registration returns 201 and "Registration successful. Please log in."
    And the returned account matches the submitted details with role "CLIENT" and status "ACTIVE"

  @REG-API-16 @registrationRegression @G53-B-14
  Scenario: REG-API-16 Verify a newly registered active client can sign in immediately
    When the guest posts the registration
    Then registration creates an active client with HTTP 201
    When that client immediately logs in with the same credentials
    Then the client login returns HTTP 200 with "Login successful" and a non-empty token
