@api @plant-management @224199T
Feature: Admin Plant Management API
  As the store administrator
  I want to create, list, filter, update, and delete plants through the Admin API
  So that plant inventory data and business rules are enforced accurately

  Background:
    Given the admin is authenticated through the API

  @PLANT-API-01
  Scenario: Verify admin can add a plant with valid details and two-decimal price formatting
    Given the plant category "Indoor" has the sub-category "Succulents"
    And no plant named "Jade Plant" exists in the inventory
    When the admin creates a plant named "Jade Plant" under sub-category "Succulents" with price "25.5" and quantity "10"
    Then the response status code should be 201
    And the plant API response success flag should be true
    And the response message should be "Plant created successfully"
    And the plant response data should match name "Jade Plant" under sub-category "Succulents" with two-decimal price "25.50", quantity 10 and lowStock false

  @PLANT-API-02
  Scenario: Verify adding a plant with an empty JSON body returns required errors for all fields
    When the admin sends an empty JSON body to create a plant
    Then the response status code should be 400
    And the plant API response success flag should be false
    And the response message should be "Validation failed"
    And the response should have the field error "name" with message "Plant name is required"
    And the response should have the field error "categoryId" with message "Category is required"
    And the response should have the field error "price" with message "Price is required"
    And the response should have the field error "quantity" with message "Quantity is required"

  @PLANT-API-03
  Scenario: Verify adding a plant with name below minimum length after trimming spaces is rejected
    Given the plant category "Indoor" has the sub-category "Succulents"
    When the admin creates a plant named "  Ox  " under sub-category "Succulents" with price "15.00" and quantity "5"
    Then the response status code should be 400
    And the plant API response success flag should be false
    And the response message should be "Validation failed"
    And the response should have the field error "name" with message "Plant name must be between 3 and 25 characters"

  @PLANT-API-04
  Scenario: Verify adding a plant with duplicate name in different letter case returns 409
    Given the following plants exist under sub-category "Succulents" of "Indoor":
      | name       | price | quantity |
      | Jade Plant | 25.50 | 10       |
    When the admin creates a plant named "JADE PLANT" under sub-category "Succulents" with price "30.00" and quantity "8"
    Then the response status code should be 409
    And the plant API response success flag should be false
    And the response message should be "Validation failed"
    And the response should have the field error "name" with message "Plant name already exists"

  @PLANT-API-05
  Scenario: Verify adding a plant using a main category ID instead of a sub-category is rejected
    Given the main plant category "Indoor" exists
    When the admin creates a plant named "Areca Palm" using main category "Indoor" with price "40.00" and quantity "6"
    Then the response status code should be 400
    And the plant API response success flag should be false
    And the response message should be "Validation failed"
    And the response should have the field error "categoryId" with message "Category must be a sub-category"

  @PLANT-API-06
  Scenario: Verify adding a plant with a non-existent categoryId returns Category not found
    Given category ID 99999 does not exist
    When the admin creates a plant named "Areca Palm" with raw category ID 99999, price "40.00" and quantity "6"
    Then the response status code should be 400
    And the plant API response success flag should be false
    And the response message should be "Validation failed"
    And the response should have the field error "categoryId" with message "Category not found"

  Scenario Outline: Verify adding a plant with <invalidPriceCase> is rejected
    Given the plant category "Indoor" has the sub-category "Succulents"
    When the admin creates a plant named "<name>" under sub-category "Succulents" with price "<price>" and quantity "<quantity>"
    Then the response status code should be 400
    And the plant API response success flag should be false
    And the response message should be "Validation failed"
    And the response should have the field error "price" with message "<errorMessage>"

    @PLANT-API-07
    Examples: Maximum price exceeded
      | invalidPriceCase                             | name        | price    | quantity | errorMessage                  |
      | price exceeding maximum allowed value 10000.00 | Rare Orchid | 10000.01 | 2        | Price cannot exceed 10000.00 |

    @PLANT-API-08
    Examples: More than two non-zero decimal places
      | invalidPriceCase                                  | name        | price  | quantity | errorMessage                          |
      | price having more than two non-zero decimal places | Silver Fern | 19.995 | 5        | Price can have at most 2 decimal places |

  # Intentionally fails while open defect DEF-01 is unresolved (SRS 4.5 & 4.7).
  @PLANT-API-09 @bug @DEF-01
  Scenario: Verify adding a plant with both invalid name and main categoryId returns errors for both fields
    Given the main plant category "Indoor" exists
    When the admin creates a plant named "Ox" using main category "Indoor" with price "25.00" and quantity "5"
    Then the response status code should be 400
    And the plant API response success flag should be false
    And the response message should be "Validation failed"
    And the response should have the field error "name" with message "Plant name must be between 3 and 25 characters"
    And the response should have the field error "categoryId" with message "Category must be a sub-category"

  # Intentionally fails while open defect DEF-02 is unresolved (SRS 4.6 & 6.4.2).
  @PLANT-API-10 @bug @DEF-02
  Scenario: Verify adding a plant with large negative whole-number quantity returns Quantity cannot be negative
    Given the plant category "Indoor" has the sub-category "Succulents"
    When the admin creates a plant named "Peace Lily" under sub-category "Succulents" with price "25.00" and quantity "-3000000000"
    Then the response status code should be 400
    And the plant API response success flag should be false
    And the response message should be "Validation failed"
    And the response should have the field error "quantity" with message "Quantity cannot be negative"

  @PLANT-API-11
  Scenario: Verify decimal value in whole-number quantity field returns only wrong-type error
    Given the plant category "Indoor" has the sub-category "Succulents"
    When the admin creates a plant named "X" under sub-category "Succulents" with price "20.00" and quantity "3.5"
    Then the response status code should be 400
    And the plant API response success flag should be false
    And the response message should be "Validation failed"
    And the plant error map should contain only 1 error for field "quantity" with message "Quantity must be a whole number"

  @PLANT-API-12
  Scenario: Verify filtering plants by main category ID returns plants across all its sub-categories
    Given the following plants exist under sub-category "Succulents" of "Indoor":
      | name       | price | quantity |
      | Jade Plant | 25.50 | 10       |
    And the following plants exist under sub-category "Ferns" of "Indoor":
      | name        | price | quantity |
      | Boston Fern | 40.00 | 6        |
    And the following plants exist under sub-category "Shrubs" of "Outdoor":
      | name       | price | quantity |
      | Dry Bonsai | 30.00 | 0        |
    When the admin requests the plant list filtered by main category "Indoor" with page 1, size 10, sortBy "price" and sortDir "desc"
    Then the response status code should be 200
    And the plant API response success flag should be true
    And the response message should be "Plants retrieved successfully"
    And the filtered plant list should contain "Boston Fern" with price "40.00" before "Jade Plant" with price "25.50" and exclude "Dry Bonsai"

  @PLANT-API-13
  Scenario: Verify listing in-stock plants for Sell Plant dropdown excludes zero-stock plants
    Given the following plants exist under sub-category "Succulents" of "Indoor":
      | name       | price | quantity |
      | Jade Plant | 25.50 | 10       |
    And the following plants exist under sub-category "Ferns" of "Indoor":
      | name        | price | quantity |
      | Boston Fern | 40.00 | 6        |
    And the following plants exist under sub-category "Shrubs" of "Outdoor":
      | name       | price | quantity |
      | Dry Bonsai | 30.00 | 0        |
    When the admin sends a GET request to "/api/admin/plants/in-stock"
    Then the response status code should be 200
    And the plant API response success flag should be true
    And the response message should be "In-stock plants retrieved successfully"
    And the in-stock plant options should include "Boston Fern (Stock: 6)" and "Jade Plant (Stock: 10)" in ascending alphabetical order and exclude "Dry Bonsai"

  @PLANT-API-14
  Scenario: Verify updating an existing plant sets lowStock true when quantity is below 5
    Given the following plants exist under sub-category "Succulents" of "Indoor":
      | name       | price | quantity |
      | Jade Plant | 25.50 | 10       |
    When the admin updates plant "Jade Plant" to name "Jade Plant Dwarf" under sub-category "Succulents" with price "28.00" and quantity "4"
    Then the response status code should be 200
    And the plant API response success flag should be true
    And the response message should be "Plant updated successfully"
    And the updated plant response should keep the same plant ID and have name "Jade Plant Dwarf", sub-category "Succulents", price "28.00", quantity 4 and lowStock true

  @PLANT-API-15
  Scenario: Verify deleting a plant that has sales records is rejected with 409 Conflict
    Given the following plants exist under sub-category "Succulents" of "Indoor":
      | name         | price | quantity |
      | Rubber Plant | 35.00 | 5        |
    And an admin sale of 1 unit of plant "Rubber Plant" has been recorded
    When the admin sends a DELETE request for plant "Rubber Plant"
    Then the response status code should be 409
    And the plant API response success flag should be false
    And the response message should be "Plant cannot be deleted because it has sales records."
    And the plant "Rubber Plant" should still exist when fetched through the API
