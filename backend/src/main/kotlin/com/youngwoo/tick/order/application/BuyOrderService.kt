package com.youngwoo.tick.order.application

import com.youngwoo.tick.TickException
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
        val parsedLimitPrice = limitPrice.toBigIntegerOrNull()
            ?: throw TickException("주문 가격은 1원 이상의 정수여야 합니다.", code = "INVALID_ORDER_PRICE")
        val parsedQuantity = quantity.toBigIntegerOrNull()
            ?: throw TickException("주문 수량은 1주 이상의 정수여야 합니다.", code = "INVALID_ORDER_QUANTITY")
        val terms = BuyOrderTerms(symbol, parsedLimitPrice, parsedQuantity)
        val account = accounts.findByIdAndOwnerIdForUpdate(accountId, ownerId)
        account.reserveCashForBuyOrder(terms.requiredCash)

        val order = BuyOrder.accept(account.id, terms, LocalDateTime.now())
        val savedOrder = orders.save(order)
        accounts.save(account)
        return AcceptedBuyOrder(savedOrder, account.availableCash)
    }
}

data class AcceptedBuyOrder(val order: BuyOrder, val availableCash: BigInteger)
