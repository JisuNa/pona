package com.pona.product.interfaces.web

import com.pona.product.application.ProductSkuService
import com.pona.product.interfaces.web.request.SkuLookupRequest
import com.pona.product.interfaces.web.response.SkuListResponse
import com.pona.product.interfaces.web.response.common.SingleResponse
import jakarta.validation.Valid
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/internal/skus")
class ProductSkuInternalController(
    private val productSkuService: ProductSkuService,
) {
    @PostMapping("/lookup")
    fun getSkus(@Valid @RequestBody request: SkuLookupRequest): SingleResponse<SkuListResponse> =
        SingleResponse(SkuListResponse.from(productSkuService.getSkus(request.skuIds)))
}
