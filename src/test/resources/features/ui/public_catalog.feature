@ui @public-catalog @224196G
Feature: Client App - Plant Catalog, Plant Details and navigation
  A guest or client can browse, search, filter and sort the plant catalog,
  open a plant's details page and move around the Client App.

  # The database is shared by the whole group, so this module uses its own
  # categories ("PC Indoor", "PC Outdoor") and plants (names start with "PC"),
  # and looks them up by search or category filter. Everything created here is
  # removed after each scenario.
  # Expected results follow the combined test case document (SRS v2.2).
  Background:
    Given the following catalog plants exist:
      | name           | category                | price | quantity |
      | PC Aloe Vera   | PC Indoor > Succulents  | 12.50 | 10       |
      | PC Jade Plant  | PC Indoor > Succulents  | 18.00 | 3        |
      | PC Snake Plant | PC Indoor > Succulents  | 15.75 | 4        |
      | PC Boston Fern | PC Indoor > Ferns       | 25.00 | 0        |
      | PC Peace Lily  | PC Indoor > Ferns       | 22.00 | 1        |
      | PC Rose Bush   | PC Outdoor > Flowering  | 40.00 | 5        |

  @CATALOG-UI-01
  Scenario: CATALOG-UI-01 Verify a guest can view the Plant Catalog with each plant's details
    When the user opens the plant catalog
    Then the browser should be on "/client/plants"
    And the page title should be "Plant Catalog"
    And the header should show the QA Training App logo and name
    And the header should show the links "Plants, Login, Register"
    And the catalog should show at most 12 plants sorted by name from A to Z
    When the user searches the catalog for "PC Aloe Vera"
    Then the card of "PC Aloe Vera" should show a plant icon and a link to its details page
    And the card of "PC Aloe Vera" should show the category "PC Indoor > Succulents" and the price "12.50"
    And the card of "PC Aloe Vera" should show the stock badge "In Stock" in "green"
    And the Buy button of "PC Aloe Vera" should be "enabled"

  @CATALOG-UI-02
  Scenario: CATALOG-UI-02 Verify visiting /client redirects to the Plant Catalog
    When the browser opens "/client"
    Then the browser should be on "/client/plants"
    And the page title should be "Plant Catalog"

  @CATALOG-UI-03
  Scenario: CATALOG-UI-03 Verify the catalog shows 12 plants per page
    Given the following catalog plants exist:
      | name           | category          | price | quantity |
      | PC Bamboo Palm | PC Indoor > Ferns | 10.00 | 10       |
      | PC Calathea    | PC Indoor > Ferns | 10.00 | 10       |
      | PC Croton      | PC Indoor > Ferns | 10.00 | 10       |
      | PC Dracaena    | PC Indoor > Ferns | 10.00 | 10       |
      | PC Fiddle Leaf | PC Indoor > Ferns | 10.00 | 10       |
      | PC Lavender    | PC Indoor > Ferns | 10.00 | 10       |
      | PC Marigold    | PC Indoor > Ferns | 10.00 | 10       |
      | PC Yucca       | PC Indoor > Ferns | 10.00 | 10       |
    When the user opens the plant catalog
    And the user filters the catalog by the category "All PC Indoor"
    Then the catalog should show 12 plants
    And the catalog summary should be "Showing 1–12 of 13 plants"
    And the first plant should be "PC Aloe Vera" and the last plant should be "PC Snake Plant"
    And the catalog pagination should show 2 pages
    When the user goes to page 2 of the catalog
    Then the catalog should show the plants "PC Yucca" in this order
    And the catalog summary should be "Showing 13 of 13 plants"

  @CATALOG-UI-04
  Scenario: CATALOG-UI-04 Verify the catalog search matches part of a plant name without regard to case
    When the user opens the plant catalog
    And the user searches the catalog for "pc aLOe"
    Then the catalog should show the plants "PC Aloe Vera" in this order
    And the catalog summary should be "Showing 1 of 1 plant"
    But the catalog should not show the plant "PC Jade Plant"

  @CATALOG-UI-05
  Scenario: CATALOG-UI-05 Verify a search with no matching plants shows No plants found
    When the user opens the plant catalog
    And the user searches the catalog for "PC Cactus"
    Then the catalog should show the message "No plants found"
    And the catalog should show 0 plants
    And the catalog summary should be empty

  @CATALOG-UI-06
  Scenario: CATALOG-UI-06 Verify the category filter lists main categories with their sub-categories and filters by a main category
    When the user opens the plant catalog
    Then the category filter should start with "All categories"
    And the category filter should list "PC Indoor" with the options "All PC Indoor, Ferns, Succulents"
    And the category filter should list "PC Outdoor" with the options "All PC Outdoor, Flowering"
    When the user filters the catalog by the category "All PC Indoor"
    Then the catalog should show the plants "PC Aloe Vera, PC Boston Fern, PC Jade Plant, PC Peace Lily, PC Snake Plant" in this order
    But the catalog should not show the plant "PC Rose Bush"

  @CATALOG-UI-07
  Scenario: CATALOG-UI-07 Verify the catalog can be sorted by price from high to low
    When the user opens the plant catalog
    And the user filters the catalog by the category "All PC Indoor"
    And the user sorts the catalog by "Price (high to low)"
    Then the catalog should show the plants "PC Boston Fern, PC Peace Lily, PC Jade Plant, PC Snake Plant, PC Aloe Vera" in this order
    And the catalog should show the prices "25.00, 22.00, 18.00, 15.75, 12.50" in this order

  Scenario Outline: CATALOG-UI-<id> Verify a plant with quantity <quantity> shows the badge "<badge>" in <colour>
    When the user opens the plant catalog
    And the user searches the catalog for "<plant>"
    Then the card of "<plant>" should show the stock badge "<badge>" in "<colour>"
    And the Buy button of "<plant>" should be "<buy button>"
    And the badge of "<plant>" should reveal the quantity "<shown quantity>"

    @CATALOG-UI-08
    Examples: In Stock at the boundary quantity 5
      | id | plant          | quantity | badge        | colour | buy button | shown quantity |
      | 08 | PC Rose Bush   | 5        | In Stock     | green  | enabled    | none           |
    @CATALOG-UI-09
    Examples: Low stock shows the exact quantity
      | id | plant          | quantity | badge        | colour | buy button | shown quantity |
      | 09 | PC Snake Plant | 4        | Only 4 left  | orange | enabled    | 4              |
      | 09 | PC Peace Lily  | 1        | Only 1 left  | orange | enabled    | 1              |
    # Expected to fail until the defect is fixed: on the catalog page a plant with
    # quantity 0 shows a green "In Stock" badge and an enabled Buy button
    # (the API and the Plant Details page correctly show "Out of Stock").
    @CATALOG-UI-10 @bug  @G53-B-17
    Examples: Out of Stock disables the Buy button
      | id | plant          | quantity | badge        | colour | buy button | shown quantity |
      | 10 | PC Boston Fern | 0        | Out of Stock | red    | disabled   | none           |

  @CATALOG-UI-11
  Scenario: CATALOG-UI-11 Verify clicking a plant name opens its Plant Details page
    When the user opens the plant catalog
    And the user searches the catalog for "PC Jade Plant"
    And the user clicks the name of "PC Jade Plant"
    Then the browser should be on the details page of "PC Jade Plant"
    And the details page should show the name "PC Jade Plant"
    And the details page should show the category "PC Indoor > Succulents"
    And the details page should show the price "18.00"
    And the details page should show the stock badge "Only 3 left" in "orange"
    And the Buy button on the details page should be "enabled"
    And the details page should show the Back to Catalog link
    And the browser tab title should be "PC Jade Plant | QA Training App"

  @CATALOG-UI-12
  Scenario: CATALOG-UI-12 Verify Back to Catalog restores the previous search, category, sort and page
    Given the user opens the plant catalog
    And the user searches the catalog for "Aloe"
    And the user filters the catalog by the category "All PC Indoor"
    And the user sorts the catalog by "Price (high to low)"
    When the user clicks the name of "PC Aloe Vera"
    And the user clicks Back to Catalog
    Then the browser should be on "/client/plants"
    And the catalog should keep the search "Aloe", the category "All PC Indoor", the sort "Price (high to low)" and page 1
    And the catalog should show the plants "PC Aloe Vera" in this order

  @CATALOG-UI-13
  Scenario: CATALOG-UI-13 Verify the Plant Details page for a plant that does not exist shows Plant not found
    When the browser opens "/client/plants/99999"
    Then the details page should show the message "Plant not found"
    And the details page should show the text "The plant may have been removed or the link is incorrect."
    But the details page should not show a Buy button

  @CATALOG-UI-14
  Scenario: CATALOG-UI-14 Verify a guest who clicks Buy logs in first and then reaches the Buy Plant page
    When the user opens the plant catalog
    And the user searches the catalog for "PC Aloe Vera"
    And the user clicks the Buy button of "PC Aloe Vera"
    Then the browser should be on "/client/login"
    And the Client login page should be shown
    And the login page should return the user to the Buy page of "PC Aloe Vera"
    When the user logs in on this page as "user" with password "User@123"
    Then the browser should be on the Buy page of "PC Aloe Vera"
    And the page title should be "Buy Plant"

  @CATALOG-UI-15
  Scenario: CATALOG-UI-15 Verify the header of a logged-in client shows the username, My Purchases and Logout
    Given the client "user" with password "User@123" is logged in to the Client App
    When the user opens the plant catalog
    Then the header should show the QA Training App logo and name
    And the header should show the username "user"
    And the header should show the links "Plants, My Purchases, Logout"
    But the header should not show the links "Login, Register"
    When the user opens the details page of "PC Aloe Vera"
    Then the header should show the username "user"
    And the header should show the links "Plants, My Purchases, Logout"
    But the header should not show the links "Login, Register"
    When the user clicks "My Purchases" in the header
    Then the browser should be on "/client/purchases"
    And the header link "My Purchases" should be highlighted
