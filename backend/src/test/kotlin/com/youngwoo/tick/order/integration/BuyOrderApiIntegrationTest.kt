package com.youngwoo.tick.order.integration

import com.youngwoo.tick.TestDatabaseConfiguration
import com.youngwoo.tick.account.application.AccountService
import com.youngwoo.tick.order.application.BuyOrderService
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.header
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.time.LocalDateTime

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestDatabaseConfiguration::class)
class BuyOrderApiIntegrationTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val accounts: AccountService,
    private val orders: BuyOrderService
) {
    @Test
    fun `접수 응답의 Location에서 주문을 조회하고 계좌 목록과 상세에서 현금을 확인한다`() {
        val ownerId = 820_011L
        val accountId = fundedAccount(ownerId, 200_000)
        val response = submit(ownerId, accountId)
            .andExpect(status().isCreated)
            .andExpect(header().exists("Location"))
            .andExpect(jsonPath("$.orderId").isString)
            .andExpect(jsonPath("$.status").value("ACCEPTED"))
            .andExpect(jsonPath("$.availableCash").value("99985"))
            .andReturn().response

        val location = checkNotNull(response.getHeader("Location"))
        val orderId = location.substringAfterLast('/')
        mockMvc.perform(get(location).header("X-Owner-Id", ownerId))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.orderId").value(orderId))
            .andExpect(jsonPath("$.symbol").value("005930"))
            .andExpect(jsonPath("$.limitPrice").value("100000"))
            .andExpect(jsonPath("$.quantity").value("1"))
            .andExpect(jsonPath("$.orderAmount").value("100000"))
            .andExpect(jsonPath("$.estimatedFee").value("15"))
            .andExpect(jsonPath("$.reservedCash").value("100015"))
            .andExpect(jsonPath("$.timeInForce").value("DAY"))
            .andExpect(jsonPath("$.acceptedAt").isString)
            .andExpect(jsonPath("$.availableCash").doesNotHaveJsonPath())

        mockMvc.perform(get("/accounts/{accountId}", accountId).header("X-Owner-Id", ownerId))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.balance").value("200000"))
            .andExpect(jsonPath("$.reservedCash").value("100015"))
            .andExpect(jsonPath("$.availableCash").value("99985"))
        mockMvc.perform(get("/accounts").header("X-Owner-Id", ownerId))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[0].accountId").value(accountId))
            .andExpect(jsonPath("$[0].balance").value("200000"))
            .andExpect(jsonPath("$[0].reservedCash").value("100015"))
            .andExpect(jsonPath("$[0].availableCash").value("99985"))
    }

    @Test
    fun `접수 시각이 최신인 주문부터 표시하고 같은 시각에는 큰 주문 번호부터 표시한다`() {
        val ownerId = 820_012L
        val accountId = fundedAccount(ownerId, 400_000)
        val earlier = LocalDateTime.of(2026, 12, 11, 10, 0)
        val later = earlier.plusSeconds(1)
        val first = orders.accept(accountId, ownerId, "005930", 100_000.toBigInteger(), 1.toBigInteger(), later)
        val second = orders.accept(accountId, ownerId, "005930", 100_000.toBigInteger(), 1.toBigInteger(), earlier)
        val third = orders.accept(accountId, ownerId, "005930", 100_000.toBigInteger(), 1.toBigInteger(), later)

        mockMvc.perform(get("/accounts/{accountId}/orders", accountId).header("X-Owner-Id", ownerId))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(3))
            .andExpect(jsonPath("$[0].orderId").value(third.order.id.toString()))
            .andExpect(jsonPath("$[1].orderId").value(first.order.id.toString()))
            .andExpect(jsonPath("$[2].orderId").value(second.order.id.toString()))
    }

    @Test
    fun `빈 목록은 반환하고 다른 계좌의 주문은 조회할 수 없다`() {
        val ownerId = 820_013L
        val accountId = fundedAccount(ownerId, 200_000)
        val anotherAccountId = accounts.openAccount(ownerId).id
        val accepted = orders.accept(accountId, ownerId, "005930", 100_000.toBigInteger(), 1.toBigInteger(), LocalDateTime.of(2026, 12, 11, 10, 0))

        mockMvc.perform(get("/accounts/{accountId}/orders", anotherAccountId).header("X-Owner-Id", ownerId))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(0))
        mockMvc.perform(get("/accounts/{accountId}/orders/{orderId}", anotherAccountId, accepted.order.id).header("X-Owner-Id", ownerId))
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.code").value("ORDER_NOT_FOUND"))
        mockMvc.perform(get("/accounts/{accountId}/orders", accountId).header("X-Owner-Id", ownerId + 1))
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.code").value("ACCOUNT_NOT_FOUND"))
        mockMvc.perform(get("/accounts/{accountId}/orders/{orderId}", accountId, accepted.order.id).header("X-Owner-Id", ownerId + 1))
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.code").value("ACCOUNT_NOT_FOUND"))
        submit(ownerId + 1, accountId)
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.code").value("ACCOUNT_NOT_FOUND"))
        mockMvc.perform(get("/accounts/{accountId}/orders", accountId).header("X-Owner-Id", ownerId))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(1))
    }

    @Test
    fun `숫자 형식 오류와 업무상 거절을 HTTP 응답에서 구분할 수 있다`() {
        val ownerId = 820_015L
        val accountId = accounts.openAccount(ownerId).id

        submit(ownerId, accountId, quantity = "1.5")
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.code").value("INVALID_ORDER_QUANTITY"))
            .andExpect(jsonPath("$.message").value("주문 수량을 정수 형식으로 입력해 주세요."))
        submit(ownerId, accountId, quantity = "0")
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.code").value("INVALID_ORDER_QUANTITY"))
            .andExpect(jsonPath("$.message").value("주문 수량은 1주 이상의 정수여야 합니다."))
        submit(ownerId, accountId)
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.code").value("INSUFFICIENT_ORDER_CASH"))
            .andExpect(jsonPath("$.message").value("주문 가능 금액이 부족합니다."))
    }

    private fun fundedAccount(ownerId: Long, balance: Long): Long {
        val accountId = accounts.openAccount(ownerId).id
        accounts.deposit(accountId, ownerId, balance.toBigInteger())
        return accountId
    }

    private fun submit(ownerId: Long, accountId: Long, quantity: String = "1") = mockMvc.perform(
        post("/accounts/{accountId}/orders", accountId)
            .header("X-Owner-Id", ownerId)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""{"symbol":"005930","limitPrice":"100000","quantity":"$quantity"}""")
    )
}
