package com.youngwoo.tick.order.domain

import java.math.BigInteger
import java.time.LocalDateTime

data class BuyOrderDetails(
    val id: Long,
    val symbol: String,
    val limitPrice: BigInteger,
    val quantity: BigInteger,
    val estimatedFee: BigInteger,
    val reservedCash: BigInteger,
    val status: OrderStatus,
    val timeInForce: TimeInForce,
    val acceptedAt: LocalDateTime
) {
    val orderAmount: BigInteger
        get() = limitPrice * quantity

    companion object {
        fun from(order: BuyOrder): BuyOrderDetails = BuyOrderDetails(
            id = checkNotNull(order.id),
            symbol = order.terms.symbol,
            limitPrice = order.terms.limitPrice,
            quantity = order.terms.quantity,
            estimatedFee = order.estimatedFee,
            reservedCash = order.reservedCash,
            status = order.status,
            timeInForce = order.timeInForce,
            acceptedAt = order.acceptedAt
        )
    }
}
