package com.pona.product.interfaces.web

import com.pona.product.application.BrandService
import com.pona.product.interfaces.web.response.BrandListResponse
import com.pona.product.interfaces.web.response.common.SingleResponse
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

@RestController
class BrandController(
    private val brands: BrandService,
) {
    @GetMapping("/brands")
    fun list(): SingleResponse<BrandListResponse> = SingleResponse(BrandListResponse.from(brands.findAll()))
}
