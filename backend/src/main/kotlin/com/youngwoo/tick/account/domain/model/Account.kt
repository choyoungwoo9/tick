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
    var reservedCash: BigInteger = BigInteger.ZERO
        private set

    val availableCash: BigInteger
        get() = balance - reservedCash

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
        if(availableCash < amount)
            throw TickException("출금 가능 금액이 부족합니다.", code = "INSUFFICIENT_BALANCE")
        balance -= amount
        _transactions.add(
            AccountTransaction(
                TransactionType.WITHDRAW,
                amount,
                LocalDateTime.now(),
                balanceAfter = balance
            ))
    }

    fun reserveCashForBuyOrder(amount: BigInteger) {
        require(amount > BigInteger.ZERO)
        if (availableCash < amount) {
            throw TickException("주문 가능 금액이 부족합니다.", code = "INSUFFICIENT_ORDER_CASH")
        }
        reservedCash += amount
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
            transactions: MutableList<AccountTransaction>,
            reservedCash: BigInteger = BigInteger.ZERO
        ): Account {
            val account = Account(ownerId, name, openedAt, accountNumber)
            account.id = id
            account.balance = balance
            account.reservedCash = reservedCash
            account._transactions = transactions
            return account
        }
    }
}
