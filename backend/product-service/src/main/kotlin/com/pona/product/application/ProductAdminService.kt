package com.pona.product.application

import com.pona.product.application.port.out.InventoryClient
import com.pona.product.domain.exception.BaseException
import com.pona.product.domain.exception.ErrorCode
import com.pona.product.domain.exception.requireInput
import com.pona.product.domain.model.InitialInventory
import com.pona.product.domain.model.NewProduct
import com.pona.product.domain.model.PageQuery
import com.pona.product.domain.model.PageResult
import com.pona.product.domain.model.Product
import com.pona.product.domain.model.ProductAdminSummary
import com.pona.product.domain.model.ProductInfo
import com.pona.product.domain.model.ProductOptionGroupInput
import com.pona.product.domain.model.ProductStatus
import com.pona.product.domain.repository.CategoryRepository
import com.pona.product.domain.repository.ProductRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ProductAdminService(
    private val productRepository: ProductRepository,
    private val categoryRepository: CategoryRepository,
    private val inventoryClient: InventoryClient,
) {
    @Transactional(readOnly = true)
    fun getProducts(categoryId: Long?, status: ProductStatus?, keyword: String?, page: Int, size: Int): PageResult<ProductAdminSummary> {
        val query = PageQuery(page, size)
        val categoryIds = categoryId?.let { categoryRepository.findTree().subtreeIds(it).orEmpty() }
        return productRepository.findAll(categoryIds, status, keyword?.trim()?.ifEmpty { null }, query)
    }

    @Transactional(readOnly = true)
    fun getProduct(id: Long): Product = productRepository.findById(id) ?: throw BaseException(ErrorCode.PRODUCT_NOT_FOUND)

    @Transactional
    fun addProduct(product: NewProduct): Long {
        requireOptionNames(product.optionGroups, emptyList())
        categoryRepository.findTree().requireLeaf(product.info.categoryId)
        val id = productRepository.create(product)
        inventoryClient.addInventories(getProduct(id).skus.map { InitialInventory(it.id, it.stock) })
        return id
    }

    @Transactional
    fun updateProduct(id: Long, info: ProductInfo) {
        categoryRepository.findTree().requireLeaf(info.categoryId)
        if (!productRepository.updateInfo(id, info)) throw BaseException(ErrorCode.PRODUCT_NOT_FOUND)
    }

    @Transactional
    fun updateProductStatus(id: Long, status: ProductStatus) {
        if (!productRepository.updateStatus(id, status)) throw BaseException(ErrorCode.PRODUCT_NOT_FOUND)
    }

    @Transactional
    fun updateOptionGroups(id: Long, groups: List<ProductOptionGroupInput>): List<Product.OptionGroup> {
        val saved = getProduct(id).optionGroups
        val savedById = saved.associateBy { it.id }
        requireSameIds(groups.map { it.id }, savedById.keys, "옵션 종류")
        groups.forEach { group ->
            val savedValueIds = savedById.getValue(checkNotNull(group.id)).values.map { it.id }.toSet()
            requireSameIds(group.values.mapNotNull { it.id }, savedValueIds, "옵션값")
        }
        requireOptionNames(groups, saved)
        productRepository.updateOptionGroups(groups)
        return getProduct(id).optionGroups
    }

    private fun requireSameIds(ids: List<Long?>, savedIds: Set<Long>, label: String) = requireInput(
        ids.size == savedIds.size && ids.toSet() == savedIds,
        "상품에 등록된 $label 식별자를 빠짐없이 한 번씩 보내야 합니다",
    )

    private fun requireOptionNames(groups: List<ProductOptionGroupInput>, saved: List<Product.OptionGroup>) {
        val names = groups.flatMap { group -> group.values.map { it.name } + group.name } +
            saved.flatMap { group -> group.values.map { it.name } + group.name }
        if (names.isEmpty()) return
        val keys = names.zip(productRepository.findOptionNameKeys(names)).toMap()
        requireNames(groups.map { it.id to it.name }, saved.map { it.id to it.name }, keys)
        val savedById = saved.associateBy { it.id }
        groups.forEach { group ->
            val savedValues = savedById[group.id]?.values.orEmpty()
            requireNames(group.values.map { it.id to it.name }, savedValues.map { it.id to it.name }, keys)
        }
    }

    private fun requireNames(names: List<Pair<Long?, String>>, saved: List<Pair<Long, String>>, keys: Map<String, Int>) {
        requireInput(names.distinctBy { (_, name) -> keys[name] }.size == names.size, "옵션 이름이 겹칩니다")
        val savedIds = saved.associate { (id, name) -> keys[name] to id }
        requireInput(
            names.all { (id, name) -> savedIds.getOrDefault(keys[name], id) == id },
            "다른 옵션이 쓰고 있는 이름으로 바꾸거나 추가할 수 없습니다",
        )
    }
}
