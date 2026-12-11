package com.youngwoo.tick.order.infrastructure

import com.youngwoo.tick.order.domain.BuyOrder
import com.youngwoo.tick.order.domain.BuyOrderDetails
import com.youngwoo.tick.order.domain.BuyOrderRepository
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

interface BuyOrderJpaRepository : JpaRepository<BuyOrderJpaEntity, Long> {
    fun findAllByAccountIdOrderByAcceptedAtDescIdDesc(accountId: Long): List<BuyOrderJpaEntity>
    fun findByAccountIdAndId(accountId: Long, id: Long): BuyOrderJpaEntity?
}

@Repository
class BuyOrderRepositoryImpl(private val buyOrderJpaRepository: BuyOrderJpaRepository) : BuyOrderRepository {
    override fun save(order: BuyOrder): BuyOrder {
        val savedOrder = buyOrderJpaRepository.save(BuyOrderJpaEntity.from(order))
        order.assignId(checkNotNull(savedOrder.id))
        return order
    }

    override fun findAllByAccountId(accountId: Long): List<BuyOrderDetails> =
        buyOrderJpaRepository.findAllByAccountIdOrderByAcceptedAtDescIdDesc(accountId).map(BuyOrderJpaEntity::details)

    override fun findByAccountIdAndId(accountId: Long, orderId: Long): BuyOrderDetails? =
        buyOrderJpaRepository.findByAccountIdAndId(accountId, orderId)?.details()
}
