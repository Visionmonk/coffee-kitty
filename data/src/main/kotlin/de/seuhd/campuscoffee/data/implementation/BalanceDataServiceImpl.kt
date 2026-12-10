package de.seuhd.campuscoffee.data.implementation

import de.seuhd.campuscoffee.data.persistence.entities.KittyBalanceEntity
import de.seuhd.campuscoffee.data.persistence.repositories.KittyBalanceRepository
import de.seuhd.campuscoffee.data.persistence.repositories.UserBalanceRepository
import de.seuhd.campuscoffee.domain.ports.data.BalanceDataService
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

/**
 * The data adapter that implements the [BalanceDataService] port on the tables `user_balance` and `kitty_balance`. It
 * does not extend [CrudDataServiceImpl], which needs an `Entity` with a random id and timestamps.
 *
 * [raiseBalance] and [raiseKittyBalance] first insert the row with a balance of 0 if it is missing, because no
 * migration inserts a row and a lock does not cover a missing row. They then lock the row and store the raised balance.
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
        userBalanceRepository.insertIfMissing(userId)
        val balance = checkNotNull(userBalanceRepository.findForUpdateByUserId(userId))
        balance.balanceCents += amountCents
        userBalanceRepository.saveAndFlush(balance)
    }

    @Transactional
    override fun raiseKittyBalance(amountCents: Int) {
        kittyBalanceRepository.insertIfMissing()
        val balance = checkNotNull(kittyBalanceRepository.findForUpdateById(KittyBalanceEntity.SINGLETON_ID))
        balance.balanceCents += amountCents
        kittyBalanceRepository.saveAndFlush(balance)
    }
}
