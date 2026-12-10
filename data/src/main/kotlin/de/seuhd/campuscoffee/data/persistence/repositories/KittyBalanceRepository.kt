package de.seuhd.campuscoffee.data.persistence.repositories

import de.seuhd.campuscoffee.data.persistence.entities.KittyBalanceEntity
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query

/**
 * The Spring Data JPA repository for [KittyBalanceEntity]. The only row has the id [KittyBalanceEntity.SINGLETON_ID].
 * The inherited `findById` reads the kitty balance without a lock.
 */
interface KittyBalanceRepository : JpaRepository<KittyBalanceEntity, Int> {
    /**
     * Returns the row with [id], or null, and locks the row until the transaction ends (see
     * [UserBalanceRepository.findForUpdateByUserId]). The lock does not cover a missing row. Pass
     * [KittyBalanceEntity.SINGLETON_ID] as [id].
     *
     * @param id the id of the row
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    fun findForUpdateById(id: Int): KittyBalanceEntity?

    /** Inserts a kitty balance of 0 if the table has no row (see [UserBalanceRepository.insertIfMissing]). */
    @Modifying
    @Query(value = "INSERT INTO kitty_balance DEFAULT VALUES ON CONFLICT DO NOTHING", nativeQuery = true)
    fun insertIfMissing()
}
