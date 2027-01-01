package com.pona.inventory.infrastructure.persistence.repository

import com.pona.inventory.infrastructure.persistence.entity.SoldOutOutboxEntity
import org.springframework.data.jpa.repository.JpaRepository

interface SoldOutOutboxJpaRepository : JpaRepository<SoldOutOutboxEntity, Long>
