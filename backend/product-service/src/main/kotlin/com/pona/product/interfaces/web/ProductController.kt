package com.pona.product.interfaces.web

import com.pona.product.application.ProductService
import com.pona.product.domain.model.ProductSort
import com.pona.product.interfaces.web.response.PageResponse
import com.pona.product.interfaces.web.response.ProductDetailResponse
import com.pona.product.interfaces.web.response.ProductSummaryResponse
import com.pona.product.interfaces.web.response.common.SingleResponse
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
class ProductController(
    private val products: ProductService,
) {
    @GetMapping("/products/search")
    fun search(
        @RequestParam keyword: String,
        @RequestParam(defaultValue = "LATEST") sort: ProductSort,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): SingleResponse<PageResponse<ProductSummaryResponse>> =
        SingleResponse(PageResponse.from(products.searchOnSale(keyword, sort, page, size)) { ProductSummaryResponse.from(it) })

    @GetMapping("/categories/{categoryId}/products")
    fun listByCategory(
        @PathVariable categoryId: Long,
        @RequestParam(defaultValue = "LATEST") sort: ProductSort,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): SingleResponse<PageResponse<ProductSummaryResponse>> =
        SingleResponse(PageResponse.from(products.findOnSaleByCategory(categoryId, sort, page, size)) { ProductSummaryResponse.from(it) })

    @GetMapping("/brands/{brandId}/products")
    fun listByBrand(
        @PathVariable brandId: Long,
        @RequestParam(defaultValue = "LATEST") sort: ProductSort,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): SingleResponse<PageResponse<ProductSummaryResponse>> =
        SingleResponse(PageResponse.from(products.findOnSaleByBrand(brandId, sort, page, size)) { ProductSummaryResponse.from(it) })

    @GetMapping("/products/{productId}")
    fun detail(@PathVariable productId: Long): SingleResponse<ProductDetailResponse> =
        SingleResponse(ProductDetailResponse.from(products.findOnSaleById(productId)))
}
