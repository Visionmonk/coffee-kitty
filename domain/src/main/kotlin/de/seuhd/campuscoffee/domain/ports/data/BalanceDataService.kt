package de.seuhd.campuscoffee.domain.ports.data

import de.seuhd.campuscoffee.domain.exceptions.DataConstraintException
import java.util.UUID

/**
 * The data port for the balances of the users and for the kitty balance, in euro cents. `BalanceDataServiceImpl` in the
 * data module implements it. The port does not extend [CrudDataService], because a balance has neither an id of its own
 * nor timestamps.
 *
 * [raiseBalance] and [raiseKittyBalance] lock the balance until the transaction ends. A transaction that raises both
 * balances has to raise the balance of the user first. If two transactions took the two locks in a different order,
 * each of them could wait for the lock of the other one, and the database would abort one transaction.
 */
interface BalanceDataService {
    /**
     * Returns the balance of the user with [userId], or 0 if no balance is stored for this user.
     *
     * @param userId the id of the user
     */
    fun getBalanceCents(userId: UUID): Long

    /** Returns the kitty balance, or 0 if no kitty balance is stored. */
    fun getKittyBalanceCents(): Long

    /**
     * Adds [amountCents] to the balance of the user with [userId], so a negative amount lowers the balance. A call for
     * the same user in another transaction waits until this transaction ends and then adds to the raised balance.
     *
     * @param userId      the id of the user
     * @param amountCents the amount in euro cents
     * @throws DataConstraintException if no user has [userId]
     */
    fun raiseBalance(
        userId: UUID,
        amountCents: Int
    )

    /**
     * Adds [amountCents] to the kitty balance, so a negative amount lowers it. A call in another transaction waits
     * until this transaction ends and then adds to the raised kitty balance.
     *
     * @param amountCents the amount in euro cents
     * @throws DataConstraintException if the kitty balance would become negative
     */
    fun raiseKittyBalance(amountCents: Int)
}
