// Усі HTTP-запити до Spring Boot зібрані в одному файлі.
// У компонентах React ми викликаємо ці функції, а не пишемо fetch напряму.

const API_URL = '/api/sneakers'

async function request(url, options = {}) {
  const response = await fetch(url, options)

  // DELETE повертає 204 No Content — у такій відповіді немає JSON.
  if (response.status === 204) {
    return null
  }

  if (!response.ok) {
    let message = `Помилка сервера: ${response.status}`

    // Spring Boot може повернути структуроване тіло ApiErrorResponse.
    try {
      const errorBody = await response.json()
      message = errorBody.message || errorBody.detail || errorBody.title || message
    } catch {
      // Якщо сервер не повернув JSON, залишаємо стандартне повідомлення.
    }

    throw new Error(message)
  }

  return response.json()
}

function jsonOptions(method, data) {
  return {
    method,
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(data),
  }
}

// Отримати всі картки каталогу.
export function fetchSneakers() {
  return request(API_URL)
}

// Отримати сторінку каталогу. category можна не передавати.
export function fetchSneakersPage({ page = 0, size = 10, sort = 'id,asc', category = '' } = {}) {
  const params = new URLSearchParams({ page, size, sort })

  if (category) {
    params.set('category', category)
  }

  return request(`${API_URL}/page?${params.toString()}`)
}

// Повнотекстовий пошук PostgreSQL.
export function searchSneakers(query) {
  const params = new URLSearchParams({ q: query })
  return request(`${API_URL}/search?${params.toString()}`)
}

// Деталі однієї пари.
export function fetchSneaker(id) {
  return request(`${API_URL}/${id}`)
}

// Створити нову пару.
export function createSneaker(sneaker) {
  return request(API_URL, jsonOptions('POST', sneaker))
}

// Повністю оновити дані пари.
export function updateSneaker(id, sneaker) {
  return request(`${API_URL}/${id}`, jsonOptions('PUT', sneaker))
}

// Видалити пару.
export function deleteSneaker(id) {
  return request(`${API_URL}/${id}`, { method: 'DELETE' })
}

// Відгуки зберігаються окремо в MongoDB.
export function fetchReviews(sneakerId) {
  return request(`${API_URL}/${sneakerId}/reviews`)
}

export function addReview(sneakerId, review) {
  return request(`${API_URL}/${sneakerId}/reviews`, jsonOptions('POST', review))
}

export function deleteReview(sneakerId, reviewId) {
  return request(`${API_URL}/${sneakerId}/reviews/${reviewId}`, { method: 'DELETE' })
}
