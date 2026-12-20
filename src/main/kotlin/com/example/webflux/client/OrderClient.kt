package com.example.webflux.client

import com.example.webflux.model.OrderInfo
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import org.springframework.web.reactive.function.client.WebClient
import reactor.core.publisher.Mono
import java.time.Duration


@Component
class OrderClient(
    @Value("\${delivery.service.base-url:http://localhost:8080}") baseUrl: String
) {

    private val webClient: WebClient = WebClient.builder()
        .baseUrl(baseUrl)
        .build()

    fun getOrder(orderId: Long): Mono<OrderInfo> =
        webClient.get()
            .uri("/internal/orders/{id}", orderId)
            .retrieve()
            .bodyToMono(OrderInfo::class.java)
            .timeout(Duration.ofSeconds(2))
}
