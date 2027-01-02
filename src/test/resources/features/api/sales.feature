@api @sales @224165L
Feature: Admin Sales API
  Background:
    Given the admin is authenticated through the API

  @SALE-API-01
  Scenario: Verify an Admin sale records the price and deducts stock
    Given the sales inventory contains these plants:
      | name               | price | quantity |
      | Monstera Deliciosa | 45.00 | 8        |
    When the admin records a sale of "3" units of "Monstera Deliciosa"
    Then the response status code should be 201
    And the response message should be "Sale completed successfully"
    And the sales response success flag should be true
    And the created sale should contain the following values:
      | plant              | quantity | unitPrice | totalPrice | customer | customerType |
      | Monstera Deliciosa | 3        | 45.00     | 135.00     | Admin    | ADMIN        |
    And the stock of sales plant "Monstera Deliciosa" should be 5

  @SALE-API-02
  Scenario: Verify an empty sale request reports both missing fields
    When the admin submits an empty sale request
    Then the response status code should be 400
    And the sales response success flag should be false
    And the response message should be "Validation failed"
    And the response should have the field error "plantId" with message "Plant is required"
    And the response should have the field error "quantity" with message "Quantity is required"

  @SALE-API-03
  Scenario: Verify an out-of-stock plant causes a conflict
    Given the sales inventory contains these plants:
      | name       | price | quantity |
      | Dry Bonsai | 30.00 | 0        |
    When the admin records a sale of "1" units of "Dry Bonsai"
    Then the response status code should be 409
    And the sales response success flag should be false
    And the response message should be "This plant is out of stock"
    And the stock of sales plant "Dry Bonsai" should be 0

  Scenario Outline: Verify a sale rejects <reason> with the correct field message
    Given the sales inventory contains these plants:
      | name    | price   | quantity |
      | <plant> | <price> | <stock>  |
    When the admin records a sale of "<quantity>" units of "<plant>"
    Then the response status code should be 400
    And the sales response success flag should be false
    And the response should have the field error "quantity" with message "<message>"
    And the response message should be "Validation failed"
    And the stock of sales plant "<plant>" should be <stock>

    @SALE-API-04
    Examples: Over the available quantity
      | reason            | plant     | price | stock | quantity | message                         |
      | insufficient stock | Aloe Vera | 12.50 | 4     | 5        | Only 4 items available in stock |

    @SALE-API-07
    Examples: Zero
      | reason        | plant              | price | stock | quantity | message                         |
      | zero quantity | Monstera Deliciosa | 45.00 | 8     | 0        | Quantity must be greater than 0 |

    @SALE-API-08
    Examples: Decimal
      | reason             | plant              | price | stock | quantity | message                         |
      | a decimal quantity | Monstera Deliciosa | 45.00 | 8     | 2.5      | Quantity must be a whole number |

    # The training build rejects this JSON integer before checking the available stock.
    @SALE-API-09 @bug @DEF-03
    Examples: Large whole number
      | reason                 | plant              | price | stock | quantity   | message                         |
      | a large whole quantity | Monstera Deliciosa | 45.00 | 5     | 3000000000 | Only 5 items available in stock |

  Scenario Outline: Verify a sale rejects <reason> with a plant ID error
    When the admin submits a sale with plant ID <plantId> and quantity <quantity>
    Then the response status code should be 400
    And the sales response success flag should be false
    And the response message should be "Validation failed"
    And the response should have the field error "plantId" with message "<message>"

    @SALE-API-05
    Examples: Missing record
      | reason               | plantId | quantity | message         |
      | an unknown plant ID  | 99999   | 1        | Plant not found |

    @SALE-API-06
    Examples: Invalid type
      | reason                  | plantId | quantity | message                        |
      | a non-numeric plant ID  | abc     | 1        | Plant must be a valid plant ID |

  @SALE-API-10
  Scenario: Verify the default page includes sales and purchases in descending chronological order
    Given the sales inventory contains these plants:
      | name               | price | quantity |
      | Monstera Deliciosa | 45.00 | 8        |
    And an Admin sale and a Client purchase exist for "Monstera Deliciosa"
    When the admin sends a GET request to "/api/admin/sales"
    Then the response status code should be 200
    And the sales response success flag should be true
    And the response message should be "Sales retrieved successfully"
    And the default sales page should be page 1 of size 10 with 2 sales added in newest first order

  @SALE-API-11
  Scenario: Verify the customer type and admin search filters together exclude Client purchases
    Given the sales inventory contains these plants:
      | name               | price | quantity |
      | Monstera Deliciosa | 45.00 | 8        |
    And an Admin sale and a Client purchase exist for "Monstera Deliciosa"
    When the admin sends a GET request to "/api/admin/sales" with the query parameters:
      | customerType | ADMIN |
      | search       | admin |
    Then the response status code should be 200
    And the sales response success flag should be true
    And the response message should be "Sales retrieved successfully"
    And the sales page should contain only "ADMIN" sales by "Admin" including the prepared sale

  @SALE-API-12
  Scenario: Verify the sales API rejects a reversed date range
    When the admin sends a GET request to "/api/admin/sales" with the query parameters:
      | soldFrom | 2026-11-25 |
      | soldTo   | 2026-11-20 |
    Then the response status code should be 400
    And the sales response success flag should be false
    And the response message should be "soldFrom must be on or before soldTo"

  @SALE-API-13
  Scenario: Verify the sales API reports allowed sort fields for an unsupported customer sort
    When the admin sends a GET request to "/api/admin/sales" with the query parameters:
      | sortBy | customer |
    Then the response status code should be 400
    And the sales response success flag should be false
    And the response message should be "Invalid sortBy value. Allowed: soldDate, plantName, quantity, totalPrice"

  @SALE-API-14
  Scenario: Verify deleting an existing sale returns the sold items to stock
    Given the sales inventory contains these plants:
      | name               | price | quantity |
      | Monstera Deliciosa | 45.00 | 8        |
    And the admin sells 3 of the plant "Monstera Deliciosa"
    And the stock of sales plant "Monstera Deliciosa" should be 5
    When the admin deletes the recorded sale of "Monstera Deliciosa" through the API
    Then the response status code should be 200
    And the response message should be "Sale deleted successfully"
    And the sales response success flag should be true
    And the stock of sales plant "Monstera Deliciosa" should be 8
    And the sale should be absent from the sales API

  @SALE-API-15
  Scenario: Verify deleting an absent sale returns the sale-specific error
    Given sale ID 99999 does not exist in the sales list
    When the admin deletes the missing sale through the API
    Then the response status code should be 404
    And the response message should be "Sale not found"
    And the sales response success flag should be false
