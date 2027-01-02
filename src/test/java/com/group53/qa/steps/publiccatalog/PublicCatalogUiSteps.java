package com.group53.qa.steps.publiccatalog;

import com.group53.qa.api.PublicCatalogApi;
import com.group53.qa.context.TestContext;
import com.group53.qa.pages.common.AppShell;
import com.group53.qa.pages.common.ClientLoginPage;
import com.group53.qa.pages.publiccatalog.CatalogPage;
import com.group53.qa.pages.publiccatalog.ClientHeader;
import com.group53.qa.pages.publiccatalog.PlantDetailsPage;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.openqa.selenium.WebElement;
import org.testng.Assert;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Step definitions for the Client App Plant Catalog, Plant Details and header (CAT-UI-xx).
 * Common steps (opening a URL, checking the current page, logging in) are in CommonUiSteps.
 */
public class PublicCatalogUiSteps {

    /** Bootstrap badge colours used by the page: text-bg-success, badge-orange and text-bg-danger. */
    private static final Map<String, String> COLOURS = Map.of(
            "green", "25,135,84",
            "orange", "253,126,20",
            "red", "220,53,69");

    private final TestContext context;
    private final PublicCatalogApi catalogApi;

    public PublicCatalogUiSteps(TestContext context) {
        this.context = context;
        this.catalogApi = new PublicCatalogApi(context.api());
    }

    private CatalogPage catalog() {
        return new CatalogPage(context.getDriver());
    }

    private PlantDetailsPage details() {
        return new PlantDetailsPage(context.getDriver());
    }

    private ClientHeader header() {
        return new ClientHeader(context.getDriver());
    }

    // ---------- actions ----------

    @When("the user opens the plant catalog")
    public void theUserOpensThePlantCatalog() {
        catalog().openPage();
    }

    @When("the user searches the catalog for {string}")
    public void theUserSearchesTheCatalogFor(String text) {
        catalog().search(text);
    }

    @When("the user filters the catalog by the category {string}")
    public void theUserFiltersTheCatalogByTheCategory(String option) {
        catalog().filterByCategory(option);
    }

    @When("the user sorts the catalog by {string}")
    public void theUserSortsTheCatalogBy(String option) {
        catalog().sortBy(option);
    }

    @When("the user goes to page {int} of the catalog")
    public void theUserGoesToPageOfTheCatalog(int page) {
        catalog().goToPage(page);
    }

    @When("the user clicks the name of {string}")
    public void theUserClicksTheNameOf(String plant) {
        catalog().clickPlantName(plant);
    }

    @When("the user clicks the Buy button of {string}")
    public void theUserClicksTheBuyButtonOf(String plant) {
        catalog().clickBuy(plant);
    }

    @When("the user opens the details page of {string}")
    public void theUserOpensTheDetailsPageOf(String plant) {
        details().openPage(plantId(plant));
    }

    @When("the user clicks Back to Catalog")
    public void theUserClicksBackToCatalog() {
        details().backToCatalog();
    }

    /** Logs in on the login page that is already open, so its returnTo address is kept. */
    @When("the user logs in on this page as {string} with password {string}")
    public void theUserLogsInOnThisPageAs(String username, String password) {
        new ClientLoginPage(context.getDriver()).loginAs(username, password);
    }

    @When("the user clicks {string} in the header")
    public void theUserClicksInTheHeader(String link) {
        header().click(link);
    }

    // ---------- page and header ----------

    @Then("the page title should be {string}")
    public void thePageTitleShouldBe(String expected) {
        Assert.assertEquals(new AppShell(context.getDriver()).pageTitle(), expected, "Unexpected page title");
    }

    @Then("the header should show the links {string}")
    public void theHeaderShouldShowTheLinks(String links) {
        for (String link : list(links)) {
            Assert.assertTrue(header().waitForLink(link), "The header should show the link '" + link + "'");
        }
    }

    @Then("the header should not show the links {string}")
    public void theHeaderShouldNotShowTheLinks(String links) {
        for (String link : list(links)) {
            Assert.assertFalse(header().showsLink(link), "The header should not show the link '" + link + "'");
        }
    }

    @Then("the header should show the QA Training App logo and name")
    public void theHeaderShouldShowTheLogoAndName() {
        Assert.assertTrue(header().showsBrand("QA Training App"), "The header should show the logo and \"QA Training App\"");
    }

