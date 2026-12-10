import { useEffect, useRef, useState } from 'react'
import type { AppData, Navigate } from '../App'
import { ProductPreview } from '../components/ProductPreview'
import { BackControls } from '../components/BackPreview'
import { PIECE_SIZES, euros, keychainPrice, type PieceSizeId } from '../data/pricing'
import { ChoiceGroup, PageHeader, TextField } from '../components/ui'
import { STUDIO_CATEGORIES, categoryById, isStudioCategory, type StudioCategory } from '../data/catalogue'
import { DEPTHS, FONTS, MAX_TEXT, PATTERNS, SIZES, WOODS, newDesign, newId, newReference, shapesFor, type Design } from '../data/design'
import { downloadText } from '../storage'
import { PhotoControls, photosAddedThisVisit } from '../components/PhotoControls'
import { cleanUpPhotos } from '../data/photos'
import { APP_VERSION } from '../version'

/** How many changes can be undone, as in the app. */
const MAX_HISTORY = 50

function initialDesign(params: string[], designs: Design[]): Design | 'missing' {
  const [mode, value = ''] = params
  if (mode === 'edit') return designs.find((d) => d.id === value) ?? 'missing'
  return newDesign(mode === 'new' && isStudioCategory(value) ? value : 'keychain')
}

export function Studio({ params, data, navigate, storageReady }: { params: string[]; data: AppData; navigate: Navigate; storageReady: boolean }) {
  const [design, setDesign] = useState<Design | 'missing' | null>(() => (storageReady ? initialDesign(params, data.designs) : null))
  const [savedSnapshot, setSavedSnapshot] = useState(() => {
    const initial = storageReady ? initialDesign(params, data.designs) : null
    return initial && initial !== 'missing' && initial.id ? JSON.stringify(initial) : ''
  })
  const [toast, setToast] = useState('')
  // Undo and redo, like the app's Studio: up to MAX_HISTORY steps; a run of typing in one field
  // is a single step. Each step is a whole design, restored with the current id and reference.
  const [past, setPast] = useState<Design[]>([])
  const [future, setFuture] = useState<Design[]>([])
  const typingIn = useRef<string | null>(null)

  useEffect(() => {
    if (design === null && storageReady) {
      const initial = initialDesign(params, data.designs)
      setDesign(initial)
      if (initial !== 'missing' && initial.id) setSavedSnapshot(JSON.stringify(initial))
    }
  }, [design, storageReady, params, data.designs])
  // Photos no saved design uses any more are deleted from this browser when Studio opens.
  useEffect(() => {
    if (!storageReady) return
    const inUse = new Set(data.designs.flatMap((d) => [d.photo, d.backPhoto]).filter(Boolean))
    void cleanUpPhotos(inUse, photosAddedThisVisit)
    // Only once, when Studio opens.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [storageReady])
  useEffect(() => {
    if (!toast) return
    const timer = setTimeout(() => setToast(''), 2600)
    return () => clearTimeout(timer)
  }, [toast])

  const dirty = !!design && design !== 'missing' && JSON.stringify(design) !== savedSnapshot && (!!design.id || design.text !== '' || design.name !== newDesign(design.category).name)
  useEffect(() => {
    if (!dirty) return
    const warn = (e: BeforeUnloadEvent) => { e.preventDefault() }
    addEventListener('beforeunload', warn)
    return () => removeEventListener('beforeunload', warn)
  }, [dirty])

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (!(e.ctrlKey || e.metaKey) || e.altKey) return
      const target = e.target as HTMLElement | null
      if (target?.closest('input, textarea, [contenteditable="true"]')) return
      const key = e.key.toLowerCase()
      if (key === 'z' && !e.shiftKey) { e.preventDefault(); undoRef.current() }
      else if ((key === 'z' && e.shiftKey) || key === 'y') { e.preventDefault(); redoRef.current() }
    }
    addEventListener('keydown', onKey)
    return () => removeEventListener('keydown', onKey)
  }, [])
  const undoRef = useRef(() => {})
  const redoRef = useRef(() => {})

  if (design === null) return <div className="page"><p role="status">Opening your workshop…</p></div>
  if (design === 'missing') {
    return (
      <div className="page">
        <PageHeader kicker="Creative Studio" title="That design isn’t here" copy="It may have been deleted, or it was saved in a different browser. Designs are only stored on the device that made them." />
        <div className="hero-actions"><button className="button primary" onClick={() => navigate('studio')}>Start a new design</button><button className="button tonal" onClick={() => navigate('collection')}>Open your collection</button></div>
      </div>
    )
  }

  /** Applies a change as one undo step; typing more into the same text field extends the last step. */
  const apply = (next: Design, field: string | null = null) => {
    if (JSON.stringify(next) === JSON.stringify(design)) return
    const continuesTyping = field !== null && field === typingIn.current && past.length > 0
    if (!continuesTyping) setPast((list) => [...list, design].slice(-MAX_HISTORY))
    setFuture([])
    typingIn.current = field
    setDesign(next)
  }
  const keepIdentity = (step: Design): Design => ({ ...step, id: design.id, reference: design.reference, updated: design.updated })
  const undo = () => {
    const previous = past.at(-1)
    if (!previous) return
    setPast(past.slice(0, -1))
    setFuture([design, ...future])
    typingIn.current = null
    setDesign(keepIdentity(previous))
  }
  const redo = () => {
    const next = future[0]
    if (!next) return
    setFuture(future.slice(1))
    setPast([...past, design].slice(-MAX_HISTORY))
    typingIn.current = null
    setDesign(keepIdentity(next))
  }
  /** Back to the last saved version (or a fresh design); asks first if that would lose changes. Undo brings it back. */
  const reset = () => {
    if (dirty && !confirm('Reset this design? Your unsaved changes will be lost (you can still undo).')) return
    const saved = savedSnapshot ? (JSON.parse(savedSnapshot) as Design) : newDesign(design.category)
    apply(saved)
    typingIn.current = null
  }

  const update = <K extends keyof Design>(key: K, value: Design[K]) => {
    const typed = key === 'text' || key === 'name'
    apply({ ...design, [key]: value }, typed ? key : null)
  }
  /** Several fields at once, as one undo step. */
  const change = (patch: Partial<Design>) => apply({ ...design, ...patch })
  const changeCategory = (category: StudioCategory) => {
    const shapes = shapesFor(category)
    const keepName = design.name !== newDesign(design.category).name
    apply({ ...design, category, shape: shapes.some((s) => s.id === design.shape) ? design.shape : shapes[0].id, name: keepName ? design.name : newDesign(category).name })
  }

  undoRef.current = undo
  redoRef.current = redo

  const commit = (asCopy: boolean) => {
    const base = asCopy ? { ...design, id: '', reference: '', name: `${design.name} (copy)`.slice(0, 40) } : design
    const saved: Design = { ...base, name: base.name.trim() || newDesign(base.category).name, id: base.id || newId(), reference: base.reference || newReference(), updated: new Date().toISOString() }
    data.saveDesign(saved)
    setDesign(saved)
    setSavedSnapshot(JSON.stringify(saved))
    setToast(asCopy ? 'Saved as a new copy on this device' : 'Saved on this device')
    // Point the address at this design without remounting the Studio.
    history.replaceState(null, '', `#/studio/edit/${encodeURIComponent(saved.id)}`)
  }
  const exportDesign = () => {
    const file = { format: 'woodimension-design', version: 1, exportedBy: `Woodimension Web ${APP_VERSION}`, design }
    downloadText(`${design.reference || 'woodimension-design'}.json`, JSON.stringify(file, null, 2))
  }
  const startNew = () => {
    if (dirty && !confirm('Start a new design? Unsaved changes to this one will be lost.')) return
    navigate(`studio/new/${design.category}`)
  }

  const shapes = shapesFor(design.category)
  return (
    <div className="page studio-page">
      <PageHeader kicker="Creative Studio" title={design.id ? 'Keep shaping your idea' : 'Make it unmistakably yours'} copy="A visual preview for exploring ideas. It isn’t a manufacturing specification until Woodimension confirms the design." />
      <div className="studio-workspace">
        <section className="studio-preview-panel" aria-label="Preview">
          <div className="studio-topline">
            <span className="tag terracotta">{design.reference || 'New design'}</span>
            <span className="preview-status">{dirty ? 'Unsaved changes' : design.id ? 'Saved on this device' : 'Not saved yet'}</span>
          </div>
          <ProductPreview design={design} large />
          <div className="studio-actions">
            <button className="button primary" onClick={() => commit(false)} disabled={!!design.id && !dirty}>{design.id ? 'Save changes' : 'Save design'}</button>
            {design.id && <button className="button tonal" onClick={() => commit(true)}>Save as copy</button>}
            <button className="button tonal" onClick={exportDesign}>Export file</button>
            {design.id && !dirty && <button className="button tonal" onClick={() => navigate(`request/${encodeURIComponent(design.id)}`)}>Review & request</button>}
            {(design.id || dirty) && <button className="button ghost" onClick={startNew}>New design</button>}
          </div>
          <div className="toast-slot" role="status" aria-live="polite">{toast && <div className="toast">✓ {toast}</div>}</div>
        </section>
        <section className="studio-controls" aria-label="Design options">
          <div className="history-bar" role="toolbar" aria-label="Undo and redo">
            <button className="history-button" onClick={undo} disabled={!past.length} aria-label="Undo" title="Undo (Ctrl+Z)"><span aria-hidden="true">↶</span> Undo</button>
            <button className="history-button" onClick={redo} disabled={!future.length} aria-label="Redo" title="Redo (Ctrl+Shift+Z)"><span aria-hidden="true">↷</span> Redo</button>
            <button className="history-button" onClick={reset} disabled={!dirty && !!design.id} title="Back to the last saved version">Reset</button>
          </div>
          <TextField label="Design name" value={design.name} maxLength={40} onChange={(e) => update('name', e.target.value)} />
          <ChoiceGroup label="Product" value={design.category} onChange={changeCategory}
            options={STUDIO_CATEGORIES.map((id) => ({ id, label: categoryById(id)?.shortName ?? id }))} />
          <button className="text-link" onClick={() => navigate(`ideas/${design.category}`)}>💡 Ideas for {(categoryById(design.category)?.shortName ?? '').toLowerCase()}s</button>
          <ChoiceGroup label="Wood" value={design.wood} onChange={() => update('wood', 'birch')}
            options={WOODS.map((w) => ({ id: w.id, label: w.label, disabled: !w.available, note: w.available ? undefined : 'coming soon' }))} />
          <ChoiceGroup label="Shape" variant="chips" value={design.shape} onChange={(v) => update('shape', v)} options={shapes} />
          {design.category === 'keychain' && (
            <ChoiceGroup label="Size" variant="chips" value={design.pieceSize} onChange={(v: PieceSizeId) => update('pieceSize', v)}
              options={PIECE_SIZES.map(({ id, label }) => ({ id, label: `${label} · ${euros(keychainPrice(id, design.shape, design.backCustom))}` }))} />
          )}
          <TextField label="Engraving text" value={design.text} maxLength={MAX_TEXT} placeholder={`Up to ${MAX_TEXT} characters`}
            hint={`${design.text.length}/${MAX_TEXT}`} onChange={(e) => update('text', e.target.value)} />
          <PhotoControls design={design} update={update} change={change} />
          <ChoiceGroup label="Font" variant="chips" value={design.font} onChange={(v) => update('font', v)} options={FONTS} />
          <ChoiceGroup label="Pattern" variant="chips" value={design.pattern} onChange={(v) => update('pattern', v)} options={PATTERNS} />
          <ChoiceGroup label="Text size" value={design.size} onChange={(v) => update('size', v)} options={SIZES} />
          <ChoiceGroup label="Engraving depth" value={design.depth} onChange={(v) => update('depth', v)} options={DEPTHS} />
          {design.category === 'keychain' && <BackControls design={design} update={update} change={change} />}
        </section>
      </div>
      <section className="studio-note">
        <strong>Design to Reality</strong>
        <span>{data.cloud.online
          ? 'Save a design, then choose Review & request to send it to Woodimension as a manufacturing request (your own photo, if you add one, is never uploaded: you send it yourself afterwards). It stays a request until Woodimension approves it and confirms the price; no payment is taken. “Export file” saves a design file you can share for review.'
          : 'Save a design, then choose Review & request to see how it would become a manufacturing request. In the web preview a request stays in this browser as a sample; “Export file” saves a design file you can share for review. Nothing is submitted or confirmed.'}</span>
      </section>
    </div>
  )
}
