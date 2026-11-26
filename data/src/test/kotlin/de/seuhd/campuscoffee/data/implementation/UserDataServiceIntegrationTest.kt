package de.seuhd.campuscoffee.data.implementation

import de.seuhd.campuscoffee.data.integration.AbstractDataIntegrationTest
import de.seuhd.campuscoffee.domain.exceptions.DataConstraintException
import de.seuhd.campuscoffee.domain.model.User
import de.seuhd.campuscoffee.domain.model.persistedId
import de.seuhd.campuscoffee.domain.ports.data.UserDataService
import de.seuhd.campuscoffee.domain.tests.TestFixtures
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired

/**
 * The integration tests for the limits that the database sets for the length of an email address. The CHECK constraint
 * of the column `users.email_address` requires at least 3 characters, and the type of the column allows at most 254
 * characters.
 */
class UserDataServiceIntegrationTest : AbstractDataIntegrationTest() {
    @Autowired
    private lateinit var userDataService: UserDataService

    private fun userWithEmailAddressOf(length: Int): User {
        val emailAddress = "a@" + "b".repeat(length - 2)
        return TestFixtures.regularUser().copy(emailAddress = emailAddress)
    }

    @ParameterizedTest
    @ValueSource(ints = [3, 254])
    fun `upsert stores an email address of 3 or 254 characters`(length: Int) {
        val created = userDataService.upsert(userWithEmailAddressOf(length))

        val stored = userDataService.getById(created.persistedId)
        assertThat(stored.emailAddress).hasSize(length)
    }

    @ParameterizedTest
    @ValueSource(ints = [2, 255])
    fun `upsert throws DataConstraintException for an email address of 2 or 255 characters`(length: Int) {
        val user = userWithEmailAddressOf(length)

        assertThatThrownBy { userDataService.upsert(user) }
            .isInstanceOf(DataConstraintException::class.java)
        assertThat(userDataService.getAll()).isEmpty()
    }
}
