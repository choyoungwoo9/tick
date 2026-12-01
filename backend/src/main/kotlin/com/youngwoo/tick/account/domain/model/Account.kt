package com.youngwoo.tick.account.domain.model

import com.youngwoo.tick.TickException
import java.math.BigInteger
import java.time.LocalDateTime
import java.util.UUID

class Account private constructor(
    val ownerId: Long,
    val name: String,
    val openedAt: LocalDateTime,
    val accountNumber: String
) {
    init {
        require(accountNumber.isNotBlank()) { "계좌 번호는 비어 있을 수 없습니다." }
    }

    var id: Long = 0
    var balance: BigInteger = BigInteger.ZERO
        private set
    private var _transactions: MutableList<AccountTransaction> = mutableListOf()

    val transactions: List<AccountTransaction>
        get() = _transactions.toMutableList()

    fun deposit(amount: BigInteger){
        if(amount <= BigInteger.ZERO)
            throw TickException("계좌 입금 금액은 0보다 커야 합니다.", code = "INVALID_AMOUNT")
        balance += amount
        _transactions.add(
            AccountTransaction(
                TransactionType.DEPOSIT,
                amount,
                LocalDateTime.now(),
                balanceAfter = balance
            ))
    }

    fun withdraw(amount: BigInteger){
        if(amount <= BigInteger.ZERO)
            throw TickException("계좌 출금 금액은 0보다 커야 합니다.", code = "INVALID_AMOUNT")
        if(balance < amount)
            throw TickException("계좌의 잔액보다 큰 금액을 출금할 수 없습니다.", code = "INSUFFICIENT_BALANCE")
        balance -= amount
        _transactions.add(
            AccountTransaction(
                TransactionType.WITHDRAW,
                amount,
                LocalDateTime.now(),
                balanceAfter = balance
            ))
    }

    companion object {
        fun create(
            ownerId: Long,
            name: String = "모의 계좌",
            openedAt: LocalDateTime = LocalDateTime.now()
        ): Account = Account(
            ownerId = ownerId,
            name = name,
            openedAt = openedAt,
            accountNumber = generateAccountNumber()
        )

        private fun generateAccountNumber(): String =
            "TICK 2000-${UUID.randomUUID().toString().replace("-", "").uppercase()}"

        fun restore(
            id: Long,
            ownerId: Long,
            name: String,
            accountNumber: String,
            openedAt: LocalDateTime,
            balance: BigInteger,
            transactions: MutableList<AccountTransaction>
        ): Account {
            val account = Account(ownerId, name, openedAt, accountNumber)
            account.id = id
            account.balance = balance
            account._transactions = transactions
            return account
        }
    }
}
