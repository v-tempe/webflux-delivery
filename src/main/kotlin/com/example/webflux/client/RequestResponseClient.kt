package com.example.webflux.client

import com.example.webflux.model.Delivery
import org.springframework.boot.ApplicationArguments
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Component
import org.springframework.web.reactive.function.client.WebClient
import reactor.core.publisher.Mono


@Component
@Profile("client & request-response")
class RequestResponseClient(
    private val webClient: WebClient,
) : BaseClient() {

    override fun run(args: ApplicationArguments) {
        demoRequestResponse()
        demoRequestResponseNotFound()
    }

    // Аналог RSocket Request-Response: GET + Mono<Delivery>
    private fun demoRequestResponse() {
        println("\n=== HTTP GET /api/deliveries/1 (аналог RSocket Request-Response) ===")

        webClient.get()
            .uri("/api/deliveries/{id}", 1)
            .retrieve()
            .bodyToMono(Delivery::class.java)
            .doOnNext { println("Доставка: $it") }
            .doOnError { println("Ошибка: ${describeError(it)}") }
            .onErrorResume { Mono.empty() }
            .block()
    }

    // Обработка 404: аналог ошибки «не найдено» из RSocket
    private fun demoRequestResponseNotFound() {
        println("\n=== HTTP GET /api/deliveries/999 (404, аналог ошибки RSocket) ===")

        webClient.get()
            .uri("/api/deliveries/{id}", 999)
            .retrieve()
            .bodyToMono(Delivery::class.java)
            .doOnNext { println("Доставка: $it") }
            .doOnError { println("Ошибка: ${describeError(it)}") }
            .onErrorResume { Mono.empty() }
            .block()
    }
}
