package com.group53.qa.pages.plants;

import com.group53.qa.pages.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;

import java.util.ArrayList;
import java.util.List;

/**
 * Admin App > Plants (/admin/plants): paginated table, search, grouped category filter,
 * sortable headers (Name, Price, Quantity), Low stock badge, and Edit/Delete row actions.
 */
public class PlantListPage extends BasePage {

    public static final String PATH = "/admin/plants";

    private static final By ADD_PLANT_BUTTON = testId("add-plant");
    private static final By SEARCH_INPUT = testId("plant-search");
    private static final By CATEGORY_FILTER = testId("plant-category-filter");
    private static final By SEARCH_BUTTON = testId("plant-search-button");
    private static final By RESET_BUTTON = testId("plant-reset-button");
    private static final By TABLE = testId("plants-table");
    private static final By HEADERS = By.cssSelector("[data-testid='plants-table'] thead th");
    private static final By ANY_BODY_ROW = By.cssSelector("#plants-body tr");
    private static final By DATA_ROWS = By.cssSelector("#plants-body tr[data-id]");
    private static final By EMPTY_MESSAGE = testId("plants-empty");
    private static final By LIST_SUMMARY = testId("list-summary");
    private static final By NEXT_PAGE = By.cssSelector("[data-testid='pagination'] button[aria-label='Next page']");
    private static final By PREVIOUS_PAGE = By.cssSelector("[data-testid='pagination'] button[aria-label='Previous page']");
    private static final By LOGIN_USERNAME = testId("login-username");
    private static final By LOGIN_PASSWORD = testId("login-password");
    private static final By LOGIN_SUBMIT = testId("login-submit");

    public record PlantRow(
            long id,
            String name,
            String subCategory,
            String mainCategory,
            boolean mainCategoryBelowSubCategory,
            String price,
            String quantity,
            boolean hasLowBadge,
            String lowBadgeText,
            boolean lowBadgeYellow,
            boolean hasEditButton,
            boolean hasDeleteButton
    ) {
    }

    public PlantListPage(WebDriver driver) {
        super(driver);
    }

    public PlantListPage openPage() {
        open(PATH);
        waitForLoaded();
        return this;
    }

    /**
     * Waits until the initial "Loading..." placeholder row has been replaced
     * by either rendered plant rows (tr[data-id]) or the empty message (plants-empty).
     */
    public PlantListPage waitForLoaded() {
        visible(TABLE);
        wait.until(ExpectedConditions.or(
                ExpectedConditions.presenceOfElementLocated(DATA_ROWS),
                ExpectedConditions.presenceOfElementLocated(EMPTY_MESSAGE)));
        return this;
    }

    public boolean isAddPlantButtonVisible() {
        return isDisplayed(ADD_PLANT_BUTTON) && "Add Plant".equals(text(ADD_PLANT_BUTTON));
    }

    public List<String> columnHeaders() {
        waitForLoaded();
        List<String> headers = new ArrayList<>();
        for (WebElement th : driver.findElements(HEADERS)) {
            headers.add(th.getText().trim());
        }
        return headers;
    }

    public List<PlantRow> rowsOnCurrentPage() {
        waitForLoaded();
        List<PlantRow> result = new ArrayList<>();
        for (WebElement row : driver.findElements(DATA_ROWS)) {
            result.add(toPlantRow(row));
        }
        return result;
    }

    public List<PlantRow> rowsAcrossAllPages() {
        waitForLoaded();
        goToFirstPage();
        List<PlantRow> all = new ArrayList<>(rowsOnCurrentPage());
        while (nextPageAvailable()) {
            goToNextPage();
            all.addAll(rowsOnCurrentPage());
        }
        goToFirstPage();
        return all;
    }

    public PlantRow findRowByNameAcrossPages(String plantName) {
        waitForLoaded();
        for (PlantRow row : rowsOnCurrentPage()) {
            if (row.name().equals(plantName)) {
                return row;
            }
        }
        goToFirstPage();
        while (true) {
            for (PlantRow row : rowsOnCurrentPage()) {
                if (row.name().equals(plantName)) {
                    return row;
                }
            }
            if (!nextPageAvailable()) {
                return null;
            }
            goToNextPage();
        }
    }

