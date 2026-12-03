# Приклади HTTP-запитів — Sneaker Store (PostgreSQL)

Backend має бути запущений на `http://localhost:8080`, а PostgreSQL — доступний на порту `5432`.
Початкові 20 записів створюються Liquibase під час першого запуску на чистій базі.

## 1. Отримати всі картки (без пагінації)

```bash
curl -s http://localhost:8080/api/sneakers
```

## 2. Пагінація — перша сторінка

```bash
curl -s "http://localhost:8080/api/sneakers/page?page=0&size=10&sort=id,asc" | jq
```

Приклад структури відповіді (скорочено):

```json
{
  "content": [
    {
      "id": 1,
      "brand": "Adidas",
      "model": "Ultraboost Light",
      "size": 42,
      "price": 5299.00,
      "color": "Чорний / білий",
      "category": "Бігові",
      "coverUrl": "/images/adidas-ultraboost.svg"
    }
  ],
  "page": 0,
  "size": 10,
  "numberOfElements": 10,
  "totalElements": 20,
  "totalPages": 2,
  "first": true,
  "last": false,
  "empty": false,
  "sort": "id,asc"
}
```

## 3. Пагінація — друга сторінка

```bash
curl -s "http://localhost:8080/api/sneakers/page?page=1&size=10&sort=id,asc" | jq
```

Очікувано: `page` дорівнює `1`, `totalElements` — `20`, `totalPages` — `2`, на сторінці 10 карток, `first` — `false`, `last` — `true`.

## 4. Сортування за ціною за спаданням

```bash
curl -s "http://localhost:8080/api/sneakers/page?page=0&size=5&sort=price,desc" | jq
```

Підтримувані поля сортування: `id`, `brand`, `model`, `size`, `price`, `color`, `gender`, `category`, `season`.
Напрямок: `asc` або `desc`. Значення за замовчуванням — `id,asc`. Максимальний `size` — 100.

## 5. Фільтр категорії разом із пагінацією

```bash
curl -s "http://localhost:8080/api/sneakers/page?page=0&size=5&sort=brand,asc&category=Бігові" | jq
```

Категорія порівнюється без урахування регістру.

## 6. Повнотекстовий пошук

Пошук за одним словом (наприклад, модель або бренд):

```bash
curl -sG --data-urlencode "q=ultraboost" http://localhost:8080/api/sneakers/search | jq
```

Пошук за кількома словами. Усі слова мають бути присутні в текстових полях одного товару (логічне AND). Наприклад, пошук Adidas у категорії «Бігові»:

```bash
curl -sG --data-urlencode "q=adidas бігові" http://localhost:8080/api/sneakers/search | jq
```

Пошук не є підрядковим: `boost` не знайде токен `ultraboost`, але `ultraboost` знайде його:

```bash
curl -sG --data-urlencode "q=boost" http://localhost:8080/api/sneakers/search | jq
curl -sG --data-urlencode "q=ultraboost" http://localhost:8080/api/sneakers/search | jq
```

Результати повертаються як масив карток і впорядковуються за релевантністю `ts_rank` за спаданням. Якщо збігів немає, повертається порожній масив `[]`. Параметр `q` обов'язковий, не може бути порожнім і має довжину до 200 символів.

## 7. Отримати один товар

```bash
curl -s http://localhost:8080/api/sneakers/1 | jq
```

## 8. Створити товар (201 Created)

```bash
curl -i -X POST http://localhost:8080/api/sneakers \
  -H "Content-Type: application/json" \
  -d '{
    "brand":"On Running",
    "model":"Cloudrunner 2",
    "size":43,
    "price":5999.00,
    "color":"Чорний",
    "gender":"Унісекс",
    "category":"Бігові",
    "material":"Текстиль",
    "season":"Демісезон",
    "soleMaterial":"Гума",
    "waterproof":false,
    "coverUrl":"/images/adidas-ultraboost.svg",
    "images":["/images/adidas-ultraboost.svg"],
    "description":"Кросівки для щоденних тренувань."
  }'
```

## 9. Оновити товар (200 OK)

```bash
curl -i -X PUT http://localhost:8080/api/sneakers/1 \
  -H "Content-Type: application/json" \
  -d '{
    "brand":"Adidas",
    "model":"Ultraboost Light Updated",
    "size":42,
    "price":5499.00,
    "color":"Чорний / білий",
    "gender":"Унісекс",
    "category":"Бігові",
    "material":"Текстиль Primeknit",
    "season":"Демісезон",
    "soleMaterial":"Continental Rubber",
    "waterproof":false,
    "coverUrl":"/images/adidas-ultraboost.svg",
    "images":["/images/adidas-ultraboost.svg","/images/adidas-ultraboost-detail.svg"],
    "description":"Оновлений опис моделі."
  }'
```

## 10. Видалити товар (204 No Content)

```bash
curl -i -X DELETE http://localhost:8080/api/sneakers/2
```

## 11. Перевірити помилку 404

```bash
curl -i http://localhost:8080/api/sneakers/999999
```

Очікувано: `404 Not Found` та структуроване тіло `ApiErrorResponse`.

## 12. Перевірити помилку 400 для параметрів сторінки

```bash
curl -i "http://localhost:8080/api/sneakers/page?page=-1&size=10&sort=id,asc"
curl -i "http://localhost:8080/api/sneakers/page?page=0&size=10&sort=unknown,desc"
```

Очікувано: `400 Bad Request` та єдина структура помилки.

## Windows PowerShell

У PowerShell використовуйте `curl.exe` замість псевдоніма `curl`. Приклади:

```powershell
curl.exe -s "http://localhost:8080/api/sneakers/page?page=0&size=10&sort=id,asc"
curl.exe -s "http://localhost:8080/api/sneakers/page?page=1&size=10&sort=id,asc"
```
