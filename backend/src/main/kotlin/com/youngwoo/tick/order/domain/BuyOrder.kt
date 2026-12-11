package com.youngwoo.tick.order.domain

import java.math.BigInteger
import java.time.LocalDateTime

class BuyOrder private constructor(
    val id: Long?,
    val accountId: Long,
    val terms: BuyOrderTerms,
    val estimatedFee: BigInteger,
    val reservedCash: BigInteger,
    val status: OrderStatus,
    val timeInForce: TimeInForce,
    val acceptedAt: LocalDateTime
) {
    fun withAssignedId(id: Long): BuyOrder {
        check(this.id == null || this.id == id)
        return BuyOrder(id, accountId, terms, estimatedFee, reservedCash, status, timeInForce, acceptedAt)
    }

    companion object {
        fun accept(accountId: Long, terms: BuyOrderTerms, acceptedAt: LocalDateTime): BuyOrder = BuyOrder(
            id = null,
            accountId = accountId,
            terms = terms,
            estimatedFee = terms.estimatedFee,
            reservedCash = terms.requiredCash,
            status = OrderStatus.ACCEPTED,
            timeInForce = TimeInForce.DAY,
            acceptedAt = acceptedAt
        )
    }
}

enum class OrderStatus { ACCEPTED }

enum class TimeInForce { DAY }
