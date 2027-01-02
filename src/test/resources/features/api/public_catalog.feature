@api @public-catalog @224196G
Feature: Client public Plant Catalog, Plant Details and catalog categories API
  A guest or client can list, search, filter and sort the plant catalog, open one
  plant and get the categories for the catalog filter, without logging in.

  # The database is shared by the whole group, so this module uses its own
  # categories ("PC Indoor", "PC Outdoor") and plants (names start with "PC").
  # Requests are limited to those categories or names, so other members' data
  # cannot change the results. Everything created here is removed after each scenario.
  Background:
    Given the following catalog plants exist:
      | name           | category                | price | quantity |
      | PC Aloe Vera   | PC Indoor > Succulents  | 12.50 | 10       |
      | PC Jade Plant  | PC Indoor > Succulents  | 18.00 | 3        |
      | PC Snake Plant | PC Indoor > Succulents  | 15.75 | 4        |
      | PC Boston Fern | PC Indoor > Ferns       | 25.00 | 0        |
      | PC Peace Lily  | PC Indoor > Ferns       | 22.00 | 1        |
      | PC Rose Bush   | PC Outdoor > Flowering  | 40.00 | 5        |

  @CATALOG-API-01
  Scenario: CATALOG-API-01 Verify a guest gets the plant catalog with the default page, page size and sort order
    When a guest sends a GET request to "/api/client/public/plants"
    Then the response status code should be 200
    And the response message should be "Plants retrieved successfully"
    And the catalog response should be page 1 with a page size of 12
    And the catalog response should list at most 12 plants sorted by name from A to Z

  @CATALOG-API-02
  Scenario: CATALOG-API-02 Verify a guest can open page 2 of the catalog with a page size of 2
    When a guest requests the plant catalog with:
      | category | PC Indoor |
      | page     | 2         |
      | size     | 2         |
    Then the response status code should be 200
    And the response message should be "Plants retrieved successfully"
    And the catalog response should list the plants "PC Jade Plant, PC Peace Lily" in this order
    And the catalog response should be page 2 of 3 with a page size of 2 and 5 plants in total
    But the catalog response should be neither the first nor the last page

  @CATALOG-API-03
  Scenario: CATALOG-API-03 Verify the catalog search matches part of a plant name without regard to case
    When a guest requests the plant catalog with:
      | category | PC Indoor |
      | search   | PLANT     |
    Then the response status code should be 200
    And the catalog response should list the plants "PC Jade Plant, PC Snake Plant" in this order
    But the catalog response should not include the plant "PC Aloe Vera"

  @CATALOG-API-04
  Scenario: CATALOG-API-04 Verify filtering by a main category returns the plants of all its sub-categories
    When a guest requests the plant catalog with:
      | category | PC Indoor |
    Then the response status code should be 200
    And the catalog response should list the plants "PC Aloe Vera, PC Boston Fern, PC Jade Plant, PC Peace Lily, PC Snake Plant" in this order
    And every plant in the catalog response should have a category path starting with "PC Indoor > "
    But the catalog response should not include the plant "PC Rose Bush"

  @CATALOG-API-05
  Scenario: CATALOG-API-05 Verify filtering by a sub-category returns only the plants of that sub-category
    When a guest requests the plant catalog with:
      | category | PC Indoor > Ferns |
    Then the response status code should be 200
    And the catalog response should list the plants "PC Boston Fern, PC Peace Lily" in this order
    And every plant in the catalog response should have the category path "PC Indoor > Ferns"

  @CATALOG-API-06
  Scenario: CATALOG-API-06 Verify the catalog can be sorted by price from highest to lowest
    When a guest requests the plant catalog with:
      | category | PC Indoor |
      | sortBy   | price     |
      | sortDir  | desc      |
    Then the response status code should be 200
    And the catalog response should list the prices "25.00, 22.00, 18.00, 15.75, 12.50" in this order
    And every price in the catalog response should have two decimal places

  Scenario Outline: CATALOG-API-<id> Verify a plant with quantity <quantity> has the stock status <status>
    When a guest requests the plant catalog with:
      | search | <plant> |
    Then the response status code should be 200
    And the plant "<plant>" should have the stock status "<status>", label "<label>", available quantity "<available>" and can buy "<can buy>"

    @CATALOG-API-07
    Examples: Boundary between In Stock and Low Stock
      | id | plant          | quantity | status    | label       | available | can buy |
      | 07 | PC Rose Bush   | 5        | IN_STOCK  | In Stock    | null      | true    |
      | 07 | PC Snake Plant | 4        | LOW_STOCK | Only 4 left | 4         | true    |
    @CATALOG-API-08
    Examples: Boundary between Low Stock and Out of Stock
      | id | plant          | quantity | status       | label        | available | can buy |
      | 08 | PC Peace Lily  | 1        | LOW_STOCK    | Only 1 left  | 1         | true    |
      | 08 | PC Boston Fern | 0        | OUT_OF_STOCK | Out of Stock | null      | false   |

  Scenario Outline: CATALOG-API-<id> Verify the catalog rejects <condition>
    When a guest requests the plant catalog with:
      | <parameter> | <value> |
    Then the response status code should be 400
    And the response should report a failure with the message "<message>"
    And the response should not contain a data field

    @CATALOG-API-09
    Examples: Page number below 1
      | id | condition   | parameter | value    | message                                    |
      | 09 | page 0      | page      | 0        | Page must be 1 or greater                  |
    @CATALOG-API-10
    Examples: Page size above the maximum of 100
      | id | condition   | parameter | value    | message                                    |
      | 10 | size 101    | size      | 101      | Size must be between 1 and 100             |
    @CATALOG-API-11
    Examples: Sorting by a field that is not allowed
      | id | condition          | parameter | value    | message                                    |
      | 11 | sorting by quantity | sortBy    | quantity | Invalid sortBy value. Allowed: name, price |

  @CATALOG-API-12
  Scenario: CATALOG-API-12 Verify an invalid token on the catalog is ignored and the request is handled as a guest
    When a request with the token "invalid.token.123" asks for the plant catalog
    Then the response status code should be 200
    And the response message should be "Plants retrieved successfully"
    And the catalog response should have the same number of plants as the catalog for a guest

  @CATALOG-API-13
  Scenario: CATALOG-API-13 Verify a guest gets the details of a plant with its full category path
    When a guest requests the details of the plant "PC Jade Plant"
    Then the response status code should be 200
    And the response message should be "Plant retrieved successfully"
    And the plant details should be:
      | name               | PC Jade Plant          |
      | categoryName       | Succulents             |
      | parentCategoryName | PC Indoor              |
      | categoryPath       | PC Indoor > Succulents |
      | price              | 18.00                  |
      | stockStatus        | LOW_STOCK              |
      | stockLabel         | Only 3 left            |
      | availableQuantity  | 3                      |
      | canBuy             | true                   |

  @CATALOG-API-14
  Scenario: CATALOG-API-14 Verify the details of a plant that does not exist return Plant not found
    When a guest sends a GET request to "/api/client/public/plants/99999"
    Then the response status code should be 404
    And the response should report a failure with the message "Plant not found"
    And the response should not contain a data field

  @CATALOG-API-15
  Scenario: CATALOG-API-15 Verify the catalog filter lists the main categories with their sub-categories
    When a guest sends a GET request to "/api/client/public/categories"
    Then the response status code should be 200
    And the response message should be "Categories retrieved successfully"
    And the catalog categories should be sorted by name from A to Z
    And the main category "PC Indoor" should have the sub-categories "Ferns, Succulents"
    And the main category "PC Outdoor" should have the sub-categories "Flowering"
    But the main category "PC Outdoor" should not have the sub-categories "Ferns, Succulents"