    public int rowCountOnCurrentPage() {
        waitForLoaded();
        return driver.findElements(DATA_ROWS).size();
    }

    public boolean isEmptyMessageDisplayed() {
        waitForLoaded();
        return isDisplayed(EMPTY_MESSAGE);
    }

    public String emptyMessageText() {
        waitForLoaded();
        return text(EMPTY_MESSAGE);
    }

    public String summaryText() {
        waitForLoaded();
        return driver.findElement(LIST_SUMMARY).getText().trim();
    }

    // ---------- search ----------

    public void searchByName(String keyword) {
        refreshAfter(() -> {
            type(SEARCH_INPUT, keyword);
            click(SEARCH_BUTTON);
        });
    }

    public void clearSearchAndReload() {
        refreshAfter(() -> {
            WebElement input = visible(SEARCH_INPUT);
            input.sendKeys(Keys.chord(Keys.CONTROL, "a"), Keys.BACK_SPACE);
            input.clear();
            click(RESET_BUTTON);
        });
    }

    // ---------- category filter ----------

    public String firstCategoryFilterOption() {
        waitForLoaded();
        List<WebElement> options = new Select(visible(CATEGORY_FILTER)).getOptions();
        return options.isEmpty() ? "" : options.get(0).getText().trim();
    }

    public List<String> categoryFilterGroupNames() {
        waitForLoaded();
        List<String> groups = new ArrayList<>();
        for (WebElement group : visible(CATEGORY_FILTER).findElements(By.tagName("optgroup"))) {
            groups.add(group.getDomAttribute("label"));
        }
        return groups;
    }

    public List<String> categoryFilterOptionsUnderGroup(String mainCategoryName) {
        waitForLoaded();
        List<String> options = new ArrayList<>();
        for (WebElement group : visible(CATEGORY_FILTER).findElements(By.tagName("optgroup"))) {
            if (mainCategoryName.equals(group.getDomAttribute("label"))) {
                for (WebElement opt : group.findElements(By.tagName("option"))) {
                    options.add(opt.getText().trim());
                }
            }
        }
        return options;
    }

    public void selectCategoryFilter(String visibleOptionText) {
        refreshAfter(() -> new Select(visible(CATEGORY_FILTER)).selectByVisibleText(visibleOptionText));
    }

    // ---------- sorting ----------

    /** field is "name", "price", or "quantity". Returns "ascending", "descending", or "none". */
    public String sortDirectionOf(String field) {
        waitForLoaded();
        By header = By.cssSelector("[data-testid='plants-table'] th[data-sort='" + field.toLowerCase() + "']");
        return visible(header).getDomAttribute("aria-sort");
    }

    public boolean hasDescendingArrowOn(String field) {
        waitForLoaded();
        By icon = By.cssSelector("[data-testid='plants-table'] th[data-sort='" + field.toLowerCase() + "'] .sort-icon");
        String classes = visible(icon).getDomAttribute("class");
        return classes != null && classes.contains("bi-arrow-down") && !classes.contains("bi-arrow-down-up");
    }

    public boolean hasAscendingArrowOn(String field) {
        waitForLoaded();
        By icon = By.cssSelector("[data-testid='plants-table'] th[data-sort='" + field.toLowerCase() + "'] .sort-icon");
        String classes = visible(icon).getDomAttribute("class");
        return classes != null && classes.contains("bi-arrow-up");
    }

    public void clickSortHeader(String field) {
        By button = By.cssSelector("[data-testid='plants-table'] th[data-sort='" + field.toLowerCase() + "'] button");
        refreshAfter(() -> click(button));
    }

    // ---------- pagination ----------

    public void goToPage(int pageNumber) {
        By pageButton = By.cssSelector("[data-testid='pagination'] button[aria-label='Page " + pageNumber + "']");
        refreshAfter(() -> click(pageButton));
    }

    public boolean isPaginationDisplayed() {
        waitForLoaded();
        return isDisplayed(By.cssSelector("[data-testid='pagination'] ul.pagination"));
    }

    // ---------- row actions ----------

    public void clickDeleteForPlant(String plantName) {
        WebElement row = locateRowElementAcrossPages(plantName);
        WebElement deleteBtn = row.findElement(By.cssSelector("button.btn-delete"));
        wait.until(ExpectedConditions.elementToBeClickable(deleteBtn)).click();
    }

