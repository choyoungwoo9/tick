package com.youngwoo.tick.account.domain.repository

import com.youngwoo.tick.account.domain.model.Account
import com.youngwoo.tick.account.domain.model.AccountSummary

interface AccountRepository {
    fun findByIdAndOwnerId(id: Long, ownerId: Long): Account
    fun findByIdAndOwnerIdForUpdate(id: Long, ownerId: Long): Account
    fun existsByIdAndOwnerId(id: Long, ownerId: Long): Boolean
    fun findAllByOwnerId(ownerId: Long): List<AccountSummary>
    fun save(account: Account): Account
}
