package com.example.webfluxdelivery.model

import java.time.Instant


data class Delivery(
    val id: Long,
    val orderId: Long,
    val address: String,
    val status: DeliveryStatus,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now()
)
