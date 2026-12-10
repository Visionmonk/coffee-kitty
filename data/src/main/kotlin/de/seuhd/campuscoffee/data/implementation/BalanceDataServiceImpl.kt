package de.seuhd.campuscoffee.data.implementation

import de.seuhd.campuscoffee.data.persistence.ConstraintMapping
import de.seuhd.campuscoffee.data.persistence.entities.KittyBalanceEntity
import de.seuhd.campuscoffee.data.persistence.entities.UserBalanceEntity
import de.seuhd.campuscoffee.data.persistence.repositories.KittyBalanceRepository
import de.seuhd.campuscoffee.data.persistence.repositories.UserBalanceRepository
import de.seuhd.campuscoffee.domain.exceptions.DataConstraintException
import de.seuhd.campuscoffee.domain.ports.data.BalanceDataService
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

/**
 * The data adapter that implements the [BalanceDataService] port on the tables `user_balance` and `kitty_balance`. It
 * does not extend [CrudDataServiceImpl], which needs an `Entity` with a random id and timestamps.
 *
 * [raiseBalance] and [raiseKittyBalance] insert a missing row with a balance of 0, because no migration inserts a row,
 * and then add the amount with one UPDATE statement, which locks the row (ADR-029). They throw a
 * [DataConstraintException] for a violated constraint, as [CrudDataServiceImpl] does.
 */
@Service
class BalanceDataServiceImpl(
    private val userBalanceRepository: UserBalanceRepository,
    private val kittyBalanceRepository: KittyBalanceRepository
) : BalanceDataService {
    override fun getBalanceCents(userId: UUID): Long = userBalanceRepository.findByIdOrNull(userId)?.balanceCents ?: 0

    override fun getKittyBalanceCents(): Long =
        kittyBalanceRepository.findByIdOrNull(KittyBalanceEntity.SINGLETON_ID)?.balanceCents ?: 0

    @Transactional
    override fun raiseBalance(
        userId: UUID,
        amountCents: Int
    ) {
        translatingViolations(UserBalanceEntity::class.java) {
            userBalanceRepository.insertIfMissing(userId)
            userBalanceRepository.raiseBalance(userId, amountCents)
        }
    }

    // ADR-029 an upsert would check the amount alone against the CHECK constraint and refuse every negative amount
    @Transactional
    override fun raiseKittyBalance(amountCents: Int) {
        translatingViolations(KittyBalanceEntity::class.java) {
            kittyBalanceRepository.insertIfMissing()
            kittyBalanceRepository.raiseBalance(amountCents)
        }
    }

    // ADR-029 a balance has no domain model, so the exception names the class of the JPA entity
    private fun translatingViolations(
        entityClass: Class<*>,
        statements: () -> Unit
    ) {
        try {
            statements()
        } catch (e: DataIntegrityViolationException) {
            throw DataConstraintException(entityClass, ConstraintMapping.violationReason(e), e)
        }
    }
}
