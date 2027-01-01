package com.group53.qa.steps.usermanagement;

import com.group53.qa.api.UsersApi;
import com.group53.qa.config.ConfigReader;
import com.group53.qa.driver.DriverFactory;
import com.group53.qa.pages.common.ClientLoginPage;
import io.cucumber.java.After;
import org.openqa.selenium.WebDriver;
import com.group53.qa.context.TestContext;
import com.group53.qa.pages.admin.UsersPage;
import com.group53.qa.pages.common.ConfirmDialog;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;

import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Step definitions for the Admin App Users page (UM-UI-xx).
 * Test data (usernames, labels, colours) comes from the feature file.
 */
public class UserManagementUiSteps {

    private static final String CLIENT_BROWSER = "clientBrowser";

    private final TestContext context;

    public UserManagementUiSteps(TestContext context) {
        this.context = context;
    }

    private UsersPage usersPage() {
        return new UsersPage(context.getDriver());
    }

    private ConfirmDialog dialog() {
        return new ConfirmDialog(context.getDriver());
    }

    // ---------- navigation and actions ----------

    @Given("the admin opens the Users page")
    public void theAdminOpensTheUsersPage() {
        usersPage().openPage();
    }

    /** action is the button label: "Deactivate" or "Activate". */
    @When("the admin clicks {string} for the client {string}")
    public void theAdminClicksForTheClient(String action, String username) {
        usersPage().clickAction(action, username);
    }

    @When("the admin confirms the dialog")
    public void theAdminConfirmsTheDialog() {
        dialog().confirm();
    }

    @When("the admin cancels the dialog")
    public void theAdminCancelsTheDialog() {
        dialog().cancel();
    }

    // ---------- the table ----------

    @Then("the user table should have the columns {string}")
    public void theUserTableShouldHaveTheColumns(String columns) {
        Assert.assertEquals(usersPage().columnHeaders(), split(columns), "Unexpected columns in the user table");
    }

    @Then("the user table across all pages should include {string}")
    public void theUserTableShouldInclude(String usernames) {
        List<String> all = usersPage().usernamesOnAllPages();
        for (String username : split(usernames)) {
            Assert.assertTrue(all.contains(username), "'" + username + "' is not in the user table " + all);
        }
    }

    @Then("the user table across all pages should not include {string}")
    public void theUserTableShouldNotInclude(String usernames) {
        List<String> all = usersPage().usernamesOnAllPages();
        for (String username : split(usernames)) {
            Assert.assertFalse(all.contains(username), "'" + username + "' should not be in the user table " + all);
        }
    }

    @Then("the user table should be sorted by Registered Date with the newest first")
    public void theUserTableShouldBeSortedNewestFirst() {
        UsersPage page = usersPage();
        Assert.assertEquals(page.registeredDateSortOrder(), "descending",
                "The Registered Date column is not marked as sorted newest first");
        List<String> times = page.registeredTimesOnThisPage();
        List<String> newestFirst = new ArrayList<>(times);
        newestFirst.sort(Comparator.reverseOrder());   // ISO times sort correctly as text
        Assert.assertEquals(times, newestFirst, "The rows are not in newest-first order");
    }

