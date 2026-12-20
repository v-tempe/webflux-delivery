package com.example.webflux.controller

import com.example.webflux.model.Delivery
import com.example.webflux.model.DeliveryStatus
import com.example.webflux.model.DeliveryStatusEvent
import com.example.webflux.model.DeliveryWithOrder
import com.example.webflux.service.DeliveryEventService
import com.example.webflux.service.DeliveryService
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.codec.ServerSentEvent
import org.springframework.web.bind.annotation.*
import reactor.core.publisher.Flux
import reactor.core.publisher.Mono


@RestController
@RequestMapping("/api/deliveries")
class DeliveryController(
    private val service: DeliveryService,
    private val eventService: DeliveryEventService,
) {

    @GetMapping
    fun getAll(): Flux<Delivery> = service.findAll()

    @GetMapping("/{id}")
    fun getById(@PathVariable id: Long): Mono<Delivery> = service.findById(id)

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(@RequestBody delivery: Delivery): Mono<Delivery> = service.create(delivery)

    @PutMapping("/{id}")
    fun update(@PathVariable id: Long, @RequestBody delivery: Delivery): Mono<Delivery> =
        service.update(id, delivery)

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(@PathVariable id: Long): Mono<Void> = service.delete(id)

    @GetMapping("/{id}/stream", produces = [MediaType.TEXT_EVENT_STREAM_VALUE])
    fun streamStatuses(@PathVariable id: Long): Flux<ServerSentEvent<DeliveryStatusEvent>> =
        eventService.streamStatuses(id)
            .map { event ->
                ServerSentEvent.builder(event)
                    .event("status")
                    .id("${event.deliveryId}-${event.status}")
                    .build()
            }

    @GetMapping("/{id}/with-order")
    fun getByIdWithOrder(@PathVariable id: Long): Mono<DeliveryWithOrder> =
        service.findByIdWithOrder(id)

    @GetMapping("/enriched")
    fun getEnriched(
        @RequestParam(required = false) status: DeliveryStatus?
    ): Flux<DeliveryWithOrder> =
        service.findEnriched(status)
}
