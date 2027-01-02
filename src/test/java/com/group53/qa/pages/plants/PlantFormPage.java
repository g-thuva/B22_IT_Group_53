package com.group53.qa.pages.plants;

import com.group53.qa.pages.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;

import java.util.ArrayList;
import java.util.List;

/**
 * Admin App > Add Plant (/admin/plants/add) and Edit Plant (/admin/plants/edit/{id}).
 */
public class PlantFormPage extends BasePage {

    public static final String ADD_PATH = "/admin/plants/add";
    public static final String EDIT_PATH_PREFIX = "/admin/plants/edit/";

    private static final By FORM_CARD = By.id("form-card");
    private static final By NOT_FOUND_CARD = By.id("not-found");
    private static final By PLANT_NOT_FOUND = testId("plant-not-found");
    private static final By BACK_TO_PLANTS = testId("back-to-plants");
    private static final By FORM = testId("plant-form");
    private static final By NAME_INPUT = testId("plant-name");
    private static final By CATEGORY_SELECT = testId("plant-category");
    private static final By PRICE_INPUT = testId("plant-price");
    private static final By QUANTITY_INPUT = testId("plant-quantity");
    private static final By SAVE_BUTTON = testId("plant-save");
    private static final By CANCEL_BUTTON = testId("plant-cancel");
    private static final By NAME_ERROR = testId("plant-name-error");
    private static final By CATEGORY_ERROR = testId("plant-category-error");
    private static final By PRICE_ERROR = testId("plant-price-error");
    private static final By QUANTITY_ERROR = testId("plant-quantity-error");
    private static final By NAV_LOGOUT = testId("nav-logout");

    public PlantFormPage(WebDriver driver) {
        super(driver);
    }

    public PlantFormPage openAddPage() {
        open(ADD_PATH);
        waitForFormLoaded();
        return this;
    }

    public PlantFormPage openEditPage(long plantId) {
        open(EDIT_PATH_PREFIX + plantId);
        waitForFormLoaded();
        return this;
    }

    public PlantFormPage openEditPageAllowingNotFound(long plantId) {
        open(EDIT_PATH_PREFIX + plantId);
        wait.until(ExpectedConditions.or(
                ExpectedConditions.visibilityOfElementLocated(FORM_CARD),
                ExpectedConditions.visibilityOfElementLocated(NOT_FOUND_CARD)));
        return this;
    }

    public PlantFormPage waitForFormLoaded() {
        visible(FORM_CARD);
        visible(NAME_INPUT);
        return this;
    }

    // ---------- form inputs ----------

    public void enterName(String name) {
        type(NAME_INPUT, name);
    }

    public String nameValue() {
        return visible(NAME_INPUT).getDomProperty("value");
    }

    public void selectSubCategory(String subCategoryName) {
        new Select(visible(CATEGORY_SELECT)).selectByVisibleText(subCategoryName);
    }

    public String selectedCategoryText() {
        return new Select(visible(CATEGORY_SELECT)).getFirstSelectedOption().getText().trim();
    }

    public String firstCategoryOptionText() {
        List<WebElement> options = new Select(visible(CATEGORY_SELECT)).getOptions();
        return options.isEmpty() ? "" : options.get(0).getText().trim();
    }

    public List<String> allCategoryOptionTexts() {
        List<String> texts = new ArrayList<>();
        for (WebElement opt : new Select(visible(CATEGORY_SELECT)).getOptions()) {
            texts.add(opt.getText().trim());
        }
        return texts;
    }

    public List<String> categoryOptGroupLabels() {
        List<String> labels = new ArrayList<>();
        for (WebElement group : visible(CATEGORY_SELECT).findElements(By.tagName("optgroup"))) {
            labels.add(group.getDomAttribute("label"));
        }
        return labels;
    }

