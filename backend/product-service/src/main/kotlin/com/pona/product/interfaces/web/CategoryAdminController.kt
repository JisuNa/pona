package com.pona.product.interfaces.web

import com.pona.product.application.CategoryService
import com.pona.product.interfaces.web.request.CategoryRequest
import com.pona.product.interfaces.web.response.IdResponse
import com.pona.product.interfaces.web.response.common.BaseResponse
import com.pona.product.interfaces.web.response.common.SingleResponse
import com.pona.product.interfaces.web.response.common.SuccessCode
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/admin/categories")
class CategoryAdminController(
    private val categories: CategoryService,
) {
    @PostMapping
    fun create(@RequestBody request: CategoryRequest): SingleResponse<IdResponse> =
        SingleResponse(IdResponse(categories.create(request.toDomain())))

    @PutMapping("/{categoryId}")
    fun update(@PathVariable categoryId: Long, @RequestBody request: CategoryRequest): SingleResponse<IdResponse> {
        categories.update(categoryId, request.toDomain())
        return SingleResponse(IdResponse(categoryId))
    }

    @DeleteMapping("/{categoryId}")
    fun delete(@PathVariable categoryId: Long): BaseResponse {
        categories.delete(categoryId)
        return BaseResponse(SuccessCode.OK)
    }
}
