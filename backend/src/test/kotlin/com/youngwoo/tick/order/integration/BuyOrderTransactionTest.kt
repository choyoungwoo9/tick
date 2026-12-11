package com.youngwoo.tick.order.integration

import com.youngwoo.tick.TestDatabaseConfiguration
import com.youngwoo.tick.TickException
import com.youngwoo.tick.account.application.AccountService
import com.youngwoo.tick.account.domain.model.TransactionType
import com.youngwoo.tick.order.application.BuyOrderService
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.test.context.ActiveProfiles
import org.springframework.transaction.support.TransactionTemplate
import java.time.LocalDateTime
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

@SpringBootTest
@ActiveProfiles("test")
@Import(TestDatabaseConfiguration::class)
class BuyOrderTransactionTest @Autowired constructor(
    private val accountService: AccountService,
    private val buyOrderService: BuyOrderService,
    private val transactionTemplate: TransactionTemplate
) {
    private val ownerId = 820_001L
    private val receivedAt = LocalDateTime.of(2026, 12, 11, 10, 0)

    @Test
    fun `예약 필요액까지 있으면 접수되고 수수료를 포함해 1원 부족하면 거절된다`() {
        val exact = fundedAccount(105_015)
        val short = fundedAccount(105_014)

        val accepted = buyOrderService.accept(exact, ownerId, "005930", 52_500.toBigInteger(), 2.toBigInteger(), receivedAt)
        val rejected = assertFailsWith<TickException> {
            buyOrderService.accept(short, ownerId, "005930", 52_500.toBigInteger(), 2.toBigInteger(), receivedAt)
        }

        assertEquals(0.toBigInteger(), accepted.availableCash)
        assertEquals("INSUFFICIENT_ORDER_CASH", rejected.code)
        assertCash(exact, 105_015, 105_015, 0)
        assertCash(short, 105_014, 0, 105_014)
        assertEquals(accepted.order.id, buyOrderService.getOrders(exact, ownerId).single().id)
        assertTrue(buyOrderService.getOrders(short, ownerId).isEmpty())
    }

    @Test
    fun `같은 계좌에서 동시 매수 두 건이 같은 현금을 중복 예약할 수 없다`() {
        val accountId = fundedAccount(100_010)

        val results = concurrently(List(2) { { submit(accountId) } })

        assertEquals(1, results.count { it.isSuccess })
        assertEquals("INSUFFICIENT_ORDER_CASH", results.single { it.isFailure }.rejectionCode())
        assertCash(accountId, 100_010, 70_010, 30_000)
        assertEquals(70_010.toBigInteger(), buyOrderService.getOrders(accountId, ownerId).single().reservedCash)
    }

    @Test
    fun `현금이 예약되면 출금은 남은 가용 현금까지만 가능하다`() {
        val accountId = fundedAccount(100_010)
        submit(accountId)

        val rejection = assertFailsWith<TickException> {
            accountService.withdraw(accountId, ownerId, 50_000.toBigInteger())
        }
        assertEquals("INSUFFICIENT_BALANCE", rejection.code)
        assertCash(accountId, 100_010, 70_010, 30_000)

        accountService.withdraw(accountId, ownerId, 30_000.toBigInteger())

        assertCash(accountId, 70_010, 70_010, 0)
        assertEquals(70_010.toBigInteger(), buyOrderService.getOrders(accountId, ownerId).single().reservedCash)
    }

    @ParameterizedTest
    @ValueSource(booleans = [true, false])
    fun `매수 주문과 출금이 경합하면 먼저 확정된 요청만 반영된다`(orderFirst: Boolean) {
        val accountId = fundedAccount(100_010)
        val orderRequest = { submit(accountId) }
        val withdrawalRequest = { accountService.withdraw(accountId, ownerId, 50_000.toBigInteger()) }

        val rejection = if (orderFirst) {
            rejectionAfterFirstCommit(orderRequest, withdrawalRequest)
        } else {
            rejectionAfterFirstCommit(withdrawalRequest, orderRequest)
        }

        val orders = buyOrderService.getOrders(accountId, ownerId)
        val withdrawals = accountService.getTransactions(accountId, ownerId).filter { it.type == TransactionType.WITHDRAW }
        if (orderFirst) {
            assertEquals("INSUFFICIENT_BALANCE", rejection)
            assertCash(accountId, 100_010, 70_010, 30_000)
            assertEquals(70_010.toBigInteger(), orders.single().reservedCash)
            assertTrue(withdrawals.isEmpty())
        } else {
            assertEquals("INSUFFICIENT_ORDER_CASH", rejection)
            assertCash(accountId, 50_010, 0, 50_010)
            assertTrue(orders.isEmpty())
            assertEquals(50_000.toBigInteger(), withdrawals.single().amount)
        }
    }

    @Test
    fun `매수 주문과 입금이 겹쳐도 두 변경이 모두 반영된다`() {
        val accountId = fundedAccount(100_010)

        val results = concurrently(listOf(
            { submit(accountId) },
            { accountService.deposit(accountId, ownerId, 20_000.toBigInteger()) }
        ))

        results.forEach { it.getOrThrow() }
        assertCash(accountId, 120_010, 70_010, 50_000)
        assertEquals(70_010.toBigInteger(), buyOrderService.getOrders(accountId, ownerId).single().reservedCash)
        assertEquals(20_000.toBigInteger(), accountService.getTransactions(accountId, ownerId).last().amount)
    }

    @Test
    fun `AT-01 같은 계좌의 1000건 동시 매수에서 수수료를 포함해 10건만 예약한다`() {
        val accountId = fundedAccount(1_000_150)
        val actions = List(1_000) {
            { buyOrderService.accept(accountId, ownerId, "005930", 100_000.toBigInteger(), 1.toBigInteger(), receivedAt) }
        }

        val results = concurrently(actions)

        assertEquals(10, results.count { it.isSuccess })
        assertEquals(mapOf("INSUFFICIENT_ORDER_CASH" to 990), results.filter { it.isFailure }.groupingBy { it.rejectionCode() }.eachCount())
        val orders = buyOrderService.getOrders(accountId, ownerId)
        assertEquals(10, orders.size)
        assertTrue(orders.all { it.reservedCash == 100_015.toBigInteger() })
        assertCash(accountId, 1_000_150, 1_000_150, 0)
    }

    private fun submit(accountId: Long) =
        buyOrderService.accept(accountId, ownerId, "005930", 35_000.toBigInteger(), 2.toBigInteger(), receivedAt)

    private fun fundedAccount(balance: Long): Long {
        val accountId = accountService.openAccount(ownerId).id
        accountService.deposit(accountId, ownerId, balance.toBigInteger())
        return accountId
    }

    private fun assertCash(accountId: Long, balance: Long, reserved: Long, available: Long) {
        val account = accountService.getAccount(accountId, ownerId)
        assertEquals(balance.toBigInteger(), account.balance)
        assertEquals(reserved.toBigInteger(), account.reservedCash)
        assertEquals(available.toBigInteger(), account.availableCash)
    }

    private fun Result<*>.rejectionCode(): String {
        val error = exceptionOrNull() ?: error("거절 결과가 필요합니다.")
        if (error !is TickException) throw error
        return error.code
    }

    private fun rejectionAfterFirstCommit(first: () -> Any, second: () -> Any): String {
        val executor = Executors.newVirtualThreadPerTaskExecutor()
        val firstHasLock = CountDownLatch(1)
        val releaseFirst = CountDownLatch(1)
        val secondStarted = CountDownLatch(1)
        try {
            val firstResult = executor.submit {
                transactionTemplate.executeWithoutResult {
                    first()
                    firstHasLock.countDown()
                    check(releaseFirst.await(10, TimeUnit.SECONDS))
                }
            }
            assertTrue(firstHasLock.await(10, TimeUnit.SECONDS))
            val secondResult = executor.submit<Result<Any>> {
                secondStarted.countDown()
                runCatching(second)
            }
            assertTrue(secondStarted.await(10, TimeUnit.SECONDS))
            assertFailsWith<TimeoutException> { secondResult.get(250, TimeUnit.MILLISECONDS) }
            releaseFirst.countDown()
            firstResult.get(10, TimeUnit.SECONDS)
            return secondResult.get(10, TimeUnit.SECONDS).rejectionCode()
        } finally {
            releaseFirst.countDown()
            executor.shutdownNow()
        }
    }

    private fun <T> concurrently(actions: List<() -> T>): List<Result<T>> {
        val executor = Executors.newVirtualThreadPerTaskExecutor()
        val ready = CountDownLatch(actions.size)
        val start = CountDownLatch(1)
        try {
            val futures = actions.map { action ->
                executor.submit<Result<T>> {
                    ready.countDown()
                    check(start.await(60, TimeUnit.SECONDS))
                    runCatching(action)
                }
            }
            assertTrue(ready.await(60, TimeUnit.SECONDS))
            start.countDown()
            val deadline = System.nanoTime() + TimeUnit.MINUTES.toNanos(2)
            return futures.map { it.get(deadline - System.nanoTime(), TimeUnit.NANOSECONDS) }
        } finally {
            executor.shutdownNow()
        }
    }
}
