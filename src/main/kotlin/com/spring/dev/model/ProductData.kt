package com.spring.dev.model

import java.math.BigDecimal
import java.time.LocalDateTime

data class ProductData (
    var id: Long = 0,
    var title: String = "",
    var price: BigDecimal = BigDecimal.ZERO,
    var description: String? = null,
    var imageUrl: String? = null,
    var createdAt: LocalDateTime = LocalDateTime.now(),
    var variants: String? = null // JSON string for variants
)
