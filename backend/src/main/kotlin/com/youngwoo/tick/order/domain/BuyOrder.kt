package com.youngwoo.tick.order.domain

import com.youngwoo.tick.TickException
import java.math.BigInteger
import java.time.LocalDateTime

data class BuyOrder(
    val id: Long? = null,
    val accountId: Long,
    val symbol: String,
    val limitPrice: BigInteger,
    val quantity: BigInteger,
    val estimatedFee: BigInteger,
    val reservedCash: BigInteger,
    val status: OrderStatus = OrderStatus.ACCEPTED,
    val timeInForce: TimeInForce = TimeInForce.DAY,
    val acceptedAt: LocalDateTime
) {
    val orderAmount: BigInteger
        get() = limitPrice * quantity
}

class BuyOrderTerms(
    val symbol: String,
    limitPrice: BigInteger?,
    quantity: BigInteger?
) {
    val limitPrice: BigInteger
    val quantity: BigInteger
    val estimatedFee: BigInteger
    val requiredCash: BigInteger

    init {
        if (symbol !in supportedSymbols) {
            throw TickException("지원하지 않는 종목입니다.", code = "UNSUPPORTED_SYMBOL")
        }
        this.limitPrice = limitPrice?.takeIf { it > BigInteger.ZERO }
            ?: throw TickException("주문 가격은 1원 이상의 정수여야 합니다.", code = "INVALID_ORDER_PRICE")
        this.quantity = quantity?.takeIf { it > BigInteger.ZERO }
            ?: throw TickException("주문 수량은 1주 이상의 정수여야 합니다.", code = "INVALID_ORDER_QUANTITY")

        val tick = tickSize(this.limitPrice)
        if (this.limitPrice % tick != BigInteger.ZERO) {
            throw TickException("이 가격대에서는 ${tick}원 단위로 입력해 주세요.", code = "INVALID_PRICE_TICK")
        }
        val orderAmount = this.limitPrice * this.quantity
        estimatedFee = orderAmount * feeNumerator / feeDenominator
        requiredCash = orderAmount + estimatedFee
    }

    private companion object {
        val supportedSymbols = setOf("005930", "000660", "035420")
        val feeNumerator = BigInteger.valueOf(15)
        val feeDenominator = BigInteger.valueOf(100_000)

        fun tickSize(price: BigInteger): BigInteger = when {
            price < 2_000.toBigInteger() -> BigInteger.ONE
            price < 5_000.toBigInteger() -> 5.toBigInteger()
            price < 20_000.toBigInteger() -> 10.toBigInteger()
            price < 50_000.toBigInteger() -> 50.toBigInteger()
            price < 200_000.toBigInteger() -> 100.toBigInteger()
            price < 500_000.toBigInteger() -> 500.toBigInteger()
            else -> 1_000.toBigInteger()
        }
    }
}

enum class OrderStatus { ACCEPTED }

enum class TimeInForce { DAY }