    public boolean isAdminLoginFormDisplayed() {
        return visible(LOGIN_USERNAME).isDisplayed()
                && visible(LOGIN_PASSWORD).isDisplayed()
                && visible(LOGIN_SUBMIT).isDisplayed();
    }

    // ---------- internal helpers ----------

    private WebElement locateRowElementAcrossPages(String plantName) {
        waitForLoaded();
        WebElement found = findRowElementOnCurrentPage(plantName);
        if (found != null) {
            return found;
        }
        goToFirstPage();
        while (true) {
            found = findRowElementOnCurrentPage(plantName);
            if (found != null) {
                return found;
            }
            if (!nextPageAvailable()) {
                throw new IllegalStateException("Plant '" + plantName + "' was not found on any page of /admin/plants");
            }
            goToNextPage();
        }
    }

    private WebElement findRowElementOnCurrentPage(String plantName) {
        for (WebElement row : driver.findElements(DATA_ROWS)) {
            if (row.findElement(By.cssSelector("td.plant-name")).getText().trim().equals(plantName)) {
                return row;
            }
        }
        return null;
    }

    private void goToFirstPage() {
        while (true) {
            List<WebElement> prev = driver.findElements(PREVIOUS_PAGE);
            if (prev.isEmpty() || !prev.get(0).isEnabled()) {
                return;
            }
            refreshAfter(() -> click(PREVIOUS_PAGE));
        }
    }

    private boolean nextPageAvailable() {
        List<WebElement> next = driver.findElements(NEXT_PAGE);
        return !next.isEmpty() && next.get(0).isEnabled();
    }

    private void goToNextPage() {
        refreshAfter(() -> click(NEXT_PAGE));
    }

    private void refreshAfter(Runnable action) {
        waitForLoaded();
        WebElement previousRow = driver.findElements(ANY_BODY_ROW).get(0);
        action.run();
        wait.until(ExpectedConditions.stalenessOf(previousRow));
        waitForLoaded();
    }

    private static PlantRow toPlantRow(WebElement row) {
        long id = Long.parseLong(row.getDomAttribute("data-id"));
        String name = row.findElement(By.cssSelector("td.plant-name")).getText().trim();

        WebElement subEl = row.findElement(By.cssSelector("td.plant-category .category-sub"));
        String subCategory = subEl.getText().trim();
        List<WebElement> mainEls = row.findElements(By.cssSelector("td.plant-category .category-main"));
        String mainCategory = mainEls.isEmpty() ? "" : mainEls.get(0).getText().trim();
        boolean mainBelowSub = !mainEls.isEmpty() && mainEls.get(0).getRect().getY() > subEl.getRect().getY();

        String price = row.findElement(By.cssSelector("td.plant-price")).getText().trim();
        String quantity = row.findElement(By.cssSelector("td.plant-quantity .quantity-value")).getText().trim();

        List<WebElement> badges = row.findElements(By.cssSelector("td.plant-quantity .badge-low"));
        boolean hasLowBadge = !badges.isEmpty() && badges.get(0).isDisplayed();
        String lowBadgeText = hasLowBadge ? badges.get(0).getText().trim() : "";
        boolean lowBadgeYellow = false;
        if (hasLowBadge) {
            String classes = badges.get(0).getDomAttribute("class");
            String bg = badges.get(0).getCssValue("background-color").replaceAll("[^0-9,]", "");
            lowBadgeYellow = (classes != null && classes.contains("text-bg-warning")) || bg.startsWith("255,193,7");
        }

        List<WebElement> edits = row.findElements(By.cssSelector("a.btn-edit"));
        boolean hasEdit = !edits.isEmpty() && edits.get(0).isDisplayed() && "Edit".equals(edits.get(0).getText().trim());

        List<WebElement> deletes = row.findElements(By.cssSelector("button.btn-delete"));
        boolean hasDelete = !deletes.isEmpty() && deletes.get(0).isDisplayed() && "Delete".equals(deletes.get(0).getText().trim());

        return new PlantRow(
                id,
                name,
                subCategory,
                mainCategory,
                mainBelowSub,
                price,
                quantity,
                hasLowBadge,
                lowBadgeText,
                lowBadgeYellow,
                hasEdit,
                hasDelete
        );
    }
}
