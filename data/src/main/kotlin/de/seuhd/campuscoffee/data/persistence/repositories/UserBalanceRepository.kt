package de.seuhd.campuscoffee.data.persistence.repositories

import de.seuhd.campuscoffee.data.persistence.entities.UserBalanceEntity
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import java.util.UUID

/**
 * The Spring Data JPA repository for [UserBalanceEntity]. The id of a balance is the id of the user. The inherited
 * `findById` reads the balance of a user without a lock.
 */
interface UserBalanceRepository : JpaRepository<UserBalanceEntity, UUID> {
    /**
     * Returns the balance of the user with [userId], or null, and locks its row until the transaction ends. The lock
     * does not cover a missing row, which two transactions could both insert, so call [insertIfMissing] first.
     *
     * @param userId the id of the user
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    fun findForUpdateByUserId(userId: UUID): UserBalanceEntity?

    /**
     * Inserts a balance of 0 for the user with [userId] if the user has no balance. If another transaction inserts the
     * same row at the same time, the call waits until that transaction ends and then inserts nothing.
     *
     * @param userId the id of the user
     */
    @Modifying
    @Query(value = "INSERT INTO user_balance (user_id) VALUES (:userId) ON CONFLICT DO NOTHING", nativeQuery = true)
    fun insertIfMissing(userId: UUID)
}
