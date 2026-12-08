/** Home's widgets (HomeLayout.kt in the app): the parts of Home you can move, remove and add back. */
export const HOME_WIDGETS = [
  { id: 'seasonal', label: 'Seasonal banner', description: 'Gift ideas for the time of year. It changes with the seasons.' },
  { id: 'designs', label: 'Your designs', description: 'Your latest designs, and a tile to start a new one.' },
  { id: 'categories', label: 'Categories', description: 'Jump straight to keychains, coasters, bookmarks or desk decor in the Shop.' },
  { id: 'featured', label: 'Featured products', description: 'Woodimension’s featured products, side by side.' },
  { id: 'how', label: 'How it works', description: 'Design, we engrave, ready to collect.' },
  { id: 'news', label: 'News from the workshop', description: 'Updates from Woodimension, which you can dismiss.' },
  { id: 'pieces', label: 'Your pieces', description: 'The pieces you’ve registered most recently.' },
  { id: 'badges', label: 'Badges', description: 'The badges you’ve earned.' },
] as const

export type HomeWidgetId = (typeof HOME_WIDGETS)[number]['id']
export const DEFAULT_LAYOUT: HomeWidgetId[] = HOME_WIDGETS.map((w) => w.id)
export const widgetById = (id: HomeWidgetId) => HOME_WIDGETS.find((w) => w.id === id)!

/** The saved layout (ids in order); anything unknown is skipped, nothing saved means the standard Home. */
export function parseLayout(stored: unknown): HomeWidgetId[] {
  if (!Array.isArray(stored)) return DEFAULT_LAYOUT
  const known = new Set<string>(DEFAULT_LAYOUT)
  return [...new Set(stored.filter((id): id is HomeWidgetId => typeof id === 'string' && known.has(id)))]
}

/** Desk pieces, grouped as one "Desk decor" choice. */
export const DESK_DECOR = ['gaming_decor', 'desk_organiser', 'phone_stand', 'name_stand']

export type SeasonAction = { shop: string[] } | { design: 'keychain' | 'bookmark' | 'coaster' }
export type SeasonIcon = 'gift' | 'sparkle' | 'heart' | 'flower' | 'book' | 'sun' | 'school' | 'cup'
export interface SeasonalBanner { eyebrow: string; title: string; body: string; button: string; action: SeasonAction; icon: SeasonIcon; festive?: boolean }

/** The seasonal banner by date (Irish occasions); each season runs until the next one starts (Seasons in the app). */
const SEASONS: [month: number, day: number, banner: SeasonalBanner][] = [
  [1, 1, { eyebrow: 'New year', title: 'Start the year with something made for you', body: 'A keychain with a name, a date or a word for the year ahead.', button: 'Design a keychain', action: { design: 'keychain' }, icon: 'sparkle' }],
  [2, 1, { eyebrow: 'Valentine’s Day', title: 'Say it in wood', body: 'A heart keychain engraved with a name, initials or a date that matters.', button: 'Design one', action: { design: 'keychain' }, icon: 'heart' }],
  [2, 15, { eyebrow: 'Mother’s Day', title: 'Something lasting for Mam', body: 'Mother’s Day is in March. Order early and her name, engraved in birch, is ready in time.', button: 'Shop gifts', action: { shop: [] }, icon: 'flower' }],
  [4, 1, { eyebrow: 'Spring', title: 'Fresh pages, fresh bookmarks', body: 'An engraved bookmark for whoever’s reading this spring.', button: 'Design a bookmark', action: { design: 'bookmark' }, icon: 'book' }],
  [6, 1, { eyebrow: 'Father’s Day', title: 'Made for Dad', body: 'Father’s Day is the third Sunday in June. A keychain or a desk piece he’ll use every day.', button: 'Shop gifts', action: { shop: [] }, icon: 'gift' }],
  [6, 22, { eyebrow: 'Summer', title: 'Coasters for long summer evenings', body: 'Engraved coasters for the garden table, or to give away.', button: 'Design a coaster', action: { design: 'coaster' }, icon: 'sun' }],
  [8, 21, { eyebrow: 'Back to school', title: 'Ready for the new school year', body: 'A name keychain for the school bag, or a bookmark for the first book of the year.', button: 'Design a keychain', action: { design: 'keychain' }, icon: 'school' }],
  [10, 1, { eyebrow: 'Autumn', title: 'Cosy evenings, warm drinks', body: 'Coasters with your own design, for tea-and-blanket season.', button: 'Design a coaster', action: { design: 'coaster' }, icon: 'cup' }],
  [11, 1, { eyebrow: 'Christmas gifts', title: 'Engraved gifts they’ll keep for years', body: 'Order early so your gift is ready before Christmas.', button: 'Shop gifts', action: { shop: [] }, icon: 'gift', festive: true }],
  [12, 25, { eyebrow: 'Happy Christmas', title: 'Got a gift card or some Christmas money?', body: 'Design something for yourself: a keychain, a bookmark or a set of coasters.', button: 'Open Creative Studio', action: { design: 'keychain' }, icon: 'sparkle', festive: true }],
]

export function seasonFor(date: Date): SeasonalBanner {
  const key = (date.getMonth() + 1) * 100 + date.getDate()
  let found = SEASONS[0][2]
  for (const [m, d, banner] of SEASONS) if (key >= m * 100 + d) found = banner
  return found
}

/** "07:00" for 7, "16:45" for 16.75. */
export function clockText(hour: number) {
  const minutes = Math.min(24 * 60 - 1, Math.max(0, Math.round(hour * 60)))
  return `${String(Math.floor(minutes / 60)).padStart(2, '0')}:${String(minutes % 60).padStart(2, '0')}`
}
export const currentHour = () => { const d = new Date(); return d.getHours() + d.getMinutes() / 60 }
