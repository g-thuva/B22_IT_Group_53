package com.group53.qa.steps.usermanagement;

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

    // ---------- helpers ----------

    private static List<String> split(String commaSeparated) {
        return Arrays.stream(commaSeparated.split(",")).map(String::trim).toList();
    }
}
