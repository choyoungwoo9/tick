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
    private val accountRepository: AccountRepository,
    private val buyOrderRepository: BuyOrderRepository
) {
    @Transactional
    fun accept(
        accountId: Long,
        ownerId: Long,
        symbol: String,
        limitPrice: BigInteger,
        quantity: BigInteger,
        receivedAt: LocalDateTime
    ): AcceptedBuyOrder {
        val order = BuyOrder.submit(accountId, symbol, limitPrice, quantity, acceptedAt = receivedAt)
        val account = accountRepository.findByIdAndOwnerIdForUpdate(accountId, ownerId)
        account.reserveCashForBuyOrder(order.requiredCash)

        val savedOrder = buyOrderRepository.save(order)
        accountRepository.save(account)
        return AcceptedBuyOrder(savedOrder, account.availableCash)
    }
}

data class AcceptedBuyOrder(val order: BuyOrder, val availableCash: BigInteger)
