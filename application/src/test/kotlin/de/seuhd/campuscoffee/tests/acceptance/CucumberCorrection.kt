package de.seuhd.campuscoffee.tests.acceptance

import de.seuhd.campuscoffee.tests.ConsumptionRequests
import io.cucumber.java.ParameterType
import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import org.assertj.core.api.Assertions.assertThat
import java.time.LocalTime

/**
 * Step definitions for the acceptance scenarios in `correction.features`.
 *
 * The scenarios rely on the test data. Before each scenario, [CucumberSpringConfiguration.beforeEach] deletes all data
 * and creates the fixture users of `TestFixtures`, such as `maxmustermann`, each with a coffee count of 0. A login name
 * in a step must be the login name of a fixture user.
 *
 * The steps send their requests through [ConsumptionRequests]. The Given steps remember the user of the scenario and
 * add coffees. The When steps add a coffee or undo the most recent coffee and keep the status code. The Then steps
 * check that status code and the stored coffee count. A step with a time sets the [SettableClock] to that time before
 * its request.
 */
class CucumberCorrection(
    private val clock: SettableClock
    ) {
        private lateinit var loginName: String
        private var lastStatus: Int = 0

        /** Converts a time such as 10:05:00 in a step into a [LocalTime] for the parameter type `{time}`. */
        @ParameterType("\\d{2}:\\d{2}:\\d{2}")
        fun time(value: String): LocalTime = LocalTime.parse(value)

        @Given("the user {string}")
        fun theUser(loginName: String) {
            this.loginName = loginName
        }

        @When("the admin <string> corrects the coffee count to <int> with note <string>")
         fun correction_jane_doe(admin: String, count: Int, note: String){
            lastStatus = ConsumptionRequests.correctCoffeeCount(admin,loginName,count,note)
        }
        @Then("the response status is {int}")
        fun theResponseStatusIs(status: Int) {
            assertThat(lastStatus).isEqualTo(status)
        }
}
