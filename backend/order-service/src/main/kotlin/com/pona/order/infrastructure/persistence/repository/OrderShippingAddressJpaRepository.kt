package com.pona.order.infrastructure.persistence.repository

import com.pona.order.infrastructure.persistence.entity.OrderShippingAddressEntity
import org.springframework.data.jpa.repository.JpaRepository

interface OrderShippingAddressJpaRepository : JpaRepository<OrderShippingAddressEntity, Long>
