import { useEffect, useMemo, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { fetchSneakers, searchSneakers } from '../api.js'
import Header from '../components/Header.jsx'
import SneakerGrid from '../components/SneakerGrid.jsx'
import SneakerFormModal from '../components/SneakerFormModal.jsx'

export default function HomePage() {
  const navigate = useNavigate()
  const [sneakers, setSneakers] = useState([])
  const [categories, setCategories] = useState([])
  const [query, setQuery] = useState('')
  const [searchResults, setSearchResults] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [showForm, setShowForm] = useState(false)

  async function loadSneakers() {
    setError('')
    setLoading(true)

    try {
      const data = await fetchSneakers()
      const list = Array.isArray(data) ? data : []
      setSneakers(list)

      // Категорії беремо з реальних товарів, тому окремий endpoint не потрібен.
      const uniqueCategories = [...new Set(list.map((item) => item.category).filter(Boolean))]
      setCategories(uniqueCategories.sort())
    } catch (e) {
      setError(e.message)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    loadSneakers()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  async function submitSearch(event) {
    event.preventDefault()
    const text = query.trim()

    if (!text) {
      setSearchResults(null)
      return
    }

    setError('')
    setLoading(true)

    try {
      const data = await searchSneakers(text)
      setSearchResults(Array.isArray(data) ? data : [])
    } catch (e) {
      setError(e.message)
      setSearchResults([])
    } finally {
      setLoading(false)
    }
  }

  function clearSearch() {
    setQuery('')
    setSearchResults(null)
  }

  const visibleSneakers = useMemo(() => searchResults === null ? sneakers : searchResults, [sneakers, searchResults])

  return (
    <>
      <Header onAdd={() => setShowForm(true)} />

      <main className="container page-content">
        <section className="hero">
          <div className="hero-copy">
            <p className="eyebrow">SNEAKER STORE · КАТАЛОГ</p>
            <h1>Знайди свою наступну пару.</h1>
            <p>Спортивне взуття для бігу, міста та нових маршрутів.</p>
            <button className="button button-dark" onClick={() => document.getElementById('catalog')?.scrollIntoView({ behavior: 'smooth' })}>
              Переглянути каталог <span aria-hidden="true">↓</span>
            </button>
          </div>
          <div className="hero-shape" aria-hidden="true">
            <span className="hero-shoe">👟</span>
            <span className="hero-circle hero-circle-one" />
            <span className="hero-circle hero-circle-two" />
          </div>
        </section>

        <section className="categories-section">
          <div className="section-heading">
            <div>
              <p className="eyebrow">ОБИРАЙ ЗА ПРИЗНАЧЕННЯМ</p>
              <h2>Категорії</h2>
            </div>
          </div>

          {categories.length > 0 ? (
            <div className="category-list">
              {categories.map((category, index) => (
                <button
                  className={`category-tile category-tile-${index % 3}`}
                  key={category}
                  onClick={() => navigate(`/category/${encodeURIComponent(category)}`)}
                >
                  <span className="category-icon">{categoryIcon(category)}</span>
                  <span>{category}</span>
                  <span className="category-arrow">↗</span>
                </button>
              ))}
            </div>
          ) : (
            <p className="muted">Категорії з’являться після завантаження каталогу.</p>
          )}
        </section>

        <section className="catalog-section" id="catalog">
          <div className="section-heading catalog-heading">
            <div>
              <p className="eyebrow">ЗНАЙДИ СВОЮ ПАРУ</p>
              <h2>{searchResults === null ? 'Каталог кросівок' : `Результати: ${query}`}</h2>
            </div>
            <span className="result-count">{visibleSneakers.length} моделей</span>
          </div>

          <form className="search-form" onSubmit={submitSearch}>
            <span className="search-icon" aria-hidden="true">⌕</span>
            <input
              value={query}
              onChange={(event) => setQuery(event.target.value)}
              placeholder="Пошук за брендом, моделлю, кольором…"
              aria-label="Пошук кросівок"
            />
            {searchResults !== null && (
              <button type="button" className="button button-light" onClick={clearSearch}>Очистити</button>
            )}
            <button className="button button-primary" type="submit">Знайти</button>
          </form>

          {error && <p className="error-message">{error}</p>}
          {loading ? <p className="muted">Завантаження каталогу…</p> : <SneakerGrid sneakers={visibleSneakers} />}
        </section>

        <footer className="site-footer">
          <Link to="/">Sneaker Store</Link>
          <span>Навчальний інтерфейс на React + Spring Boot</span>
        </footer>
      </main>

      {showForm && (
        <SneakerFormModal
          onClose={() => setShowForm(false)}
          onSaved={() => { setShowForm(false); clearSearch(); loadSneakers() }}
        />
      )}
    </>
  )
}

function categoryIcon(category) {
  const value = category.toLowerCase()
  if (value.includes('біг')) return '🏃'
  if (value.includes('трейл')) return '⛰'
  return '👟'
}
