package com.example.webflux.controller

import com.example.webflux.model.Delivery
import com.example.webflux.service.DeliveryService
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*
import reactor.core.publisher.Flux
import reactor.core.publisher.Mono


@RestController
@RequestMapping("/api/deliveries")
class DeliveryController(
    private val service: DeliveryService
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
}
