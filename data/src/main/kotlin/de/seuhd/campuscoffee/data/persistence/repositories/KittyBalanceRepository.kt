package de.seuhd.campuscoffee.data.persistence.repositories

import de.seuhd.campuscoffee.data.persistence.entities.KittyBalanceEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query

/**
 * The Spring Data JPA repository for [KittyBalanceEntity]. The only row has the id [KittyBalanceEntity.SINGLETON_ID].
 * The inherited `findById` reads the kitty balance without a lock.
 */
interface KittyBalanceRepository : JpaRepository<KittyBalanceEntity, Int> {
    /** Inserts a kitty balance of 0 if the table has no row (see [UserBalanceRepository.insertIfMissing]). */
    @Modifying(flushAutomatically = true)
    @Query(value = "INSERT INTO kitty_balance DEFAULT VALUES ON CONFLICT DO NOTHING", nativeQuery = true)
    fun insertIfMissing()

    /**
     * Adds [amountCents] to the stored kitty balance (see [UserBalanceRepository.raiseBalance]). The statement needs no
     * condition, because the CHECK constraint of the column `id` allows only one row.
     *
     * @param amountCents the amount in euro cents, which may be negative
     */
    @Modifying(clearAutomatically = true)
    @Query(value = "UPDATE kitty_balance SET balance_cents = balance_cents + :amountCents", nativeQuery = true)
    fun raiseBalance(amountCents: Int)
}