    /** pattern uses Java date letters, e.g. "dd MMM yyyy" for "13 Dec 2026". */
    @Then("every Registered Date in the table should be shown in the format {string}")
    public void everyRegisteredDateShouldBeShownInTheFormat(String pattern) {
        DateTimeFormatter format = DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH);
        for (String shown : usersPage().registeredDatesOnThisPage()) {
            try {
                LocalDate.parse(shown, format);
            } catch (DateTimeParseException e) {
                Assert.fail("Registered Date '" + shown + "' is not in the format " + pattern);
            }
        }
    }

    // ---------- one client's row ----------

    @Then("the user table should show these statuses and actions:")
    public void theUserTableShouldShowTheseStatuses(DataTable table) {
        for (Map<String, String> row : table.asMaps()) {
            assertRow(row.get("username"), row.get("status"), row.get("colour"), row.get("action"));
        }
    }

    @Then("the client {string} should show a {word} {string} badge with the action {string}")
    public void theClientShouldShowABadge(String username, String colour, String status, String action) {
        assertRow(username, status, colour, action);
    }

    private void assertRow(String username, String status, String colour, String action) {
        UsersPage page = usersPage();
        Assert.assertEquals(page.statusOnceUpdated(username, status), status, "Unexpected status badge for '" + username + "'");
        Assert.assertEquals(page.statusColourOf(username), colour, "Unexpected badge colour for '" + username + "'");
        Assert.assertEquals(page.actionOf(username), action, "Unexpected action for '" + username + "'");
    }

    // ---------- the confirmation dialog ----------

    @Then("a confirmation dialog titled {string} should ask {string}")
    public void aConfirmationDialogShouldAsk(String title, String message) {
        ConfirmDialog confirm = dialog().waitUntilOpen();
        Assert.assertEquals(confirm.title(), title, "Unexpected dialog title");
        Assert.assertEquals(confirm.message(), message, "Unexpected dialog message");
    }

    @Then("the dialog should offer the buttons {string} and {string}")
    public void theDialogShouldOfferTheButtons(String cancel, String confirm) {
        ConfirmDialog dialog = dialog();
        Assert.assertEquals(dialog.cancelLabel(), cancel, "Unexpected cancel button");
        Assert.assertEquals(dialog.confirmLabel(), confirm, "Unexpected confirm button");
    }

    @Then("the confirmation dialog should be closed")
    public void theConfirmationDialogShouldBeClosed() {
        Assert.assertFalse(dialog().isOpen(), "The confirmation dialog is still open");
    }

    @Then("no confirmation dialog should be shown")
    public void noConfirmationDialogShouldBeShown() {
        Assert.assertFalse(dialog().opensWithin(Duration.ofSeconds(2)),
                "A confirmation dialog was shown, but none was expected");
    }

    // ---------- search, filter, sort ----------

    @When("the admin searches the user table for {string}")
    public void theAdminSearchesTheUserTableFor(String text) {
        usersPage().searchFor(text);
    }

    @Then("the user table should list exactly {string}")
    public void theUserTableShouldListExactly(String usernames) {
        Assert.assertEquals(usersPage().usernamesOnThisPage(), split(usernames), "Unexpected users in the table");
    }

    @Then("the user table should show no rows and the message {string}")
    public void theUserTableShouldShowNoRowsAndTheMessage(String message) {
        UsersPage page = usersPage();
        Assert.assertEquals(page.emptyMessage(), message, "Unexpected message in the empty table");
        Assert.assertEquals(page.rowCount(), 0, "The table should not show any client rows");
    }

    @Then("the status filter should be set to {string}")
    public void theStatusFilterShouldBeSetTo(String option) {
        Assert.assertEquals(usersPage().selectedStatusFilter(), option, "Unexpected status filter");
    }

    @When("the admin filters the user table by the status {string}")
    public void theAdminFiltersTheUserTableByTheStatus(String option) {
        usersPage().filterByStatus(option);
    }

    @Then("every client in the user table should have the status {string}")
    public void everyClientInTheUserTableShouldHaveTheStatus(String status) {
        List<String> statuses = usersPage().statusesOnAllPages();
        Assert.assertFalse(statuses.isEmpty(), "The table shows no clients");
        for (String actual : statuses) {
            Assert.assertEquals(actual, status, "A client with another status is listed");
        }
    }

    @When("the admin sorts the user table by {string}")
    public void theAdminSortsTheUserTableBy(String column) {
        usersPage().sortBy(column);
    }

    /** order is "A to Z" or "Z to A". Checks the column marker and the rows on every page. */
    @Then("the user table should be sorted by Username from {string}")
    public void theUserTableShouldBeSortedByUsername(String order) {
        boolean ascending = "A to Z".equals(order);
        UsersPage page = usersPage();
        Assert.assertEquals(page.sortOrderOf("Username"), ascending ? "ascending" : "descending",
                "The Username column is not marked as sorted " + order);
        List<String> shown = page.usernamesOnAllPages();
        List<String> sorted = new ArrayList<>(shown);
        sorted.sort(ascending ? String.CASE_INSENSITIVE_ORDER : String.CASE_INSENSITIVE_ORDER.reversed());
        Assert.assertEquals(shown, sorted, "The usernames are not sorted " + order);
        context.put("shownUsernames", shown);
    }

    @Then("the clients {string} should appear in that order")
    public void theClientsShouldAppearInThatOrder(String usernames) {
        List<String> expected = split(usernames);
        List<String> shown = context.get("shownUsernames");
        List<String> relevant = shown.stream().filter(expected::contains).toList();
        Assert.assertEquals(relevant, expected, "The clients are not listed in the expected order");
    }

    // ---------- pagination ----------

    @When("the admin goes to page {int} of the user table")
    public void theAdminGoesToPage(int page) {
        usersPage().goToPage(page);
    }

    /**
     * e.g. users 11 to 20: expects min(20, total) - 10 rows and the summary
     * "Showing 11–12 of 12 users" when there are 12 clients in total.
     */
    @Then("the user table should show users {int} to {int} of all clients")
    public void theUserTableShouldShowUsers(int first, int last) {
        int total = new UsersApi(context.api()).list(Map.of("size", 1)).jsonPath().getInt("data.totalElements");
        int lastShown = Math.min(last, total);
        UsersPage page = usersPage();
        Assert.assertEquals(page.rowCount(), lastShown - first + 1, "Unexpected number of rows on this page");
        // The page puts an en dash (U+2013) between the numbers, e.g. Showing 1-10 of 12 users
        Assert.assertEquals(page.listSummary(), "Showing " + first + "\u2013" + lastShown + " of " + total + " users",
                "Unexpected list summary");
        context.put("usersOnPage" + (first / 10 + 1), page.usernamesOnThisPage());
    }

    @Then("no client should appear on both page {int} and page {int}")
    public void noClientShouldAppearOnBothPages(int a, int b) {
        List<String> pageA = context.get("usersOnPage" + a);
        List<String> pageB = context.get("usersOnPage" + b);
        for (String username : pageB) {
            Assert.assertFalse(pageA.contains(username), "'" + username + "' is on both pages");
        }
    }

    // ---------- allowed actions ----------

    @Then("every client row should offer exactly one action, either {string} or {string}")
    public void everyClientRowShouldOfferExactlyOneAction(String first, String second) {
        List<List<String>> rows = usersPage().rowControlsOnAllPages();
        Assert.assertFalse(rows.isEmpty(), "The user table shows no clients");
        for (List<String> controls : rows) {
            Assert.assertEquals(controls.size(), 1, "A row offers more than one action: " + controls);
            Assert.assertTrue(controls.get(0).equals(first) || controls.get(0).equals(second),
                    "A row offers an unexpected action: " + controls);
        }
    }

    @Then("no client row should offer {string}")
    public void noClientRowShouldOffer(String actions) {
        List<String> forbidden = split(actions);
        for (List<String> controls : usersPage().rowControlsOnAllPages()) {
            for (String control : controls) {
                for (String action : forbidden) {
                    Assert.assertFalse(control.toLowerCase().contains(action.toLowerCase()),
                            "A row offers '" + control + "', which should not be available");
                }
            }
        }
    }

    // ---------- a client in a second browser ----------

    /**
     * Opens a second, separate browser for the client, so the admin and the
     * client are signed in at the same time (as two different people would be).
     */
    @Given("the client {string} with password {string} is logged in to the Client App in a second browser")
    public void theClientIsLoggedInInASecondBrowser(String username, String password) {
        WebDriver clientBrowser = DriverFactory.create();
        context.put(CLIENT_BROWSER, clientBrowser);
        String error = new ClientLoginPage(clientBrowser).openPage().loginAndGetError(username, password);
        Assert.assertEquals(error, "", "The client '" + username + "' could not log in to the Client App");
    }

    @When("the client opens {string} in the second browser")
    public void theClientOpensInTheSecondBrowser(String path) {
        clientBrowser().get(ConfigReader.baseUrl() + path);
    }

    @Then("the second browser should be on {string}")
    public void theSecondBrowserShouldBeOn(String path) {
        ClientLoginPage page = new ClientLoginPage(clientBrowser());
        page.waitForPath(path);
        Assert.assertTrue(page.currentPath().startsWith(path), "Unexpected page: " + page.currentPath());
    }

    @Then("the second browser should show the login message {string}")
    public void theSecondBrowserShouldShowTheLoginMessage(String message) {
        Assert.assertEquals(new ClientLoginPage(clientBrowser()).alertText(), message, "Unexpected login message");
    }

    /** Closes the client's browser, if this scenario opened one. */
    @After("@ui")
    public void closeSecondBrowser() {
        if (context.has(CLIENT_BROWSER)) {
            clientBrowser().quit();
        }
    }

    private WebDriver clientBrowser() {
        return context.get(CLIENT_BROWSER);
    }

    // ---------- helpers ----------

    private static List<String> split(String commaSeparated) {
        return Arrays.stream(commaSeparated.split(",")).map(String::trim).toList();
    }
}
