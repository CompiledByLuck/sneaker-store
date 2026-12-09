# Sneaker Store — REST API магазину спортивного взуття

Навчальний backend-проєкт на Java 21, Spring Boot 3.4.13, PostgreSQL та MongoDB. Основний каталог кросівок і повний CRUD залишаються в PostgreSQL; користувацькі відгуки зберігаються окремими документами в MongoDB (polyglot persistence). Схему PostgreSQL і стартові товари створює Liquibase.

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
| DELETE | `/api/sneakers/{id}` | Видалення (204/404; також очищає пов'язані відгуки MongoDB) |
| POST | `/api/sneakers/{id}/reviews` | Створення відгуку (201) |
| GET | `/api/sneakers/{id}/reviews` | Перелік відгуків кросівок |
| DELETE | `/api/sneakers/{id}/reviews/{reviewId}` | Видалення відгуку (204/404) |

Для `/page`: `page` — індекс від 0 (типово 0), `size` — 1–100 (типово 10), `sort` — `field,asc` або `field,desc` (типово `id,asc`), необов'язковий `category` можна комбінувати з пагінацією. Дозволені поля сортування: `id`, `brand`, `model`, `size`, `price`, `color`, `gender`, `category`, `season`.

Для `/search` передається обов'язковий `q` довжиною до 200 символів. Пошук виконується за окремими словами в бренді, моделі, категорії, кольорі, гендері, матеріалі, сезоні, матеріалі підошви та описі. Слова в одному запиті поєднуються умовою AND; результати впорядковуються за `ts_rank` (спочатку найрелевантніші). Пошук не є пошуком підрядка: наприклад, `boost` не збігається з одним токеном `ultraboost`.

Власний `PageDto<T>` повертає `content`, `page`, `size`, `numberOfElements`, `totalElements`, `totalPages`, `first`, `last`, `empty`, `sort`. API не віддає напряму внутрішній Spring Data `Page`.

Приклади першої/другої сторінок та інших запитів є у [`requests.md`](requests.md).

## Архітектура та DIP

```text
com.ua.sneakerstore
├── domain/          Sneaker — доменна модель без залежності від JPA
├── repository/      SneakerRepository, SneakerReviewStore — контракти сховищ
├── persistence/     SneakerEntity, SneakerJpaRepository (native FTS),
│                    PostgresSneakerRepository, StringListJsonConverter
├── document/        SneakerReviewDocument (@Document, MongoDB)
├── persistence/mongo/ SneakerReviewMongoRepository (MongoRepository)
├── service/         SneakerService + SneakerServiceImpl,
│                    SneakerReviewService + SneakerReviewServiceImpl,
│                    SneakerReviewCleanup (порт очищення документів)
│   └── mapper/      SneakerMapper
├── web/             SneakerController, SneakerReviewController
│   ├── dto/         SneakerRequest, SneakerCardDto, SneakerDetailDto, PageDto,
│   │                SneakerReviewRequest, SneakerReviewDto
│   └── error/       ApiErrorResponse
└── exception/       SneakerNotFoundException, SneakerReviewNotFoundException, GlobalExceptionHandler
```

`SneakerServiceImpl` залежить від інтерфейсу `SneakerRepository`, а не від JPA або PostgreSQL. `PostgresSneakerRepository` реалізує цей контракт і перетворює persistence entity на доменну модель. Заміна сховища не прив'язує сервіс і контролер до конкретної БД.

## PostgreSQL і Liquibase

- `docker-compose.yml` запускає PostgreSQL 16 на `localhost:5432` і MongoDB 7.0 на `localhost:27017`;
- `db/changelog/db.changelog-master.xml` містить `createTable`, 20 `insert`, а також зміни для `tsvector`, тригера та GIN-індексу;
- `spring.jpa.hibernate.ddl-auto=validate` — Hibernate лише перевіряє схему;
- Liquibase автоматично застосовує changelog під час запуску;
- `images` зберігається як JSON у `TEXT` через `StringListJsonConverter`.

Основні команди у Windows PowerShell:

```powershell
docker compose up -d postgres mongo
.\mvnw.cmd spring-boot:run
```

Докладне налаштування БД на ПК: [`DATABASE_SETUP_WINDOWS.md`](DATABASE_SETUP_WINDOWS.md).

## Чому саме MongoDB для відгуків, а не PostgreSQL

Основна сутність `Sneaker` залишається в PostgreSQL: це структурований каталог із чіткими полями, пов'язаними операціями CRUD, фільтрацією, сортуванням, пагінацією та повнотекстовим пошуком. Для нього доречна реляційна модель, міграції Liquibase і перевірка схеми через Hibernate `ddl-auto=validate`.

Відгук (`SneakerReviewDocument`) зберігається в MongoDB, оскільки це самостійний користувацький документ, який природно читається/записується як ціле: автор, оцінка, текст і час створення. Надалі документ можна розширювати необов'язковими полями (наприклад, масивом фото, відповідями продавця або міткою модерації) без зміни таблиці каталогу. Відгуки мають окремий життєвий цикл і не потребують SQL JOIN для отримання списку одного товару. Це обґрунтування структури даних, а не твердження, що MongoDB завжди швидша за PostgreSQL.

У `SneakerReviewDocument` поле `sneakerId` — звичайне числове поле, яке зберігає ID кросівок із PostgreSQL. Воно **не є зовнішнім ключем**, не використовує `@DBRef` і не створює між базами автоматичного зв'язку. Перед створенням, читанням або видаленням відгуку сервіс перевіряє існування кросівок через PostgreSQL-абстракцію `SneakerRepository`. Під час видалення кросівок сервіс окремо очищає відгуки за цим `sneakerId`.

PostgreSQL і MongoDB не об'єднані спільною транзакцією. Перевірка існування й очищення пов'язаних документів виконуються застосунком послідовно; це не є розподіленою ACID-транзакцією. Для навчального проєкту така координація показує приклад polyglot persistence. У промисловій системі для критично важливої узгодженості варто додати retry/outbox або процес відновлення після часткового збою.

## MongoDB та Docker Compose

`docker-compose.yml` запускає поруч із PostgreSQL контейнер `mongo:7.0` на `localhost:27017` і зберігає дані у власному volume `sneaker_store_mongo_data`. URI можна змінити змінною `MONGODB_URI`; типове значення — `mongodb://localhost:27017/sneaker_reviews`. Spring Boot підключає `spring-boot-starter-data-mongodb`.

У MongoDB зберігається колекція `sneaker_reviews`. Вона створюється MongoDB автоматично під час першого запису документа; Liquibase-міграції для цієї документної колекції не потрібні (Liquibase у проєкті керує реляційною схемою PostgreSQL). `SneakerReviewMongoRepository` наслідує `MongoRepository<SneakerReviewDocument, String>`, отримує повний CRUD і містить похідний метод `findAllBySneakerIdOrderByCreatedAtDesc`.

Запуск обох БД:

```powershell
docker compose up -d postgres mongo
docker compose ps
```

Перевірка MongoDB:

```powershell
docker compose exec mongo mongosh --quiet --eval "db.adminCommand('ping')"
```

## API відгуків

Підресурс `/api/sneakers/{sneakerId}/reviews` підтримує створення відгуку (`POST`, 201) і перегляд списку (`GET`, 200). Видалення виконується через `DELETE /api/sneakers/{sneakerId}/reviews/{reviewId}` (204). Тіло запиту має поля `author`, `rating` (1–5) і `comment`. Якщо кросівок відсутній у PostgreSQL, створення повертає структуровану помилку 404 і документ у MongoDB не створюється. Список сортується за `createdAt` за спаданням.

Приклади запитів до відгуків наведені в [`requests.md`](requests.md).

## Тестування

- `SneakerServiceImplTest` — unit-тести Mockito для сервісу;
- `SneakerControllerTest` — `@WebMvcTest`, `MockMvc`, `jsonPath`;
- `SneakerJpaRepositoryTest` — `@DataJpaTest` + Testcontainers PostgreSQL 16; перевіряє міграцію full-text search, GIN, тригер, пошук за словами, AND-умову, `ts_rank` та фільтр.
- `SneakerPostgresIntegrationTest` — повний контекст застосунку, MockMvc та реальна PostgreSQL 16 у Testcontainers; перевіряє API, зокрема endpoint `/search`.
- `SneakerReviewServiceImplTest` — перевіряє, що перед роботою з Mongo сервіс перевіряє `sneakerId` у PostgreSQL, та що документи не видаляються через чужий підресурс.
- `SneakerReviewControllerTest` — перевіряє HTTP-підресурс відгуків, коди 201/200/204 і структуровані 400/404.
- `SneakerReviewMongoRepositoryTest` — `@DataMongoTest` + Testcontainers `MongoDBContainer` (`mongo:7.0`); перевіряє повний CRUD, пошук derived method за `sneakerId`, сортування за датою та видалення документів конкретного товару.

Перед кожним PostgreSQL- або Mongo-тестом відповідне сховище очищається, а сценарій готує власні записи. JPA-тести автоматично відкочуються після виконання; Mongo-тести явно викликають `deleteAll()` у `@BeforeEach`. Тести Testcontainers потребують Docker Engine і не мають трактуватися як пройдені, якщо контейнер не стартував.

Запуск тестів:

```powershell
.\mvnw.cmd test
```

Testcontainers потребує запущеного Docker Engine. Для підтвердження тестів обох сховищ необхідно, щоб `SneakerJpaRepositoryTest`, `SneakerPostgresIntegrationTest` і `SneakerReviewMongoRepositoryTest` виконалися, а не були `skipped`. Див. [`TEST_REPORT.md`](TEST_REPORT.md).

## Документи

- [`REPORT.md`](REPORT.md) — звіт про PostgreSQL, Liquibase, пагінацію та тести;
- [`TEST_REPORT.md`](TEST_REPORT.md) — тестові сценарії та обмеження;
- [`requests.md`](requests.md) — curl-приклади;
- [`DATABASE_SETUP_WINDOWS.md`](DATABASE_SETUP_WINDOWS.md) — налаштування PostgreSQL, MongoDB та Docker на Windows.
