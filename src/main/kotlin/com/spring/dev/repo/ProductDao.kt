package com.spring.dev.repo

import com.spring.dev.model.ProductData
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository

@Repository
class ProductDao(private val jdbcClient: JdbcClient) {

    fun findAll(): List<ProductData> {
        return jdbcClient.sql("SELECT * FROM products")
            .query { rs, _ ->
                ProductData(
                    id = rs.getLong("id"),
                    title = rs.getString("title"),
                    price = rs.getBigDecimal("price"),
                    description = rs.getString("description"),
                    imageUrl = rs.getString("image_url"),
                    createdAt = rs.getTimestamp("created_at").toLocalDateTime(),
                    variants = rs.getString("variants")
                )
            }
            .list()
    }

    fun findById(id: Long): ProductData? {
        return jdbcClient.sql("SELECT * FROM products WHERE id = :id")
            .param("id", id)
            .query { rs, _ ->
                ProductData(
                    id = rs.getLong("id"),
                    title = rs.getString("title"),
                    price = rs.getBigDecimal("price"),
                    description = rs.getString("description"),
                    imageUrl = rs.getString("image_url"),
                    createdAt = rs.getTimestamp("created_at").toLocalDateTime(),
                    variants = rs.getString("variants")
                )
            }
            .optional()
            .orElse(null)
    }

    fun save(product: ProductData): ProductData {
        if (product.id == 0L) {
            val id = jdbcClient.sql("""
                INSERT INTO products (title, price, description, image_url, created_at, variants) 
                VALUES (:title, :price, :description, :imageUrl, :createdAt, :variants::jsonb) 
                RETURNING id
            """)
                .param("title", product.title)
                .param("price", product.price)
                .param("description", product.description)
                .param("imageUrl", product.imageUrl)
                .param("createdAt", product.createdAt)
                .param("variants", product.variants)
                .query(Long::class.java)
                .single()
            return product.copy(id = id)
        } else {
            jdbcClient.sql("""
                UPDATE products 
                SET title = :title, price = :price, description = :description, 
                    image_url = :imageUrl, variants = :variants::jsonb 
                WHERE id = :id
            """)
                .param("title", product.title)
                .param("price", product.price)
                .param("description", product.description)
                .param("imageUrl", product.imageUrl)
                .param("variants", product.variants)
                .param("id", product.id)
                .update()
            return product
        }
    }

    fun deleteById(id: Long) {
        jdbcClient.sql("DELETE FROM products WHERE id = :id")
            .param("id", id)
            .update()
    }

    fun searchByTitle(query: String): List<ProductData> {
        return jdbcClient.sql("SELECT * FROM products WHERE LOWER(title) LIKE LOWER(CONCAT('%', :query, '%'))")
            .param("query", query)
            .query { rs, _ ->
                ProductData(
                    id = rs.getLong("id"),
                    title = rs.getString("title"),
                    price = rs.getBigDecimal("price"),
                    description = rs.getString("description"),
                    imageUrl = rs.getString("image_url"),
                    createdAt = rs.getTimestamp("created_at").toLocalDateTime(),
                    variants = rs.getString("variants")
                )
            }
            .list()
    }
}
