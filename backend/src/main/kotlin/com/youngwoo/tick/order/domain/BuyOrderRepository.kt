package com.youngwoo.tick.order.domain

interface BuyOrderRepository {
    fun save(order: BuyOrder): BuyOrder
    fun findAllByAccountId(accountId: Long): List<BuyOrderDetails>
    fun findByAccountIdAndId(accountId: Long, orderId: Long): BuyOrderDetails?
}
