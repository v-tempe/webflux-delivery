package com.example.webflux.client

import com.example.webflux.model.DeliveryWithOrder
import org.springframework.boot.ApplicationArguments
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Component
import org.springframework.web.reactive.function.client.WebClient
import reactor.core.publisher.Mono


@Component
@Profile("client & with-order")
class WithOrderClient(
    private val webClient: WebClient,
) : BaseClient() {
    override fun run(args: ApplicationArguments) {
        demoWithOrder()
    }

    // Обогащение через WebClient (внешний вызов Order Service)
    private fun demoWithOrder() {
        println("\n=== HTTP GET /api/deliveries/1/with-order (обогащение через WebClient) ===")

        webClient.get()
            .uri("/api/deliveries/{id}/with-order", 1)
            .retrieve()
            .bodyToMono(DeliveryWithOrder::class.java)
            .doOnNext { println("Доставка с заказом: $it") }
            .doOnError { println("Ошибка: ${describeError(it)}") }
            .onErrorResume { Mono.empty() }
            .block()
    }
}
