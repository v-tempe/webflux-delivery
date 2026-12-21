package com.example.webflux.client

import com.example.webflux.model.DeliveryStatusEvent
import org.springframework.boot.ApplicationArguments
import org.springframework.context.annotation.Profile
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.reactive.function.client.WebClient


@Component
@Profile("client & request-stream")
class RequestStreamClient(
    private val webClient: WebClient,
) : BaseClient() {

    override fun run(args: ApplicationArguments) {
        demoRequestStream()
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
}
