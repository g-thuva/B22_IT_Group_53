package com.group53.qa.steps.plants;

import com.group53.qa.context.TestContext;
import com.group53.qa.pages.plants.PlantFormPage;
import com.group53.qa.pages.plants.PlantListPage;
import com.group53.qa.pages.plants.PlantListPage.PlantRow;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Step definitions for Admin Plant Management UI scenarios (@PLANT-UI-01 .. @PLANT-UI-15).
 */
public class PlantUiSteps {

    private static final Pattern FORMATTED_PRICE_PATTERN = Pattern.compile("^\\d{1,3}(,\\d{3})*\\.\\d{2}$");

    private final TestContext context;
    private final PlantData data;

    public PlantUiSteps(TestContext context, PlantData data) {
        this.context = context;
        this.data = data;
    }

    private PlantListPage listPage() {
        return new PlantListPage(context.getDriver());
    }

    private PlantFormPage formPage() {
        return new PlantFormPage(context.getDriver());
    }

    // ---------- Navigation & Actions (When) ----------

    @When("the admin opens the Plant List page")
    public void openPlantListPage() {
        listPage().openPage();
    }

    @When("the admin opens the Add Plant page")
    public void openAddPlantPage() {
        formPage().openAddPage();
    }

    @When("the admin opens the Edit Plant page for {string}")
    public void openEditPlantPageForNamedPlant(String plantName) {
        long plantId = data.plantIdOf(plantName);
        formPage().openEditPage(plantId);
    }

    @When("the admin opens the Edit Plant URL for plant ID {long}")
    public void openEditPlantUrlForId(long plantId) {
        formPage().openEditPageAllowingNotFound(plantId);
    }

    @When("the admin navigates to page {int} of the Plant List")
    public void navigateToPlantListPageNumber(int pageNumber) {
        listPage().goToPage(pageNumber);
    }

    @When("the admin searches the Plant List for {string}")
    public void searchPlantList(String keyword) {
        listPage().searchByName(keyword);
    }

    @When("the admin clears the Plant List search")
    public void clearPlantListSearch() {
        listPage().clearSearchAndReload();
    }

    @When("the admin selects {string} in the Plant List category filter")
    public void selectPlantListCategoryFilter(String optionText) {
        listPage().selectCategoryFilter(optionText);
    }

    @When("the admin clicks the {string} sort header on the Plant List")
    public void clickPlantListSortHeader(String columnField) {
        listPage().clickSortHeader(columnField);
    }

    @When("the admin fills the Plant form with name {string}, category {string}, price {string} and quantity {string}")
    public void fillPlantForm(String name, String subCategory, String price, String quantity) {
        data.trackPlantName(name);
        PlantFormPage form = formPage();
        form.enterName(name);
        form.selectSubCategory(subCategory);
        form.enterPrice(price);
        form.enterQuantity(quantity);
    }

    @When("the admin changes the Plant form price to {string}")
    public void changePlantFormPrice(String newPrice) {
        formPage().enterPrice(newPrice);
    }

    @When("the admin clicks Save on the Plant form")
    public void clickSaveOnPlantForm() {
        formPage().clickSave();
    }

    @When("the admin clicks Cancel on the Plant form")
    public void clickCancelOnPlantForm() {
        formPage().clickCancel();
    }

    @When("the admin clicks Back to Plants on the Plant Not Found view")
    public void clickBackToPlants() {
        formPage().clickBackToPlants();
    }

    @When("the admin clicks Delete for plant {string} on the Plant List")
    public void clickDeleteForPlantOnList(String plantName) {
        listPage().clickDeleteForPlant(plantName);
    }

    // ---------- Validations (Then) ----------

    @Then("the Plant List table columns should be {string}")
    public void verifyPlantListColumns(String expectedCsv) {
        List<String> expected = Arrays.stream(expectedCsv.split(",")).map(String::trim).toList();
        List<String> actual = listPage().columnHeaders();
        Assert.assertEquals(actual, expected, "Unexpected columns on Plant List table");
        Assert.assertFalse(actual.contains("ID"), "Plant List table must not show an ID column");
    }

