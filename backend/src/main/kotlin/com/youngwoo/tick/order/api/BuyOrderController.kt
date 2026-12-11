package com.youngwoo.tick.order.api

import com.youngwoo.tick.TickException
import com.youngwoo.tick.order.application.BuyOrderService
import com.youngwoo.tick.order.domain.OrderStatus
import com.youngwoo.tick.order.domain.TimeInForce
import jakarta.validation.constraints.Positive
import org.springframework.http.ResponseEntity
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.net.URI
import java.time.LocalDateTime

@RestController
@RequestMapping("/accounts/{accountId}/orders")
@Validated
class BuyOrderController(private val buyOrders: BuyOrderService) {
    @PostMapping
    fun accept(
        @PathVariable @Positive accountId: Long,
        @RequestHeader("X-Owner-Id") @Positive ownerId: Long,
        @RequestBody request: BuyOrderRequest
    ): ResponseEntity<BuyOrderResponse> {
        val receivedAt = LocalDateTime.now()
        val limitPrice = request.limitPrice.toBigIntegerOrNull()
            ?: throw TickException("주문 가격을 정수 형식으로 입력해 주세요.", code = "INVALID_ORDER_PRICE")
        val quantity = request.quantity.toBigIntegerOrNull()
            ?: throw TickException("주문 수량을 정수 형식으로 입력해 주세요.", code = "INVALID_ORDER_QUANTITY")
        val accepted = buyOrders.accept(accountId, ownerId, request.symbol, limitPrice, quantity, receivedAt)
        val order = accepted.order
        val terms = order.terms
        val orderId = checkNotNull(order.id)
        return ResponseEntity.created(URI.create("/accounts/$accountId/orders/$orderId"))
            .body(BuyOrderResponse(
                orderId = orderId.toString(),
                symbol = terms.symbol,
                limitPrice = terms.limitPrice.toString(),
                quantity = terms.quantity.toString(),
                orderAmount = terms.orderAmount.toString(),
                estimatedFee = order.estimatedFee.toString(),
                reservedCash = order.reservedCash.toString(),
                availableCash = accepted.availableCash.toString(),
                status = order.status,
                timeInForce = order.timeInForce,
                acceptedAt = order.acceptedAt
            ))
    }
}

data class BuyOrderRequest(val symbol: String, val limitPrice: String, val quantity: String)

data class BuyOrderResponse(
    val orderId: String,
    val symbol: String,
    val limitPrice: String,
    val quantity: String,
    val orderAmount: String,
    val estimatedFee: String,
    val reservedCash: String,
    val availableCash: String,
    val status: OrderStatus,
    val timeInForce: TimeInForce,
    val acceptedAt: LocalDateTime
)
