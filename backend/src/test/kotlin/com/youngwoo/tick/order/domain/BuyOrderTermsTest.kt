package com.youngwoo.tick.order.domain

import com.youngwoo.tick.TickException
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class BuyOrderTermsTest {
    @Test
    fun `예상 수수료의 1원 미만을 버려 예약 필요액에 더한다`() {
        val terms = BuyOrderTerms("005930", 52_500.toBigInteger(), 2.toBigInteger())

        assertEquals(105_000.toBigInteger(), terms.orderAmount)
        assertEquals(15.toBigInteger(), terms.estimatedFee)
        assertEquals(105_015.toBigInteger(), terms.requiredCash)
    }

    @ParameterizedTest
    @CsvSource("49950", "50000", "50100")
    fun `지정가가 경계 안팎의 유효 호가와 맞으면 주문 조건을 만든다`(limitPrice: Long) {
        val terms = BuyOrderTerms("005930", limitPrice.toBigInteger(), 1.toBigInteger())

        assertEquals(limitPrice.toBigInteger(), terms.limitPrice)
    }

    @ParameterizedTest
    @CsvSource(
        "005380, 50000, 1, UNSUPPORTED_SYMBOL",
        "005930, 0, 1, INVALID_ORDER_PRICE",
        "005930, -1, 1, INVALID_ORDER_PRICE",
        "005930, 50000, 0, INVALID_ORDER_QUANTITY",
        "005930, 50000, -1, INVALID_ORDER_QUANTITY",
        "005930, 50050, 1, INVALID_PRICE_TICK"
    )
    fun `업무 규칙을 충족하지 않는 매수 주문 조건을 사유와 함께 거절한다`(
        symbol: String,
        limitPrice: Long,
        quantity: Long,
        expectedCode: String
    ) {
        val error = assertFailsWith<TickException> {
            BuyOrderTerms(symbol, limitPrice.toBigInteger(), quantity.toBigInteger())
        }

        assertEquals(expectedCode, error.code)
    }
}
