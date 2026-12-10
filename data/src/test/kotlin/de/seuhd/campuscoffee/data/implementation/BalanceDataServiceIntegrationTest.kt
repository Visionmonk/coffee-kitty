package de.seuhd.campuscoffee.data.implementation

import de.seuhd.campuscoffee.data.integration.AbstractDataIntegrationTest
import de.seuhd.campuscoffee.domain.model.User
import de.seuhd.campuscoffee.domain.model.persistedId
import de.seuhd.campuscoffee.domain.ports.data.BalanceDataService
import de.seuhd.campuscoffee.domain.ports.data.UserDataService
import de.seuhd.campuscoffee.domain.tests.TestFixtures
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired

/**
 * The integration tests of [BalanceDataServiceImpl] against PostgreSQL. Before each test, [storeUser] stores a user
 * fixture, and the tables `user_balance` and `kitty_balance` have no row.
 */
class BalanceDataServiceIntegrationTest : AbstractDataIntegrationTest() {
    @Autowired
    private lateinit var balanceDataService: BalanceDataService

    @Autowired
    private lateinit var userDataService: UserDataService

    private lateinit var user: User

    @BeforeEach
    fun storeUser() {
        user = userDataService.upsert(TestFixtures.regularUser())
    }

    private fun balanceCents(): Long {
        val userId = user.persistedId
        return balanceDataService.getBalanceCents(userId)
    }

    @Test
    fun `getBalanceCents returns 0 for a user without a balance`() {
        assertThat(balanceCents()).isZero()
    }

    @Test
    fun `raiseBalance stores the amount of the first deposit as the balance`() {
        balanceDataService.raiseBalance(user.persistedId, 1000)

        assertThat(balanceCents()).isEqualTo(1000)
    }

    @Test
    fun `raiseBalance adds the amount of the second deposit to the balance`() {
        balanceDataService.raiseBalance(user.persistedId, 1000)

        balanceDataService.raiseBalance(user.persistedId, 250)

        assertThat(balanceCents()).isEqualTo(1250)
    }

    @Test
    fun `raiseBalance does not change the balance of another user`() {
        val otherUser = userDataService.upsert(TestFixtures.admin())

        balanceDataService.raiseBalance(user.persistedId, 1000)

        assertThat(balanceDataService.getBalanceCents(otherUser.persistedId)).isZero()
    }

    @Test
    fun `getKittyBalanceCents returns 0 without a kitty balance`() {
        assertThat(balanceDataService.getKittyBalanceCents()).isZero()
    }

    @Test
    fun `raiseKittyBalance stores the amount of the first deposit as the kitty balance`() {
        balanceDataService.raiseKittyBalance(1000)

        assertThat(balanceDataService.getKittyBalanceCents()).isEqualTo(1000)
    }

    @Test
    fun `raiseKittyBalance adds the amount of the second deposit to the kitty balance`() {
        balanceDataService.raiseKittyBalance(1000)

        balanceDataService.raiseKittyBalance(250)

        assertThat(balanceDataService.getKittyBalanceCents()).isEqualTo(1250)
    }
}
