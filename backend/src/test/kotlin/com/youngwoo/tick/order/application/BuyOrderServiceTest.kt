package com.youngwoo.tick.order.application

import com.youngwoo.tick.TickException
import com.youngwoo.tick.account.domain.repository.AccountRepository
import com.youngwoo.tick.order.domain.BuyOrderRepository
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Test
import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class BuyOrderServiceTest {
    private val accountRepository = mockk<AccountRepository>()
    private val buyOrderRepository = mockk<BuyOrderRepository>()
    private val buyOrderService = BuyOrderService(accountRepository, buyOrderRepository)

    @Test
    fun `호가 단위에 맞지 않는 지정가는 계좌를 잠그기 전에 거절한다`() {
        val rejection = assertFailsWith<TickException> {
            buyOrderService.accept(
                accountId = 1L,
                ownerId = 1L,
                symbol = "005930",
                limitPrice = 50_050.toBigInteger(),
                quantity = 1.toBigInteger(),
                receivedAt = LocalDateTime.of(2026, 12, 14, 10, 0)
            )
        }

        assertEquals("INVALID_PRICE_TICK", rejection.code)
        verify(exactly = 0) { accountRepository.findByIdAndOwnerIdForUpdate(any(), any()) }
    }
}
