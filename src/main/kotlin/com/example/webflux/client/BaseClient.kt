package com.example.webflux.client

import org.springframework.boot.ApplicationRunner
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Component
import org.springframework.web.reactive.function.client.WebClientResponseException


@Component
@Profile("client")
abstract class BaseClient : ApplicationRunner {

    protected fun describeError(t: Throwable): String = when (t) {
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