import { useState } from 'react'
import { addReview } from '../api.js'

export default function ReviewFormModal({ sneakerId, onClose, onSaved }) {
  const [author, setAuthor] = useState('')
  const [rating, setRating] = useState(5)
  const [comment, setComment] = useState('')
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)

  async function submitReview(event) {
    event.preventDefault()
    setError('')

    if (!author.trim() || !comment.trim()) {
      setError('Вкажіть ім’я та текст відгуку.')
      return
    }

    setSaving(true)

    try {
      // Backend очікує саме поле comment.
      await addReview(sneakerId, {
        author: author.trim(),
        rating: Number(rating),
        comment: comment.trim(),
      })
      onSaved()
    } catch (e) {
      setError(e.message)
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className="modal-overlay" onMouseDown={onClose}>
      <section className="modal small-modal" onMouseDown={(event) => event.stopPropagation()}>
        <div className="modal-header">
          <div>
            <p className="eyebrow">ВАША ДУМКА</p>
            <h2>Залишити відгук</h2>
          </div>
          <button className="modal-close" onClick={onClose} aria-label="Закрити">×</button>
        </div>

        <form className="sneaker-form" onSubmit={submitReview}>
          <label>
            Ваше ім’я
            <input value={author} onChange={(event) => setAuthor(event.target.value)} required />
          </label>
          <label>
            Оцінка
            <select value={rating} onChange={(event) => setRating(event.target.value)}>
              <option value="5">5 — чудово</option>
              <option value="4">4 — добре</option>
              <option value="3">3 — нормально</option>
              <option value="2">2 — погано</option>
              <option value="1">1 — жахливо</option>
            </select>
          </label>
          <label>
            Відгук
            <textarea rows="4" value={comment} onChange={(event) => setComment(event.target.value)} required />
          </label>

          {error && <p className="error-message">{error}</p>}

          <div className="modal-actions">
            <button type="button" className="button button-light" onClick={onClose}>Скасувати</button>
            <button type="submit" className="button button-primary" disabled={saving}>
              {saving ? 'Надсилання…' : 'Опублікувати'}
            </button>
          </div>
        </form>
      </section>
    </div>
  )
}
