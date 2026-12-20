package com.example.webflux.exception


class DeliveryNotFoundException(id: Long) : RuntimeException(
    "Доставка с id=$id не найдена"
)
