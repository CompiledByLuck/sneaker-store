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

Файл `src/main/resources/db/changelog/db.changelog-master.xml` містить два changeset:

1. `001-create-sneakers-table` — `createTable` з первинним ключем та полями предметної області.
2. `002-seed-sneakers` — 20 операцій `insert` для стартових кросівок.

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

## 5. Тести з реальною PostgreSQL

Додано `SneakerPostgresIntegrationTest` на `@SpringBootTest`, `MockMvc` і Testcontainers `PostgreSQLContainer` (`postgres:16-alpine`). Підключення до тимчасової БД налаштовується через `@DynamicPropertySource`.

Перед кожним тестом виконується `deleteAllInBatch()`. Кожний тест готує власні дані. Перевіряються:

- створення таблиці й 20 початкових записів Liquibase;
- перша сторінка з 10 товарів і метаданими;
- друга сторінка з рештою товарів;
- сортування за ціною та фільтрація за категорією;
- CRUD цикл у реальній PostgreSQL;
- структуровані 400 для неправильних параметрів пагінації/сортування.

Контейнер тестів окремий від локальної БД Docker Compose. Якщо Docker Engine недоступний, Testcontainers-клас пропускається; такий пропуск не прирівнюється до проходження інтеграційних тестів.

## 6. Створені та змінені файли

**Додано:** `SneakerEntity`, `StringListJsonConverter`, `SneakerJpaRepository`, `PostgresSneakerRepository`, `PageDto`, Liquibase changelog, `docker-compose.yml`, `SneakerPostgresIntegrationTest`.

**Змінено:** `pom.xml`, `application.properties`, `SneakerRepository`, `SneakerService`, `SneakerServiceImpl`, `SneakerController`, `GlobalExceptionHandler`, unit/MVC-тести, `README.md`, `requests.md`, `TEST_REPORT.md`.

**Вилучено:** `InMemorySneakerRepository` і `SneakerSeeder`, оскільки збереження та стартове наповнення тепер виконують PostgreSQL adapter і Liquibase.

## 7. Локальне встановлення БД

Додано `DATABASE_SETUP_WINDOWS.md` з двома варіантами: Docker Desktop + Docker Compose (рекомендовано, також потрібен для Testcontainers) або встановлення PostgreSQL без Docker для запуску API. Окремо вказано, що локальний PostgreSQL не замінює Docker Engine для інтеграційних тестів Testcontainers.

## 8. Перевірка та обмеження середовища

Статично перевірено структуру проєкту, XML-синтаксис Liquibase, наявність `createTable` та 20 `insert`, `ddl-auto=validate`, Docker Compose, залежності Testcontainers і приклади двох сторінок у `requests.md`.

Після встановлення Docker Desktop та запуску Docker Engine у Windows виконайте в корені проєкту:

```powershell
.\mvnw.cmd test
```
