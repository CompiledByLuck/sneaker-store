# Звіт про виконання — PostgreSQL, Liquibase, пагінація та Testcontainers

## 1. Мета роботи

CRUD API магазину спортивного взуття переведено зі сховища в оперативній пам'яті на PostgreSQL. Додано контрольоване створення схеми/стартових даних, пагінований та сортований перелік і інтеграційні тести з реальною PostgreSQL у Testcontainers.

## 2. Перехід на PostgreSQL та DIP

- Доменна модель `Sneaker` залишилася окремим record без JPA-анотацій.
- `SneakerServiceImpl` продовжує залежати від абстракції `SneakerRepository`.
- In-memory реалізацію та `SneakerSeeder` вилучено з runtime-проєкту.
- Додано `SneakerEntity` — JPA-представлення таблиці `sneakers`.
- Додано `SneakerJpaRepository` на базі Spring Data JPA.
- Додано `PostgresSneakerRepository`, який реалізує `SneakerRepository` і перетворює JPA-сутності на доменні об'єкти.

Таким чином, операції сховища реалізовано в окремому адаптері; сервіс і контролер не залежать від PostgreSQL/JPA API. Список URL у полі `images` серіалізується у JSON і зберігається в стовпці `TEXT` за допомогою `StringListJsonConverter`.

## 3. Liquibase та Hibernate

Файл `src/main/resources/db/changelog/db.changelog-master.xml` містить три changeset:

1. `001-create-sneakers-table` — `createTable` з первинним ключем та полями предметної області.
2. `002-seed-sneakers` — 20 операцій `insert` для стартових кросівок.
3. `003-add-sneakers-full-text-search` — додає `search_vector tsvector`, функцію та тригер оновлення, заповнює вектор для наявних записів і створює GIN-індекс.

У `application.properties` задано адресу PostgreSQL, Liquibase changelog та `spring.jpa.hibernate.ddl-auto=validate`. Hibernate тільки звіряє JPA-модель із наявною схемою; таблиці створює Liquibase. `docker-compose.yml` запускає PostgreSQL 16, БД `sneaker_store`, користувача `sneaker` на порту 5432.

## 4. Пагінація, сортування, фільтр

Додано `GET /api/sneakers/page?page=&size=&sort=` з опційним параметром `category`.

- `page` починається з 0;
- `size` за замовчуванням 10, допустиме значення 1–100;
- `sort` задається у форматі `field,asc` або `field,desc`;
- сортування дозволено за `id`, `brand`, `model`, `size`, `price`, `color`, `gender`, `category`, `season`;
- категорійний фільтр застосовується до запиту з пагінацією.

Створено `PageDto<T>` поверх Spring Data `Page<T>`. Відповідь містить картки та `page`, `size`, `numberOfElements`, `totalElements`, `totalPages`, `first`, `last`, `empty`, `sort`. Некоректні значення параметрів повертають структуровану помилку 400.

У `requests.md` додано запити для `page=0` і `page=1`, сортування за ціною та фільтрації.

## 5. Повнотекстовий пошук PostgreSQL

Додано `GET /api/sneakers/search?q=...`. Сервіс перевіряє, що `q` не порожній і не перевищує 200 символів, передає нормалізований запит через інтерфейс `SneakerRepository`, а результат перетворює на `SneakerCardDto`.

У Liquibase changeset `003-add-sneakers-full-text-search`:

- додається стовпець `search_vector` типу `tsvector`;
- створюється trigger function `sneakers_search_vector_refresh()` та тригер `sneakers_search_vector_trigger` для INSERT/UPDATE;
- вектор формує лексеми з `brand`, `model`, `category`, `color`, `gender`, `material`, `season`, `sole_material`, `description`;
- поля мають ваги A–D: бренд і модель — A, категорія та колір — B, гендер/матеріал/сезон/підошва — C, опис — D;
- запускається backfill для 20 seed-записів, після чого `search_vector` стає NOT NULL;
- створюється GIN-індекс `idx_sneakers_search_vector`.

