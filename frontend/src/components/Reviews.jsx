import { useEffect, useState } from 'react'
import { deleteReview, fetchReviews } from '../api.js'
import ReviewFormModal from './ReviewFormModal.jsx'

// Список відгуків для конкретної пари.
export default function Reviews({ sneakerId }) {
  const [reviews, setReviews] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [showForm, setShowForm] = useState(false)

  async function loadReviews() {
    setError('')
    try {
      const data = await fetchReviews(sneakerId)
      setReviews(Array.isArray(data) ? data : [])
    } catch (e) {
      setError(e.message)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    setLoading(true)
    loadReviews()
    // loadReviews використовує тільки sneakerId з поточного ефекту.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [sneakerId])

  async function removeReview(reviewId) {
    const confirmed = window.confirm('Видалити цей відгук?')
    if (!confirmed) return

    try {
      await deleteReview(sneakerId, reviewId)
      loadReviews()
    } catch (e) {
      setError(e.message)
    }
  }

  const averageRating = reviews.length
    ? (reviews.reduce((sum, review) => sum + Number(review.rating || 0), 0) / reviews.length).toFixed(1)
    : null

  return (
    <section className="reviews-section">
      <div className="reviews-heading">
        <div>
          <p className="eyebrow">ВРАЖЕННЯ ПОКУПЦІВ</p>
          <h2>Відгуки {averageRating && <span className="rating-summary">★ {averageRating} / 5 · {reviews.length}</span>}</h2>
        </div>
        <button className="button button-primary" onClick={() => setShowForm(true)}>＋ Додати відгук</button>
      </div>

      {error && <p className="error-message">{error}</p>}
      {loading ? (
        <p className="muted">Завантаження відгуків…</p>
      ) : reviews.length === 0 ? (
        <p className="empty-state">Поки що відгуків немає. Можеш залишити перший.</p>
      ) : (
        <div className="review-list">
          {reviews.map((review) => (
            <article className="review-card" key={review.id}>
              <div className="review-topline">
                <strong>{review.author}</strong>
                <span className="review-stars">{'★'.repeat(Math.max(0, Math.min(5, Number(review.rating) || 0)))}{'☆'.repeat(5 - Math.max(0, Math.min(5, Number(review.rating) || 0)))}</span>
              </div>
              <p>{review.comment}</p>
              <div className="review-bottomline">
                <time>{formatDate(review.createdAt)}</time>
                {review.id && (
                  <button className="text-button" onClick={() => removeReview(review.id)}>Видалити</button>
                )}
              </div>
            </article>
          ))}
        </div>
      )}

      {showForm && (
        <ReviewFormModal
          sneakerId={sneakerId}
          onClose={() => setShowForm(false)}
          onSaved={() => { setShowForm(false); loadReviews() }}
        />
      )}
    </section>
  )
}

function formatDate(value) {
  if (!value) return ''
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return ''
  return date.toLocaleDateString('uk-UA', { year: 'numeric', month: 'long', day: 'numeric' })
}
