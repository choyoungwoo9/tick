package com.youngwoo.tick.order.api

import com.youngwoo.tick.order.application.BuyOrderService
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.mockito.Mockito.verifyNoInteractions
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.http.MediaType
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@WebMvcTest(BuyOrderController::class)
class BuyOrderControllerTest @Autowired constructor(
    private val mockMvc: MockMvc
) {
    @MockitoBean
    private lateinit var buyOrderService: BuyOrderService

    @ParameterizedTest
    @CsvSource(
        "100000, 1.5, INVALID_ORDER_QUANTITY, 주문 수량을 정수 형식으로 입력해 주세요.",
        "100000.5, 1, INVALID_ORDER_PRICE, 주문 가격을 정수 형식으로 입력해 주세요."
    )
    fun `지정가나 수량의 정수 형식이 잘못되면 주문 서비스에 전달하기 전에 거절한다`(
        limitPrice: String,
        quantity: String,
        expectedCode: String,
        expectedMessage: String
    ) {
        mockMvc.perform(
            post("/accounts/{accountId}/orders", 1L)
                .header("X-Owner-Id", 1L)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"symbol":"005930","limitPrice":"$limitPrice","quantity":"$quantity"}""")
        )
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.code").value(expectedCode))
            .andExpect(jsonPath("$.message").value(expectedMessage))

        verifyNoInteractions(buyOrderService)
    }
}
