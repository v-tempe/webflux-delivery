package com.example.webflux.client

import com.example.webflux.model.Delivery
import com.example.webflux.model.DeliveryStatusEvent
import com.example.webflux.model.DeliveryWithOrder
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.context.annotation.Profile
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.reactive.function.client.WebClient
import org.springframework.web.reactive.function.client.WebClientResponseException
import reactor.core.publisher.Mono


@Component
@Profile("client")
class DemoClient(
    private val webClient: WebClient
) : ApplicationRunner {

    override fun run(args: ApplicationArguments) {
        demoRequestResponse()
        demoRequestResponseNotFound()
        demoWithOrder()
        demoRequestStream()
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

    // Аналог RSocket Request-Stream: GET + SSE + Flux<DeliveryStatusEvent>
    private fun demoRequestStream() {
        println("\n=== HTTP/SSE GET /api/deliveries/1/stream (аналог RSocket Request-Stream) ===")

        val start = System.currentTimeMillis()

        webClient.get()
            .uri("/api/deliveries/{id}/stream", 1)
            .accept(MediaType.TEXT_EVENT_STREAM)
            .retrieve()
            .bodyToFlux(DeliveryStatusEvent::class.java)
            .doOnNext { event ->
                val elapsed = System.currentTimeMillis() - start
                println("[+${elapsed} мс] событие: ${event.status} (deliveryId=${event.deliveryId})")
            }
            .doOnComplete { println("SSE-поток завершён") }
            .doOnError { println("Ошибка SSE: ${describeError(it)}") }
            .onErrorResume { reactor.core.publisher.Flux.empty() }
            .blockLast()
    }

    private fun describeError(t: Throwable): String = when (t) {
        is WebClientResponseException.NotFound ->
            "не найдено: ${t.responseBodyAsString}"
        is WebClientResponseException ->
            "HTTP ${t.statusCode.value()}: ${t.responseBodyAsString}"
        is java.util.concurrent.TimeoutException ->
            "таймаут ожидания ответа"
        else ->
            "${t.javaClass.simpleName}: ${t.message}"
    }
}