    @Then("the header link {string} should be highlighted")
    public void theHeaderLinkShouldBeHighlighted(String link) {
        Assert.assertTrue(header().isHighlighted(link), "The header link '" + link + "' should be highlighted");
    }

    @Then("the login page should return the user to the Buy page of {string}")
    public void theLoginPageShouldReturnTheUserToTheBuyPageOf(String plant) {
        Assert.assertEquals(queryParams().get("returnTo"), "/client/plants/" + plantId(plant) + "/buy",
                "Unexpected returnTo address on the login page");
    }

    @Then("the browser should be on the Buy page of {string}")
    public void theBrowserShouldBeOnTheBuyPageOf(String plant) {
        String path = "/client/plants/" + plantId(plant) + "/buy";
        PlantDetailsPage page = details();
        page.waitForPath(path);
        Assert.assertEquals(page.currentPath(), path, "Unexpected page");
    }

    @Then("the header should show the username {string}")
    public void theHeaderShouldShowTheUsername(String username) {
        Assert.assertEquals(header().username(), username, "Unexpected username in the header");
    }

    @Then("the Client login page should be shown")
    public void theClientLoginPageShouldBeShown() {
        Assert.assertTrue(new ClientLoginPage(context.getDriver()).isShown(), "The Client login page is not shown");
    }

    // ---------- catalog list ----------

    @Then("the catalog should show at most {int} plants sorted by name from A to Z")
    public void theCatalogShouldShowAtMostPlantsSortedByName(int max) {
        List<String> names = catalog().plantNames();
        Assert.assertFalse(names.isEmpty(), "The catalog shows no plants");
        Assert.assertTrue(names.size() <= max, "Expected at most " + max + " plants, the page shows " + names.size());
        for (int i = 1; i < names.size(); i++) {
            Assert.assertTrue(String.CASE_INSENSITIVE_ORDER.compare(names.get(i - 1), names.get(i)) <= 0,
                    "Plants are not sorted from A to Z: '" + names.get(i - 1) + "' comes before '" + names.get(i) + "'");
        }
    }

    @Then("the catalog should show {int} plants")
    public void theCatalogShouldShowPlants(int count) {
        Assert.assertEquals(catalog().plantNames().size(), count, "Unexpected number of plants on the page");
    }

    @Then("the catalog should show the plants {string} in this order")
    public void theCatalogShouldShowThePlants(String plants) {
        Assert.assertEquals(catalog().plantNames(), list(plants), "Unexpected plants on the page");
    }

    @Then("the catalog should not show the plant {string}")
    public void theCatalogShouldNotShowThePlant(String plant) {
        Assert.assertFalse(catalog().plantNames().contains(plant), plant + " should not be shown");
    }

    @Then("the catalog should show the prices {string} in this order")
    public void theCatalogShouldShowThePrices(String prices) {
        Assert.assertEquals(catalog().prices(), list(prices), "Unexpected prices on the page");
    }

    @Then("the first plant should be {string} and the last plant should be {string}")
    public void theFirstAndLastPlantShouldBe(String first, String last) {
        List<String> names = catalog().plantNames();
        Assert.assertFalse(names.isEmpty(), "The catalog shows no plants");
        Assert.assertEquals(names.get(0), first, "Unexpected first plant");
        Assert.assertEquals(names.get(names.size() - 1), last, "Unexpected last plant");
    }

    @Then("the catalog summary should be {string}")
    public void theCatalogSummaryShouldBe(String expected) {
        Assert.assertEquals(catalog().summary(), expected, "Unexpected list summary");
    }

    @Then("the catalog summary should be empty")
    public void theCatalogSummaryShouldBeEmpty() {
        Assert.assertEquals(catalog().summaryAsShown(), "", "The list summary should be empty");
    }

    @Then("the catalog pagination should show {int} pages")
    public void theCatalogPaginationShouldShowPages(int pages) {
        Assert.assertEquals(catalog().pageCount(), pages, "Unexpected number of pages");
    }

    @Then("the category filter should start with {string}")
    public void theCategoryFilterShouldStartWith(String option) {
        Assert.assertEquals(catalog().firstCategoryOption(), option, "Unexpected first option of the category filter");
    }

