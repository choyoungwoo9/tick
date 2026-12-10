package com.youngwoo.tick.account.application

import com.youngwoo.tick.account.domain.model.Account
import com.youngwoo.tick.account.domain.model.AccountTransaction
import com.youngwoo.tick.account.domain.model.TransactionType
import com.youngwoo.tick.account.domain.repository.AccountRepository
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class AccountServiceTest {
    private val accountRepository = mockk<AccountRepository>()
    private val accountService = AccountService(accountRepository)
    private val accountId = 5L
    private val ownerId = 7L
    private val savedTransactionId = 42L

    @Test
    fun `입금 거래를 저장에 전달하고 저장된 거래를 반환한다`() {
        val transactionsAtSave = stubRepositoryWithFundedAccount()
        val amount = 300.toBigInteger()

        val result = accountService.deposit(accountId, ownerId, amount)

        val transactionAtSave = transactionsAtSave.last()
        assertEquals(TransactionType.DEPOSIT, transactionAtSave.type)
        assertEquals(amount, transactionAtSave.amount)
        assertEquals(transactionAtSave.copy(id = savedTransactionId), result)
    }

    @Test
    fun `출금 거래를 저장에 전달하고 저장된 거래를 반환한다`() {
        val transactionsAtSave = stubRepositoryWithFundedAccount()
        val amount = 300.toBigInteger()

        val result = accountService.withdraw(accountId, ownerId, amount)

        val transactionAtSave = transactionsAtSave.last()
        assertEquals(TransactionType.WITHDRAW, transactionAtSave.type)
        assertEquals(amount, transactionAtSave.amount)
        assertEquals(transactionAtSave.copy(id = savedTransactionId), result)
    }

    private fun stubRepositoryWithFundedAccount(): List<AccountTransaction> {
        val account = Account.create(ownerId).apply {
            id = accountId
            deposit(1_000.toBigInteger())
        }
        val transactionsAtSave = mutableListOf<AccountTransaction>()
        every { accountRepository.findByIdAndOwnerIdForUpdate(accountId, ownerId) } returns account
        every { accountRepository.save(any()) } answers {
            val accountToSave = firstArg<Account>()
            val transactions = accountToSave.transactions.toMutableList()
            val newTransaction = transactions.last()
            transactionsAtSave += newTransaction
            transactions[transactions.lastIndex] = newTransaction.copy(id = savedTransactionId)

            Account.restore(
                id = accountToSave.id,
                ownerId = accountToSave.ownerId,
                name = accountToSave.name,
                accountNumber = accountToSave.accountNumber,
                openedAt = accountToSave.openedAt,
                balance = accountToSave.balance,
                transactions = transactions
            )
        }
        return transactionsAtSave
    }
}
