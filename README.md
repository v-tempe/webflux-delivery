# WebFlux Delivery — реактивный HTTP-сервис для АС доставки

Небольшое приложение на **Spring Boot 4 + Kotlin + Spring WebFlux + Project Reactor**,
демонстрирующее реактивный HTTP API для сущности `Delivery`:
CRUD, SSE-поток статусов, внешний вызов через `WebClient` и реактивный конвейер
операторов. Плюс — сравнение с RSocket-подходом из предыдущей работы.

Данные хранятся **in-memory** (без БД) — так проще демонстрировать функциональность.

---

## Стек

- Kotlin 2.4, Java 21
- Spring Boot 4.2.1, `spring-boot-starter-webflux`
- Project Reactor (`Mono`, `Flux`)
- Jackson 3 (`tools.jackson.module:jackson-module-kotlin`)
- Gradle (Kotlin DSL)
- HTTP, порт `8080`

---

## Структура проекта

```
src/main/kotlin/com/example/webflux/
├── WebfluxDeliveryApplication.kt
├── model/
│   ├── Delivery.kt
│   ├── DeliveryStatus.kt            — CREATED, ACCEPTED, IN_TRANSIT, DELIVERED
│   ├── DeliveryStatusEvent.kt       — событие для SSE
│   ├── DeliveryWithOrder.kt         — доставка + заказ (обогащение)
│   └── OrderInfo.kt                 — ответ мок-Order Service
├── repository/
│   └── DeliveryRepository.kt        — in-memory, Mono/Flux
├── service/
│   ├── DeliveryService.kt           — CRUD + обогащение + конвейер
│   └── DeliveryEventService.kt      — поток статусов для SSE
├── client/
│   └── OrderClient.kt               — WebClient-обёртка над Order Service
├── controller/
│   ├── DeliveryController.kt        — REST + SSE
│   └── OrderController.kt           — мок Order Service (/internal/orders/{id})
├── exception/
│   ├── DeliveryNotFoundException.kt
│   ├── ValidationException.kt
│   └── GlobalExceptionHandler.kt
└── client/                          — клиентская демонстрация (профиль client)
    ├── ClientConfig.kt              — WebClient-бин
    └── DemoClient.kt                — сценарии через WebClient
```

Ресурсы: `application.yml` (сервер), `application-client.yml` (клиент).

---

## Запуск

### Сервер

```bash
./gradlew bootRun
```

Стартует на порту `8080`.

### Клиент (в другом терминале)

```bash
./gradlew bootRun --args='--spring.profiles.active=client'
```

Клиент последовательно выполняет демо-сценарии через `WebClient` и завершается.
В клиентском профиле веб-сервер отключён (`spring.main.web-application-type: none`),
чтобы не конфликтовать за порт 8080.

---

## API

| Метод | Путь | Возврат | Назначение |
|-------|------|---------|-----------|
| GET | `/api/deliveries` | `Flux<Delivery>` | Список доставок |
| GET | `/api/deliveries/{id}` | `Mono<Delivery>` | Одна доставка (404 если нет) |
| POST | `/api/deliveries` | `Mono<Delivery>` | Создание (201) |
| PUT | `/api/deliveries/{id}` | `Mono<Delivery>` | Обновление |
| DELETE | `/api/deliveries/{id}` | `Mono<Void>` | Удаление (204) |
| GET | `/api/deliveries/{id}/stream` | `Flux<ServerSentEvent<DeliveryStatusEvent>>` | SSE-поток статусов |
| GET | `/api/deliveries/{id}/with-order` | `Mono<DeliveryWithOrder>` | Доставка + заказ через WebClient |
| GET | `/api/deliveries/enriched?status=...` | `Flux<DeliveryWithOrder>` | Конвейер filter→map→flatMap→onErrorResume |
| GET | `/internal/orders/{id}` | `Mono<OrderInfo>` | Мок Order Service |

---

## Примеры `curl`

```bash
# Список
curl -s http://localhost:8080/api/deliveries | jq

# Одна доставка
curl -s http://localhost:8080/api/deliveries/1 | jq

# 404
curl -s -i http://localhost:8080/api/deliveries/999

# Создание
curl -s -X POST http://localhost:8080/api/deliveries \
  -H 'Content-Type: application/json' \
  -d '{"id":0,"orderId":201,"address":"Екатеринбург, ул. Мира, 7","status":"CREATED"}' | jq

# Обновление
curl -s -X PUT http://localhost:8080/api/deliveries/4 \
  -H 'Content-Type: application/json' \
  -d '{"id":4,"orderId":201,"address":"Екатеринбург, ул. Мира, 7","status":"ACCEPTED"}' | jq

# Удаление
curl -s -i -X DELETE http://localhost:8080/api/deliveries/4

# Валидация (400)
curl -s -i -X POST http://localhost:8080/api/deliveries \
  -H 'Content-Type: application/json' \
  -d '{"id":0,"orderId":0,"address":"","status":"CREATED"}'

# SSE-поток статусов (постепенно, -N отключает буферизацию)
curl -N http://localhost:8080/api/deliveries/1/stream

# Обогащение через WebClient
curl -s http://localhost:8080/api/deliveries/1/with-order | jq

# Конвейер с фильтром
curl -s 'http://localhost:8080/api/deliveries/enriched?status=IN_TRANSIT' | jq
```

---

## Реактивные операторы в одной цепочке

В `DeliveryService.findEnriched(status)`:

