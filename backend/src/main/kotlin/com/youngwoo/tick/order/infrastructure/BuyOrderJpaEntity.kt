package com.youngwoo.tick.order.infrastructure

import com.youngwoo.tick.order.domain.BuyOrder
import com.youngwoo.tick.order.domain.BuyOrderDetails
import com.youngwoo.tick.order.domain.OrderStatus
import com.youngwoo.tick.order.domain.TimeInForce
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDateTime

@Entity
@Table(name = "orders")
class BuyOrderJpaEntity(
    @field:Column(name = "account_id", nullable = false)
    var accountId: Long,
    @field:Column(nullable = false, length = 6)
    var symbol: String,
    @field:Column(name = "limit_price", nullable = false, columnDefinition = "LONGTEXT")
    var limitPrice: String,
    @field:Column(nullable = false, columnDefinition = "LONGTEXT")
    var quantity: String,
    @field:Column(name = "estimated_fee", nullable = false, columnDefinition = "LONGTEXT")
    var estimatedFee: String,
    @field:Column(name = "reserved_cash", nullable = false, columnDefinition = "LONGTEXT")
    var reservedCash: String,
    @field:Column(nullable = false, length = 24)
    var status: String,
    @field:Column(name = "time_in_force", nullable = false, length = 8)
    var timeInForce: String,
    @field:Column(name = "accepted_at", nullable = false)
    var acceptedAt: LocalDateTime
) {
    @field:Id
    @field:GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null

    fun details(): BuyOrderDetails = BuyOrderDetails(
        id = checkNotNull(id),
        symbol = symbol,
        limitPrice = limitPrice.toBigInteger(),
        quantity = quantity.toBigInteger(),
        estimatedFee = estimatedFee.toBigInteger(),
        reservedCash = reservedCash.toBigInteger(),
        status = OrderStatus.valueOf(status),
        timeInForce = TimeInForce.valueOf(timeInForce),
        acceptedAt = acceptedAt
    )

    companion object {
        fun from(order: BuyOrder) = BuyOrderJpaEntity(
            accountId = order.accountId,
            symbol = order.terms.symbol,
            limitPrice = order.terms.limitPrice.toString(),
            quantity = order.terms.quantity.toString(),
            estimatedFee = order.estimatedFee.toString(),
            reservedCash = order.reservedCash.toString(),
            status = order.status.name,
            timeInForce = order.timeInForce.name,
            acceptedAt = order.acceptedAt
        ).apply { id = order.id }
    }
}
