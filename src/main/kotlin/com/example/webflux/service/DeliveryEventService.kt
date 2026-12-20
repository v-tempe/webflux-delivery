package com.example.webflux.service

import com.example.webflux.exception.DeliveryNotFoundException
import com.example.webflux.model.DeliveryStatus
import com.example.webflux.model.DeliveryStatusEvent
import com.example.webflux.repository.DeliveryRepository
import org.springframework.stereotype.Service
import reactor.core.publisher.Flux
import reactor.core.publisher.Mono
import java.time.Duration


@Service
class DeliveryEventService(
    private val repository: DeliveryRepository
) {

    /**
     * Поток статусов доставки: CREATED → ACCEPTED → IN_TRANSIT → DELIVERED.
     * Каждый статус эмитится с задержкой 800 мс — клиент видит события постепенно.
     */
    fun streamStatuses(deliveryId: Long): Flux<DeliveryStatusEvent> =
        repository.findById(deliveryId)
            .switchIfEmpty(Mono.error(DeliveryNotFoundException(deliveryId)))
            .flatMapMany { delivery ->
                Flux.fromIterable(DeliveryStatus.entries)
                    .delayElements(Duration.ofMillis(800))
                    .map { status ->
                        DeliveryStatusEvent(
                            deliveryId = delivery.id,
                            status = status
                        )
                    }
            }
}
