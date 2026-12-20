package com.example.webfluxdelivery.model

import java.time.Instant


data class DeliveryStatusEvent(
    val deliveryId: Long,
    val status: DeliveryStatus,
    val timestamp: Instant = Instant.now()
)
