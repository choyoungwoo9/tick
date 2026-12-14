package com.youngwoo.tick.account.repository

import com.youngwoo.tick.TestDatabaseConfiguration
import com.youngwoo.tick.account.domain.model.Account
import com.youngwoo.tick.account.domain.repository.AccountRepository
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.dao.DataAccessException
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.ActiveProfiles
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.TransactionDefinition
import org.springframework.transaction.support.TransactionTemplate
import java.sql.SQLException
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

@SpringBootTest
@ActiveProfiles("test")
@Import(TestDatabaseConfiguration::class)
class AccountRepositoryLockTest @Autowired constructor(
    private val accountRepository: AccountRepository,
    private val jdbcTemplate: JdbcTemplate,
    transactionManager: PlatformTransactionManager
) {
    private val transactions = TransactionTemplate(transactionManager).apply {
        propagationBehavior = TransactionDefinition.PROPAGATION_REQUIRES_NEW
    }

    @Test
    fun `잠금 조회는 저장하기 전에도 조회한 계좌만 잠근다`() {
        val ownerId = 820_016L
        val (lockedAccountId, otherAccountId) = checkNotNull(transactions.execute {
            val lockedAccount = accountRepository.save(Account.create(ownerId))
            val otherAccount = accountRepository.save(Account.create(ownerId))
            lockedAccount.id to otherAccount.id
        })

        try {
            transactions.executeWithoutResult {
                accountRepository.findByIdAndOwnerIdForUpdate(lockedAccountId, ownerId)

                val conflict = assertFailsWith<DataAccessException> {
                    lockWithoutWaiting(lockedAccountId)
                }
                val sqlException = assertIs<SQLException>(conflict.mostSpecificCause)
                assertEquals(MYSQL_LOCK_NOWAIT, sqlException.errorCode)
                assertEquals(otherAccountId, lockWithoutWaiting(otherAccountId))
            }

            assertEquals(lockedAccountId, lockWithoutWaiting(lockedAccountId))
        } finally {
            jdbcTemplate.update("delete from accounts where id in (?, ?)", lockedAccountId, otherAccountId)
        }
    }

    private fun lockWithoutWaiting(accountId: Long): Long = checkNotNull(transactions.execute {
        jdbcTemplate.queryForObject(
            "select id from accounts where id = ? for update nowait",
            Long::class.javaObjectType,
            accountId
        )
    })

    private companion object {
        const val MYSQL_LOCK_NOWAIT = 3572
    }
}
