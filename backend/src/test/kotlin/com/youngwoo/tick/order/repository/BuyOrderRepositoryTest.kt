package com.youngwoo.tick.order.repository

import com.youngwoo.tick.TestDatabaseConfiguration
import com.youngwoo.tick.account.domain.model.Account
import com.youngwoo.tick.account.domain.repository.AccountRepository
import com.youngwoo.tick.order.domain.BuyOrder
import com.youngwoo.tick.order.domain.BuyOrderRepository
import jakarta.persistence.EntityManager
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.test.context.ActiveProfiles
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime
import kotlin.test.assertEquals

@SpringBootTest
@ActiveProfiles("test")
@Import(TestDatabaseConfiguration::class)
@Transactional
class BuyOrderRepositoryTest @Autowired constructor(
    private val accountRepository: AccountRepository,
    private val buyOrderRepository: BuyOrderRepository,
    private val entityManager: EntityManager
) {
    @Test
    fun `접수 시각이 최신인 주문부터 조회하고 같은 시각에는 큰 주문 번호가 먼저 온다`() {
        val accountId = accountRepository.save(Account.create(ownerId = 820_012L)).id
        val earlier = LocalDateTime.of(2026, 12, 11, 10, 0)
        val later = earlier.plusSeconds(1)
        val firstLaterOrderId = saveOrder(accountId, later)
        val earlierOrderId = saveOrder(accountId, earlier)
        val secondLaterOrderId = saveOrder(accountId, later)
        entityManager.flush()
        entityManager.clear()

        val orderIds = buyOrderRepository.findAllByAccountId(accountId).map { it.id }

        assertEquals(listOf(secondLaterOrderId, firstLaterOrderId, earlierOrderId), orderIds)
    }

    private fun saveOrder(accountId: Long, acceptedAt: LocalDateTime): Long {
        val order = BuyOrder.submit(accountId, "005930", 100_000.toBigInteger(), 1.toBigInteger(), acceptedAt)
        return checkNotNull(buyOrderRepository.save(order).id)
    }
}
