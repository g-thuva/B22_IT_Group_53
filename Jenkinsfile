// CI pipeline for the B22 IT Group 53 test suite (Cucumber + Selenium + REST Assured).
//
// Jenkins runs the same command we run by hand (mvnw test). It does not start
// the app: the QA Training App and its MySQL database must already be running
// on the machine Jenkins runs on (see "Running in Jenkins" in the README).
//
// Build result:
//   SUCCESS  (green)  every scenario passed
//   UNSTABLE (yellow) the suite ran but some scenarios failed, e.g. the ones
//                     linked to reported bugs (G53-B-xx) - expected for now
//   FAILURE  (red)    something is broken: code did not compile, the app is
//                     not running, Maven could not start, ...

pipeline {
    agent any

    parameters {
        choice(name: 'BROWSER', choices: ['chrome', 'firefox', 'edge'],
               description: 'Browser for the UI scenarios')
        string(name: 'TAGS', defaultValue: '',
               description: 'Cucumber tag expression, e.g. @225007N or "@api and @smoke". Leave empty to run everything.')
        booleanParam(name: 'HEADLESS', defaultValue: false,
                     description: 'Run the browser without opening a window')
        string(name: 'BASE_URL', defaultValue: 'http://localhost:8080',
               description: 'Where the QA Training App is running')
    }

    triggers {
        // Check GitHub for new commits every 5 minutes and build when there are any.
        // (A GitHub webhook cannot reach a Jenkins that runs on localhost.)
        pollSCM('H/5 * * * *')
    }

    options {
        buildDiscarder(logRotator(numToKeepStr: '20'))
        timeout(time: 45, unit: 'MINUTES')
        disableConcurrentBuilds()   // one suite at a time: all builds share one database
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Check the app is running') {
            steps {
                script {
                    def check = "curl -sf ${params.BASE_URL}/api/health"
                    int status = isUnix() ? sh(script: check, returnStatus: true)
                                          : bat(script: check, returnStatus: true)
                    if (status != 0) {
                        error("The QA Training App is not reachable at ${params.BASE_URL}. " +
                              "Start MySQL (docker start qa-mysql) and the app (java -jar app/qa-training-app.jar) first.")
                    }
                }
            }
        }

        stage('Run tests') {
            steps {
                script {
                    String args = "test -Dbrowser=${params.BROWSER} -Dheadless=${params.HEADLESS} -DbaseUrl=${params.BASE_URL}"
                    if (params.TAGS?.trim()) {
                        args += " \"-Dcucumber.filter.tags=${params.TAGS.trim()}\""
                    }
                    // Test failures do not stop Maven (testFailureIgnore in pom.xml);
                    // the JUnit step below turns them into an UNSTABLE build.
                    if (isUnix()) {
                        sh "chmod +x mvnw && ./mvnw ${args}"
                    } else {
                        bat "mvnw.cmd ${args}"
                    }
                }
            }
        }
    }

    post {
        always {
            // Pass / fail counts and a trend graph on the job page.
            junit testResults: 'target/surefire-reports/TEST-*.xml', allowEmptyResults: true
            // The Cucumber report (with screenshots of failed UI scenarios) to download and open.
            archiveArtifacts artifacts: 'target/cucumber-report.html, target/cucumber.json',
                             allowEmptyArchive: true
        }
        unstable {
            echo 'Some scenarios failed. Check whether they are the ones linked to reported bugs (tag @bug).'
        }
    }
}
