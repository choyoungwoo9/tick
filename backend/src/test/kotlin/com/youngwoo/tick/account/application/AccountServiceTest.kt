package com.youngwoo.tick.account.application

import com.youngwoo.tick.account.domain.model.Account
import com.youngwoo.tick.account.domain.model.AccountTransaction
import com.youngwoo.tick.account.domain.model.TransactionType
import com.youngwoo.tick.account.domain.repository.AccountRepository
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.math.BigInteger

class AccountServiceTest {
    private val accountRepository = mockk<AccountRepository>()
    private val accountService = AccountService(accountRepository)

    @Test
    fun `계좌 개설 시 ID 없이 번호를 만들고 한 번 저장한다`() {
        val ownerId = 1L
        val accountName = "생활비"
        val generatedAccountId = 42L
        val savedStates = mutableListOf<AccountSaveSnapshot>()
        val accountNumberPattern = Regex("TICK 2000-[0-9A-F]{32}")

        every { accountRepository.save(any()) } answers {
            val account = firstArg<Account>()
            savedStates += account.snapshot()
            if (account.id == 0L) {
                account.id = generatedAccountId
            }
            account
        }

        val openedAccount = accountService.openAccount(ownerId, accountName)

        assertEquals(1, savedStates.size)
        assertEquals(ownerId, savedStates.single().ownerId)
        assertEquals(accountName, savedStates.single().name)
        assertEquals(0L, savedStates.single().id)
        assertTrue(accountNumberPattern.matches(savedStates.single().accountNumber))
        assertEquals(generatedAccountId, openedAccount.id)
        assertEquals(savedStates.single().accountNumber, openedAccount.accountNumber)
    }

    @Test
    fun `입금 후 변경된 계좌를 저장하고 새 입금 거래를 반환한다`() {
        val accountId = 5L
        val ownerId = 7L
        val account = Account.create(ownerId).apply {
            id = accountId
            deposit(500.toBigInteger())
        }
        val savedStates = mutableListOf<AccountSaveSnapshotWithTransaction>()

        every { accountRepository.findByIdAndOwnerId(accountId, ownerId) } returns account
        every { accountRepository.save(any()) } answers {
            val accountToSave = firstArg<Account>()
            savedStates += AccountSaveSnapshotWithTransaction(
                accountToSave.snapshot(),
                accountToSave.transactions.last()
            )
            accountToSave
        }

        val transaction = accountService.deposit(accountId, ownerId, 300.toBigInteger())

        assertEquals(1, savedStates.size)
        assertEquals(ownerId, savedStates.single().account.ownerId)
        assertEquals(accountId, savedStates.single().account.id)
        assertEquals(800.toBigInteger(), savedStates.single().account.balance)
        assertEquals(TransactionType.DEPOSIT, transaction.type)
        assertEquals(300.toBigInteger(), transaction.amount)
        assertEquals(800.toBigInteger(), transaction.balanceAfter)
        assertEquals(transaction, savedStates.single().transaction)
    }

    @Test
    fun `출금 후 변경된 계좌를 저장하고 새 출금 거래를 반환한다`() {
        val accountId = 6L
        val ownerId = 8L
        val account = Account.create(ownerId).apply {
            id = accountId
            deposit(1000.toBigInteger())
        }
        val savedStates = mutableListOf<AccountSaveSnapshotWithTransaction>()

        every { accountRepository.findByIdAndOwnerId(accountId, ownerId) } returns account
        every { accountRepository.save(any()) } answers {
            val accountToSave = firstArg<Account>()
            savedStates += AccountSaveSnapshotWithTransaction(
                accountToSave.snapshot(),
                accountToSave.transactions.last()
            )
            accountToSave
        }

        val transaction = accountService.withdraw(accountId, ownerId, 300.toBigInteger())

        assertEquals(1, savedStates.size)
        assertEquals(ownerId, savedStates.single().account.ownerId)
        assertEquals(accountId, savedStates.single().account.id)
        assertEquals(700.toBigInteger(), savedStates.single().account.balance)
        assertEquals(TransactionType.WITHDRAW, savedStates.single().transaction.type)
        assertEquals(300.toBigInteger(), savedStates.single().transaction.amount)
        assertEquals(700.toBigInteger(), savedStates.single().transaction.balanceAfter)
        assertEquals(savedStates.single().transaction, transaction)
    }

    private fun Account.snapshot() = AccountSaveSnapshot(
        ownerId = ownerId,
        name = name,
        id = id,
        accountNumber = accountNumber,
        balance = balance
    )

    private data class AccountSaveSnapshot(
        val ownerId: Long,
        val name: String,
        val id: Long,
        val accountNumber: String,
        val balance: BigInteger = BigInteger.ZERO
    )

    private data class AccountSaveSnapshotWithTransaction(
        val account: AccountSaveSnapshot,
        val transaction: AccountTransaction
    )
}
