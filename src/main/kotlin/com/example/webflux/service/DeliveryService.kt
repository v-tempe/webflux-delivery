package com.example.webflux.service

import com.example.webflux.exception.DeliveryNotFoundException
import com.example.webflux.exception.ValidationException
import com.example.webflux.model.Delivery
import com.example.webflux.model.DeliveryStatus
import com.example.webflux.repository.DeliveryRepository
import org.springframework.stereotype.Service
import reactor.core.publisher.Flux
import reactor.core.publisher.Mono


@Service
class DeliveryService(
    private val repository: DeliveryRepository
) {

    fun findAll(): Flux<Delivery> =
        repository.findAll()
            .doOnNext { /* можно логировать */ }

    fun findById(id: Long): Mono<Delivery> =
        repository.findById(id)
            .switchIfEmpty(Mono.error(DeliveryNotFoundException(id)))

    fun create(delivery: Delivery): Mono<Delivery> {
        if (delivery.address.isBlank()) {
            return Mono.error(ValidationException("address не должен быть пустым"))
        }
        if (delivery.orderId <= 0) {
            return Mono.error(ValidationException("orderId должен быть положительным"))
        }
        val toSave = delivery.copy(
            id = 0,
            status = DeliveryStatus.CREATED
        )
        return repository.save(toSave)
    }

    fun update(id: Long, delivery: Delivery): Mono<Delivery> =
        repository.findById(id)
            .switchIfEmpty(Mono.error(DeliveryNotFoundException(id)))
            .flatMap { existing ->
                if (delivery.address.isBlank()) {
                    Mono.error(ValidationException("address не должен быть пустым"))
                } else {
                    repository.save(
                        existing.copy(
                            orderId = delivery.orderId,
                            address = delivery.address,
                            status = delivery.status
                        )
                    )
                }
            }

    fun delete(id: Long): Mono<Void> =
        repository.findById(id)
            .switchIfEmpty(Mono.error(DeliveryNotFoundException(id)))
            .flatMap { repository.deleteById(id) }

    fun updateStatus(id: Long, status: DeliveryStatus): Mono<Delivery> =
        repository.updateStatus(id, status)
            .switchIfEmpty(Mono.error(DeliveryNotFoundException(id)))
}