    @Then("the Add Plant button and row Edit and Delete actions should be visible on the Plant List")
    public void verifyAddEditDeleteControlsVisible() {
        PlantListPage page = listPage();
        Assert.assertTrue(page.isAddPlantButtonVisible(), "Add Plant button should be visible");
        List<PlantRow> rows = page.rowsOnCurrentPage();
        Assert.assertFalse(rows.isEmpty(), "Expected visible plant rows");
        for (PlantRow row : rows) {
            Assert.assertTrue(row.hasEditButton(), "Missing Edit button on row '" + row.name() + "'");
            Assert.assertTrue(row.hasDeleteButton(), "Missing Delete button on row '" + row.name() + "'");
        }
    }

    @Then("the Plant List should default to Name ascending sort with {int} rows on page 1")
    public void verifyDefaultNameAscendingAndPageSize(int expectedRowCount) {
        PlantListPage page = listPage();
        Assert.assertEquals(page.sortDirectionOf("name"), "ascending", "Default sort column Name should be ascending");
        Assert.assertTrue(page.hasAscendingArrowOn("name"), "Expected ascending arrow on Name column");
        List<PlantRow> rows = page.rowsOnCurrentPage();
        Assert.assertEquals(rows.size(), expectedRowCount, "Unexpected row count on page 1");

        List<String> names = rows.stream().map(PlantRow::name).toList();
        List<String> sorted = new ArrayList<>(names);
        sorted.sort(String.CASE_INSENSITIVE_ORDER);
        Assert.assertEquals(names, sorted, "Page 1 rows are not sorted by Name ascending");
        context.put("plantListPage1Names", names);
    }

    @Then("every row on the Plant List page should show sub-category above main category and two-decimal comma-formatted price without currency symbol, including {string} as {string}")
    public void verifyCategoryHierarchyAndPriceFormat(String samplePlantName, String expectedFormattedPrice) {
        PlantListPage page = listPage();
        List<PlantRow> rows = page.rowsOnCurrentPage();
        Assert.assertFalse(rows.isEmpty(), "Expected plant rows on current page");
        for (PlantRow row : rows) {
            Assert.assertFalse(row.subCategory().isEmpty(), "Missing sub-category for '" + row.name() + "'");
            Assert.assertFalse(row.mainCategory().isEmpty(), "Missing main category for '" + row.name() + "'");
            Assert.assertTrue(row.mainCategoryBelowSubCategory(),
                    "Main category should appear below sub-category for '" + row.name() + "'");
            Assert.assertTrue(FORMATTED_PRICE_PATTERN.matcher(row.price()).matches(),
                    "Price '" + row.price() + "' for '" + row.name()
                            + "' is not formatted with 2 decimals, thousands separators, and no currency symbol");
        }
        PlantRow sample = page.findRowByNameAcrossPages(samplePlantName);
        Assert.assertNotNull(sample, "Expected plant '" + samplePlantName + "' in the Plant List");
        Assert.assertEquals(sample.price(), expectedFormattedPrice,
                "Unexpected thousands-separated price formatting for '" + samplePlantName + "'");
    }

    @Then("the Plant List pagination summary for page {int} should match the total plant count")
    public void verifyPaginationSummaryForPage(int pageNumber) {
        int total = data.totalPlantsInDatabase();
        int from = (pageNumber - 1) * 10 + 1;
        int to = Math.min(pageNumber * 10, total);
        int expectedRowsOnPage = to - from + 1;
        String range = (from == to) ? String.valueOf(from) : (from + "\u2013" + to);
        String expectedSummary = "Showing " + range + " of " + total + " plants";

        PlantListPage page = listPage();
        List<String> actualRowNames = page.rowsOnCurrentPage().stream().map(PlantRow::name).toList();
        String actualSummary = page.summaryText();
        Assert.assertTrue(page.isPaginationDisplayed(), "Pagination controls should be visible when > 10 plants exist");
        Assert.assertEquals(page.rowCountOnCurrentPage(), expectedRowsOnPage,
                "Unexpected row count on page " + pageNumber
                        + " (displayed rows: " + actualRowNames + ", summary: '" + actualSummary + "')");
        Assert.assertEquals(actualSummary, expectedSummary,
                "Unexpected pagination summary on page " + pageNumber);

        if (pageNumber == 2 && context.has("plantListPage1Names")) {
            List<String> page1Names = context.get("plantListPage1Names");
            for (PlantRow row : page.rowsOnCurrentPage()) {
                Assert.assertFalse(page1Names.contains(row.name()),
                        "Plant '" + row.name() + "' appeared on both page 1 and page 2");
            }
        }
    }

