package com.youngwoo.tick.order.application

import com.youngwoo.tick.account.domain.repository.AccountRepository
import com.youngwoo.tick.order.domain.BuyOrder
import com.youngwoo.tick.order.domain.BuyOrderRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigInteger
import java.time.LocalDateTime

@Service
class BuyOrderService(
    private val accounts: AccountRepository,
    private val orders: BuyOrderRepository
) {
    @Transactional
    fun accept(
        accountId: Long,
        ownerId: Long,
        symbol: String,
        limitPrice: BigInteger,
        quantity: BigInteger
    ): AcceptedBuyOrder {
        val submission = BuyOrder.Submission(accountId, symbol, limitPrice, quantity)
        val account = accounts.findByIdAndOwnerIdForUpdate(accountId, ownerId)
        account.reserveCashForBuyOrder(submission.requiredCash)

        val order = submission.accept(LocalDateTime.now())
        val savedOrder = orders.save(order)
        accounts.save(account)
        return AcceptedBuyOrder(savedOrder, account.availableCash)
    }
}

data class AcceptedBuyOrder(val order: BuyOrder, val availableCash: BigInteger)
