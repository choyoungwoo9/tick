package com.youngwoo.tick.order.domain

interface BuyOrderRepository {
    fun save(order: BuyOrder): BuyOrder
}
