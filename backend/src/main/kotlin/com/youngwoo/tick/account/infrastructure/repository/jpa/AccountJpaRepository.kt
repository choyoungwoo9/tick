package com.youngwoo.tick.account.infrastructure.repository.jpa

import com.youngwoo.tick.account.infrastructure.entity.AccountEntity
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface AccountJpaRepository : JpaRepository<AccountEntity, Long> {
    @EntityGraph(attributePaths = ["transactions"])
    fun findByIdAndOwnerId(id: Long, ownerId: Long): AccountEntity?

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select account from AccountEntity account where account.id = :id and account.ownerId = :ownerId")
    fun findByIdAndOwnerIdForUpdate(@Param("id") id: Long, @Param("ownerId") ownerId: Long): AccountEntity?

    fun findAllByOwnerIdOrderByIdAsc(ownerId: Long): List<AccountEntity>
}
