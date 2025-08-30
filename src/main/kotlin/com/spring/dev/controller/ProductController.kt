package com.spring.dev.controller

import com.spring.dev.model.ProductData
import com.spring.dev.repo.ProductDao
import com.spring.dev.service.ProductImportService
import jakarta.servlet.http.HttpServletRequest
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.*

@Controller
@RequestMapping("/products")
class ProductController(
    private val productDao: ProductDao,
    private val productImportService: ProductImportService
) {

    @GetMapping
    fun showProducts(model: Model): String {
        model.addAttribute("product", ProductData())
        model.addAttribute("products", productDao.findAll())
        return "products"
    }

    @PostMapping
    fun addProduct(@ModelAttribute product: ProductData, model: Model, request: HttpServletRequest): String {
        productDao.save(product)
        if (request.getHeader("HX-Request") != null) {
            model.addAttribute("products", productDao.findAll())
            return "fragments/product-table :: product-table"  // Fixed path
        }
        return "redirect:/products"
    }

    @GetMapping("/edit/{id}")
    fun showEditForm(@PathVariable id: Long, model: Model): String {
        val product = productDao.findById(id) ?: throw Exception("Product not found")
        model.addAttribute("product", product)
        model.addAttribute("products", productDao.findAll())
        return "edit-product"
    }

    @PostMapping("/update/{id}")
    fun updateProduct(@PathVariable id: Long, @ModelAttribute product: ProductData): String {
        product.id = id
        productDao.save(product)
        return "redirect:/products"
    }

    @DeleteMapping("/{id}")
    @ResponseBody
    fun deleteProduct(@PathVariable id: Long): ResponseEntity<String> {
        try {
            productDao.deleteById(id)
            return ResponseEntity.ok("Product deleted")
        } catch (e: Exception) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body("Error deleting product: ${e.message}")
        }
    }

    @GetMapping("/load")
    fun loadProducts(model: Model, request: HttpServletRequest): String {
        val products = productDao.findAll()
        model.addAttribute("products", products)

        if (request.getHeader("HX-Request") != null) {
            return "fragments/product-table :: product-table"
        }

        return "products"
    }

    @GetMapping("/search")
    fun searchProducts(
        @RequestParam(required = false, defaultValue = "") query: String,
        model: Model,
        request: HttpServletRequest
    ): String {
        val products = if (query.isBlank()) {
            productDao.findAll()
        } else {
            productDao.searchByTitle(query)
        }

        model.addAttribute("products", products)
        model.addAttribute("searchQuery", query)

        if (request.getHeader("HX-Request") != null) {
            return "fragments/product-table :: product-table"
        }

        model.addAttribute("product", ProductData())
        return "products"
    }

    @PostMapping("/shopify")
    @ResponseBody
    fun importFromShopify(): ResponseEntity<String> {
        try {
            val count = productImportService.importProductsFromShopify()
            return ResponseEntity.ok("Imported $count products from Shopify")
        } catch (e: Exception) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body("Error importing products: ${e.message}")
        }
    }
}
