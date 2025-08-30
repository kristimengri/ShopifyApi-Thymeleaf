package com.spring.dev.repo


import com.spring.dev.model.Product
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface ProductRepository : JpaRepository<Product, Long> {
    @Query("SELECT p FROM Product p WHERE LOWER(p.title) LIKE LOWER(CONCAT('%', :query, '%'))")
    fun searchByTitle(@Param("query") query: String): List<Product>

    fun findByShopifyId(shopifyId: Long): Product?
}