    public List<String> optionsUnderOptGroup(String mainCategoryLabel) {
        List<String> texts = new ArrayList<>();
        for (WebElement group : visible(CATEGORY_SELECT).findElements(By.tagName("optgroup"))) {
            if (mainCategoryLabel.equals(group.getDomAttribute("label"))) {
                for (WebElement opt : group.findElements(By.tagName("option"))) {
                    texts.add(opt.getText().trim());
                }
            }
        }
        return texts;
    }

    public void enterPrice(String price) {
        type(PRICE_INPUT, price);
    }

    public String priceValue() {
        return visible(PRICE_INPUT).getDomProperty("value");
    }

    public void enterQuantity(String quantity) {
        type(QUANTITY_INPUT, quantity);
    }

    public String quantityValue() {
        return visible(QUANTITY_INPUT).getDomProperty("value");
    }

    public void clickSave() {
        click(SAVE_BUTTON);
        wait.until(d -> hasAnyValidationFeedback()
                || hasNonEmptyAlert()
                || (!currentPath().startsWith(ADD_PATH) && !currentPath().startsWith(EDIT_PATH_PREFIX)));
        if (PlantListPage.PATH.equals(currentPath())) {
            new PlantListPage(driver).waitForLoaded();
        }
    }

    private boolean hasAnyValidationFeedback() {
        return !driver.findElements(By.cssSelector("[data-testid='plant-form'] .is-invalid")).isEmpty();
    }

    private boolean hasNonEmptyAlert() {
        List<WebElement> alerts = driver.findElements(testId("page-alert"));
        return !alerts.isEmpty() && !alerts.get(0).getText().isBlank();
    }

    public void clickCancel() {
        click(CANCEL_BUTTON);
    }

    // ---------- field validation errors ----------

    public String fieldErrorText(String field) {
        return text(errorLocator(field));
    }

    public boolean isFieldErrorDisplayedInRedBelowInput(String field) {
        By inputLoc = inputLocator(field);
        By errLoc = errorLocator(field);
        WebElement inputEl = visible(inputLoc);
        WebElement errEl = visible(errLoc);
        String classes = inputEl.getDomAttribute("class");
        boolean markedInvalid = classes != null && classes.contains("is-invalid");
        String rgb = errEl.getCssValue("color").replaceAll("[^0-9,]", "");
        boolean isRed = rgb.startsWith("220,53,69");
        boolean isBelow = errEl.getRect().getY() >= (inputEl.getRect().getY() + inputEl.getRect().getHeight() - 3);
        return errEl.isDisplayed() && markedInvalid && isRed && isBelow;
    }

    // ---------- not-found card ----------

    public boolean isNotFoundDisplayed() {
        return isDisplayed(PLANT_NOT_FOUND);
    }

    public String notFoundText() {
        return text(PLANT_NOT_FOUND);
    }

    public boolean isFormDisplayed() {
        return isDisplayed(FORM);
    }

    public boolean isBackToPlantsButtonDisplayed() {
        return isDisplayed(BACK_TO_PLANTS) && "Back to Plants".equals(text(BACK_TO_PLANTS));
    }

    public void clickBackToPlants() {
        click(BACK_TO_PLANTS);
    }

    public boolean isAdminLoggedIn() {
        return isDisplayed(NAV_LOGOUT);
    }

    private static By inputLocator(String field) {
        return switch (field) {
            case "name" -> NAME_INPUT;
            case "category", "categoryId" -> CATEGORY_SELECT;
            case "price" -> PRICE_INPUT;
            case "quantity" -> QUANTITY_INPUT;
            default -> throw new IllegalArgumentException("Unknown plant form field: " + field);
        };
    }

    private static By errorLocator(String field) {
        return switch (field) {
            case "name" -> NAME_ERROR;
            case "category", "categoryId" -> CATEGORY_ERROR;
            case "price" -> PRICE_ERROR;
            case "quantity" -> QUANTITY_ERROR;
            default -> throw new IllegalArgumentException("Unknown plant form field: " + field);
        };
    }
}