    @Then("the Plant List Low stock badge visibility should match:")
    public void verifyLowBadgeVisibility(DataTable table) {
        PlantListPage page = listPage();
        for (Map<String, String> expected : table.asMaps()) {
            String plantName = expected.get("name").trim();
            String expectedQty = expected.get("quantity").trim();
            boolean shouldShowLow = Boolean.parseBoolean(expected.get("lowBadge").trim());

            PlantRow row = page.findRowByNameAcrossPages(plantName);
            Assert.assertNotNull(row, "Plant '" + plantName + "' not found on Plant List");
            Assert.assertEquals(row.quantity(), expectedQty, "Unexpected displayed quantity for '" + plantName + "'");
            Assert.assertEquals(row.hasLowBadge(), shouldShowLow,
                    "Unexpected Low badge presence for '" + plantName + "' (quantity " + expectedQty + ")");
            if (shouldShowLow) {
                Assert.assertEquals(row.lowBadgeText(), "Low", "Unexpected low-stock badge text");
                Assert.assertTrue(row.lowBadgeYellow(), "Expected yellow warning badge styling for '" + plantName + "'");
            }
        }
    }

    @Then("the Plant List should display {string} with zero plant rows and an empty summary")
    public void verifyEmptyPlantListSearchState(String expectedMessage) {
        PlantListPage page = listPage();
        Assert.assertTrue(page.isEmptyMessageDisplayed(), "Expected empty-state message to be displayed");
        Assert.assertEquals(page.emptyMessageText(), expectedMessage, "Unexpected empty-state message");
        Assert.assertEquals(page.rowCountOnCurrentPage(), 0, "Expected zero data rows when no plants match");
        Assert.assertEquals(page.summaryText(), "", "Expected summary text to be empty when no plants match");
    }

    @Then("the Plant List should display plant rows including {string} with a non-empty summary")
    public void verifyPlantListRestored(String expectedPlantName) {
        PlantListPage page = listPage();
        Assert.assertTrue(page.rowCountOnCurrentPage() > 0, "Expected plant rows after clearing search");
        Assert.assertFalse(page.summaryText().isEmpty(), "Expected non-empty list summary after clearing search");
        Assert.assertNotNull(page.findRowByNameAcrossPages(expectedPlantName),
                "Expected '" + expectedPlantName + "' to be visible after clearing search");
    }

    @Then("the Plant List category filter should start with {string} and group {string} with {string} followed by {string}")
    public void verifyGroupedCategoryFilterOnList(String expectedFirstOption, String mainGroup,
                                                  String expectedAllMainOption, String expectedSubCategoriesCsv) {
        PlantListPage page = listPage();
        Assert.assertEquals(page.firstCategoryFilterOption(), expectedFirstOption,
                "Category filter should start with '" + expectedFirstOption + "'");
        Assert.assertTrue(page.categoryFilterGroupNames().contains(mainGroup),
                "Expected optgroup '" + mainGroup + "' in category filter");

        List<String> groupOptions = page.categoryFilterOptionsUnderGroup(mainGroup);
        Assert.assertFalse(groupOptions.isEmpty(), "Optgroup '" + mainGroup + "' has no options");
        Assert.assertEquals(groupOptions.get(0), expectedAllMainOption,
                "First option in group '" + mainGroup + "' should be '" + expectedAllMainOption + "'");

        for (String sub : Arrays.stream(expectedSubCategoriesCsv.split(",")).map(String::trim).toList()) {
            Assert.assertTrue(groupOptions.subList(1, groupOptions.size()).contains(sub),
                    "Expected sub-category '" + sub + "' after '" + expectedAllMainOption + "' in " + groupOptions);
        }
    }

