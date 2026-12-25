package com.pona.product.interfaces.web

import com.pona.product.application.CategoryService
import com.pona.product.interfaces.web.response.CategoryListResponse
import com.pona.product.interfaces.web.response.common.SingleResponse
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

@RestController
class CategoryController(
    private val categories: CategoryService,
) {
    @GetMapping("/categories")
    fun tree(): SingleResponse<CategoryListResponse> = SingleResponse(CategoryListResponse.from(categories.findTree()))
}
