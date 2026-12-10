package de.seuhd.campuscoffee.domain.ports.data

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
     * Adds [amountCents] to the balance of the user with [userId], who must be stored. A concurrent call for the same
     * user waits until the transaction ends and then adds its amount to the raised balance.
     *
     * @param userId      the id of the user
     * @param amountCents the amount in euro cents
     */
    fun raiseBalance(
        userId: UUID,
        amountCents: Int
    )

    /**
     * Adds [amountCents] to the kitty balance. A concurrent call waits until the transaction ends and then adds its
     * amount to the raised kitty balance.
     *
     * @param amountCents the amount in euro cents
     */
    fun raiseKittyBalance(amountCents: Int)
}
