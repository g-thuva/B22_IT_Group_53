package com.group53.qa.pages.admin;

import com.group53.qa.pages.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Admin App > Users (/admin/users): the client table, its badges and
 * action buttons, and its pagination. Only locators and actions live here;
 * the checks are done in the step definitions.
 */
public class UsersPage extends BasePage {

    private static final String PATH = "/admin/users";

    private static final By TABLE = testId("users-table");
    private static final By HEADERS = By.cssSelector("[data-testid='users-table'] thead th");
    private static final By ROWS = By.cssSelector("#users-body tr[data-id]");
    private static final By USERNAME_CELL = By.cssSelector("td.user-username");
    private static final By REGISTERED_CELL = By.cssSelector("td.user-registered");
    private static final By STATUS_BADGE = By.cssSelector("td.user-status span.badge");
    private static final By STATUS_BADGE_ANY_ROW = By.cssSelector("#users-body td.user-status span.badge");
    private static final By ACTION_BUTTON = By.cssSelector("td.text-end button");
    private static final By NEXT_PAGE = By.cssSelector("[data-testid='pagination'] button[aria-label='Next page']");
    private static final By PREVIOUS_PAGE = By.cssSelector("[data-testid='pagination'] button[aria-label='Previous page']");
    private static final By REGISTERED_HEADER = By.cssSelector("th[data-sort='registeredDate']");
    private static final By ANY_BODY_ROW = By.cssSelector("#users-body tr");
    private static final By EMPTY_MESSAGE = testId("users-empty");
    private static final By SEARCH_INPUT = testId("user-search");
    private static final By SEARCH_BUTTON = testId("user-search-button");
    private static final By STATUS_FILTER = testId("user-status-filter");
    private static final By LIST_SUMMARY = testId("list-summary");

    /** Bootstrap badge colours used by the app: text-bg-success and text-bg-secondary. */
    private static final Map<String, String> COLOURS = Map.of(
            "green", "25,135,84",
            "grey", "108,117,125");

    public UsersPage(WebDriver driver) {
        super(driver);
    }

    public UsersPage openPage() {
        open(PATH);
        waitForRows();
        return this;
    }

    // ---------- table ----------

    public List<String> columnHeaders() {
        visible(TABLE);
        List<String> headers = new ArrayList<>();
        for (WebElement th : driver.findElements(HEADERS)) {
            headers.add(th.getText().trim());
        }
        return headers;
    }

    public List<String> usernamesOnThisPage() {
        return cellTexts(USERNAME_CELL);
    }

    public List<String> registeredDatesOnThisPage() {
        return cellTexts(REGISTERED_CELL);
    }

    /** The exact registration time of each row (the cell's title attribute, ISO format). */
    public List<String> registeredTimesOnThisPage() {
        List<String> times = new ArrayList<>();
        for (WebElement cell : driver.findElements(REGISTERED_CELL)) {
            times.add(cell.getDomAttribute("title"));
        }
        return times;
    }

    /** "ascending", "descending" or "none", from the column header's aria-sort. */
    public String registeredDateSortOrder() {
        return visible(REGISTERED_HEADER).getDomAttribute("aria-sort");
    }

    /** Usernames on every page: clicks Next until the last page, then goes back to page 1. */
    public List<String> usernamesOnAllPages() {
        return acrossAllPages(this::usernamesOnThisPage);
    }

    /** Status badges on every page, in the same way. */
    public List<String> statusesOnAllPages() {
        return acrossAllPages(() -> cellTexts(STATUS_BADGE_ANY_ROW));
    }

    /** For every row on every page: the labels of all buttons and links in that row. */
    public List<List<String>> rowControlsOnAllPages() {
        return acrossAllPages(() -> {
            List<List<String>> rows = new ArrayList<>();
            for (WebElement row : driver.findElements(ROWS)) {
                List<String> labels = new ArrayList<>();
                for (WebElement control : row.findElements(By.cssSelector("button, a"))) {
                    labels.add(control.getText().trim());
                }
                rows.add(labels);
            }
            return rows;
        });
    }

    public int rowCount() {
        return driver.findElements(ROWS).size();
    }

    public String listSummary() {
        return text(LIST_SUMMARY);
    }

    /** The message shown in place of the rows, e.g. "No users found". */
    public String emptyMessage() {
        return text(EMPTY_MESSAGE);
    }

    // ---------- search, filter, sort, pages ----------

    public void searchFor(String text) {
        refreshAfter(() -> {
            type(SEARCH_INPUT, text);
            click(SEARCH_BUTTON);
        });
    }

    /** option is the visible text: "All", "Active" or "Inactive". */
    public void filterByStatus(String option) {
        refreshAfter(() -> new Select(visible(STATUS_FILTER)).selectByVisibleText(option));
    }

    public String selectedStatusFilter() {
        return new Select(visible(STATUS_FILTER)).getFirstSelectedOption().getText().trim();
    }

    /** Clicks a sortable column header, e.g. "Username". Each click switches the direction. */
    public void sortBy(String column) {
        By header = By.xpath("//table[@data-testid='users-table']//th[@data-sort][.//span[normalize-space()='"
                + column + "']]//button");
        refreshAfter(() -> click(header));
    }

    /** aria-sort of a sortable column: "ascending", "descending" or "none". */
    public String sortOrderOf(String column) {
        By header = By.xpath("//table[@data-testid='users-table']//th[@data-sort][.//span[normalize-space()='"
                + column + "']]");
        return visible(header).getDomAttribute("aria-sort");
    }

