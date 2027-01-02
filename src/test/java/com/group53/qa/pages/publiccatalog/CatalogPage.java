package com.group53.qa.pages.publiccatalog;

import com.group53.qa.pages.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Client App > Plant Catalog (/client/plants): search, category filter, sort,
 * the plant cards (name, category, price, stock badge, Buy) and the pagination.
 *
 * The page script draws the cards after each change, so every action waits
 * until the old cards are gone and the new result (cards or "No plants found") is shown.
 */
public class CatalogPage extends BasePage {

    public static final String PATH = "/client/plants";

    private static final By SEARCH = testId("catalog-search");
    private static final By SEARCH_BUTTON = testId("catalog-search-button");
    private static final By CATEGORY_FILTER = testId("catalog-category-filter");
    private static final By SORT = testId("catalog-sort");
    private static final By LIST_SUMMARY = testId("list-summary");
    private static final By EMPTY = testId("catalog-empty");
    private static final By GRID_ITEMS = By.cssSelector("[data-testid='plant-grid'] > *");
    private static final By CARDS = By.cssSelector("[data-testid='plant-grid'] .plant-card");

    // Parts of one card (the cards have no data-testid, so these are the page's own class names)
    private static final By CARD_NAME = By.cssSelector(".plant-name");
    private static final By CARD_CATEGORY = By.cssSelector(".plant-category");
    private static final By CARD_PRICE = By.cssSelector(".plant-price");
    private static final By CARD_BADGE = By.cssSelector(".stock-badge");
    private static final By CARD_BUY = By.cssSelector(".btn-buy");
    private static final By CARD_ICON = By.cssSelector(".plant-thumb");
    private static final By PAGE_BUTTONS = By.cssSelector("[data-testid='pagination'] button[aria-label^='Page ']");

    public CatalogPage(WebDriver driver) {
        super(driver);
        // The cards are drawn again after every change; a card read mid-redraw is simply read again.
        wait.ignoring(StaleElementReferenceException.class);
    }

    public CatalogPage openPage() {
        open(PATH);
        waitForResult();
        return this;
    }

    // ---------- actions ----------

    public void search(String text) {
        afterRedraw(() -> {
            type(SEARCH, text);
            click(SEARCH_BUTTON);
        });
    }

    /** Selects an option of the category filter by its text, e.g. "All PC Indoor" or "Ferns". */
    public void filterByCategory(String option) {
        afterRedraw(() -> new Select(visible(CATEGORY_FILTER)).selectByVisibleText(option));
    }

    /** Selects a sort option by its text, e.g. "Price (high to low)". */
    public void sortBy(String option) {
        afterRedraw(() -> new Select(visible(SORT)).selectByVisibleText(option));
    }

    public void goToPage(int page) {
        afterRedraw(() -> click(By.cssSelector("[data-testid='pagination'] button[aria-label='Page " + page + "']")));
    }

    public void clickPlantName(String plant) {
        card(plant).findElement(CARD_NAME).click();
    }

    public void clickBuy(String plant) {
        card(plant).findElement(CARD_BUY).click();
    }

    // ---------- what the page shows ----------

    /** Names of the plants on the current page, in the order shown. */
    public List<String> plantNames() {
        List<String> names = new ArrayList<>();
        for (WebElement card : driver.findElements(CARDS)) {
            names.add(card.findElement(CARD_NAME).getText().trim());
        }
        return names;
    }

    public List<String> prices() {
        List<String> prices = new ArrayList<>();
        for (WebElement card : driver.findElements(CARDS)) {
            prices.add(card.findElement(CARD_PRICE).getText().trim());
        }
        return prices;
    }

    public String summary() {
        return text(LIST_SUMMARY);
    }

    /** The summary line as it is, also when it is empty (an empty line is not "visible"). */
    public String summaryAsShown() {
        return driver.findElement(LIST_SUMMARY).getText().trim();
    }

    /** Number of numbered page buttons (Page 1, Page 2, ...). */
    public int pageCount() {
        return driver.findElements(PAGE_BUTTONS).size();
    }

    public String firstCategoryOption() {
        return new Select(visible(CATEGORY_FILTER)).getOptions().get(0).getText().trim();
    }

    public String searchValue() {
        return String.valueOf(visible(SEARCH).getDomProperty("value")).trim();
    }

    public String selectedCategory() {
        return new Select(visible(CATEGORY_FILTER)).getFirstSelectedOption().getText().trim();
    }

    public String selectedCategoryValue() {
        return new Select(visible(CATEGORY_FILTER)).getFirstSelectedOption().getDomAttribute("value");
    }

    public String selectedSort() {
        return new Select(visible(SORT)).getFirstSelectedOption().getText().trim();
    }

    /** The sort option's value, e.g. "price-desc" (the page sends it as sortBy=price&sortDir=desc). */
    public String selectedSortValue() {
        return new Select(visible(SORT)).getFirstSelectedOption().getDomAttribute("value");
    }

    public boolean hasPlantIcon(String plant) {
        return card(plant).findElements(CARD_ICON).stream().anyMatch(WebElement::isDisplayed);
    }

    /** Where the plant's name links to, e.g. "/client/plants/12" ("" when the name is not a link). */
    public String detailsLinkOf(String plant) {
        WebElement name = card(plant).findElement(CARD_NAME);
        return "a".equals(name.getTagName()) ? String.valueOf(name.getDomAttribute("href")) : "";
    }

    /** The "No plants found" message, or "" when plants are shown. */
    public String emptyMessage() {
        return isDisplayed(EMPTY) ? text(EMPTY) : "";
    }

    public String categoryOf(String plant) {
        return card(plant).findElement(CARD_CATEGORY).getText().trim();
    }

    public String priceOf(String plant) {
        return card(plant).findElement(CARD_PRICE).getText().trim();
    }

    public WebElement badgeOf(String plant) {
        return card(plant).findElement(CARD_BADGE);
    }

    public boolean isBuyEnabled(String plant) {
        WebElement buy = card(plant).findElement(CARD_BUY);
        return buy.isEnabled() && !String.valueOf(buy.getDomAttribute("class")).contains("disabled");
    }

    /** The category filter as shown: each main category (option group) with its options. */
    public Map<String, List<String>> categoryFilterGroups() {
        Map<String, List<String>> groups = new LinkedHashMap<>();
        for (WebElement group : visible(CATEGORY_FILTER).findElements(By.tagName("optgroup"))) {
            List<String> options = new ArrayList<>();
            for (WebElement option : group.findElements(By.tagName("option"))) {
                options.add(option.getText().trim());
            }
            groups.put(group.getDomAttribute("label"), options);
        }
        return groups;
    }

    // ---------- helpers ----------

    private WebElement card(String plant) {
        return wait.until(d -> {
            for (WebElement card : d.findElements(CARDS)) {
                if (card.findElement(CARD_NAME).getText().trim().equals(plant)) {
                    return card;
                }
            }
            return null;
        });
    }

    /** Runs an action that makes the page draw the cards again, then waits for the new result. */
    private void afterRedraw(Runnable action) {
        List<WebElement> before = driver.findElements(GRID_ITEMS);
        action.run();
        if (!before.isEmpty()) {
            wait.until(ExpectedConditions.stalenessOf(before.get(0)));
        }
        waitForResult();
    }

    /** Waits until the page shows plant cards or the "No plants found" message. */
    private void waitForResult() {
        wait.until(d -> !d.findElements(CARDS).isEmpty() || isDisplayed(EMPTY));
    }
}