    /** The page shows the same settings again and keeps them in its address (SRS v2.2, 7.4). */
    @Then("the catalog should keep the search {string}, the category {string}, the sort {string} and page {int}")
    public void theCatalogShouldKeepTheSettings(String search, String category, String sort, int page) {
        CatalogPage catalogPage = catalog();
        Assert.assertEquals(catalogPage.searchValue(), search, "Search box");
        Assert.assertEquals(catalogPage.selectedCategory(), category, "Category filter");
        Assert.assertEquals(catalogPage.selectedSort(), sort, "Sort");

        Map<String, String> query = queryParams();
        Assert.assertEquals(query.get("search"), search, "search in the address");
        Assert.assertEquals(query.get("categoryId"), catalogPage.selectedCategoryValue(), "categoryId in the address");
        Assert.assertEquals(query.get("sortBy") + "-" + query.get("sortDir"), catalogPage.selectedSortValue(),
                "sortBy and sortDir in the address");
        Assert.assertEquals(query.getOrDefault("page", "1"), String.valueOf(page), "page in the address");
    }

    @Then("the catalog should show the message {string}")
    public void theCatalogShouldShowTheMessage(String message) {
        Assert.assertEquals(catalog().emptyMessage(), message, "Unexpected catalog message");
    }

    @Then("the category filter should list {string} with the options {string}")
    public void theCategoryFilterShouldList(String main, String options) {
        Map<String, List<String>> groups = catalog().categoryFilterGroups();
        Assert.assertTrue(groups.containsKey(main), "The category filter has no group '" + main + "': " + groups.keySet());
        Assert.assertEquals(groups.get(main), list(options), "Unexpected options under " + main);
    }

    // ---------- one plant card ----------

    @Then("the card of {string} should show the category {string} and the price {string}")
    public void theCardShouldShowTheCategoryAndThePrice(String plant, String category, String price) {
        Assert.assertEquals(catalog().categoryOf(plant), category, "Unexpected category of " + plant);
        Assert.assertEquals(catalog().priceOf(plant), price, "Unexpected price of " + plant);
    }

    @Then("the card of {string} should show a plant icon and a link to its details page")
    public void theCardShouldShowAPlantIconAndALink(String plant) {
        Assert.assertTrue(catalog().hasPlantIcon(plant), "The card of " + plant + " should show a plant icon");
        Assert.assertEquals(catalog().detailsLinkOf(plant), "/client/plants/" + plantId(plant),
                "The name of " + plant + " should link to its details page");
    }

    @Then("the card of {string} should show the stock badge {string} in {string}")
    public void theCardShouldShowTheStockBadge(String plant, String badge, String colour) {
        WebElement element = catalog().badgeOf(plant);
        Assert.assertEquals(element.getText().trim(), badge, "Unexpected stock badge of " + plant);
        Assert.assertEquals(colourOf(element), colour, "Unexpected badge colour of " + plant);
    }

    /** "enabled" or "disabled". */
    @Then("the Buy button of {string} should be {string}")
    public void theBuyButtonShouldBe(String plant, String state) {
        Assert.assertEquals(catalog().isBuyEnabled(plant) ? "enabled" : "disabled", state,
                "Unexpected Buy button of " + plant);
    }

    /** "none" when the badge must not reveal a number, otherwise the number it must show. */
    @Then("the badge of {string} should reveal the quantity {string}")
    public void theBadgeShouldRevealTheQuantity(String plant, String quantity) {
        String badge = catalog().badgeOf(plant).getText().trim();
        if ("none".equals(quantity)) {
            Assert.assertFalse(badge.matches(".*\\d.*"), "The badge of " + plant + " should not show a quantity: " + badge);
        } else {
            Assert.assertTrue(badge.matches(".*\\b" + quantity + "\\b.*"),
                    "The badge of " + plant + " should show the quantity " + quantity + ": " + badge);
        }
    }

    // ---------- details page ----------

    @Then("the browser should be on the details page of {string}")
    public void theBrowserShouldBeOnTheDetailsPageOf(String plant) {
        String path = "/client/plants/" + plantId(plant);
        PlantDetailsPage page = details();
        page.waitForPath(path);
        Assert.assertEquals(page.currentPath(), path, "Unexpected page");
        page.waitUntilLoaded();
    }