Використовується PostgreSQL text-search configuration `simple`: токени нормалізуються до нижнього регістру без мовної стемінг-обробки. Репозиторій виконує native query з `search_vector @@ plainto_tsquery('simple', :query)` та `ORDER BY ts_rank(...) DESC, id ASC`. `plainto_tsquery` поєднує слова запиту через AND. Пошук працює за токенами, а не за довільними підрядками.

Поточний фільтр `category` збережено; він доступний для `/page` через похідний Spring Data метод `findAllByCategoryIgnoreCase`.

## 6. Тести репозиторію та інтеграційні сценарії

Додано `SneakerJpaRepositoryTest` з `@DataJpaTest`, `@AutoConfigureTestDatabase(replace = NONE)` та Testcontainers `PostgreSQLContainer` 16. Тести підключаються до реального PostgreSQL, а не до H2 чи іншої вбудованої БД. Liquibase запускається на чистій БД, Hibernate працює в режимі `ddl-auto=validate`.

Перед кожним тестом тестова таблиця очищається (`deleteAllInBatch()` + flush), а тест створює власні записи. Перевіряються:

- створення стовпця `tsvector`, GIN-індексу та trigger;
- пошук за повним словом і відсутність підрядкового збігу;
- AND-умова для кількох пошукових слів;
- порядок результатів за `ts_rank`;
- фільтр категорії без урахування регістру разом із пагінацією.

`SneakerPostgresIntegrationTest` додатково перевіряє endpoint `/search` через MockMvc і повний контекст застосунку.

## 7. Тести з реальною PostgreSQL

Додано `SneakerPostgresIntegrationTest` на `@SpringBootTest`, `MockMvc` і Testcontainers `PostgreSQLContainer` (`postgres:16-alpine`). Підключення до тимчасової БД налаштовується через `@DynamicPropertySource`.

Перед кожним тестом виконується `deleteAllInBatch()`. Кожний тест готує власні дані. Перевіряються:

- створення таблиці й 20 початкових записів Liquibase;
- перша сторінка з 10 товарів і метаданими;
- друга сторінка з рештою товарів;
- сортування за ціною та фільтрація за категорією;
- CRUD цикл у реальній PostgreSQL;
- структуровані 400 для неправильних параметрів пагінації/сортування.

Контейнер тестів окремий від локальної БД Docker Compose. У `SneakerPostgresIntegrationTest` збережено режим `disabledWithoutDocker = true`, тому цей клас пропускається без Docker; новий `SneakerJpaRepositoryTest` не вимикається без Docker і потребує запущеного Docker Engine. Пропущені тести не прирівнюються до проходження.

## 8. Створені та змінені файли

**Додано:** `SneakerEntity`, `StringListJsonConverter`, `SneakerJpaRepository` із native full-text query, `PostgresSneakerRepository`, `PageDto`, Liquibase changelog із повнотекстовою міграцією, `docker-compose.yml`, `DATABASE_SETUP_WINDOWS.md`, `SneakerPostgresIntegrationTest`, `SneakerJpaRepositoryTest`.

**Змінено:** `pom.xml`, `application.properties`, `SneakerRepository`, `SneakerService`, `SneakerServiceImpl`, `SneakerController`, `GlobalExceptionHandler`, unit/MVC/інтеграційні тести, `README.md`, `requests.md`, `TEST_REPORT.md`.

**Вилучено:** `InMemorySneakerRepository` і `SneakerSeeder`, оскільки збереження та стартове наповнення тепер виконують PostgreSQL adapter і Liquibase.


## 10. Перевірка та обмеження середовища

Статично перевірено структуру проєкту, XML-синтаксис Liquibase, наявність `createTable` та 20 `insert`, `ddl-auto=validate`, Docker Compose, залежності Testcontainers і приклади двох сторінок у `requests.md`.

Після встановлення Docker Desktop та запуску Docker Engine у Windows виконайте в корені проєкту:

```powershell
.\mvnw.cmd test
```
