import React from 'react'
import ReactDOM from 'react-dom/client'
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import HomePage from './pages/HomePage.jsx'
import CategoryPage from './pages/CategoryPage.jsx'
import SneakerDetailPage from './pages/SneakerDetailPage.jsx'
import './styles.css'

// Маршрути інтерфейсу:
// /                   — головна сторінка та каталог;
// /category/:name     — товари вибраної категорії;
// /sneakers/:id       — детальна інформація про одну пару.
ReactDOM.createRoot(document.getElementById('root')).render(
  <React.StrictMode>
    <BrowserRouter>
      <Routes>
        <Route path="/" element={<HomePage />} />
        <Route path="/category/:name" element={<CategoryPage />} />
        <Route path="/sneakers/:id" element={<SneakerDetailPage />} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </BrowserRouter>
  </React.StrictMode>,
)
