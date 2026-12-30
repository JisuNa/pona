package com.pona.product.interfaces.web

import com.pona.product.application.ProductAdminService
import com.pona.product.application.ProductSkuAdminService
import com.pona.product.domain.model.ProductStatus
import com.pona.product.interfaces.web.request.ProductCreateRequest
import com.pona.product.interfaces.web.request.ProductOptionGroupsRequest
import com.pona.product.interfaces.web.request.ProductSkuCreateRequest
import com.pona.product.interfaces.web.request.ProductStatusRequest
import com.pona.product.interfaces.web.request.ProductUpdateRequest
import com.pona.product.interfaces.web.response.IdResponse
import com.pona.product.interfaces.web.response.PageResponse
import com.pona.product.interfaces.web.response.ProductAdminDetailResponse
import com.pona.product.interfaces.web.response.ProductAdminSummaryResponse
import com.pona.product.interfaces.web.response.ProductOptionGroupsResponse
import com.pona.product.interfaces.web.response.common.SingleResponse
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/admin/products")
class ProductAdminController(
    private val productAdminService: ProductAdminService,
    private val productSkuAdminService: ProductSkuAdminService,
) {
    @GetMapping
    fun getProducts(
        @RequestParam categoryId: Long?,
        @RequestParam status: ProductStatus?,
        @RequestParam keyword: String?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): SingleResponse<PageResponse<ProductAdminSummaryResponse>> = SingleResponse(
        PageResponse.from(productAdminService.getProducts(categoryId, status, keyword, page, size)) { ProductAdminSummaryResponse.from(it) },
    )

    @GetMapping("/{productId}")
    fun getProduct(@PathVariable productId: Long): SingleResponse<ProductAdminDetailResponse> =
        SingleResponse(ProductAdminDetailResponse.from(productAdminService.getProduct(productId)))

    @PostMapping
    fun addProduct(@RequestBody request: ProductCreateRequest): SingleResponse<IdResponse> =
        SingleResponse(IdResponse(productAdminService.addProduct(request.toDomain())))

    @PatchMapping("/{productId}")
    fun updateProduct(@PathVariable productId: Long, @RequestBody request: ProductUpdateRequest): SingleResponse<IdResponse> {
        productAdminService.updateProduct(productId, request.toDomain())
        return SingleResponse(IdResponse(productId))
    }

    @PutMapping("/{productId}/status")
    fun updateProductStatus(@PathVariable productId: Long, @RequestBody request: ProductStatusRequest): SingleResponse<IdResponse> {
        productAdminService.updateProductStatus(productId, request.status)
        return SingleResponse(IdResponse(productId))
    }

    @PutMapping("/{productId}/option-groups")
    fun updateOptionGroups(
        @PathVariable productId: Long,
        @RequestBody request: ProductOptionGroupsRequest,
    ): SingleResponse<ProductOptionGroupsResponse> =
        SingleResponse(ProductOptionGroupsResponse.from(productAdminService.updateOptionGroups(productId, request.toDomain())))

    @PostMapping("/{productId}/skus")
    fun addSku(@PathVariable productId: Long, @RequestBody request: ProductSkuCreateRequest): SingleResponse<IdResponse> =
        SingleResponse(IdResponse(productSkuAdminService.addSku(productId, request.toDomain(), request.optionValueIds)))
}
