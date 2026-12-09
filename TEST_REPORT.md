# Звіт про тестування — Sneaker Store PostgreSQL та full-text search

## 1. Набори тестів

У коді розміщено 59 JUnit-тестів: 14 unit-тестів Sneaker сервісу, 5 unit-тестів сервісу відгуків, 17 MVC-тестів основного API, 6 MVC-тестів відгуків, 6 репозиторних тестів PostgreSQL, 8 повних API integration-тестів PostgreSQL + MongoDB та 3 тести репозиторію MongoDB. Ця кількість описує наявні тестові методи, а не підтверджує їх фактичне проходження в середовищі підготовки.

| Клас | Технології | Призначення |
|---|---|---|
| `SneakerServiceImplTest` | JUnit 5, Mockito | Ізольована перевірка сервісу; репозиторій і маппер — mock |
| `SneakerControllerTest` | `@WebMvcTest`, MockMvc, jsonPath | HTTP-контракти та структуровані помилки |
| `SneakerJpaRepositoryTest` | `@DataJpaTest`, Testcontainers PostgreSQL 16 | Перевірка JPA/native SQL, Liquibase та PostgreSQL full-text search |
| `SneakerPostgresIntegrationTest` | `@SpringBootTest`, MockMvc, Testcontainers PostgreSQL 16 + MongoDB 7.0 | Повний API цикл та узгодження документів між двома БД |
| `SneakerReviewServiceImplTest` | JUnit 5, Mockito | Перевірка зв'язку PostgreSQL/Mongo та права доступу до відгуку |
| `SneakerReviewControllerTest` | `@WebMvcTest`, MockMvc, jsonPath | HTTP-підресурс відгуків, валідація та структуровані помилки |
| `SneakerReviewMongoRepositoryTest` | `@DataMongoTest`, Testcontainers MongoDB 7.0 | CRUD MongoRepository, derived query та видалення за `sneakerId` |

## 2. Сценарії `SneakerJpaRepositoryTest`

1. Liquibase створив `search_vector` типу `tsvector`, GIN-індекс `idx_sneakers_search_vector` і тригер `sneakers_search_vector_trigger`.
2. Пошук за повним словом знаходить `Ultraboost`; пошук за підрядком `boost` не знаходить `Ultraboost`.
3. Два слова в запиті поєднуються через AND: повертаються лише рядки, у векторі яких присутні обидва слова.
4. Результат сортується за релевантністю `ts_rank`: збіг у полі з вагою A має перевагу над збігом в описі з вагою D.
5. Тригер перебудовує вектор після UPDATE текстових полів.
6. Похідний метод фільтрації `findAllByCategoryIgnoreCase` працює без урахування регістру та разом із пагінацією.

## 3. Додаткові сценарії

- Unit-тести перевіряють, що сервіс очищає пошуковий запит від зовнішніх пробілів, передає його до репозиторію, мапить картки та відхиляє порожній/надто довгий запит.
- MVC-тести перевіряють `GET /api/sneakers/search?q=...`, форму відповіді та структуровану 400 для порожнього параметра.
- Повні інтеграційні тести перевіряють endpoint пошуку на реальній PostgreSQL: релевантність і AND для кількох слів.
- Збережено попередні перевірки Liquibase seed, CRUD, фільтра категорії, сортування й двох сторінок пагінації.

## 4. Автономність і тип БД

`SneakerJpaRepositoryTest` використовує `@DataJpaTest`, `@AutoConfigureTestDatabase(replace = NONE)` і окремий контейнер `postgres:16-alpine`. Параметри з'єднання задаються через `@DynamicPropertySource`. Це справжній сервер PostgreSQL, не H2 та не інша вбудована БД.

У `@BeforeEach` виконується `deleteAllInBatch()` і `flush()`. Кожен тест зберігає власні записи; транзакція тестового slice відкочується після методу. Схема та Liquibase seed створюються перед тестовими транзакціями. Отже, тест не покладається на дані попереднього тесту чи їх порядок.

## 5. Що не покривається

