import type { Navigate } from '../App'
import { Icon } from '../components/Icons'
import { ProductPreview } from '../components/ProductPreview'
import { Empty } from '../components/ui'
import { availabilityOf, careFor, categoryById, DIMENSIONS_LABEL, isStudioCategory, MATERIALS_LABEL, productById, productPriceLabel, productStartingLabel } from '../data/catalogue'

/**
 * One product's page, like the Android app's ProductDetailScreen: preview, name and tagline,
 * the facts in one place (anything not confirmed says so), personalisation options, care,
 * and the ways in: design it in Creative Studio, or register one you already own.
 */
export function Product({ id, navigate }: { id?: string; navigate: Navigate }) {
  const product = id ? productById(id) : undefined
  if (!product) {
    return (
      <div className="page">
        <Empty title="Product not found" copy="This piece isn’t in the catalogue.">
          <button className="button primary" onClick={() => navigate('catalogue')}>Back to the catalogue</button>
        </Empty>
      </div>
    )
  }
  const category = categoryById(product.category)
  const designable = isStudioCategory(product.category)
  const availability = availabilityOf(product)
  const facts: [string, string][] = [
    ['Starting price', productStartingLabel(product, category) ?? 'To be confirmed'],
    ['Price range', productPriceLabel(product, category) ?? 'To be confirmed'],
    ['Materials', MATERIALS_LABEL],
    ['Dimensions', product.dimensions ?? DIMENSIONS_LABEL],
    ['Availability', `${availability.label}. ${availability.description}`],
    ['Customisation', designable ? 'Personalised to order. You can design it in Creative Studio.' : 'Personalised to order. Creative Studio support is coming later.'],
  ]
  return (
    <div className="page product-page">
      <button className="back-link" onClick={() => navigate('catalogue')}><span className="round-back" aria-hidden="true"><Icon name="back" /></span>Catalogue</button>
      <div className="product-layout">
        <div className="product-hero">
          <ProductPreview category={product.category} large />
        </div>
        <div className="product-info">
          <h1>{product.name}</h1>
          <p className="product-tagline">{product.tagline}</p>
          <div className="tag-row">
            <span className="tag forest">{availability.label}</span>
            {designable && <span className="tag terracotta">Design it in Creative Studio</span>}
          </div>
          <p>{product.description}</p>
          <section className="card fact-card" aria-labelledby="product-details">
            <h2 id="product-details">Details</h2>
            <dl className="facts">{facts.map(([k, v]) => <div key={k}><dt>{k}</dt><dd>{v}</dd></div>)}</dl>
            <p className="muted-note">Prices are indicative; the final price depends on size and personalisation.</p>
          </section>
          <section className="card fact-card" aria-labelledby="product-options">
            <h2 id="product-options">Personalisation options</h2>
            <ul>{product.options.map((o) => <li key={o}>{o}</li>)}</ul>
          </section>
          <details className="card care-card">
            <summary><h2>Looking after it</h2></summary>
            <ul>{careFor(product.category).map((c) => <li key={c}>{c}</li>)}</ul>
          </details>
          <div className="product-actions">
            {designable && <button className="button primary" onClick={() => navigate(`studio/new/${product.category}`)}><Icon name="brush" />Design yours in Creative Studio</button>}
            <button className="button tonal" onClick={() => navigate('collection/passports')}>Already own one? Register it</button>
          </div>
          <p className="muted-note">Ordering isn’t available in the web version yet.</p>
        </div>
      </div>
    </div>
  )
}
