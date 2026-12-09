import { Link } from 'react-router-dom'

// Сітка карток використовується на головній сторінці та в категоріях.
export default function SneakerGrid({ sneakers, onDelete }) {
  if (!sneakers || sneakers.length === 0) {
    return <div className="empty-state">Кросівок не знайдено.</div>
  }

  return (
    <div className="sneaker-grid">
      {sneakers.map((sneaker) => (
        <article className="sneaker-card" key={sneaker.id}>
          <Link to={`/sneakers/${sneaker.id}`} className="sneaker-card-link">
            <div className="sneaker-card-image">
              {sneaker.coverUrl ? (
                <img src={sneaker.coverUrl} alt={`${sneaker.brand} ${sneaker.model}`} loading="lazy" />
              ) : (
                <span className="image-placeholder">👟</span>
              )}
            </div>

            <div className="sneaker-card-content">
              <p className="sneaker-brand">{sneaker.brand || 'Бренд не вказано'}</p>
              <h3>{sneaker.model || 'Модель без назви'}</h3>
              <p className="sneaker-card-meta">
                {sneaker.category || 'Без категорії'} · Розмір {sneaker.size ?? '—'}
              </p>
              <p className="sneaker-card-price">{formatPrice(sneaker.price)} грн</p>
            </div>
          </Link>

          {onDelete && (
            <button className="delete-button" onClick={() => onDelete(sneaker.id)}>
              Видалити
            </button>
          )}
        </article>
      ))}
    </div>
  )
}

export function formatPrice(price) {
  if (price === null || price === undefined || price === '') return '—'
  return Number(price).toLocaleString('uk-UA', { maximumFractionDigits: 2 })
}