- Мовна морфологія та стемінг української мови не перевіряються: використовується вбудована PostgreSQL-конфігурація `simple`, що порівнює нормалізовані токени без українського стемера.
- Нечіткий пошук, помилки в написанні, синоніми, транлітерація та пошук усередині довільного підрядка не реалізовані, оскільки завдання вимагає повнотекстовий пошук за словами.
- Навантаження, паралельні оновлення індексу та план запиту на дуже великому наборі даних не тестуються; GIN-індекс створено, але performance benchmarking поза обсягом роботи.
- Усі можливі конфігурації сортування не тестуються поіменно; перевірені приклади сортування в попередніх інтеграційних тестах, перелік дозволених полів задається сервісом.

## 6. Фактична перевірка збірки

Під час підготовки цього архіву немає Docker CLI/Engine (`docker: command not found`) і немає встановленого Maven (`mvn: command not found`). Java 21 доступна, але Maven Wrapper має завантажити Maven з Maven Central. Тому я не можу чесно позначити `./mvnw test` як зелений і не стверджую, що PostgreSQL-тести фактично виконалися.

Для фінальної перевірки на ПК з Docker Desktop:

```powershell
# у корені sneaker-store
.\mvnw.cmd test
```

Необхідний результат: `BUILD SUCCESS`; `SneakerJpaRepositoryTest`, `SneakerPostgresIntegrationTest` та `SneakerReviewMongoRepositoryTest` мають виконатися без skipped. Це підтвердить обидва реальні сховища через Testcontainers.


## 7. MongoDB: репозиторні, сервісні та MVC-тести

### `SneakerReviewMongoRepositoryTest`

Використовує `@DataMongoTest`, `@Testcontainers` і реальний контейнер `mongo:7.0` через `MongoDBContainer`. У `@BeforeEach` викликається `repository.deleteAll()`, після чого кожен тест створює власні документи. Перевіряються:

1. повний CRUD MongoRepository: insert, findById, update/save, deleteById/existsById;
2. похідний метод `findAllBySneakerIdOrderByCreatedAtDesc`: фільтрація за `sneakerId` і спадний порядок часу;
3. `deleteAllBySneakerId`: видалення тільки відгуків вибраного товару, без впливу на документи іншого товару.

У повному `SneakerPostgresIntegrationTest` також стартує MongoDB контейнер, щоб інтеграційний сценарій видалення основного товару міг перевірити очищення документів. Перед кожним таким тестом очищаються обидва сховища.

### `SneakerReviewServiceImplTest`

Mockito ізолює PostgreSQL-порт `SneakerRepository` та Mongo `SneakerReviewMongoRepository`. Перевіряється, що сервіс спочатку шукає кросівки в PostgreSQL, не виконує Mongo-запис при відсутності товару (404), віддає список через derived method і не дозволяє видалити відгук, який належить іншому `sneakerId`. Окремо тестується очищення відгуків при видаленні основної сутності.

### `SneakerReviewControllerTest`

`@WebMvcTest` + `MockMvc` перевіряє створення (201), список (200), видалення (204), структуровані відповіді 404 для відсутнього товару/відгуку та 400 при невалідному DTO.

## 8. Межі покриття

- Mongo-шар тестується на реальному MongoDB, а PostgreSQL шар — окремими Testcontainers тестами; автоматична розподілена транзакція між двома БД не реалізована, бо MongoDB та PostgreSQL не мають спільного transaction manager у цьому проєкті.
- Перевірка існування товару та операції Mongo/SQL виконуються послідовно. За одночасного конкурентного видалення або аварії між кроками можлива короткочасна неузгодженість. Для production-потреб знадобився б outbox/saga/retry-процес.
- Не тестуються резервне копіювання/відновлення Mongo, навантаження, конфлікти конкурентних оновлень відгуків або модерація.

## 9. Фактична перевірка запуску

У середовищі створення архіву немає Docker Engine і локального Maven, а Maven Wrapper потребує доступу до Maven Central. Тому повний запуск Testcontainers і команда `./mvnw test` не були фактично виконані; я не позначаю їх зеленими. Для підтвердження потрібні `BUILD SUCCESS` і нуль skipped для `SneakerReviewMongoRepositoryTest`, `SneakerJpaRepositoryTest` та `SneakerPostgresIntegrationTest`.
