package com.example.ddrinks.model

data class Drink(
    val id: String,
    val name: String,
    val priceBronze: Double,
    val pricePrata: Double,
    val priceOuro: Double,
    val isNonAlcoholic: Boolean = false
)

data class Budget(
    val id: Long = System.currentTimeMillis(),
    val clientName: String,
    val clientPhone: String,
    val city: String,
    val eventDate: String,
    val guests: Int,
    val description: String,
    val packageName: String,
    val drinks: Map<String, Int>,
    val otherCosts: Map<String, Double>,
    val totalValue: Double,
    var status: String = "pendente",
    val createdAt: Long = System.currentTimeMillis()
)
