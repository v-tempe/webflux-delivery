package com.example.webfluxdelivery.repository

import com.example.webfluxdelivery.model.Delivery
import com.example.webfluxdelivery.model.DeliveryStatus
import org.springframework.stereotype.Repository
import reactor.core.publisher.Flux
import reactor.core.publisher.Mono
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong


@Repository
class DeliveryRepository {

    private val store = ConcurrentHashMap<Long, Delivery>()
    private val idSeq = AtomicLong(0)

    init {
        save(Delivery(0, 101, "Москва, ул. Ленина, 1", DeliveryStatus.CREATED)).subscribe()
        save(Delivery(0, 102, "СПб, Невский пр., 10", DeliveryStatus.ACCEPTED)).subscribe()
        save(Delivery(0, 103, "Казань, ул. Баумана, 5", DeliveryStatus.IN_TRANSIT)).subscribe()
    }

    fun findAll(): Flux<Delivery> = Flux.fromIterable(store.values)

    fun findById(id: Long): Mono<Delivery> = Mono.justOrEmpty(store[id])

    fun save(delivery: Delivery): Mono<Delivery> {
        val id = if (delivery.id == 0L) idSeq.incrementAndGet() else delivery.id
        val saved = delivery.copy(
            id = id,
            createdAt = if (delivery.id == 0L) Instant.now() else delivery.createdAt,
            updatedAt = Instant.now()
        )
        store[id] = saved
        return Mono.just(saved)
    }

    fun deleteById(id: Long): Mono<Void> {
        store.remove(id)
        return Mono.empty()
    }

    fun updateStatus(id: Long, status: DeliveryStatus): Mono<Delivery> =
        findById(id)
            .map { it.copy(status = status, updatedAt = Instant.now()) }
            .flatMap { save(it) }
}
