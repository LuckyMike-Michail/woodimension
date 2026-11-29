/*
 * Woodimension Labs, as in the Android app: projects (SampleCatalog.labs), the demo build's sample
 * community polls (DemoServices.kt), feature previews (DiscoverScreens.kt) and workshop news
 * (SampleCatalog.announcements). Nothing here can be ordered, and no real votes exist yet.
 */
export const DEVELOPMENT_STAGES = ['Planned', 'Exploring', 'Prototype', 'Testing'] as const
export type LabsStatus = (typeof DEVELOPMENT_STAGES)[number]

export const LAB_GROUPS: [string, LabsStatus][] = [
  ['Material experiments and testing', 'Testing'],
  ['Prototype showcase', 'Prototype'],
  ['Exploring', 'Exploring'],
  ['Planned', 'Planned'],
]

export const LAB_PROJECTS: { id: string; title: string; status: LabsStatus; summary: string; details: string }[] = [
  { id: 'spruce-trials', title: 'Spruce material trials', status: 'Testing', summary: 'Finding the best cutting and engraving settings for spruce.', details: 'Spruce is softer than birch plywood, so engraving can go deeper and edges can char differently. We’re testing speeds, power and finishes before spruce becomes available.' },
  { id: 'wall-art-v2', title: 'Layered wall art, version 2', status: 'Prototype', summary: 'More layers, thinner cuts and optional colour washes.', details: 'Early prototypes use up to seven layers. We’re checking how well they hold up during shipping.' },
  { id: '3d-previews', title: 'Interactive 3D previews', status: 'Exploring', summary: 'Rotate a product in 3D before you order it.', details: 'A future version of Creative Studio could show designs in 3D. This is not available yet.' },
  { id: 'virtual-shelves', title: 'Virtual shelves and display rooms', status: 'Exploring', summary: 'Arrange your collection in a virtual room.', details: 'Today you can place products on simple shelves in your collection. Richer display rooms are being explored.' },
  { id: 'community-ideas', title: 'Community product suggestions', status: 'Planned', summary: 'Suggest new products, with moderation.', details: 'A moderated space for product ideas is planned. It will need an account and is not part of this version.' },
]

export const SAMPLE_POLLS: { id: string; title: string; description: string; options: { id: string; label: string; note?: string }[] }[] = [
  { id: 'sample-wood', title: 'Which wood should we try next?', description: 'Sample poll: tell us which material you’d like Woodimension Labs to test after spruce.', options: [{ id: 'oak', label: 'Oak', note: 'Strong, with a bold grain' }, { id: 'walnut', label: 'Walnut', note: 'Dark and rich' }, { id: 'cherry', label: 'Cherry', note: 'Warm reddish tones' }] },
  { id: 'sample-pattern', title: 'Pick the next engraving pattern', description: 'Sample poll: a new decorative pattern for Creative Studio.', options: [{ id: 'mountains', label: 'Mountains' }, { id: 'geometric', label: 'Geometric' }, { id: 'floral', label: 'Floral' }] },
  { id: 'sample-feature', title: 'What should Creative Studio design next?', description: 'Sample poll: the next product type to add to Creative Studio.', options: [{ id: 'phone-stand', label: 'Phone stands' }, { id: 'name-stand', label: 'Name stands' }, { id: 'ornament', label: 'Christmas ornaments' }] },
]

export const FEATURE_PREVIEWS: [string, string][] = [
  ['Display rooms', 'Arrange your shelves in a whole room, with lighting and wall colours.'],
  ['Design gallery', 'Browse designs Woodimension has made for inspiration and start from one.'],
  ['Gift notes', 'Add a printed note to a piece when you request it as a gift.'],
]

export const WORKSHOP_NEWS: { id: string; title: string; tag: string; summary: string; body: string; onHome?: boolean }[] = [
  { id: 'spruce', title: 'Introducing spruce', tag: 'Coming soon', summary: 'A pale, creamy softwood with a fine straight grain is joining birch.', body: 'Spruce has a light, almost silky colour and a gentle, even grain that makes engraving look soft and natural. We’re testing cutting and engraving settings in Woodimension Labs, and it will appear in Creative Studio when it’s ready.', onHome: true },
  { id: 'ornaments', title: 'Christmas ornaments are back', tag: 'Seasonal', summary: 'Snowflakes, stars and baubles with names and years.', body: 'Personalised ornaments return for the festive season. Order early if you need them for a specific date.' },
  { id: 'registration', title: 'Register your Woodimension pieces', tag: 'New', summary: 'Every product comes with a printed certificate and a unique code.', body: 'Enter the code from your certificate in Collection › My pieces to add the product to your collection, see its Woodimension Passport and get care advice made for it.' },
  { id: 'winter-care', title: 'Winter wood care', tag: 'Wood care', summary: 'Central heating dries wood. A few simple habits help.', body: 'Keep wooden pieces away from radiators and stoves, and avoid moving them between very cold and very warm rooms.' },
]
