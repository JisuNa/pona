package com.pona.product.interfaces.web

import com.pona.product.application.ProductService
import com.pona.product.interfaces.web.response.ProductDetailResponse
import com.pona.product.interfaces.web.response.ProductPageResponse
import com.pona.product.interfaces.web.response.common.SingleResponse
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
class ProductController(
    private val products: ProductService,
) {
    @GetMapping("/products")
    fun list(
        @RequestParam(required = false) categoryId: Long?,
        @RequestParam(required = false) keyword: String?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): SingleResponse<ProductPageResponse> =
        SingleResponse(ProductPageResponse.from(products.findOnSale(categoryId, keyword, page, size)))

    @GetMapping("/products/{productId}")
    fun detail(@PathVariable productId: Long): SingleResponse<ProductDetailResponse> =
        SingleResponse(ProductDetailResponse.from(products.findOnSaleById(productId)))
}
