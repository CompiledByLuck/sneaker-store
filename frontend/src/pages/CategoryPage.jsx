import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { deleteSneaker, fetchSneakersPage } from '../api.js'
import Header from '../components/Header.jsx'
import SneakerGrid from '../components/SneakerGrid.jsx'
import SneakerFormModal from '../components/SneakerFormModal.jsx'

const PAGE_SIZE = 8

export default function CategoryPage() {
  const { name } = useParams()
  const category = name

  const [sneakers, setSneakers] = useState([])
  const [page, setPage] = useState(0)
  const [totalPages, setTotalPages] = useState(0)
  const [totalElements, setTotalElements] = useState(0)
  const [sort, setSort] = useState('id,asc')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [formSneakerId, setFormSneakerId] = useState(null)
  const [showForm, setShowForm] = useState(false)

  async function loadPage(pageNumber = page, sortValue = sort) {
    setLoading(true)
    setError('')

    try {
      const data = await fetchSneakersPage({
        page: pageNumber,
        size: PAGE_SIZE,
        sort: sortValue,
        category,
      })
      setSneakers(data.content || [])
      setTotalPages(data.totalPages || 0)
      setTotalElements(data.totalElements || 0)
      setPage(pageNumber)
    } catch (e) {
      setError(e.message)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    loadPage(0, sort)
    // Перезавантажуємо першу сторінку при переході в іншу категорію.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [category])

  function changeSort(event) {
    const value = event.target.value
    setSort(value)
    loadPage(0, value)
  }

  async function removeSneaker(id) {
    const confirmed = window.confirm('Видалити цю пару з каталогу?')
    if (!confirmed) return

    try {
      await deleteSneaker(id)
      loadPage(0, sort)
    } catch (e) {
      setError(e.message)
    }
  }

  function openCreateForm() {
    setFormSneakerId(null)
    setShowForm(true)
  }

  return (
    <>
      <Header onAdd={openCreateForm} />
      <main className="container page-content">
        <Link to="/" className="back-link">← На головну</Link>

        <div className="section-heading category-heading">
          <div>
            <p className="eyebrow">КАТЕГОРІЯ</p>
            <h1>{category}</h1>
          </div>
          <span className="result-count">{totalElements} моделей</span>
        </div>

        <div className="toolbar">
          <label className="sort-control">
            Сортувати:
            <select value={sort} onChange={changeSort}>
              <option value="id,asc">За замовчуванням</option>
              <option value="price,asc">Ціна: від дешевих</option>
              <option value="price,desc">Ціна: від дорогих</option>
              <option value="brand,asc">Бренд: А–Я</option>
              <option value="size,asc">Розмір: за зростанням</option>
            </select>
          </label>
        </div>

        {error && <p className="error-message">{error}</p>}
        {loading ? <p className="muted">Завантаження товарів…</p> : <SneakerGrid sneakers={sneakers} onDelete={removeSneaker} />}

        {totalPages > 1 && (
          <div className="pagination">
            <button className="button button-light" disabled={page === 0} onClick={() => loadPage(page - 1)}>
              ← Попередня
            </button>
            <span>Сторінка {page + 1} з {totalPages}</span>
            <button className="button button-light" disabled={page >= totalPages - 1} onClick={() => loadPage(page + 1)}>
              Наступна →
            </button>
          </div>
        )}
      </main>

      {showForm && (
        <SneakerFormModal
          sneakerId={formSneakerId}
          onClose={() => setShowForm(false)}
          onSaved={() => { setShowForm(false); loadPage(0, sort) }}
        />
      )}
    </>
  )
}
