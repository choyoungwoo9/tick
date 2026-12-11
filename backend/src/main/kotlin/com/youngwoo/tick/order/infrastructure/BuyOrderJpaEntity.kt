package com.youngwoo.tick.order.infrastructure

import com.youngwoo.tick.order.domain.BuyOrder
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
            acceptedAt = checkNotNull(order.acceptedAt) { "접수된 주문만 저장할 수 있습니다." }
        ).apply { id = order.id }
    }
}
