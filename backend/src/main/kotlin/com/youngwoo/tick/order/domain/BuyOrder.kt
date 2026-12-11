package com.youngwoo.tick.order.domain

import java.math.BigInteger
import java.time.LocalDateTime

class BuyOrder private constructor(
    val accountId: Long,
    val terms: BuyOrderTerms
) {
    var id: Long? = null
        private set
    var status: OrderStatus = OrderStatus.SUBMITTED
        private set
    var acceptedAt: LocalDateTime? = null
        private set
    var reservedCash: BigInteger = BigInteger.ZERO
        private set

    val timeInForce: TimeInForce = TimeInForce.DAY
    val estimatedFee: BigInteger
        get() = terms.estimatedFee
    val requiredCash: BigInteger
        get() = terms.requiredCash

    fun accept(acceptedAt: LocalDateTime) {
        check(status == OrderStatus.SUBMITTED) { "제출된 주문만 접수할 수 있습니다." }
        reservedCash = requiredCash
        this.acceptedAt = acceptedAt
        status = OrderStatus.ACCEPTED
    }

    fun assignId(id: Long) {
        check(acceptedAt != null) { "접수된 주문에 주문 번호를 부여할 수 있습니다." }
        check(this.id == null || this.id == id) { "부여된 주문 번호는 변경할 수 없습니다." }
        this.id = id
    }

    companion object {
        fun submit(accountId: Long, symbol: String, limitPrice: BigInteger, quantity: BigInteger): BuyOrder =
            BuyOrder(accountId, BuyOrderTerms(symbol, limitPrice, quantity))
    }
}

enum class OrderStatus { SUBMITTED, ACCEPTED }

enum class TimeInForce { DAY }
