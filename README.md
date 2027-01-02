# B22 IT Group 53 – QA Training App automation

One combined test suite for the QA Training App: **Cucumber** (BDD) drives
**Selenium** for UI test cases and **REST Assured** for API test cases.
Assertions use **TestNG** (`org.testng.Assert`).

## Running the app (do this first)

The tests do not contain the app. They talk to it on `http://localhost:8080`,
so the app has to be running before any test starts. The `app` folder holds the
two files from the Task 3 zip, set up as the QA Training App Deployment Guide
(v1.2) says:

- `app/qa-training-app.jar`: the app (the Task 3 version).
- `app/application.yml`: the settings file provided with it. It must stay in
  the same folder as the jar. **Only one value is changed**: the database port,
  from 3306 to 3307, because MySQL runs in Docker on 3307. The Task 1
  instructions allow changing only the port and database settings, so nothing
  else (token secret, default accounts) has been changed. Don't change it.

You need, once per PC:

- **Java 21** to run the app (`java -version`). The tests themselves compile
  for Java 17, so Maven works with JDK 17 or 21 in `JAVA_HOME`.
- **Docker Desktop**, for the MySQL database the app needs.
- **Chrome**, plus **Firefox** for the browser-switch check. Selenium downloads
  the matching driver by itself.
- Maven does **not** have to be installed: `mvnw.cmd` (Windows) or `./mvnw`
  (macOS/Linux) downloads it on first use.

### 1. Start the database

First time only (creates a MySQL container with the database and user the app
expects on port 3307):

```
docker run -d --name qa-mysql -p 3307:3306 -e MYSQL_ROOT_PASSWORD=root -e MYSQL_DATABASE=qa_training_app -e MYSQL_USER=qa_user -e MYSQL_PASSWORD=Qa@12345 mysql:8.0
```

The very first start can take a few minutes. Wait until
`docker logs qa-mysql` shows `ready for connections ... port: 3306`
(an earlier line with `port: 0` is only the setup server).

Every time after that: open Docker Desktop, then `docker start qa-mysql`.

### 2. Start the app (window 1, leave it open)

```
cd app
java -jar qa-training-app.jar
```

Always start it from inside the `app` folder, so that it reads
`application.yml`. Wait for `Started QaTrainingApplication`, then check that
`http://localhost:8080/api/health` shows `UP`. The first start creates the
tables and the default accounts (admin / Admin@123, user / User@123).

### 3. Run the tests (window 2)

```
.\mvnw.cmd test "-Dcucumber.filter.tags=@smoke"
```

should end with `2 Scenarios (2 passed)`. See the table below for other runs.

### If something goes wrong

| Message | Fix |
|---|---|
| `Unable to access jarfile` | You are not in the `app` folder: `cd app` first. |
| `Communications link failure` mentioning port **3306** | The app was started outside the `app` folder and did not read `application.yml`: `cd app` and start it again. |
| `Communications link failure` when the app starts | MySQL is not running or still starting: `docker start qa-mysql`, wait, try again. |
| `release version 17 not supported` | Maven is using a JDK older than 17: point `JAVA_HOME` to JDK 17 or 21. |
| Tests fail with `Connection refused` | The app in window 1 is not running. |
| Port 8080 already in use | Another copy of the app is running: close it first. |
| Want a clean database | `docker rm -f qa-mysql`, then run the first-time `docker run` command again. |

## Run

Run these from the repo folder (not `app`). In PowerShell, keep the `.\` in
front of `mvnw.cmd` and the quotes around each whole `-D...` option; written
like this, the same commands also work in Command Prompt.

| What | Command (Windows: PowerShell or Command Prompt) |
|---|---|
| Everything | `.\mvnw.cmd test` |
| Smoke check of the setup | `.\mvnw.cmd test "-Dcucumber.filter.tags=@smoke"` |
| One member's test cases | `.\mvnw.cmd test "-Dcucumber.filter.tags=@225007N"` |
| Only API / only UI | `.\mvnw.cmd test "-Dcucumber.filter.tags=@api"` |
| One test case | `.\mvnw.cmd test "-Dcucumber.filter.tags=@UM-API-01"` |
| Firefox instead of Chrome | `.\mvnw.cmd test "-Dbrowser=firefox"` |
| Without opening a window | `.\mvnw.cmd test "-Dheadless=true"` |

The report is written to `target/cucumber-report.html`. A failed UI scenario
has a screenshot attached. A failing scenario is expected when it hits a
reported bug: its test case's Defect ID names the bug.

## Running in Jenkins (CI/CD)

`Jenkinsfile` in the repo root is the pipeline. It checks out the code, checks
that the app is up, runs `mvnw test` and publishes the results. Jenkins does
**not** start the app: MySQL and the app must be running on the same PC first
(see "Running the app" above). GitHub is only the version control; Jenkins
pulls from it.

### 1. Install and start Jenkins (once, on the demo laptop)

1. Download the **Generic Java package (.war)** of Jenkins LTS from
   https://www.jenkins.io/download/ and put `jenkins.war` in a folder such as
   `C:\jenkins`.
2. Start it on port **9090** (8080 is taken by the app):

   ```
   java -jar C:\jenkins\jenkins.war --httpPort=9090
   ```

   Run it like this, from your own Command Prompt, not as a Windows service:
   a service runs as another Windows user and cannot open Chrome for the UI
   tests. Leave this window open while Jenkins is in use.
3. Open http://localhost:9090, paste the password printed in that window
   (also in `%USERPROFILE%\.jenkins\secrets\initialAdminPassword`), choose
   **Install suggested plugins** and create an admin user.

### 2. Create the job (once)

1. **New Item** → name `B22_IT_Group_53` → **Pipeline** → OK.
2. Under **Pipeline**: Definition **Pipeline script from SCM**, SCM **Git**,
   Repository URL `https://github.com/g-thuva/B22_IT_Group_53.git`,
   Branch `*/main`, Script Path `Jenkinsfile` → Save.
