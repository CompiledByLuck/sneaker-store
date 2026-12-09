import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { fetchSneaker } from '../api.js'
import Header from '../components/Header.jsx'
import Lightbox from '../components/Lightbox.jsx'
import Reviews from '../components/Reviews.jsx'
import SneakerFormModal from '../components/SneakerFormModal.jsx'
import { formatPrice } from '../components/SneakerGrid.jsx'

export default function SneakerDetailPage() {
  const { id } = useParams()
  const [sneaker, setSneaker] = useState(null)
  const [activeImage, setActiveImage] = useState('')
  const [showLightbox, setShowLightbox] = useState(false)
  const [showForm, setShowForm] = useState(false)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  async function loadSneaker() {
    setLoading(true)
    setError('')

    try {
      const data = await fetchSneaker(id)
      setSneaker(data)
      const firstImage = data.coverUrl || (data.images && data.images[0]) || ''
      setActiveImage(firstImage)
    } catch (e) {
      setError(e.message)
      setSneaker(null)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    loadSneaker()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [id])

  const images = sneaker
    ? [...new Set([sneaker.coverUrl, ...(sneaker.images || [])].filter(Boolean))]
    : []

  return (
    <>
      <Header />
      <main className="container page-content">
        <Link to="/" className="back-link">← До каталогу</Link>

        {loading ? (
          <p className="muted">Завантаження товару…</p>
        ) : error ? (
          <div className="empty-state error-state">{error}</div>
        ) : sneaker && (
          <>
            <div className="detail-layout">
              <section className="product-gallery">
                <button className="gallery-main" onClick={() => activeImage && setShowLightbox(true)} title="Збільшити фото">
                  {activeImage ? <img src={activeImage} alt={`${sneaker.brand} ${sneaker.model}`} /> : <span className="image-placeholder">👟</span>}
                </button>

                {images.length > 1 && (
                  <div className="thumbnail-list">
                    {images.map((image) => (
                      <button
                        className={`thumbnail ${activeImage === image ? 'thumbnail-active' : ''}`}
                        key={image}
                        onClick={() => setActiveImage(image)}
                      >
                        <img src={image} alt="Мініатюра кросівок" />
                      </button>
                    ))}
                  </div>
                )}
              </section>

              <section className="product-detail-info">
                <p className="eyebrow">{sneaker.category || 'КРОСІВКИ'}</p>
                <div className="detail-title-row">
                  <div>
                    <p className="detail-brand">{sneaker.brand}</p>
                    <h1>{sneaker.model}</h1>
                  </div>
                  <button className="icon-button" onClick={() => setShowForm(true)} title="Редагувати товар">✎</button>
                </div>

                <p className="detail-price">{formatPrice(sneaker.price)} грн</p>
                <p className="detail-description">{sneaker.description || 'Опис для цієї моделі ще не додано.'}</p>

                <div className="detail-pills">
                  <span>Розмір {sneaker.size}</span>
                  {sneaker.color && <span>{sneaker.color}</span>}
                  {sneaker.gender && <span>{sneaker.gender}</span>}
                </div>

                <h2 className="specs-title">Характеристики</h2>
                <table className="specs-table">
                  <tbody>
                    <SpecRow label="Бренд" value={sneaker.brand} />
                    <SpecRow label="Модель" value={sneaker.model} />
                    <SpecRow label="Розмір" value={sneaker.size} />
                    <SpecRow label="Колір" value={sneaker.color} />
                    <SpecRow label="Для кого" value={sneaker.gender} />
                    <SpecRow label="Категорія" value={sneaker.category} />
                    <SpecRow label="Матеріал" value={sneaker.material} />
                    <SpecRow label="Сезон" value={sneaker.season} />
                    <SpecRow label="Матеріал підошви" value={sneaker.soleMaterial} />
                    <SpecRow label="Водонепроникність" value={sneaker.waterproof ? 'Так' : 'Ні'} />
                  </tbody>
                </table>
              </section>
            </div>

            <Reviews sneakerId={sneaker.id} />
          </>
        )}
      </main>

      {showLightbox && activeImage && (
        <Lightbox src={activeImage} alt={`${sneaker?.brand || ''} ${sneaker?.model || ''}`} onClose={() => setShowLightbox(false)} />
      )}

      {showForm && sneaker && (
        <SneakerFormModal
          sneakerId={sneaker.id}
          onClose={() => setShowForm(false)}
          onSaved={() => { setShowForm(false); loadSneaker() }}
        />
      )}
    </>
  )
}

function SpecRow({ label, value }) {
  if (value === null || value === undefined || value === '') return null

  return (
    <tr>
      <td>{label}</td>
      <td>{String(value)}</td>
    </tr>
  )
}
