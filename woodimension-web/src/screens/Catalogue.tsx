import { useEffect, useState, type ReactNode } from 'react'
import { createPortal } from 'react-dom'
import { applyFilter, activeCount, AVAILABILITY, EMPTY_FILTER, PRICE_BANDS, SHOP_WOODS, SORTS, toggle, type ShopFilter } from '../data/shopFilter'
import type { Navigate } from '../App'
import { ProductPreview } from '../components/ProductPreview'
import { PageHeader } from '../components/ui'
import { DESK_DECOR } from '../data/home'
import { availabilityOf, categoryById, isStudioCategory, productPriceLabel, products, type Product } from '../data/catalogue'

/**
 * The Shop, like the app's: every product, including the ones on their way, with a Filter sheet (product, price,
 * wood, availability, Creative Studio, order) and the choices shown as chips you can take off one by one.
 */
export function Catalogue({ navigate, initial }: { navigate: Navigate; initial?: string }) {
  // Home's category chips open the Shop on one kind of product ("desk" is all the desk pieces).
  const [filter, setFilter] = useState<ShopFilter>(() => ({
    ...EMPTY_FILTER,
    categories: initial === 'desk' ? [...DESK_DECOR] : initial && categoryById(initial) ? [initial] : [],
  }))
  const [open, setOpen] = useState(false)
  const min = (id: string) => categoryById(id)?.minPrice ?? 0
  const list = applyFilter(products, filter, min, (p) => isStudioCategory(p.category))
  const count = activeCount(filter)
  const chip = (label: string, remove: () => void) => (
    <button key={label} className="chip selected removable" onClick={remove} aria-label={`Remove ${label}`}>{label} <span aria-hidden="true">✕</span></button>
  )
  return (
    <div className="page shop-page">
      <PageHeader kicker="Shop" title="Objects with a little more feeling" copy="Every piece is personalised and made to order, including the ones still on their way. Prices are starting prices; Woodimension confirms the final price, and you pay when you collect." />
      <div className="shop-toolbar">
        <button className="chip filter-button" onClick={() => setOpen(true)} aria-haspopup="dialog">
          <svg viewBox="0 0 24 24" width="18" height="18" aria-hidden="true"><path d="M4 7h10M18 7h2M4 17h4M12 17h8" stroke="currentColor" strokeWidth="2" strokeLinecap="round" /><circle cx="16" cy="7" r="2" fill="none" stroke="currentColor" strokeWidth="2" /><circle cx="10" cy="17" r="2" fill="none" stroke="currentColor" strokeWidth="2" /></svg>
          {count ? `Filter (${count})` : 'Filter'}
        </button>
        {filter.sort !== 'featured' && chip(SORTS.find((s) => s.id === filter.sort)!.label, () => setFilter({ ...filter, sort: 'featured' }))}
        {filter.categories.map((c) => chip(categoryById(c)?.shortName ?? c, () => setFilter({ ...filter, categories: toggle(filter.categories, c) })))}
        {filter.prices.map((p) => chip(PRICE_BANDS.find((b) => b.id === p)!.label, () => setFilter({ ...filter, prices: toggle(filter.prices, p) })))}
        {filter.woods.map((w) => chip(SHOP_WOODS.find((x) => x.id === w)!.label, () => setFilter({ ...filter, woods: toggle(filter.woods, w) })))}
        {filter.availability.map((a) => chip(AVAILABILITY.find((x) => x.id === a)!.label, () => setFilter({ ...filter, availability: toggle(filter.availability, a) })))}
        {filter.studioOnly && chip('Design in Creative Studio', () => setFilter({ ...filter, studioOnly: false }))}
      </div>
      <p className="shop-count" aria-live="polite">{count ? `Showing ${list.length} of ${products.length} products` : `${products.length} products`}</p>
      {list.length === 0
        ? <div className="empty"><p>Nothing matches this filter.</p><button className="button tonal" onClick={() => setFilter({ ...EMPTY_FILTER, sort: filter.sort })}>Clear the filter</button></div>
        : <div className="product-grid">{list.map((p) => <ProductCard key={p.id} product={p} navigate={navigate} />)}</div>}
      {open && <FilterSheet filter={filter} onChange={setFilter} onClose={() => setOpen(false)} shown={list.length} />}
    </div>
  )
}

/** The Filter sheet: changes apply straight away; Show closes it. A bottom sheet on phones, a dialog on wider screens. */
function FilterSheet({ filter, onChange, onClose, shown }: { filter: ShopFilter; onChange: (f: ShopFilter) => void; onClose: () => void; shown: number }) {
  useEffect(() => {
    const key = (e: KeyboardEvent) => { if (e.key === 'Escape') onClose() }
    addEventListener('keydown', key)
    return () => removeEventListener('keydown', key)
  }, [onClose])
  const group = (title: string, chips: ReactNode) => <div className="filter-group"><h3>{title}</h3><div className="chip-row">{chips}</div></div>
  const pick = (selected: boolean, label: string, onClick: () => void) => (
    <button key={label} className={selected ? 'chip selected' : 'chip'} aria-pressed={selected} onClick={onClick}>{label}</button>
  )
  const kinds = [...new Set(products.map((p) => p.category))]
  return createPortal(
    <div className="sheet-backdrop" onClick={onClose}>
      <div className="sheet" role="dialog" aria-modal="true" aria-label="Filter" onClick={(e) => e.stopPropagation()}>
        <span className="sheet-handle" aria-hidden="true" />
        <h2>Filter</h2>
        {group('Sort by', SORTS.map((s) => pick(filter.sort === s.id, s.label, () => onChange({ ...filter, sort: s.id }))))}
        {group('Product', kinds.map((c) => pick(filter.categories.includes(c), categoryById(c)?.shortName ?? c, () => onChange({ ...filter, categories: toggle(filter.categories, c) }))))}
        {group('Price (starting from)', PRICE_BANDS.map((b) => pick(filter.prices.includes(b.id), b.label, () => onChange({ ...filter, prices: toggle(filter.prices, b.id) }))))}
        {group('Wood', SHOP_WOODS.map((w) => pick(filter.woods.includes(w.id), w.label, () => onChange({ ...filter, woods: toggle(filter.woods, w.id) }))))}
        {group('Availability', AVAILABILITY.map((a) => pick(filter.availability.includes(a.id), a.label, () => onChange({ ...filter, availability: toggle(filter.availability, a.id) }))))}
        {group('Creative Studio', pick(filter.studioOnly, 'Design in Creative Studio', () => onChange({ ...filter, studioOnly: !filter.studioOnly })))}
        <div className="sheet-actions">
          <button className="text-link" disabled={activeCount(filter) === 0} onClick={() => onChange({ ...EMPTY_FILTER, sort: filter.sort })}>Clear all</button>
          <button className="button primary" onClick={onClose}>{shown === 1 ? 'Show 1 product' : `Show ${shown} products`}</button>
        </div>
      </div>
    </div>,
    document.body,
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