    public void goToPage(int page) {
        changePage(By.cssSelector("[data-testid='pagination'] button[aria-label='Page " + page + "']"));
    }

    // ---------- one client's row ----------

    public String statusOf(String username) {
        return rowOf(username).findElement(STATUS_BADGE).getText().trim();
    }

    /**
     * The status badge, after giving the table time to refresh once an action
     * was taken. Returns what is shown at the end, even if it never matched.
     */
    public String statusOnceUpdated(String username, String expected) {
        try {
            wait.ignoring(StaleElementReferenceException.class)
                    .until(d -> expected.equals(statusOf(username)));
        } catch (TimeoutException e) {
            // fall through: the assertion in the step reports the real value
        }
        return statusOf(username);
    }

    /** "green" or "grey", worked out from the badge's background colour. */
    public String statusColourOf(String username) {
        String actual = rowOf(username).findElement(STATUS_BADGE).getCssValue("background-color");
        // Chrome reports "rgba(25, 135, 84, 1)", Firefox "rgb(25, 135, 84)": compare the red,green,blue part.
        String rgb = actual.replaceAll("[^0-9,]", "");
        String[] parts = rgb.split(",");
        String redGreenBlue = parts.length >= 3 ? parts[0] + "," + parts[1] + "," + parts[2] : rgb;
        for (Map.Entry<String, String> colour : COLOURS.entrySet()) {
            if (colour.getValue().equals(redGreenBlue)) {
                return colour.getKey();
            }
        }
        return actual;
    }

    public String actionOf(String username) {
        return rowOf(username).findElement(ACTION_BUTTON).getText().trim();
    }

    /** Clicks the row's action button (Deactivate or Activate) after checking its label. */
    public void clickAction(String action, String username) {
        WebElement button = rowOf(username).findElement(ACTION_BUTTON);
        String label = button.getText().trim();
        if (!label.equals(action)) {
            throw new IllegalStateException("The row of '" + username + "' offers '" + label + "', not '" + action + "'");
        }
        wait.until(ExpectedConditions.elementToBeClickable(button)).click();
    }

    // ---------- helpers ----------

    /**
     * The row of this client. The table shows 10 clients per page, so this
     * goes through the pages until the client is found.
     */
    private WebElement rowOf(String username) {
        waitForRows();
        // Fast path: the row is usually on the page already shown.
        WebElement row = findRowOnThisPage(username);
        if (row != null) {
            return row;
        }
        // Otherwise search every page from the first one, in order.
        goToFirstPage();
        while (true) {
            row = findRowOnThisPage(username);
            if (row != null) {
                return row;
            }
            if (!nextPageAvailable()) {
                throw new IllegalStateException("No row for '" + username + "' on any page of the user table");
            }
            goToNextPage();
        }
    }

    private WebElement findRowOnThisPage(String username) {
        for (WebElement row : driver.findElements(ROWS)) {
            if (row.findElement(USERNAME_CELL).getText().trim().equals(username)) {
                return row;
            }
        }
        return null;
    }

    /** Clicks Previous until page 1 is shown (does nothing when there is only one page). */
    private void goToFirstPage() {
        while (true) {
            List<WebElement> previous = driver.findElements(PREVIOUS_PAGE);
            if (previous.isEmpty() || !previous.get(0).isEnabled()) {
                return;
            }
            changePage(PREVIOUS_PAGE);
        }
    }

    private <T> List<T> acrossAllPages(java.util.function.Supplier<List<T>> read) {
        waitForRows();
        goToFirstPage();
        List<T> all = new ArrayList<>(read.get());
        while (nextPageAvailable()) {
            goToNextPage();
            all.addAll(read.get());
        }
        goToFirstPage();
        return all;
    }

    /**
     * Runs an action that reloads the table (search, filter, sort) and waits
     * until the old rows are replaced by the new result.
     */
    private void refreshAfter(Runnable action) {
        WebElement before = driver.findElements(ANY_BODY_ROW).get(0);
        action.run();
        wait.until(ExpectedConditions.stalenessOf(before));
        wait.until(ExpectedConditions.presenceOfElementLocated(ANY_BODY_ROW));
    }

    private boolean nextPageAvailable() {
        List<WebElement> next = driver.findElements(NEXT_PAGE);
        return !next.isEmpty() && next.get(0).isEnabled();
    }

    private void goToNextPage() {
        changePage(NEXT_PAGE);
    }

    /** Clicks a pagination button and waits until the old rows are replaced. */
    private void changePage(By button) {
        WebElement firstRow = driver.findElements(ROWS).get(0);
        click(button);
        wait.until(ExpectedConditions.stalenessOf(firstRow));
        waitForRows();
    }

    /** Waits until the table shows either client rows or its "No users found" message. */
    private void waitForRows() {
        wait.until(ExpectedConditions.or(
                ExpectedConditions.presenceOfElementLocated(ROWS),
                ExpectedConditions.presenceOfElementLocated(EMPTY_MESSAGE)));
    }

    private List<String> cellTexts(By cell) {
        waitForRows();
        List<String> texts = new ArrayList<>();
        for (WebElement element : driver.findElements(cell)) {
            texts.add(element.getText().trim());
        }
        return texts;
    }
}
