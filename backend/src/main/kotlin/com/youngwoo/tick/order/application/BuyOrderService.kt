package com.youngwoo.tick.order.application

import com.youngwoo.tick.account.domain.repository.AccountRepository
import com.youngwoo.tick.order.domain.BuyOrder
import com.youngwoo.tick.order.domain.BuyOrderRepository
import com.youngwoo.tick.order.domain.BuyOrderTerms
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
    fun accept(accountId: Long, ownerId: Long, symbol: String, limitPrice: String, quantity: String): AcceptedBuyOrder {
        val terms = BuyOrderTerms(symbol, limitPrice.toBigIntegerOrNull(), quantity.toBigIntegerOrNull())
        val requiredCash = terms.requiredCash
        val account = accounts.findByIdAndOwnerIdForUpdate(accountId, ownerId)
        account.reserveCashForBuyOrder(requiredCash)

        val savedOrder = orders.save(BuyOrder(
            accountId = accountId,
            symbol = terms.symbol,
            limitPrice = terms.limitPrice,
            quantity = terms.quantity,
            estimatedFee = terms.estimatedFee,
            reservedCash = requiredCash,
            acceptedAt = LocalDateTime.now()
        ))
        accounts.save(account)
        return AcceptedBuyOrder(savedOrder, account.availableCash)
    }
}

data class AcceptedBuyOrder(val order: BuyOrder, val availableCash: BigInteger)