```
repository.findAll()              // Flux<Delivery>
    .filter { ... }               // отсев по статусу
    .map { ... }                  // преобразование (признак «СРОЧНАЯ»)
    .flatMap { orderClient... }   // асинхронное обогащение через WebClient
    .onErrorResume { ... }        // fallback при сбое внешнего вызова
```

`switchIfEmpty` используется в `findById`, `update`, `delete`, `updateStatus` —
для преобразования пустого `Mono` в `DeliveryNotFoundException` (404).

**Ни одного `block()`** в обработчиках HTTP-запросов на сервере.

---

## Внешний вызов через WebClient

`OrderClient` — обёртка над `WebClient` с `baseUrl = http://localhost:8080`.
`DeliveryService.findByIdWithOrder` и `findEnriched` вызывают
`orderClient.getOrder(orderId)` через `flatMap`, с `timeout(2 с)` и
`onErrorResume` (fallback: `order = null`, `orderError = "..."`).

Мок Order Service — `OrderController` (`/internal/orders/{id}`), данные in-memory.
Для несуществующего заказа возвращает `404`.

---

## Сравнение с RSocket

| Аспект | RSocket (прошлая работа) | WebFlux / HTTP (эта работа) |
|--------|--------------------------|------------------------------|
| Транспорт | Бинарный протокол поверх TCP/WebSocket | HTTP/1.1, HTTP/2 |
| Соединение | Stateful, устанавливается один раз | Stateless (по умолчанию), запрос-ответ |
| Инициатор | Клиент и сервер могут инициировать | Только клиент |
| Request-Response | `retrieveMono` | `GET` → `Mono<T>` |
| Request-Stream | `retrieveFlux` | `GET` + SSE → `Flux<T>` |
| Fire-and-Forget | `.send()` без ответа | **Нет прямого аналога**: POST всё равно вернёт HTTP-статус |
| Channel | Двусторонний поток | **Нет прямого аналога**: SSE односторонний (сервер → клиент) |
| Общее | `Mono`, `Flux`, Project Reactor | `Mono`, `Flux`, Project Reactor |

### Почему WebFlux и RSocket — не одно и то же

1. **Reactor — это модель типов, а не транспорт.** `Mono`/`Flux` — общий язык
   асинхронных вычислений. Но RSocket и HTTP — два разных протокола, которые
   по-разному используют эти типы.

2. **Транспорт.** RSocket — бинарный протокол с фреймингом поверх TCP или
   WebSocket. HTTP — текстовый (HTTP/1.1) или бинарный (HTTP/2) протокол
   запрос-ответ.

3. **Stateful vs stateless.** RSocket-соединение устанавливается один раз и
   живёт, пока клиент и сервер не закроют его; обе стороны могут инициировать
   взаимодействие. HTTP по умолчанию stateless: каждый запрос — новое
   соединение (или переиспользование в пуле), инициирует только клиент.

4. **Модели взаимодействия.** В RSocket их четыре: Request-Response,
   Request-Stream, Fire-and-Forget, Channel. В HTTP API напрямую выражаются
   только первые две:
    - Request-Response → `GET` + `Mono<T>`;
    - Request-Stream → `GET` + SSE + `Flux<T>`.

   **Fire-and-Forget** в HTTP не выражается напрямую: любой `POST` вернёт
   HTTP-статус (хотя бы `202 Accepted`), т.е. клиент всё равно получит ответ.
   **Channel** (двусторонний поток) в HTTP отсутствует: SSE — односторонний
   (сервер → клиент), а WebSocket — это уже отдельный протокол, не HTTP API.

5. **Общее.** В обоих случаях используется Project Reactor (`Mono`/`Flux`),
   неблокирующий ввод-вывод, декларативные операторы (`map`, `filter`,
   `flatMap`, `switchIfEmpty`, `onErrorResume`). Именно поэтому код выглядит
   похоже — но транспорт и семантика взаимодействия разные.

---

## Ожидаемый вывод клиента (сокращённо)

```
=== HTTP GET /api/deliveries/1 (аналог RSocket Request-Response) ===
Доставка: Delivery(id=1, orderId=101, ...)

=== HTTP GET /api/deliveries/999 (404, аналог ошибки RSocket) ===
Ошибка: не найдено: {"error":"Доставка с id=999 не найдена"}

=== HTTP GET /api/deliveries/1/with-order (обогащение через WebClient) ===
Доставка с заказом: DeliveryWithOrder(delivery=..., order=OrderInfo(...), orderError=null)

=== HTTP/SSE GET /api/deliveries/1/stream (аналог RSocket Request-Stream) ===
[+829 мс] событие: CREATED (deliveryId=1)
[+1616 мс] событие: ACCEPTED (deliveryId=1)
[+2418 мс] событие: IN_TRANSIT (deliveryId=1)
[+3219 мс] событие: DELIVERED (deliveryId=1)
SSE-поток завершён
```

---

## Примечания

- Данные in-memory: 3 начальные доставки, 4 заказа в мок-Order Service.
- Порт сервера — `application.yml` (`server.port: 8080`).
- Адрес сервера для клиента — `application-client.yml`
  (`delivery.service.base-url: http://localhost:8080`).
- `spring.main.web-application-type: none` в клиентском профиле — чтобы
  `DemoClient` не поднимал веб-сервер и не конфликтовал за порт.
- Порядок элементов в `GET /api/deliveries` не гарантирован
  (`ConcurrentHashMap`); при необходимости добавить `.sort(compareBy { it.id })`.