# Sneaker Store — REST API магазину спортивного взуття

Навчальний backend-проєкт на Java 21, Spring Boot 3.4.13 та PostgreSQL. Збережено повний CRUD з gz12, а in-memory сховище замінено PostgreSQL. Схему й початкові дані створює Liquibase.

## Предметна модель

`Sneaker` описує модель спортивного взуття в конкретному розмірі: `brand`, `model`, `size`, `price`, `color`, `gender`, `category`, `material`, `season`, `soleMaterial`, `waterproof`, `coverUrl`, `images`, `description`.

Liquibase додає 20 стартових позицій Adidas, Nike, Puma, New Balance та ASICS у категоріях `Бігові`, `Повсякденні`, `Трейлові`. Цього достатньо для декількох сторінок каталогу при `size=10`.

## REST API

Базовий шлях: `/api/sneakers`.

| Метод | Шлях | Призначення |
|---|---|---|
| GET | `/api/sneakers` | Усі картки каталогу |
| GET | `/api/sneakers/page?page=&size=&sort=` | Пагінований список із метаданими |
| GET | `/api/sneakers/search?q=` | Повнотекстовий пошук за словами з ранжуванням |
| GET | `/api/sneakers/{id}` | Деталі однієї пари |
| GET | `/api/sneakers?category={category}` | Фільтр за категорією |
| POST | `/api/sneakers` | Створення (201) |
| PUT | `/api/sneakers/{id}` | Повне оновлення (200/404) |
| DELETE | `/api/sneakers/{id}` | Видалення (204/404) |

Для `/page`: `page` — індекс від 0 (типово 0), `size` — 1–100 (типово 10), `sort` — `field,asc` або `field,desc` (типово `id,asc`), необов'язковий `category` можна комбінувати з пагінацією. Дозволені поля сортування: `id`, `brand`, `model`, `size`, `price`, `color`, `gender`, `category`, `season`.

Для `/search` передається обов'язковий `q` довжиною до 200 символів. Пошук виконується за окремими словами в бренді, моделі, категорії, кольорі, гендері, матеріалі, сезоні, матеріалі підошви та описі. Слова в одному запиті поєднуються умовою AND; результати впорядковуються за `ts_rank` (спочатку найрелевантніші). Пошук не є пошуком підрядка: наприклад, `boost` не збігається з одним токеном `ultraboost`.

Власний `PageDto<T>` повертає `content`, `page`, `size`, `numberOfElements`, `totalElements`, `totalPages`, `first`, `last`, `empty`, `sort`. API не віддає напряму внутрішній Spring Data `Page`.

Приклади першої/другої сторінок та інших запитів є у [`requests.md`](requests.md).

## Архітектура та DIP

```text
com.ua.sneakerstore
├── domain/          Sneaker — доменна модель без залежності від JPA
├── repository/      SneakerRepository — контракт сховища
├── persistence/     SneakerEntity, SneakerJpaRepository (native FTS),
│                    PostgresSneakerRepository, StringListJsonConverter
├── service/         SneakerService + SneakerServiceImpl
│   └── mapper/      SneakerMapper
├── web/             SneakerController
│   ├── dto/         SneakerRequest, SneakerCardDto, SneakerDetailDto, PageDto
│   └── error/       ApiErrorResponse
└── exception/       SneakerNotFoundException, GlobalExceptionHandler
```

`SneakerServiceImpl` залежить від інтерфейсу `SneakerRepository`, а не від JPA або PostgreSQL. `PostgresSneakerRepository` реалізує цей контракт і перетворює persistence entity на доменну модель. Заміна сховища не прив'язує сервіс і контролер до конкретної БД.

## PostgreSQL і Liquibase

- `docker-compose.yml` запускає PostgreSQL 16 на `localhost:5432`;
- `db/changelog/db.changelog-master.xml` містить `createTable`, 20 `insert`, а також зміни для `tsvector`, тригера та GIN-індексу;
- `spring.jpa.hibernate.ddl-auto=validate` — Hibernate лише перевіряє схему;
- Liquibase автоматично застосовує changelog під час запуску;
- `images` зберігається як JSON у `TEXT` через `StringListJsonConverter`.

Основні команди у Windows PowerShell:

```powershell
docker compose up -d postgres
.\mvnw.cmd spring-boot:run
```

## Тестування

- `SneakerServiceImplTest` — unit-тести Mockito для сервісу;
- `SneakerControllerTest` — `@WebMvcTest`, `MockMvc`, `jsonPath`;
- `SneakerJpaRepositoryTest` — `@DataJpaTest` + Testcontainers PostgreSQL 16; перевіряє міграцію full-text search, GIN, тригер, пошук за словами, AND-умову, `ts_rank` та фільтр.
- `SneakerPostgresIntegrationTest` — повний контекст застосунку, MockMvc та реальна PostgreSQL 16 у Testcontainers; перевіряє API, зокрема endpoint `/search`.

Перед кожним тестом у PostgreSQL-таблиці очищаються дані, а сценарій готує власні записи. Транзакційні JPA тести автоматично відкочуються після виконання. `SneakerJpaRepositoryTest` не пропускається за відсутності Docker: без Docker він має завершитися помилкою, а не створювати хибне враження про перевірку PostgreSQL.

Запуск тестів:

```powershell
.\mvnw.cmd test
```

Testcontainers потребує запущеного Docker Engine. Для підтвердження тестів PostgreSQL необхідно, щоб `SneakerJpaRepositoryTest` і `SneakerPostgresIntegrationTest` виконалися, а не були `skipped`. Див. [`TEST_REPORT.md`](TEST_REPORT.md).

## Документи

- [`REPORT.md`](REPORT.md) — звіт про PostgreSQL, Liquibase, пагінацію та тести;
- [`TEST_REPORT.md`](TEST_REPORT.md) — тестові сценарії та обмеження;
- [`requests.md`](requests.md) — curl-приклади;
