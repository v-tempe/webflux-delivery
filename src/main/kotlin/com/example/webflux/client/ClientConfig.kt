package com.example.webflux.client

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile
import org.springframework.web.reactive.function.client.WebClient


@Configuration
@Profile("client")
class ClientConfig {

    @Bean
    fun webClient(
        @Value("\${delivery.service.base-url:http://localhost:8080}") baseUrl: String
    ): WebClient =
        WebClient.builder()
            .baseUrl(baseUrl)
            .build()
}