3. Click **Build Now** once. The first build uses the default settings and
   makes Jenkins read the parameters from the Jenkinsfile.

### 3. Run it

- **Build with Parameters** → pick the browser (chrome / firefox / edge),
  optionally a tag such as `@225007N`, then **Build**.
- After that Jenkins also checks GitHub every 5 minutes and builds by itself
  when something new is merged into `main`.
- Results: the build page shows the passed / failed counts (**Test Result**),
  and `cucumber-report.html` is under **Build Artifacts**. Download it and open
  it in a browser (Jenkins blocks its scripts when viewed inside Jenkins).

| Build colour | Meaning |
|---|---|
| Green (SUCCESS) | Every scenario passed |
| Yellow (UNSTABLE) | The suite ran, some scenarios failed: expected while the reported bugs (`@bug`) are open |
| Red (FAILURE) | Something is broken: the app is not running, the code does not compile, ... |

## Project layout

```
src/test/java/com/group53/qa/
  config/      ConfigReader         reads config.properties, -D overrides
  context/     TestContext          per-scenario shared state (no static fields)
  driver/      DriverFactory        the one place that picks the browser
  hooks/       Hooks                opens/closes the browser for @ui, screenshot on failure
  api/         ApiClient            base URL, JSON headers, login tokens (common request spec)
               PayloadBuilder       fills JSON templates from payloads/
  pages/       BasePage             explicit waits and data-testid locators
    common/    AdminLoginPage, ClientLoginPage, AppShell (alert, title, menu)
    <module>/  page objects for your module
  steps/
    common/    CommonApiSteps, CommonUiSteps   steps every module reuses
    <module>/  step definitions for your module
  runner/      TestRunner           runs all features with TestNG
src/test/resources/
  config.properties
  payloads/    JSON request templates with {{placeholders}}
  features/
    api/       one .feature per module
    ui/        one .feature per module
```

## Adding your module

1. **Feature files**: `features/api/<module>.feature` and
   `features/ui/<module>.feature`. Tag the feature with `@api` or `@ui`, your
   module name and your index number, and each scenario with its test case ID:

   ```gherkin
   @api @category-management @224198N
   Feature: Admin Category Management API

     Background:
       Given the admin is authenticated through the API

     @CAT-API-01
     Scenario: Verify the admin can create a main category with a valid name
       ...
   ```

2. **Steps**: a new package `steps/<module>/`. Take `TestContext` in the
   constructor to share values between steps.
3. **Pages**: a new package `pages/<module>/`, extending `BasePage`.
4. **Payloads**: JSON templates in `payloads/`, e.g.
   `{ "name": "{{name}}", "parentId": {{parentId}} }`, filled with
   `PayloadBuilder.build("create_category", Map.of(...))`.

## Rules agreed for this assignment

- One suite for UI and API – no separate projects.
- Meaningful scenario names (`Verify ...`), Given = precondition,
  When = action, Then = validation. `Background` for shared setup,
  `Scenario Outline` + `Examples` when only the data changes.
- No fixed waits in feature files or code; pages use explicit waits.
- No hard-coded test data in step definitions: values come from the feature file.
- **Before writing a step, check `steps/common` and the other modules** – reuse
  the existing wording instead of adding a duplicate step definition.
- API: keep the `Response`, then assert with `org.testng.Assert`.
  **Do not use REST Assured's `.then()` assertions.** Check the body, not
  just the status code.
- Request bodies come from `payloads/` templates, never built inline.
