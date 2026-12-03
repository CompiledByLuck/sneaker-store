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
| GET | `/api/sneakers/{id}` | Деталі однієї пари |
| GET | `/api/sneakers?category={category}` | Фільтр за категорією |
| POST | `/api/sneakers` | Створення (201) |
| PUT | `/api/sneakers/{id}` | Повне оновлення (200/404) |
| DELETE | `/api/sneakers/{id}` | Видалення (204/404) |

Для `/page`: `page` — індекс від 0 (типово 0), `size` — 1–100 (типово 10), `sort` — `field,asc` або `field,desc` (типово `id,asc`), необов'язковий `category` можна комбінувати з пагінацією. Дозволені поля сортування: `id`, `brand`, `model`, `size`, `price`, `color`, `gender`, `category`, `season`.

Власний `PageDto<T>` повертає `content`, `page`, `size`, `numberOfElements`, `totalElements`, `totalPages`, `first`, `last`, `empty`, `sort`. API не віддає напряму внутрішній Spring Data `Page`.

Приклади першої/другої сторінок та інших запитів є у [`requests.md`](requests.md).

## Архітектура та DIP

```text
com.ua.sneakerstore
├── domain/          Sneaker — доменна модель без залежності від JPA
├── repository/      SneakerRepository — контракт сховища
├── persistence/     SneakerEntity, SneakerJpaRepository,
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
- `db/changelog/db.changelog-master.xml` містить `createTable` та 20 `insert`;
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
- `SneakerPostgresIntegrationTest` — повний контекст застосунку та реальна PostgreSQL 16 у Testcontainers.

Перед кожним інтеграційним тестом таблиця очищається, кожен тест створює власні дані. Перевіряються Liquibase seed, CRUD, фільтр, сортування та дві сторінки пагінації.


## Документи

- [`REPORT.md`](REPORT.md) — звіт про PostgreSQL, Liquibase, пагінацію та тести;
- [`TEST_REPORT.md`](TEST_REPORT.md) — тестові сценарії та обмеження;
- [`requests.md`](requests.md) — curl-приклади;
