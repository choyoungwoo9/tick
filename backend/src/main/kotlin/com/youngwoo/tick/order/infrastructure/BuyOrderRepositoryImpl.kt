package com.youngwoo.tick.order.infrastructure

import com.youngwoo.tick.order.domain.BuyOrder
import com.youngwoo.tick.order.domain.BuyOrderRepository
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

interface BuyOrderJpaRepository : JpaRepository<BuyOrderJpaEntity, Long>

@Repository
class BuyOrderRepositoryImpl(private val orders: BuyOrderJpaRepository) : BuyOrderRepository {
    override fun save(order: BuyOrder): BuyOrder {
        val savedOrder = orders.save(BuyOrderJpaEntity.from(order))
        order.assignId(checkNotNull(savedOrder.id))
        return order
    }
}
