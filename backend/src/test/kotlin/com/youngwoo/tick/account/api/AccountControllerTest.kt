package com.youngwoo.tick.account.api

import com.youngwoo.tick.TickException
import com.youngwoo.tick.account.application.AccountService
import com.youngwoo.tick.account.domain.model.Account
import com.youngwoo.tick.account.domain.model.AccountSummary
import com.youngwoo.tick.account.domain.model.AccountTransaction
import com.youngwoo.tick.account.domain.model.TransactionType
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.http.MediaType
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.header
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.math.BigInteger
import java.time.LocalDateTime

@WebMvcTest(AccountController::class)
class AccountControllerTest @Autowired constructor(
    private val mockMvc: MockMvc
) {
    @MockitoBean
    private lateinit var accountService: AccountService

    @Test
    fun `계좌 개설 요청을 생성 응답으로 변환한다`() {
        val ownerId = 42L
        val name = "a".repeat(24)
        val account = account(
            id = 17L,
            ownerId = ownerId,
            name = name,
            accountNumber = "TICK 2000-0017",
            balance = 300.toBigInteger()
        )
        Mockito.`when`(accountService.openAccount(ownerId, name)).thenReturn(account)

        mockMvc.perform(
            post("/accounts")
                .header("X-Owner-Id", ownerId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"name":"$name"}""")
        )
            .andExpect(status().isCreated)
            .andExpect(header().string("Location", "/accounts/17"))
            .andExpect(jsonPath("$.accountId").value(17))
            .andExpect(jsonPath("$.name").value(name))
            .andExpect(jsonPath("$.number").value("TICK 2000-0017"))
            .andExpect(jsonPath("$.balance").value("300"))
            .andExpect(jsonPath("$.openedAt").value("2026-11-28T10:15:30"))
    }

    @Test
    fun `소유자 계좌 목록을 응답 모델로 변환한다`() {
        val ownerId = 23L
        Mockito.`when`(accountService.getAccounts(ownerId)).thenReturn(
            listOf(
                summary(id = 3L, ownerId = ownerId, name = "생활비"),
                summary(id = 8L, ownerId = ownerId, name = "저축")
            )
        )

        mockMvc.perform(
            get("/accounts")
                .header("X-Owner-Id", ownerId)
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].accountId").value(3))
            .andExpect(jsonPath("$[0].name").value("생활비"))
            .andExpect(jsonPath("$[0].number").value("TICK 2000-0003"))
            .andExpect(jsonPath("$[0].balance").value("1250"))
            .andExpect(jsonPath("$[1].name").value("저축"))
    }

    @Test
    fun `계좌 상세를 응답 모델로 변환한다`() {
        val accountId = 29L
        val ownerId = 31L
        Mockito.`when`(accountService.getAccount(accountId, ownerId)).thenReturn(
            account(
                id = accountId,
                ownerId = ownerId,
                name = "주거래",
                accountNumber = "TICK 2000-0029",
                balance = 9200.toBigInteger()
            )
        )

        mockMvc.perform(
            get("/accounts/{accountId}", accountId)
                .header("X-Owner-Id", ownerId)
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.accountId").value(29))
            .andExpect(jsonPath("$.name").value("주거래"))
            .andExpect(jsonPath("$.number").value("TICK 2000-0029"))
            .andExpect(jsonPath("$.balance").value("9200"))
            .andExpect(jsonPath("$.openedAt").value("2026-11-28T10:15:30"))
    }

    @Test
    fun `입금 요청의 거래 유형과 금액을 서비스 입력으로 전달하고 응답한다`() {
        val accountId = 5L
        val ownerId = 7L
        val amount = BigInteger("2500")
        val transaction = transaction(
            id = 41L,
            type = TransactionType.DEPOSIT,
            amount = amount,
            balanceAfter = BigInteger("3500")
        )
        Mockito.`when`(accountService.deposit(accountId, ownerId, amount)).thenReturn(transaction)

        mockMvc.perform(
            post("/accounts/{accountId}/transactions", accountId)
                .header("X-Owner-Id", ownerId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"type":"DEPOSIT","amount":"2500"}""")
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.transactionId").value(41))
            .andExpect(jsonPath("$.type").value("DEPOSIT"))
            .andExpect(jsonPath("$.amount").value("2500"))
            .andExpect(jsonPath("$.balanceAfter").value("3500"))
            .andExpect(jsonPath("$.transactedAt").value("2026-11-28T10:15:30"))
    }

    @Test
    fun `출금 요청은 출금 서비스 결과를 생성 응답으로 변환한다`() {
        val accountId = 6L
        val ownerId = 8L
        val amount = BigInteger("400")
        val transaction = transaction(
            id = 42L,
            type = TransactionType.WITHDRAW,
            amount = amount,
            balanceAfter = BigInteger("600")
        )
        Mockito.`when`(accountService.withdraw(accountId, ownerId, amount)).thenReturn(transaction)

        mockMvc.perform(
            post("/accounts/{accountId}/transactions", accountId)
                .header("X-Owner-Id", ownerId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"type":"WITHDRAW","amount":"400"}""")
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.transactionId").value(42))
            .andExpect(jsonPath("$.type").value("WITHDRAW"))
            .andExpect(jsonPath("$.amount").value("400"))
            .andExpect(jsonPath("$.balanceAfter").value("600"))
    }

    @Test
    fun `거래 내역을 응답 모델 목록으로 변환한다`() {
        val accountId = 11L
        val ownerId = 12L
        Mockito.`when`(accountService.getTransactions(accountId, ownerId)).thenReturn(
            listOf(
                transaction(51L, TransactionType.DEPOSIT, BigInteger("800"), BigInteger("800")),
                transaction(52L, TransactionType.WITHDRAW, BigInteger("300"), BigInteger("500"))
            )
        )

        mockMvc.perform(
            get("/accounts/{accountId}/transactions", accountId)
                .header("X-Owner-Id", ownerId)
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].transactionId").value(51))
            .andExpect(jsonPath("$[0].type").value("DEPOSIT"))
            .andExpect(jsonPath("$[0].amount").value("800"))
            .andExpect(jsonPath("$[0].balanceAfter").value("800"))
            .andExpect(jsonPath("$[1].transactionId").value(52))
            .andExpect(jsonPath("$[1].type").value("WITHDRAW"))
            .andExpect(jsonPath("$[1].amount").value("300"))
            .andExpect(jsonPath("$[1].balanceAfter").value("500"))
    }

    @Test
    fun `소유자 헤더가 없으면 통일된 요청 오류를 반환한다`() {
        mockMvc.perform(get("/accounts"))
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
            .andExpect(jsonPath("$.message").exists())
    }

    @Test
    fun `양수가 아닌 소유자 ID는 거절한다`() {
        mockMvc.perform(
            get("/accounts")
                .header("X-Owner-Id", 0)
        )
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
    }

    @Test
    fun `양수가 아닌 계좌 ID는 거절한다`() {
        mockMvc.perform(
            get("/accounts/{accountId}", 0)
                .header("X-Owner-Id", 1L)
        )
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
    }

    @Test
    fun `숫자가 아닌 계좌 ID는 통일된 요청 오류로 변환한다`() {
        mockMvc.perform(
            get("/accounts/not-a-number")
                .header("X-Owner-Id", 1L)
        )
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
    }

    @Test
    fun `빈 계좌 이름은 거절한다`() {
        mockMvc.perform(
            post("/accounts")
                .header("X-Owner-Id", 1L)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"name":" "}""")
        )
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
    }

    @Test
    fun `24자를 넘는 계좌 이름은 거절한다`() {
        val tooLongName = "a".repeat(25)

        mockMvc.perform(
            post("/accounts")
                .header("X-Owner-Id", 1L)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"name":"$tooLongName"}""")
        )
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
    }

    @Test
    fun `음수 거래 금액은 거절한다`() {
        assertInvalidTransactionRequest("""{"type":"DEPOSIT","amount":"-1"}""")
    }

    @Test
    fun `0원 거래 금액은 거절한다`() {
        assertInvalidTransactionRequest("""{"type":"DEPOSIT","amount":"0"}""")
    }

    @Test
    fun `숫자가 아닌 거래 금액은 거절한다`() {
        assertInvalidTransactionRequest("""{"type":"DEPOSIT","amount":"1a"}""")
    }

    @Test
    fun `빈 거래 금액은 거절한다`() {
        assertInvalidTransactionRequest("""{"type":"DEPOSIT","amount":" "}""")
    }

    @Test
    fun `지원하지 않는 거래 유형은 거절한다`() {
        assertInvalidTransactionRequest("""{"type":"TRANSFER","amount":"100"}""")
    }

    @Test
    fun `계좌 없음 예외를 404 오류 계약으로 변환한다`() {
        val accountId = 404L
        val ownerId = 1L
        Mockito.`when`(accountService.getAccount(accountId, ownerId))
            .thenThrow(TickException("계좌를 찾을 수 없습니다.", code = "ACCOUNT_NOT_FOUND"))

        mockMvc.perform(
            get("/accounts/{accountId}", accountId)
                .header("X-Owner-Id", ownerId)
        )
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.code").value("ACCOUNT_NOT_FOUND"))
            .andExpect(jsonPath("$.message").value("계좌를 찾을 수 없습니다."))
    }

    @Test
    fun `잔액 부족 예외를 오류 코드가 포함된 400 응답으로 변환한다`() {
        val accountId = 6L
        val ownerId = 8L
        Mockito.`when`(accountService.withdraw(accountId, ownerId, BigInteger("900")))
            .thenThrow(TickException("잔액이 부족합니다.", code = "INSUFFICIENT_BALANCE"))

        mockMvc.perform(
            post("/accounts/{accountId}/transactions", accountId)
                .header("X-Owner-Id", ownerId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"type":"WITHDRAW","amount":"900"}""")
        )
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.code").value("INSUFFICIENT_BALANCE"))
            .andExpect(jsonPath("$.message").value("잔액이 부족합니다."))
    }

    private fun assertInvalidTransactionRequest(body: String) {
        mockMvc.perform(
            post("/accounts/{accountId}/transactions", 1L)
                .header("X-Owner-Id", 1L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
        )
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
            .andExpect(jsonPath("$.message").exists())
    }

    private fun account(
        id: Long,
        ownerId: Long,
        name: String,
        accountNumber: String,
        balance: BigInteger
    ): Account = Account.restore(
        id = id,
        ownerId = ownerId,
        name = name,
        accountNumber = accountNumber,
        openedAt = LocalDateTime.of(2026, 11, 28, 10, 15, 30),
        balance = balance,
        transactions = mutableListOf()
    )

    private fun summary(id: Long, ownerId: Long, name: String) = AccountSummary(
        id = id,
        ownerId = ownerId,
        name = name,
        accountNumber = "TICK 2000-${id.toString().padStart(4, '0')}",
        balance = BigInteger("1250"),
        openedAt = LocalDateTime.of(2026, 11, 28, 10, 15, 30)
    )

    private fun transaction(
        id: Long,
        type: TransactionType,
        amount: BigInteger,
        balanceAfter: BigInteger
    ) = AccountTransaction(
        id = id,
        type = type,
        amount = amount,
        balanceAfter = balanceAfter,
        transactedAt = LocalDateTime.of(2026, 11, 28, 10, 15, 30)
    )
}
