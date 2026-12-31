package com.group53.qa.runner;

import io.cucumber.testng.AbstractTestNGCucumberTests;
import io.cucumber.testng.CucumberOptions;

/**
 * Runs every feature file (UI and API together, one suite).
 *
 *   All tests:            mvnw.cmd test
 *   One member/module:    mvnw.cmd test -Dcucumber.filter.tags="@225007N"
 *   Only API or only UI:  mvnw.cmd test -Dcucumber.filter.tags="@api"
 *   One test case:        mvnw.cmd test -Dcucumber.filter.tags="@UM-API-01"
 *   Firefox instead:      mvnw.cmd test -Dbrowser=firefox
 *
 * Report: target/cucumber-report.html
 */
@CucumberOptions(
        features = "src/test/resources/features",
        glue = "com.group53.qa",
        plugin = {
                "pretty",
                "summary",
                "html:target/cucumber-report.html",
                "json:target/cucumber.json"
        },
        monochrome = true
)
public class TestRunner extends AbstractTestNGCucumberTests {
}
