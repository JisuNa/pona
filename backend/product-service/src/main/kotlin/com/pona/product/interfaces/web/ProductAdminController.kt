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
    private val products: ProductAdminService,
    private val skus: ProductSkuAdminService,
) {
    @GetMapping
    fun list(
        @RequestParam categoryId: Long?,
        @RequestParam status: ProductStatus?,
        @RequestParam keyword: String?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): SingleResponse<PageResponse<ProductAdminSummaryResponse>> = SingleResponse(
        PageResponse.from(products.findAll(categoryId, status, keyword, page, size)) { ProductAdminSummaryResponse.from(it) },
    )

    @GetMapping("/{productId}")
    fun detail(@PathVariable productId: Long): SingleResponse<ProductAdminDetailResponse> =
        SingleResponse(ProductAdminDetailResponse.from(products.findById(productId)))

    @PostMapping
    fun create(@RequestBody request: ProductCreateRequest): SingleResponse<IdResponse> =
        SingleResponse(IdResponse(products.create(request.toDomain())))

    @PatchMapping("/{productId}")
    fun update(@PathVariable productId: Long, @RequestBody request: ProductUpdateRequest): SingleResponse<IdResponse> {
        products.updateInfo(productId, request.toDomain())
        return SingleResponse(IdResponse(productId))
    }

    @PutMapping("/{productId}/status")
    fun updateStatus(@PathVariable productId: Long, @RequestBody request: ProductStatusRequest): SingleResponse<IdResponse> {
        products.updateStatus(productId, request.status)
        return SingleResponse(IdResponse(productId))
    }

    @PutMapping("/{productId}/option-groups")
    fun updateOptionGroups(
        @PathVariable productId: Long,
        @RequestBody request: ProductOptionGroupsRequest,
    ): SingleResponse<ProductOptionGroupsResponse> =
        SingleResponse(ProductOptionGroupsResponse.from(products.updateOptionGroups(productId, request.toDomain())))

    @PostMapping("/{productId}/skus")
    fun createSku(@PathVariable productId: Long, @RequestBody request: ProductSkuCreateRequest): SingleResponse<IdResponse> =
        SingleResponse(IdResponse(skus.create(productId, request.toDomain(), request.optionValueIds)))
}
