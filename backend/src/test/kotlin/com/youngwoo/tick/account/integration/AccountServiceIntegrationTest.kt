package com.youngwoo.tick.account.integration

import com.youngwoo.tick.TestDatabaseConfiguration
import com.youngwoo.tick.TickException
import com.youngwoo.tick.account.application.AccountService
import com.youngwoo.tick.account.domain.model.TransactionType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.test.context.ActiveProfiles

@SpringBootTest
@ActiveProfiles("test")
@Import(TestDatabaseConfiguration::class)
class AccountServiceIntegrationTest @Autowired constructor(
    private val accountService: AccountService
) {
    @Test
    fun `계좌 개설과 입출금 결과가 서비스 트랜잭션 종료 후에도 조회된다`() {
        val ownerId = 810_001L
        val openedAccount = accountService.openAccount(ownerId, "통합 테스트 계좌")

        val accountAfterOpening = accountService.getAccount(openedAccount.id, ownerId)
        assertEquals(openedAccount.id, accountAfterOpening.id)
        assertTrue(openedAccount.accountNumber.matches(Regex("TICK 2000-[0-9A-F]{32}")))
        assertEquals(openedAccount.accountNumber, accountAfterOpening.accountNumber)

        val deposit = accountService.deposit(openedAccount.id, ownerId, 1_000.toBigInteger())
        val withdrawal = accountService.withdraw(openedAccount.id, ownerId, 200.toBigInteger())

        val accountAfterTransactions = accountService.getAccount(openedAccount.id, ownerId)
        val transactions = accountService.getTransactions(openedAccount.id, ownerId)

        assertEquals(800.toBigInteger(), accountAfterTransactions.balance)
        assertEquals(listOf(TransactionType.DEPOSIT, TransactionType.WITHDRAW), transactions.map { it.type })
        assertEquals(listOf(1_000.toBigInteger(), 200.toBigInteger()), transactions.map { it.amount })
        assertEquals(listOf(1_000.toBigInteger(), 800.toBigInteger()), transactions.map { it.balanceAfter })
        assertEquals(transactions[0], deposit)
        assertEquals(transactions[1], withdrawal)
        assertTrue(transactions[0].id!! < transactions[1].id!!)
    }

    @Test
    fun `다른 소유자는 서비스에서 계좌를 조회할 수 없다`() {
        val ownerId = 810_002L
        val otherOwnerId = 810_003L
        val account = accountService.openAccount(ownerId, "소유자 격리 계좌")

        val exception = assertThrows(TickException::class.java) {
            accountService.getAccount(account.id, otherOwnerId)
        }

        assertEquals("ACCOUNT_NOT_FOUND", exception.code)
    }
}
