package com.example.webflux.controller

import com.example.webflux.model.OrderInfo
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import reactor.core.publisher.Mono


@RestController
@RequestMapping("/internal/orders")
class OrderController {

    private val orders: Map<Long, OrderInfo> = mapOf(
        101L to OrderInfo(101, "Иван Иванов", 3),
        102L to OrderInfo(102, "Пётр Петров", 1),
        103L to OrderInfo(103, "Анна Сидорова", 5),
        201L to OrderInfo(201, "Мария Кузнецова", 2)
    )

    @GetMapping("/{id}")
    fun getOrder(@PathVariable id: Long): Mono<OrderInfo> =
        Mono.justOrEmpty(orders[id])
            .switchIfEmpty(
                Mono.error(
                    ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Заказ с id=$id не найден"
                    )
                )
            )
}
