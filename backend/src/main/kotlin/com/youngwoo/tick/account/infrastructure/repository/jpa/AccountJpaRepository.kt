package com.youngwoo.tick.account.infrastructure.repository.jpa

import com.youngwoo.tick.account.infrastructure.entity.AccountEntity
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock

interface AccountJpaRepository : JpaRepository<AccountEntity, Long> {
    @EntityGraph(attributePaths = ["transactions"])
    fun findByIdAndOwnerId(id: Long, ownerId: Long): AccountEntity?

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    fun findForUpdateByIdAndOwnerId(id: Long, ownerId: Long): AccountEntity?

    fun findAllByOwnerIdOrderByIdAsc(ownerId: Long): List<AccountEntity>
}
