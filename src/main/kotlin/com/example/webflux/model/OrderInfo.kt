package com.example.webfluxdelivery.model


data class OrderInfo(
    val orderId: Long,
    val customerName: String,
    val itemCount: Int
)
