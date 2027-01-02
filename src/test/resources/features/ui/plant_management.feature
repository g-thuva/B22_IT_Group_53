@ui @plant-management @224199T
Feature: Admin Plant Management UI
  As the store administrator
  I want to browse, search, filter, sort, add, edit, and delete plants in the Admin App
  So that store inventory can be managed reliably according to SRS v2.2

  # Unauthenticated guest access check deliberately starts without Admin login.
  @PLANT-UI-15
  Scenario: Verify unauthenticated Guest accessing /admin/plants is redirected to Admin login
    When the browser opens "/admin/plants"
    Then the browser should be on "/admin/login"
    And the Admin login page form should be displayed

  Rule: An authenticated admin manages plants in the Admin App
    Background:
      Given the admin is logged in to the Admin App

    # Expected to fail while Task 3 pagination bug (B-07) is open:
    # page 2 shifts the offset by +1, skipping the 11th plant and showing 1 row instead of 2.
    @PLANT-UI-01 @bug
    Scenario: Verify Plant List page displays 10 plants per page sorted by Name ascending by default
      Given the following plants exist under sub-category "Succulents" of "Indoor":
        | name          | price | quantity |
        | Aloe Vera     | 12.50 | 10       |
        | Cactus Mini   | 15.00 | 12       |
        | Golden Pothos | 18.75 | 11       |
        | Jade Plant    | 25.50 | 10       |
        | Spider Plant  | 20.00 | 14       |
      And the following plants exist under sub-category "Ferns" of "Indoor":
        | name        | price | quantity |
        | Areca Palm  | 45.00 | 8        |
        | Bamboo Palm | 60.00 | 7        |
        | Boston Fern | 35.00 | 6        |
        | English Ivy | 22.00 | 9        |
        | Peace Lily  | 30.00 | 8        |
      And the following plants exist under sub-category "Shrubs" of "Outdoor":
        | name        | price   | quantity |
        | Dragon Tree | 1250.50 | 5        |
        | Fiddle Fig  | 95.00   | 6        |
      When the admin opens the Plant List page
      Then the Plant List table columns should be "Name, Category, Price, Quantity, Actions"
      And the Plant List should default to Name ascending sort with 10 rows on page 1
      And every row on the Plant List page should show sub-category above main category and two-decimal comma-formatted price without currency symbol, including "Dragon Tree" as "1,250.50"
      And the Add Plant button and row Edit and Delete actions should be visible on the Plant List
      And the Plant List pagination summary for page 1 should match the total plant count
      When the admin navigates to page 2 of the Plant List
      Then the Plant List pagination summary for page 2 should match the total plant count

    # Expected to fail while Task 3 low-stock badge bug (B-11) is open:
    # /ui/admin/js/plants.js checks quantity <= 5 instead of < 5, showing "Low" for quantity 5.
    @PLANT-UI-02 @bug
    Scenario: Verify Low badge appears on Plant List when plant quantity is below 5
      Given the following plants exist under sub-category "Succulents" of "Indoor":
        | name        | price | quantity |
        | Aloe Vera   | 15.00 | 4        |
        | Dry Bonsai  | 30.00 | 0        |
        | Boston Fern | 25.00 | 5        |
      When the admin opens the Plant List page
      Then the Plant List Low stock badge visibility should match:
        | name        | quantity | lowBadge |
        | Aloe Vera   | 4        | true     |
        | Dry Bonsai  | 0        | true     |
        | Boston Fern | 5        | false    |

    @PLANT-UI-03
    Scenario: Verify searching Plant List with non-matching keyword displays No plants found
      Given the following plants exist under sub-category "Succulents" of "Indoor":
        | name       | price | quantity |
        | Jade Plant | 25.50 | 10       |
      When the admin opens the Plant List page
      And the admin searches the Plant List for "NoSuchPlant99"
      Then the Plant List should display "No plants found" with zero plant rows and an empty summary
      When the admin clears the Plant List search
      Then the Plant List should display plant rows including "Jade Plant" with a non-empty summary

    @PLANT-UI-04
    Scenario: Verify filtering Plant List by main category displays plants of all its sub-categories
      Given the following plants exist under sub-category "Succulents" of "Indoor":
        | name      | price | quantity |
        | Aloe Vera | 12.00 | 8        |
      And the following plants exist under sub-category "Ferns" of "Indoor":
        | name        | price | quantity |
        | Boston Fern | 35.00 | 6        |
      And the following plants exist under sub-category "Shrubs" of "Outdoor":
        | name         | price | quantity |
        | Garden Shrub | 28.00 | 5        |
      When the admin opens the Plant List page
      Then the Plant List category filter should start with "All" and group "Indoor" with "All Indoor" followed by "Succulents, Ferns"
      When the admin selects "All Indoor" in the Plant List category filter
      Then the filtered Plant List should display "Aloe Vera, Boston Fern" and exclude "Garden Shrub"

    @PLANT-UI-05
    Scenario: Verify sorting Plant List by Price descending reorders plants from highest to lowest price
      Given the following plants exist under sub-category "Succulents" of "Indoor":
        | name        | price | quantity |
        | Aloe Vera   | 12.00 | 8        |
        | Boston Fern | 35.00 | 6        |
        | Fiddle Fig  | 85.00 | 5        |
      When the admin opens the Plant List page
      And the admin clicks the "Price" sort header on the Plant List
      And the admin clicks the "Price" sort header on the Plant List
      Then the Plant List "Price" column should show a descending sort arrow and order prices "85.00, 35.00, 12.00" from highest to lowest

    @PLANT-UI-06
    Scenario: Verify adding a valid plant trims surrounding spaces in Name and saves trailing-zero price 10.500 as 10.50
      Given the plant category "Indoor" has the sub-category "Succulents"
      And no plant named "Golden Pothos" exists in the inventory
      When the admin opens the Add Plant page
      And the admin fills the Plant form with name "  Golden Pothos  ", category "Succulents", price "10.500" and quantity "12"
      And the admin clicks Save on the Plant form
      Then the browser should be on "/admin/plants"
      And the page alert should show "Plant created successfully"
      And the Plant List should show plant "Golden Pothos" with price "10.50"

    @PLANT-UI-07
    Scenario: Verify submitting Add Plant form with all fields empty shows required messages in red
      Given the plant category "Indoor" has the sub-category "Succulents"
      When the admin opens the Add Plant page
      And the admin clicks Save on the Plant form
      Then the browser should remain on the Plant form "/admin/plants/add"
      And the Plant form should display these red validation errors below each field:
        | field    | message                |
        | name     | Plant name is required |
        | category | Category is required   |
        | price    | Price is required      |
        | quantity | Quantity is required   |

    @PLANT-UI-08
    Scenario: Verify Add Plant rejects a plant name exceeding 25 characters
      Given the plant category "Indoor" has the sub-category "Succulents"
      When the admin opens the Add Plant page
      And the admin fills the Plant form with name "Variegated Monstera Albo X", category "Succulents", price "45.00" and quantity "5"
      Then the Plant form Name input should retain all 26 characters "Variegated Monstera Albo X"
      When the admin clicks Save on the Plant form
      Then the browser should remain on the Plant form "/admin/plants/add"
      And the Plant form field "name" should show the validation error "Plant name must be between 3 and 25 characters"

    @PLANT-UI-09
    Scenario: Verify Category dropdown on Add Plant page lists only sub-categories
      Given the plant category "Indoor" has the sub-category "Succulents"
      And the plant category "Indoor" has the sub-category "Ferns"
      When the admin opens the Add Plant page
      Then the Add Plant Category dropdown should start with "Select a category", list "Succulents, Ferns" under group "Indoor", and not allow selecting "Indoor"

    Scenario Outline: Verify Add Plant rejects <invalidFieldCondition> with exact validation message
      Given the plant category "Indoor" has the sub-category "Succulents"
      When the admin opens the Add Plant page
      And the admin fills the Plant form with name "Peace Lily", category "Succulents", price "<price>" and quantity "<quantity>"
      And the admin clicks Save on the Plant form
      Then the browser should remain on the Plant form "/admin/plants/add"
      And the Plant form field "<field>" should show the validation error "<errorMessage>"

      # Expected to fail while Task 3 zero-price bug (B-06) is open:
      # price 0 is accepted instead of rejected with "Price must be greater than 0".
      @PLANT-UI-10 @bug
      Examples: Zero price
        | invalidFieldCondition | price | quantity | field | errorMessage                 |
        | Price equal to zero   | 0     | 5        | price | Price must be greater than 0 |

      @PLANT-UI-11
      Examples: Negative quantity
        | invalidFieldCondition | price | quantity | field    | errorMessage                |
        | negative Quantity     | 25.00 | -1       | quantity | Quantity cannot be negative |

    @PLANT-UI-12
    Scenario: Verify Cancel button on Edit Plant page discards unsaved changes and returns to Plant List
      Given the following plants exist under sub-category "Succulents" of "Indoor":
        | name       | price | quantity |
        | Jade Plant | 25.50 | 10       |
      When the admin opens the Edit Plant page for "Jade Plant"
      Then the Edit Plant form initial Price value should be "25.50"
      When the admin changes the Plant form price to "99.00"
      And the admin clicks Cancel on the Plant form
      Then the browser should be on "/admin/plants"
      And no page alert should be shown
      And the Plant List should show plant "Jade Plant" with price "25.50"

    @PLANT-UI-13
    Scenario: Verify opening Edit Plant URL for a non-existent plant ID displays Plant not found
      When the admin opens the Edit Plant URL for plant ID 99999
      Then the page should display "Plant not found" with a "Back to Plants" button instead of the edit form
      When the admin clicks Back to Plants on the Plant Not Found view
      Then the browser should be on "/admin/plants"
      And the admin should remain logged in on the Plant List page

    @PLANT-UI-14
    Scenario: Verify deleting a plant that has sales records displays conflict error after confirmation
      Given the following plants exist under sub-category "Succulents" of "Indoor":
        | name         | price | quantity |
        | Rubber Plant | 35.00 | 5        |
      And an admin sale of 1 unit of plant "Rubber Plant" has been recorded
      When the admin opens the Plant List page
      And the admin clicks Delete for plant "Rubber Plant" on the Plant List
      Then a confirmation dialog titled "Delete plant" should ask 'Are you sure you want to delete the plant "Rubber Plant"?'
      And the dialog should offer the buttons "Cancel" and "Delete"
      When the admin confirms the dialog
      Then the page alert should show "Plant cannot be deleted because it has sales records."
      And the plant "Rubber Plant" should remain in the Plant List
