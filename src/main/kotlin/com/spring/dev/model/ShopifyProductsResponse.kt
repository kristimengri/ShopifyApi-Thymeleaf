package com.spring.dev.model

import com.fasterxml.jackson.annotation.JsonIgnoreProperties

@JsonIgnoreProperties(ignoreUnknown = true)
data class ShopifyProductsResponse(val products: List<ShopifyProduct> = emptyList())

@JsonIgnoreProperties(ignoreUnknown = true)
data class ShopifyProduct(
    val title: String? = null,
    val variants: List<Variant> = emptyList(),
    val images: List<Image> = emptyList()
)

data class Variant(val price: String? = null)
data class Image(val src: String? = null)