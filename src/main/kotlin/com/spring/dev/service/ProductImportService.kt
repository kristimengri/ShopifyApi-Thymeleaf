package com.spring.dev.service

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.spring.dev.model.Product
import com.spring.dev.repo.ProductRepository
import jakarta.annotation.PostConstruct
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import java.math.BigDecimal
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.LocalDateTime

@Service
class ProductImportService(
    private val productRepository: ProductRepository
) {
    private val logger = LoggerFactory.getLogger(ProductImportService::class.java)
    private val objectMapper = ObjectMapper()
    private val baseShopifyUrl = "https://famme.no"
    private val httpClient = HttpClient.newHttpClient()

    @PostConstruct
    fun init() {
        logger.info("ProductImportService initialized")
        importProductsFromShopify()
    }

    @Scheduled(initialDelay = 0, fixedRate = 86400000) // Run immediately and then every 24 hours
    fun scheduledImport() {
        importProductsFromShopify()
    }

    fun importProductsFromShopify(): Int {
        logger.info("Starting import from Shopify")
        var importedCount = 0
        var page = 1
        val limit = 50 // Maximum products to import

        val existingShopifyIds = productRepository.findAll()
            .mapNotNull { it.shopifyId }
            .toSet()

        while (importedCount < limit) {
            val productsUrl = "$baseShopifyUrl/products.json?limit=50&page=$page"
            logger.info("Fetching products from: $productsUrl")
            try {
                val request = HttpRequest.newBuilder()
                    .uri(URI.create(productsUrl))
                    .header("Accept", "application/json")
                    .GET()
                    .build()
                val response = httpClient.send(request, HttpResponse.BodyHandlers.ofString())
                if (response.statusCode() != 200) {
                    logger.error("Failed to fetch products from Shopify. Status code: ${response.statusCode()}")
                    break
                }
                val jsonResponse = objectMapper.readTree(response.body())
                val productsArray = jsonResponse.get("products")
                if (productsArray == null || !productsArray.isArray || productsArray.size() == 0) {
                    logger.info("No more products found on page $page")
                    break
                }
                logger.info("Found ${productsArray.size()} products on page $page")
                for (i in 0 until productsArray.size()) {
                    if (importedCount >= limit) {
                        logger.info("Reached maximum of $limit products")
                        break
                    }

                    try {
                        val productData = productsArray.get(i)
                        val shopifyId = productData.get("id")?.asLong()
                        if (shopifyId != null && existingShopifyIds.contains(shopifyId)) {
                            logger.debug("Skipping existing product with Shopify ID: $shopifyId")
                            continue
                        }
                        val product = convertToProductEntity(productData, shopifyId)
                        productRepository.save(product)
                        importedCount++
                        logger.info("Imported product ${importedCount}: ${product.title}")
                    } catch (e: Exception) {
                        logger.error("Error importing product at index $i: ${e.message}", e)
                    }
                }

                page++

            } catch (e: Exception) {
                logger.error("Error fetching page $page: ${e.message}", e)
                break
            }
        }

        logger.info("Successfully imported $importedCount products from Shopify")
        return importedCount
    }

    private fun convertToProductEntity(productData: JsonNode, shopifyId: Long?): Product {
        val title = (productData.get("title")?.asText() ?: "").take(500)
        val description = productData.get("body_html")?.asText()?.take(10000) ?: ""

        val images = productData.get("images")
        val imageUrl = if (images != null && images.isArray && images.size() > 0) {
            images.get(0).get("src")?.asText()?.take(1000)
        } else {
            null
        }

        val variants = productData.get("variants")
        var price = BigDecimal.ZERO
        if (variants != null && variants.isArray && variants.size() > 0) {
            val firstVariant = variants.get(0)
            val priceStr = firstVariant.get("price")?.asText() ?: "0.0"
            price = try {
                BigDecimal(priceStr)
            } catch (e: NumberFormatException) {
                BigDecimal.ZERO
            }
        }

        val variantsJson = if (variants != null) {
            variants.toString().take(5000)
        } else {
            "[]"
        }

        return Product(
            shopifyId = shopifyId,
            title = title,
            price = price,
            description = description,
            imageUrl = imageUrl,
            createdAt = LocalDateTime.now(),
            variants = variantsJson
        )
    }

    fun importProductsFromShopify(force: Boolean): Int {
        logger.info("Starting ${if (force) "forced" else "normal"} import from Shopify")
        var importedCount = 0
        var page = 1
        val limit = 50

        val existingShopifyIds = if (force) {
            emptySet() // Skip duplicate check for force import
        } else {
            productRepository.findAll().mapNotNull { it.shopifyId }.toSet()
        }

        while (importedCount < limit) {
            val productsUrl = "$baseShopifyUrl/products.json?limit=50&page=$page"
            logger.info("Fetching products from: $productsUrl")

            try {
                val request = HttpRequest.newBuilder()
                    .uri(URI.create(productsUrl))
                    .header("Accept", "application/json")
                    .GET()
                    .build()

                val response = httpClient.send(request, HttpResponse.BodyHandlers.ofString())

                if (response.statusCode() != 200) {
                    logger.error("Failed to fetch products from Shopify. Status code: ${response.statusCode()}")
                    break
                }

                val jsonResponse = objectMapper.readTree(response.body())
                val productsArray = jsonResponse.get("products")

                if (productsArray == null || !productsArray.isArray || productsArray.size() == 0) {
                    logger.info("No more products found on page $page")
                    break
                }

                logger.info("Found ${productsArray.size()} products on page $page")

                for (i in 0 until productsArray.size()) {
                    if (importedCount >= limit) {
                        logger.info("Reached maximum of $limit products")
                        break
                    }

                    try {
                        val productData = productsArray.get(i)
                        val shopifyId = productData.get("id")?.asLong()
                        if (!force && shopifyId != null && existingShopifyIds.contains(shopifyId)) {
                            logger.debug("Skipping existing product with Shopify ID: $shopifyId")
                            continue
                        }

                        val product = convertToProductEntity(productData, shopifyId)
                        if (force && shopifyId != null) {
                            val existingProduct = productRepository.findByShopifyId(shopifyId)
                            if (existingProduct != null) {
                                // Update existing product
                                existingProduct.title = product.title
                                existingProduct.price = product.price
                                existingProduct.description = product.description
                                existingProduct.imageUrl = product.imageUrl
                                existingProduct.variants = product.variants
                                productRepository.save(existingProduct)
                                logger.info("Updated product: ${product.title}")
                            } else {

                                productRepository.save(product)
                                logger.info("Imported product ${importedCount + 1}: ${product.title}")
                            }
                        } else {
                            productRepository.save(product)
                            logger.info("Imported product ${importedCount + 1}: ${product.title}")
                        }

                        importedCount++
                    } catch (e: Exception) {
                        logger.error("Error importing product at index $i: ${e.message}", e)
                    }
                }

                page++

            } catch (e: Exception) {
                logger.error("Error fetching page $page: ${e.message}", e)
                break
            }
        }

        logger.info("Successfully ${if (force) "imported/updated" else "imported"} $importedCount products from Shopify")
        return importedCount
    }
}