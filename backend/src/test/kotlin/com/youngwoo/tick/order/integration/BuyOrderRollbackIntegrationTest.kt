package com.youngwoo.tick.order.integration

import com.youngwoo.tick.TestDatabaseConfiguration
import com.youngwoo.tick.account.application.AccountService
import com.youngwoo.tick.account.domain.model.Account
import com.youngwoo.tick.account.domain.repository.AccountRepository
import com.youngwoo.tick.order.application.BuyOrderService
import jakarta.persistence.EntityManager
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.context.annotation.Primary
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.ActiveProfiles
import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

@SpringBootTest
@ActiveProfiles("test")
@Import(TestDatabaseConfiguration::class, BuyOrderRollbackIntegrationTest.RollbackConfiguration::class)
class BuyOrderRollbackIntegrationTest @Autowired constructor(
    private val accounts: AccountService,
    private val orders: BuyOrderService,
    private val rollbackRepository: RollbackAccountRepository
) {
    @Test
    fun `현금 예약과 주문 SQL을 실행한 뒤 오류가 나면 두 변경이 함께 롤백된다`() {
        val ownerId = 820_005L
        val accountId = accounts.openAccount(ownerId).id
        accounts.deposit(accountId, ownerId, 100_010.toBigInteger())
        rollbackRepository.failureAccountId = accountId

        try {
            assertFailsWith<InjectedOrderFailure> {
                orders.accept(accountId, ownerId, "005930", 35_000.toBigInteger(), 2.toBigInteger(), LocalDateTime.of(2026, 12, 11, 10, 0))
            }
        } finally {
            rollbackRepository.failureAccountId = null
        }

        val account = accounts.getAccount(accountId, ownerId)
        assertEquals(100_010.toBigInteger(), account.balance)
        assertEquals(0.toBigInteger(), account.reservedCash)
        assertEquals(100_010.toBigInteger(), account.availableCash)
        assertTrue(orders.getOrders(accountId, ownerId).isEmpty())
    }

    @TestConfiguration(proxyBeanMethods = false)
    class RollbackConfiguration {
        @Bean
        @Primary
        fun rollbackAccountRepository(
            @Qualifier("accountRepositoryImpl") delegate: AccountRepository,
            entityManager: EntityManager,
            jdbcTemplate: JdbcTemplate
        ) = RollbackAccountRepository(delegate, entityManager, jdbcTemplate)
    }

    class RollbackAccountRepository(
        private val delegate: AccountRepository,
        private val entityManager: EntityManager,
        private val jdbcTemplate: JdbcTemplate
    ) : AccountRepository by delegate {
        var failureAccountId: Long? = null

        override fun save(account: Account): Account {
            val saved = delegate.save(account)
            if (account.id == failureAccountId) {
                entityManager.flush()
                val count = jdbcTemplate.queryForObject("select count(*) from orders where account_id = ?", Int::class.javaObjectType, account.id)
                val reserved = jdbcTemplate.queryForObject("select reserved_cash from accounts where id = ?", String::class.java, account.id)
                assertEquals(1, count)
                assertEquals("70010", reserved)
                throw InjectedOrderFailure()
            }
            return saved
        }
    }

    class InjectedOrderFailure : RuntimeException()
}
