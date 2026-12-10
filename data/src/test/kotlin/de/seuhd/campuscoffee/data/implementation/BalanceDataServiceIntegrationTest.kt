package de.seuhd.campuscoffee.data.implementation

import de.seuhd.campuscoffee.data.integration.AbstractDataIntegrationTest
import de.seuhd.campuscoffee.domain.exceptions.DataConstraintException
import de.seuhd.campuscoffee.domain.model.User
import de.seuhd.campuscoffee.domain.model.persistedId
import de.seuhd.campuscoffee.domain.ports.data.BalanceDataService
import de.seuhd.campuscoffee.domain.ports.data.UserDataService
import de.seuhd.campuscoffee.domain.tests.TestFixtures
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.TransactionDefinition
import org.springframework.transaction.support.TransactionTemplate
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * The integration tests of [BalanceDataServiceImpl] against PostgreSQL. Before each test, [storeUser] stores a user
 * fixture, and the tables `user_balance` and `kitty_balance` have no row.
 */
class BalanceDataServiceIntegrationTest : AbstractDataIntegrationTest() {
    @Autowired
    private lateinit var balanceDataService: BalanceDataService

    @Autowired
    private lateinit var userDataService: UserDataService

    @Autowired
    private lateinit var transactionManager: PlatformTransactionManager

    private lateinit var user: User

    @BeforeEach
    fun storeUser() {
        user = userDataService.upsert(TestFixtures.regularUser())
    }

    private fun balanceCents(): Long {
        val userId = user.persistedId
        return balanceDataService.getBalanceCents(userId)
    }

    private fun transaction(propagation: Int = TransactionDefinition.PROPAGATION_REQUIRED): TransactionTemplate =
        TransactionTemplate(transactionManager).apply { propagationBehavior = propagation }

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
    fun `raiseBalance stores a negative balance for a negative amount`() {
        balanceDataService.raiseBalance(user.persistedId, -450)

        assertThat(balanceCents()).isEqualTo(-450)
    }

    @Test
    fun `raiseBalance does not change the balance of another user`() {
        val otherUser = userDataService.upsert(TestFixtures.admin())

        balanceDataService.raiseBalance(user.persistedId, 1000)

        assertThat(balanceDataService.getBalanceCents(otherUser.persistedId)).isZero()
    }

    @Test
    fun `raiseBalance throws DataConstraintException for an unknown user`() {
        val unknownUserId = UUID.randomUUID()

        assertThatThrownBy { balanceDataService.raiseBalance(unknownUserId, 100) }
            .isInstanceOf(DataConstraintException::class.java)
        assertThat(balanceDataService.getBalanceCents(unknownUserId)).isZero()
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

    @Test
    fun `raiseKittyBalance lowers the kitty balance for a negative amount`() {
        balanceDataService.raiseKittyBalance(1000)

        balanceDataService.raiseKittyBalance(-100)

        assertThat(balanceDataService.getKittyBalanceCents()).isEqualTo(900)
    }

    @Test
    fun `raiseKittyBalance throws DataConstraintException for a kitty balance that would become negative`() {
        balanceDataService.raiseKittyBalance(100)

        assertThatThrownBy { balanceDataService.raiseKittyBalance(-101) }
            .isInstanceOf(DataConstraintException::class.java)
        assertThat(balanceDataService.getKittyBalanceCents()).isEqualTo(100)
    }

    @Test
    fun `getBalanceCents and getKittyBalanceCents return the raised balances after a raise in the same transaction`() {
        val userId = user.persistedId
        balanceDataService.raiseBalance(userId, 100)
        balanceDataService.raiseKittyBalance(100)

        val balances =
            transaction().execute {
                balanceDataService.getBalanceCents(userId)
                balanceDataService.getKittyBalanceCents()
                balanceDataService.raiseBalance(userId, 50)
                balanceDataService.raiseKittyBalance(50)
                balanceDataService.getBalanceCents(userId) to balanceDataService.getKittyBalanceCents()
            }

        assertThat(balances).isEqualTo(150L to 150L)
    }

    @Test
    fun `raiseBalance and raiseKittyBalance add to the raises that another transaction committed after a read`() {
        val userId = user.persistedId
        val raiseBoth = {
            balanceDataService.raiseBalance(userId, 100)
            balanceDataService.raiseKittyBalance(100)
        }
        raiseBoth()

        transaction().executeWithoutResult {
            balanceDataService.getBalanceCents(userId)
            balanceDataService.getKittyBalanceCents()
            transaction(TransactionDefinition.PROPAGATION_REQUIRES_NEW).executeWithoutResult { raiseBoth() }
            raiseBoth()
        }

        assertThat(balanceCents() to balanceDataService.getKittyBalanceCents()).isEqualTo(300L to 300L)
    }

    @Test
    fun `raiseBalance and raiseKittyBalance in concurrent threads store the sum of all amounts`() {
        val userId = user.persistedId
        val start = CountDownLatch(1)
        val executor = Executors.newFixedThreadPool(CONCURRENT_THREADS)
        try {
            val raises =
                List(CONCURRENT_THREADS) {
                    executor.submit {
                        start.await()
                        balanceDataService.raiseBalance(userId, 100)
                        balanceDataService.raiseKittyBalance(100)
                    }
                }
            start.countDown()
            raises.forEach { it.get(TIMEOUT_SECONDS, TimeUnit.SECONDS) }
        } finally {
            executor.shutdownNow()
        }

        val sum = CONCURRENT_THREADS * 100L
        assertThat(balanceCents() to balanceDataService.getKittyBalanceCents()).isEqualTo(sum to sum)
    }

    private companion object {
        /**
         * The number of threads that raise both balances at the same time, as many as the connection pool has. Without
         * the row lock, 10 threads lost at least 4 of their raises of each balance in every run (ADR-010).
         */
        const val CONCURRENT_THREADS = 10

        /** The number of seconds that the concurrency test waits for a thread at most (ADR-010). */
        const val TIMEOUT_SECONDS = 10L
    }
}
