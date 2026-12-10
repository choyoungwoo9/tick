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

data class BuyOrderTerms(
    val symbol: String,
    val limitPrice: BigInteger,
    val quantity: BigInteger,
    val estimatedFee: BigInteger
) {
    val requiredCash: BigInteger
        get() = limitPrice * quantity + estimatedFee

    companion object {
        private val supportedSymbols = setOf("005930", "000660", "035420")
        private val feeNumerator = BigInteger.valueOf(15)
        private val feeDenominator = BigInteger.valueOf(100_000)

        fun validate(symbol: String, limitPrice: String, quantity: String): BuyOrderTerms {
            if (symbol !in supportedSymbols) {
                throw TickException("지원하지 않는 종목입니다.", code = "UNSUPPORTED_SYMBOL")
            }
            val price = limitPrice.toBigIntegerOrNull()?.takeIf { it > BigInteger.ZERO }
                ?: throw TickException("주문 가격은 1원 이상의 정수여야 합니다.", code = "INVALID_ORDER_PRICE")
            val shares = quantity.toBigIntegerOrNull()?.takeIf { it > BigInteger.ZERO }
                ?: throw TickException("주문 수량은 1주 이상의 정수여야 합니다.", code = "INVALID_ORDER_QUANTITY")
            val tick = tickSize(price)
            if (price % tick != BigInteger.ZERO) {
                throw TickException("이 가격대에서는 ${tick}원 단위로 입력해 주세요.", code = "INVALID_PRICE_TICK")
            }
            val orderAmount = price * shares
            val fee = orderAmount * feeNumerator / feeDenominator
            return BuyOrderTerms(
                symbol = symbol,
                limitPrice = price,
                quantity = shares,
                estimatedFee = fee
            )
        }

        private fun tickSize(price: BigInteger): BigInteger = when {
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
