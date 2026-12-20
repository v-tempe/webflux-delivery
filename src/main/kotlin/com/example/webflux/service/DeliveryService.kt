package com.example.webflux.service

import com.example.webflux.client.OrderClient
import com.example.webflux.exception.DeliveryNotFoundException
import com.example.webflux.exception.ValidationException
import com.example.webflux.model.Delivery
import com.example.webflux.model.DeliveryStatus
import com.example.webflux.model.DeliveryWithOrder
import com.example.webflux.repository.DeliveryRepository
import org.springframework.stereotype.Service
import reactor.core.publisher.Flux
import reactor.core.publisher.Mono


@Service
class DeliveryService(
    private val repository: DeliveryRepository,
    private val orderClient: OrderClient,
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

    /**
     * Обогащение доставки данными заказа через WebClient.
     * flatMap — потому что getOrder возвращает Mono<OrderInfo>.
     * onErrorResume — fallback при сбое внешнего вызова.
     */
    fun findByIdWithOrder(id: Long): Mono<DeliveryWithOrder> =
        repository.findById(id)
            .switchIfEmpty(Mono.error(DeliveryNotFoundException(id)))
            .flatMap { delivery ->
                orderClient.getOrder(delivery.orderId)
                    .map { order -> DeliveryWithOrder(delivery, order) }
                    .onErrorResume { ex ->
                        Mono.just(
                            DeliveryWithOrder(
                                delivery = delivery,
                                order = null,
                                orderError = ex.message ?: ex.javaClass.simpleName
                            )
                        )
                    }
            }

    /**
     * Реактивный конвейер: filter → map → flatMap → onErrorResume.
     * Возвращает поток обогащённых доставок.
     */
    fun findEnriched(status: DeliveryStatus?): Flux<DeliveryWithOrder> =
        repository.findAll()
            .filter { delivery -> status == null || delivery.status == status }
            .map { delivery ->
                // map: добавляем признак «срочная» — для наглядности
                delivery.copy(
                    address = if (delivery.orderId >= 200) "[СРОЧНАЯ] ${delivery.address}" else delivery.address
                )
            }
            .flatMap { delivery ->
                orderClient.getOrder(delivery.orderId)
                    .map { order -> DeliveryWithOrder(delivery, order) }
                    .onErrorResume { ex ->
                        Mono.just(
                            DeliveryWithOrder(
                                delivery = delivery,
                                order = null,
                                orderError = ex.message ?: ex.javaClass.simpleName
                            )
                        )
                    }
            }
}
