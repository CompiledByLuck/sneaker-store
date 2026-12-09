import { useEffect, useState } from 'react'
import { createSneaker, fetchSneaker, updateSneaker } from '../api.js'

// Порожня форма для створення кросівок.
const emptyForm = {
  brand: '',
  model: '',
  size: '',
  price: '',
  color: '',
  gender: '',
  category: '',
  material: '',
  season: '',
  soleMaterial: '',
  waterproof: false,
  coverUrl: '',
  images: '',
  description: '',
}

// Одна форма для створення та редагування.
// Якщо передано sneakerId — завантажуємо товар і підставляємо його значення.
export default function SneakerFormModal({ sneakerId, onClose, onSaved }) {
  const [form, setForm] = useState(emptyForm)
  const [loading, setLoading] = useState(Boolean(sneakerId))
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')

  const isEditing = Boolean(sneakerId)

  useEffect(() => {
    if (!sneakerId) return

    fetchSneaker(sneakerId)
      .then((sneaker) => {
        setForm({
          ...emptyForm,
          ...sneaker,
          size: sneaker.size ?? '',
          price: sneaker.price ?? '',
          waterproof: Boolean(sneaker.waterproof),
          images: Array.isArray(sneaker.images) ? sneaker.images.join(', ') : '',
        })
      })
      .catch((e) => setError(e.message))
      .finally(() => setLoading(false))
  }, [sneakerId])

  // Закриваємо модальне вікно клавішею Escape.
  useEffect(() => {
    const handleKeyDown = (event) => {
      if (event.key === 'Escape') onClose()
    }

    document.addEventListener('keydown', handleKeyDown)
    return () => document.removeEventListener('keydown', handleKeyDown)
  }, [onClose])

  function changeField(event) {
    const { name, value, type, checked } = event.target
    setForm({ ...form, [name]: type === 'checkbox' ? checked : value })
  }

  async function submitForm(event) {
    event.preventDefault()
    setError('')

    const sneaker = {
      ...form,
      size: Number(form.size),
      price: Number(form.price),
      waterproof: Boolean(form.waterproof),
      images: form.images
        .split(',')
        .map((image) => image.trim())
        .filter(Boolean),
    }

    setSaving(true)

    try {
      if (isEditing) {
        await updateSneaker(sneakerId, sneaker)
      } else {
        await createSneaker(sneaker)
      }
      onSaved()
    } catch (e) {
      setError(e.message)
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className="modal-overlay" onMouseDown={onClose}>
      <section className="modal" onMouseDown={(event) => event.stopPropagation()}>
        <div className="modal-header">
          <div>
            <p className="eyebrow">КАТАЛОГ</p>
            <h2>{isEditing ? 'Редагувати кросівки' : 'Нова пара кросівок'}</h2>
          </div>
          <button className="modal-close" onClick={onClose} aria-label="Закрити">×</button>
        </div>

        {error && <p className="error-message">{error}</p>}

        {loading ? (
          <p>Завантаження даних…</p>
        ) : (
          <form className="sneaker-form" onSubmit={submitForm}>
            <div className="form-grid">
              <label>
                Бренд *
                <input name="brand" value={form.brand} onChange={changeField} required />
              </label>
              <label>
                Модель *
                <input name="model" value={form.model} onChange={changeField} required />
              </label>
              <label>
                Розмір *
                <input name="size" type="number" min="1" step="0.5" value={form.size} onChange={changeField} required />
              </label>
              <label>
                Ціна, грн *
                <input name="price" type="number" min="0" step="0.01" value={form.price} onChange={changeField} required />
              </label>
              <label>
                Колір
                <input name="color" value={form.color} onChange={changeField} />
              </label>
              <label>
                Для кого
                <input name="gender" value={form.gender} onChange={changeField} placeholder="Унісекс, чоловічі…" />
              </label>
              <label>
                Категорія
                <input name="category" value={form.category} onChange={changeField} placeholder="Бігові, Повсякденні…" />
              </label>
              <label>
                Сезон
                <input name="season" value={form.season} onChange={changeField} />
              </label>
              <label>
                Матеріал верху
                <input name="material" value={form.material} onChange={changeField} />
              </label>
              <label>
                Матеріал підошви
                <input name="soleMaterial" value={form.soleMaterial} onChange={changeField} />
              </label>
            </div>

            <label className="full-field">
              URL основного зображення
              <input name="coverUrl" value={form.coverUrl} onChange={changeField} placeholder="/images/sneaker-photo.jpg" />
            </label>
            <label className="full-field">
              Інші зображення (URL через кому)
              <input name="images" value={form.images} onChange={changeField} placeholder="/images/photo-2.jpg, /images/photo-3.jpg" />
            </label>
            <label className="full-field">
              Опис
              <textarea name="description" rows="3" value={form.description} onChange={changeField} />
            </label>
            <label className="checkbox-label">
              <input name="waterproof" type="checkbox" checked={form.waterproof} onChange={changeField} />
              Водонепроникні
            </label>

            <div className="modal-actions">
              <button type="button" className="button button-light" onClick={onClose}>Скасувати</button>
              <button type="submit" className="button button-primary" disabled={saving}>
                {saving ? 'Збереження…' : isEditing ? 'Зберегти зміни' : 'Додати кросівки'}
              </button>
            </div>
          </form>
        )}
      </section>
    </div>
  )
}
