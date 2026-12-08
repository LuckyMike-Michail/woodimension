import { useState } from 'react'
import type { Navigate } from '../App'
import { ProductPreview } from '../components/ProductPreview'
import { PageHeader } from '../components/ui'
import { DESK_DECOR } from '../data/home'
import { availabilityOf, categories, categoryById, isStudioCategory, productPriceLabel, products, type Product } from '../data/catalogue'

export function Catalogue({ navigate, initial }: { navigate: Navigate; initial?: string }) {
  // Home's category chips open the Shop on one kind of product ("desk" is all the desk pieces).
  const [filter, setFilter] = useState(initial || 'all')
  const list = filter === 'all' ? products : filter === 'desk' ? products.filter((p) => DESK_DECOR.includes(p.category)) : products.filter((p) => p.category === filter)
  return (
    <div className="page">
      <PageHeader kicker="Shop" title="Objects with a little more feeling" copy="Every piece is personalised and made to order. Prices are indicative euro ranges; Woodimension confirms the final price." />
      <div className="chip-row" role="group" aria-label="Filter by product">
        <button className={filter === 'all' ? 'chip selected' : 'chip'} aria-pressed={filter === 'all'} onClick={() => setFilter('all')}>All</button>
        {categories.map((c) => <button key={c.id} className={filter === c.id ? 'chip selected' : 'chip'} aria-pressed={filter === c.id} onClick={() => setFilter(c.id)}>{c.shortName}</button>)}
      </div>
      <div className="product-grid">{list.map((p) => <ProductCard key={p.id} product={p} navigate={navigate} />)}</div>
    </div>
  )
}

export function ProductCard({ product, navigate }: { product: Product; navigate: Navigate }) {
  const category = categoryById(product.category)
  const designable = isStudioCategory(product.category)
  return (
    <article className="product-card">
      <ProductPreview category={product.category} caption={false} />
      <div className="product-copy">
        <div className="card-meta"><span className="tag forest">{availabilityOf(product).label}</span>{productPriceLabel(product, category) && <span className="price">{productPriceLabel(product, category)}</span>}</div>
        <h3>{product.name}</h3>
        <p>{product.tagline}</p>
        <div className="product-links">
          <button className="text-link" onClick={() => navigate(`product/${product.id}`)} aria-label={`See details of ${product.name}`}>See details →</button>
          {designable
            ? <button className="text-link" onClick={() => navigate(`studio/new/${product.category}`)}>Design this piece →</button>
            : <span className="muted-note">Not in Creative Studio yet</span>}
        </div>
      </div>
    </article>
  )
}