    @Then("the details page should show the name {string}")
    public void theDetailsPageShouldShowTheName(String name) {
        Assert.assertEquals(details().waitUntilLoaded().name(), name, "Unexpected plant name");
    }

    @Then("the details page should show the category {string}")
    public void theDetailsPageShouldShowTheCategory(String category) {
        Assert.assertEquals(details().waitUntilLoaded().category(), category, "Unexpected category");
    }

    @Then("the details page should show the price {string}")
    public void theDetailsPageShouldShowThePrice(String price) {
        Assert.assertEquals(details().waitUntilLoaded().price(), price, "Unexpected price");
    }

    @Then("the details page should show the stock badge {string} in {string}")
    public void theDetailsPageShouldShowTheStockBadge(String badge, String colour) {
        WebElement element = details().waitUntilLoaded().badge();
        Assert.assertEquals(element.getText().trim(), badge, "Unexpected stock badge");
        Assert.assertEquals(colourOf(element), colour, "Unexpected badge colour");
    }

    /** "enabled" or "disabled". */
    @Then("the Buy button on the details page should be {string}")
    public void theBuyButtonOnTheDetailsPageShouldBe(String state) {
        Assert.assertEquals(details().waitUntilLoaded().isBuyEnabled() ? "enabled" : "disabled", state,
                "Unexpected Buy button on the details page");
    }

    @Then("the details page should show the message {string}")
    public void theDetailsPageShouldShowTheMessage(String message) {
        Assert.assertEquals(details().waitUntilLoaded().notFoundMessage(), message, "Unexpected message");
    }

    @Then("the details page should show the Back to Catalog link")
    public void theDetailsPageShouldShowTheBackToCatalogLink() {
        Assert.assertTrue(details().waitUntilLoaded().isBackShown(), "The Back to Catalog link is not shown");
    }

    @Then("the details page should show the text {string}")
    public void theDetailsPageShouldShowTheText(String text) {
        Assert.assertTrue(details().waitUntilLoaded().showsText(text), "The page should show: " + text);
    }

    @Then("the browser tab title should be {string}")
    public void theBrowserTabTitleShouldBe(String title) {
        Assert.assertEquals(details().tabTitle(title), title, "Unexpected browser tab title");
    }

    @Then("the details page should not show a Buy button")
    public void theDetailsPageShouldNotShowABuyButton() {
        Assert.assertFalse(details().waitUntilLoaded().isBuyShown(), "A Buy button should not be shown");
    }

    // ---------- helpers ----------

    private long plantId(String plant) {
        Long id = catalogApi.plantId(plant);
        Assert.assertNotNull(id, "The plant '" + plant + "' is not in the catalog");
        return id;
    }

    /** The query parameters of the current address, decoded (returnTo=%2Fclient... -> /client...). */
    private Map<String, String> queryParams() {
        Map<String, String> params = new HashMap<>();
        String query = URI.create(context.getDriver().getCurrentUrl()).getRawQuery();
        if (query == null) {
            return params;
        }
        for (String pair : query.split("&")) {
            String[] keyValue = pair.split("=", 2);
            params.put(URLDecoder.decode(keyValue[0], StandardCharsets.UTF_8),
                    keyValue.length > 1 ? URLDecoder.decode(keyValue[1], StandardCharsets.UTF_8) : "");
        }
        return params;
    }

    /** "green", "orange" or "red", worked out from the badge's background colour. */
    private static String colourOf(WebElement badge) {
        String actual = badge.getCssValue("background-color");
        // Chrome reports "rgba(25, 135, 84, 1)", Firefox "rgb(25, 135, 84)": compare the red,green,blue part.
        String[] parts = actual.replaceAll("[^0-9,]", "").split(",");
        String redGreenBlue = parts.length >= 3 ? parts[0] + "," + parts[1] + "," + parts[2] : actual;
        for (Map.Entry<String, String> colour : COLOURS.entrySet()) {
            if (colour.getValue().equals(redGreenBlue)) {
                return colour.getKey();
            }
        }
        return actual;
    }

    /** "A, B, C" -> [A, B, C] */
    private static List<String> list(String commaSeparated) {
        return Arrays.stream(commaSeparated.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }
}
