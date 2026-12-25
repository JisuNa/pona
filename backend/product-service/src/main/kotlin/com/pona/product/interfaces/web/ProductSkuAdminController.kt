package com.pona.product.interfaces.web

import com.pona.product.application.ProductSkuAdminService
import com.pona.product.interfaces.web.request.ProductSkuStatusRequest
import com.pona.product.interfaces.web.request.ProductSkuUpdateRequest
import com.pona.product.interfaces.web.request.StockAdjustmentRequest
import com.pona.product.interfaces.web.response.IdResponse
import com.pona.product.interfaces.web.response.PageResponse
import com.pona.product.interfaces.web.response.ProductSkuStockResponse
import com.pona.product.interfaces.web.response.StockAdjustmentResponse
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
@RequestMapping("/admin/skus")
class ProductSkuAdminController(
    private val skus: ProductSkuAdminService,
) {
    @GetMapping
    fun list(
        @RequestParam productId: Long?,
        @RequestParam keyword: String?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): SingleResponse<PageResponse<ProductSkuStockResponse>> =
        SingleResponse(PageResponse.from(skus.findStocks(productId, keyword, page, size)) { ProductSkuStockResponse.from(it) })

    @PatchMapping("/{skuId}")
    fun update(@PathVariable skuId: Long, @RequestBody request: ProductSkuUpdateRequest): SingleResponse<IdResponse> {
        skus.updateInfo(skuId, request.toDomain())
        return SingleResponse(IdResponse(skuId))
    }

    @PutMapping("/{skuId}/status")
    fun updateStatus(@PathVariable skuId: Long, @RequestBody request: ProductSkuStatusRequest): SingleResponse<IdResponse> {
        skus.updateStatus(skuId, request.status)
        return SingleResponse(IdResponse(skuId))
    }

    @PostMapping("/{skuId}/stock-adjustments")
    fun adjustStock(
        @PathVariable skuId: Long,
        @RequestBody request: StockAdjustmentRequest,
    ): SingleResponse<StockAdjustmentResponse> =
        SingleResponse(StockAdjustmentResponse(skuId, skus.adjustStock(skuId, request.delta)))
}
