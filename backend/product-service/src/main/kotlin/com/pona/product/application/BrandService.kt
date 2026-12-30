package com.pona.product.application

import com.pona.product.domain.model.Brand
import com.pona.product.domain.repository.BrandRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class BrandService(
    private val brandRepository: BrandRepository,
) {
    @Transactional(readOnly = true)
    fun getBrands(): List<Brand> = brandRepository.findAll()
}