    @Then("the filtered Plant List should display {string} and exclude {string}")
    public void verifyFilteredPlantListContents(String expectedIncludedCsv, String expectedExcludedCsv) {
        List<String> shownNames = listPage().rowsAcrossAllPages().stream().map(PlantRow::name).toList();
        for (String inc : Arrays.stream(expectedIncludedCsv.split(",")).map(String::trim).toList()) {
            Assert.assertTrue(shownNames.contains(inc), "Expected '" + inc + "' in filtered list: " + shownNames);
        }
        for (String exc : Arrays.stream(expectedExcludedCsv.split(",")).map(String::trim).toList()) {
            Assert.assertFalse(shownNames.contains(exc), "Expected '" + exc + "' to be excluded from filtered list: " + shownNames);
        }
    }

    @Then("the Plant List {string} column should show a descending sort arrow and order prices {string} from highest to lowest")
    public void verifyDescendingPriceSortOrder(String field, String expectedPricesCsv) {
        PlantListPage page = listPage();
        Assert.assertEquals(page.sortDirectionOf(field), "descending",
                "Expected aria-sort='descending' on " + field + " header");
        Assert.assertTrue(page.hasDescendingArrowOn(field),
                "Expected descending sort arrow icon on " + field + " header");

        List<PlantRow> allRows = page.rowsAcrossAllPages();
        Assert.assertFalse(allRows.isEmpty(), "Expected rows on Plant List");

        BigDecimal previous = null;
        List<String> displayedPrices = new ArrayList<>();
        for (PlantRow row : allRows) {
            Assert.assertTrue(FORMATTED_PRICE_PATTERN.matcher(row.price()).matches(),
                    "Price '" + row.price() + "' does not have 2 decimal places");
            BigDecimal current = new BigDecimal(row.price().replace(",", ""));
            if (previous != null) {
                Assert.assertTrue(previous.compareTo(current) >= 0,
                        "Prices are not sorted descending: " + previous + " followed by " + current);
            }
            previous = current;
            displayedPrices.add(row.price());
        }

        List<String> expectedOrder = Arrays.stream(expectedPricesCsv.split(",")).map(String::trim).toList();
        List<String> matchingSubsequence = displayedPrices.stream().filter(expectedOrder::contains).toList();
        Assert.assertTrue(matchingSubsequence.containsAll(expectedOrder),
                "Missing expected prices " + expectedOrder + " in displayed list " + displayedPrices);
        int lastIndex = -1;
        for (String target : expectedOrder) {
            int idx = displayedPrices.indexOf(target);
            Assert.assertTrue(idx > lastIndex,
                    "Expected prices in descending order " + expectedOrder + ", but displayed: " + displayedPrices);
            lastIndex = idx;
        }
    }

    @Then("the Plant List should show plant {string} with price {string}")
    public void verifyPlantShownWithPrice(String expectedTrimmedName, String expectedPrice) {
        PlantRow row = listPage().findRowByNameAcrossPages(expectedTrimmedName);
        Assert.assertNotNull(row, "Expected plant '" + expectedTrimmedName + "' to appear in the Plant List");
        Assert.assertEquals(row.name(), expectedTrimmedName, "Plant name was not trimmed as expected");
        Assert.assertEquals(row.price(), expectedPrice, "Unexpected displayed price for '" + expectedTrimmedName + "'");
    }

    @Then("the browser should remain on the Plant form {string}")
    public void verifyBrowserRemainsOnPlantForm(String expectedPath) {
        String actualPath = formPage().currentPath();
        Assert.assertTrue(actualPath.startsWith(expectedPath),
                "Expected invalid form submission to remain on '" + expectedPath
                        + "', but browser navigated to '" + actualPath + "'");
    }

    @Then("the Plant form should display these red validation errors below each field:")
    public void verifyRedValidationErrorsBelowFields(DataTable table) {
        PlantFormPage form = formPage();
        for (Map<String, String> row : table.asMaps()) {
            String field = row.get("field").trim();
            String expectedMessage = row.get("message").trim();
            Assert.assertEquals(form.fieldErrorText(field), expectedMessage,
                    "Unexpected validation error for field '" + field + "'");
            Assert.assertTrue(form.isFieldErrorDisplayedInRedBelowInput(field),
                    "Validation error for field '" + field + "' should be visible in red below the input");
        }
    }

