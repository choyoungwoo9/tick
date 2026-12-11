package com.youngwoo.tick.order.application

import com.youngwoo.tick.TickException
import com.youngwoo.tick.account.domain.repository.AccountRepository
import com.youngwoo.tick.order.domain.BuyOrder
import com.youngwoo.tick.order.domain.BuyOrderDetails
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

    @Transactional(readOnly = true)
    fun getOrders(accountId: Long, ownerId: Long): List<BuyOrderDetails> {
        requireOwnedAccount(accountId, ownerId)
        return buyOrderRepository.findAllByAccountId(accountId)
    }

    @Transactional(readOnly = true)
    fun getOrder(accountId: Long, ownerId: Long, orderId: Long): BuyOrderDetails {
        requireOwnedAccount(accountId, ownerId)
        return buyOrderRepository.findByAccountIdAndId(accountId, orderId)
            ?: throw TickException("주문을 찾을 수 없습니다.", code = "ORDER_NOT_FOUND")
    }

    private fun requireOwnedAccount(accountId: Long, ownerId: Long) {
        if (!accountRepository.existsByIdAndOwnerId(accountId, ownerId)) {
            throw TickException("계좌를 찾을 수 없습니다.", code = "ACCOUNT_NOT_FOUND")
        }
    }
}

data class AcceptedBuyOrder(val order: BuyOrder, val availableCash: BigInteger)
