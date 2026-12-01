package com.youngwoo.tick.account.domain

import com.youngwoo.tick.TickException
import com.youngwoo.tick.account.domain.model.Account
import com.youngwoo.tick.account.domain.model.TransactionType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.math.BigInteger

class AccountTest {
    private val ownerId = 1L

    @Test
    fun `개설한 계좌의 잔고는 0원이다`() {
        val account = Account.create(ownerId)
        assertEquals(BigInteger.ZERO, account.balance)
    }

    @Test
    fun `입금 시 입금액만큼 계좌의 잔고가 증가한다`() {
        val account = Account.create(ownerId)
        account.deposit(30000.toBigInteger())
        assertEquals(30000.toBigInteger(), account.balance)
        account.deposit(30000.toBigInteger())
        assertEquals(60000.toBigInteger(), account.balance)
    }

    @Test
    fun `출금 시 출금액만큼 계좌의 잔고가 감소한다`() {
        val account = Account.create(ownerId)
        account.deposit(60000.toBigInteger())
        account.withdraw(30000.toBigInteger())
        assertEquals(30000.toBigInteger(), account.balance)
        account.withdraw(30000.toBigInteger())
        assertEquals(0.toBigInteger(), account.balance)
    }

    @Test
    fun `계좌 잔액보다 많은 출금은 거절되고 계좌 상태는 유지된다`() {
        val account = Account.create(ownerId)
        account.deposit(60000.toBigInteger())
        val transactionsBefore = account.transactions

        val exception = assertThrows<TickException> {
            account.withdraw(70000.toBigInteger())
        }

        assertEquals("INSUFFICIENT_BALANCE", exception.code)
        assertEquals(60000.toBigInteger(), account.balance)
        assertEquals(transactionsBefore, account.transactions)

        account.withdraw(60000.toBigInteger())
        assertEquals(BigInteger.ZERO, account.balance)
    }

    @Test
    fun `Long 표현범위보다 큰 금액을 입출금할 수 있다`() {
        val account = Account.create(ownerId)
        val amount = BigInteger.valueOf(Long.MAX_VALUE).add(BigInteger.ONE)
        account.deposit(amount)
        assertEquals(amount, account.balance)

        val withdrawAmount = BigInteger.valueOf(Long.MAX_VALUE)
        account.withdraw(withdrawAmount)
        assertEquals(BigInteger.ONE, account.balance)
    }

    @Test
    fun `음수 입금은 거절되고 계좌 상태는 유지된다`() {
        val account = Account.create(ownerId).apply {
            deposit(1000.toBigInteger())
        }
        val transactionsBefore = account.transactions
        val minusAmount = (-1).toBigInteger()

        val exception = assertThrows<TickException> {
            account.deposit(minusAmount)
        }

        assertEquals("INVALID_AMOUNT", exception.code)
        assertEquals(1000.toBigInteger(), account.balance)
        assertEquals(transactionsBefore, account.transactions)
    }

    @Test
    fun `음수 출금은 거절되고 계좌 상태는 유지된다`() {
        val account = Account.create(ownerId).apply {
            deposit(1000.toBigInteger())
        }
        val transactionsBefore = account.transactions
        val minusAmount = (-1).toBigInteger()

        val exception = assertThrows<TickException> {
            account.withdraw(minusAmount)
        }

        assertEquals("INVALID_AMOUNT", exception.code)
        assertEquals(1000.toBigInteger(), account.balance)
        assertEquals(transactionsBefore, account.transactions)
    }

    @Test
    fun `0원 입금은 거절되고 계좌 상태는 유지된다`() {
        val account = Account.create(ownerId).apply {
            deposit(1000.toBigInteger())
        }
        val transactionsBefore = account.transactions

        val exception = assertThrows<TickException> {
            account.deposit(BigInteger.ZERO)
        }

        assertEquals("INVALID_AMOUNT", exception.code)
        assertEquals(1000.toBigInteger(), account.balance)
        assertEquals(transactionsBefore, account.transactions)
    }

    @Test
    fun `0원 출금은 거절되고 계좌 상태는 유지된다`() {
        val account = Account.create(ownerId).apply {
            deposit(1000.toBigInteger())
        }
        val transactionsBefore = account.transactions

        val exception = assertThrows<TickException> {
            account.withdraw(BigInteger.ZERO)
        }

        assertEquals("INVALID_AMOUNT", exception.code)
        assertEquals(1000.toBigInteger(), account.balance)
        assertEquals(transactionsBefore, account.transactions)
    }

    @Test
    fun `계좌 생성 시 ID가 없어도 계좌 번호를 발급한다`() {
        val account = Account.create(ownerId)

        assertEquals(0L, account.id)
        assertTrue(account.accountNumber.matches(Regex("TICK 2000-[0-9A-F]{32}")))
    }

    @Test
    fun `새 계좌는 서로 다른 계좌 번호를 생성한다`() {
        val firstAccount = Account.create(ownerId)
        val secondAccount = Account.create(ownerId)

        assertNotEquals(firstAccount.accountNumber, secondAccount.accountNumber)
    }

    @Test
    fun `계좌의 입출금 내역은 발생 순서와 거래 후 잔액을 보존한다`() {
        val account = Account.create(ownerId)
        account.deposit(30000.toBigInteger())
        account.withdraw(20000.toBigInteger())
        val transactions = account.transactions

        assertEquals(
            listOf(TransactionType.DEPOSIT, TransactionType.WITHDRAW),
            transactions.map { it.type }
        )
        assertEquals(
            listOf(30000.toBigInteger(), 20000.toBigInteger()),
            transactions.map { it.amount }
        )
        assertEquals(
            listOf(30000.toBigInteger(), 10000.toBigInteger()),
            transactions.map { it.balanceAfter }
        )
        assertEquals(10000.toBigInteger(), account.balance)
    }
}