    @Then("the Plant form Name input should retain all {int} characters {string}")
    public void verifyNameInputRetainsAllCharacters(int expectedLength, String expectedValue) {
        String actual = formPage().nameValue();
        Assert.assertEquals(actual.length(), expectedLength, "Plant Name input truncated characters");
        Assert.assertEquals(actual, expectedValue, "Unexpected value in Plant Name input");
    }

    @Then("the Plant form field {string} should show the validation error {string}")
    public void verifySinglePlantFormFieldError(String field, String expectedMessage) {
        PlantFormPage form = formPage();
        Assert.assertEquals(form.fieldErrorText(field), expectedMessage,
                "Unexpected validation error for field '" + field + "'");
        Assert.assertTrue(form.isFieldErrorDisplayedInRedBelowInput(field),
                "Validation error for '" + field + "' should be displayed in red below its input");
    }

    @Then("the Add Plant Category dropdown should start with {string}, list {string} under group {string}, and not allow selecting {string}")
    public void verifyAddPlantCategoryDropdownSubCategoriesOnly(String expectedPlaceholder, String expectedSubCategoriesCsv,
                                                                String expectedGroupHeading, String nonSelectableMainCategory) {
        PlantFormPage form = formPage();
        Assert.assertEquals(form.firstCategoryOptionText(), expectedPlaceholder,
                "Add Plant category dropdown should start with '" + expectedPlaceholder + "'");
        Assert.assertEquals(form.selectedCategoryText(), expectedPlaceholder,
                "Default selected category option should be '" + expectedPlaceholder + "'");

        Assert.assertTrue(form.categoryOptGroupLabels().contains(expectedGroupHeading),
                "Expected optgroup heading '" + expectedGroupHeading + "' in Add Plant category dropdown");

        List<String> groupOptions = form.optionsUnderOptGroup(expectedGroupHeading);
        for (String sub : Arrays.stream(expectedSubCategoriesCsv.split(",")).map(String::trim).toList()) {
            Assert.assertTrue(groupOptions.contains(sub),
                    "Expected sub-category '" + sub + "' to be selectable under '" + expectedGroupHeading + "': " + groupOptions);
        }

        List<String> allSelectableOptions = form.allCategoryOptionTexts();
        Assert.assertFalse(allSelectableOptions.contains(nonSelectableMainCategory),
                "Main category '" + nonSelectableMainCategory + "' must not be a selectable option: " + allSelectableOptions);
    }

    @Then("the Edit Plant form initial Price value should be {string}")
    public void verifyInitialEditPlantPrice(String expectedPrice) {
        Assert.assertEquals(formPage().priceValue(), expectedPrice, "Unexpected initial Price value on Edit Plant form");
    }

    @Then("the page should display {string} with a {string} button instead of the edit form")
    public void verifyPlantNotFoundView(String expectedMessage, String expectedButtonLabel) {
        PlantFormPage form = formPage();
        Assert.assertTrue(form.isNotFoundDisplayed(), "Expected Plant not found view to be visible");
        Assert.assertEquals(form.notFoundText(), expectedMessage, "Unexpected not-found message");
        Assert.assertFalse(form.isFormDisplayed(), "Edit Plant form must not be displayed for a non-existent plant ID");
        Assert.assertTrue(form.isBackToPlantsButtonDisplayed(),
                "Expected '" + expectedButtonLabel + "' button to be displayed");
    }

    @Then("the admin should remain logged in on the Plant List page")
    public void verifyAdminRemainsLoggedInOnPlantList() {
        listPage().waitForLoaded();
        Assert.assertTrue(formPage().isAdminLoggedIn(), "Admin should remain logged in after clicking Back to Plants");
    }

    @Then("the plant {string} should remain in the Plant List")
    public void verifyPlantRemainsInList(String plantName) {
        Assert.assertNotNull(listPage().findRowByNameAcrossPages(plantName),
                "Expected plant '" + plantName + "' to remain in the Plant List");
    }

    @Then("the Admin login page form should be displayed")
    public void verifyAdminLoginFormDisplayed() {
        Assert.assertTrue(listPage().isAdminLoginFormDisplayed(),
                "Expected Admin login form to be displayed after guest redirect");
    }
}
