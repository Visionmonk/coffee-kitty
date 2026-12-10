package de.seuhd.campuscoffee.data.persistence.repositories

import de.seuhd.campuscoffee.data.persistence.entities.UserBalanceEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import java.util.UUID

/**
 * The Spring Data JPA repository for [UserBalanceEntity]. The id of a balance is the id of the user. The inherited
 * `findById` reads the balance of a user without a lock.
 */
interface UserBalanceRepository : JpaRepository<UserBalanceEntity, UUID> {
    /**
     * Writes the pending changes of the transaction and inserts a balance of 0 for the user with [userId] if the user
     * has none. If another transaction is inserting the row, the call waits until that transaction ends and inserts the
     * row only if that transaction rolled back.
     *
     * @param userId the id of the user
     */
    @Modifying(flushAutomatically = true)
    @Query(value = "INSERT INTO user_balance (user_id) VALUES (:userId) ON CONFLICT DO NOTHING", nativeQuery = true)
    fun insertIfMissing(userId: UUID)

    /**
     * Adds [amountCents] to the stored balance of the user with [userId] and locks the row until the transaction ends.
     * The statement adds to the balance that another transaction committed, and it clears the persistence context, so
     * that a later read loads the raised balance instead of a cached entity (ADR-029).
     *
     * @param userId the id of the user
     * @param amountCents the amount in euro cents, which may be negative
     */
    @Modifying(clearAutomatically = true)
    @Query(
        value = "UPDATE user_balance SET balance_cents = balance_cents + :amountCents WHERE user_id = :userId",
        nativeQuery = true
    )
    fun raiseBalance(
        userId: UUID,
        amountCents: Int
    )
}
