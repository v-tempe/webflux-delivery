package com.example.webflux.model


data class DeliveryWithOrder(
    val delivery: Delivery,
    val order: OrderInfo?,
    val orderError: String? = null
)
