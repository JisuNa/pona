package com.pona.product.interfaces.web

import com.pona.product.application.BrandService
import com.pona.product.interfaces.web.response.BrandListResponse
import com.pona.product.interfaces.web.response.common.SingleResponse
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

@RestController
class BrandController(
    private val brandService: BrandService,
) {
    @GetMapping("/brands")
    fun getBrands(): SingleResponse<BrandListResponse> = SingleResponse(BrandListResponse.from(brandService.getBrands()))
}
