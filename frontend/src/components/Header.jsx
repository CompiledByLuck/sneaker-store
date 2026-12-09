import { Link } from 'react-router-dom'

// Спільна шапка сторінок. onAdd передається там, де доступне створення товару.
export default function Header({ onAdd }) {
  return (
    <header className="site-header">
      <div className="container header-inner">
        <Link to="/" className="brand">
          <span className="brand-mark">S</span>
          <span>SNEAKER STORE</span>
        </Link>

        <nav className="main-nav">
          <Link to="/">Каталог</Link>
        </nav>

        {onAdd && (
          <button className="button button-primary header-add" onClick={onAdd}>
            <span aria-hidden="true">＋</span> Додати пару
          </button>
        )}
      </div>
    </header>
  )
}
