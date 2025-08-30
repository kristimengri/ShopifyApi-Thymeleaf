package com.spring.dev.model

import jakarta.persistence.*
import java.math.BigDecimal
import java.time.LocalDateTime

@Entity
@Table(name = "products")
data class Product(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long = 0,

    @Column(name = "shopify_id")
    var shopifyId: Long? = null,

    @Column(length = 500)
    var title: String = "",

    var price: BigDecimal = BigDecimal.ZERO,

    @Column(columnDefinition = "TEXT")
    var description: String? = null,

    @Column(name = "image_url", length = 1000)
    var imageUrl: String? = null,

    @Column(name = "created_at")
    var createdAt: LocalDateTime = LocalDateTime.now(),

    @Column(columnDefinition = "TEXT")
    var variants: String? = null
)