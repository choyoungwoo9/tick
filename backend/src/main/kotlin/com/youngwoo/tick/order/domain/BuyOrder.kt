package com.youngwoo.tick.order.domain

import java.math.BigInteger
import java.time.LocalDateTime

class BuyOrder private constructor(
    val accountId: Long,
    val terms: BuyOrderTerms,
    val acceptedAt: LocalDateTime
) {
    var id: Long? = null
        private set

    val status: OrderStatus = OrderStatus.ACCEPTED
    val timeInForce: TimeInForce = TimeInForce.DAY
    val reservedCash: BigInteger = terms.requiredCash
    val estimatedFee: BigInteger
        get() = terms.estimatedFee
    val requiredCash: BigInteger
        get() = terms.requiredCash

    fun assignId(id: Long) {
        check(this.id == null || this.id == id) { "부여된 주문 번호는 변경할 수 없습니다." }
        this.id = id
    }

    companion object {
        fun submit(
            accountId: Long,
            symbol: String,
            limitPrice: BigInteger,
            quantity: BigInteger,
            acceptedAt: LocalDateTime
        ): BuyOrder = BuyOrder(accountId, BuyOrderTerms(symbol, limitPrice, quantity), acceptedAt)
    }
}

enum class OrderStatus { ACCEPTED }

enum class TimeInForce { DAY }
