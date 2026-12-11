package com.youngwoo.tick.account.infrastructure.repository.jpa

import com.youngwoo.tick.account.infrastructure.entity.AccountJpaEntity
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock

interface AccountJpaRepository : JpaRepository<AccountJpaEntity, Long> {
    @EntityGraph(attributePaths = ["transactions"])
    fun findByIdAndOwnerId(id: Long, ownerId: Long): AccountJpaEntity?

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    fun findForUpdateByIdAndOwnerId(id: Long, ownerId: Long): AccountJpaEntity?

    fun existsByIdAndOwnerId(id: Long, ownerId: Long): Boolean

    fun findAllByOwnerIdOrderByIdAsc(ownerId: Long): List<AccountJpaEntity>
}
