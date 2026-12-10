import { useState } from 'react'
import type { Navigate } from '../App'
import { Icon, type IconName } from '../components/Icons'
import { APP_VERSION } from '../version'

/**
 * What changed in each version of Woodimension Web, newest first, grouped as Added / Changed /
 * Fixed like the Android app's What's new (ui/profile/WhatsNewScreen.kt).
 * Add the next version at the top when it's released.
 */
type Tone = 'forest' | 'terra' | 'beige'
interface Change { icon: IconName; tone: Tone; title: string; detail: string }
interface Release { version: string; summary: string; sections: { title: 'Added' | 'Changed' | 'Fixed'; changes: Change[] }[] }

const RELEASES: Release[] = [
  {
    version: '0.7.0',
    summary: 'Ideas, a basket for several designs, discounts for more pieces, and real prices.',
    sections: [
      {
        title: 'Added',
        changes: [
          { icon: 'sparkle', tone: 'forest', title: 'Ideas', detail: '22 ready-made designs for every product, this season’s first. Type a name, watch it update, then open it in Creative Studio.' },
          { icon: 'orders', tone: 'terra', title: 'Basket', detail: 'Add several designs, choose how many of each, and send them as one request with one price and one collection.' },
          { icon: 'receipt', tone: 'beige', title: 'Save on more pieces', detail: '10% off for 3 or more pieces, 15% for 5 or more, 20% for 10 or more. Real prices for every new product, and how long a request usually takes.' },
          { icon: 'studio', tone: 'forest', title: 'Every product', detail: 'All 11 products in Creative Studio: name stands, ornaments, wall art (with its layers), phone stands, signs, frames and desk organisers.' },
        ],
      },
      {
        title: 'Fixed',
        changes: [
          { icon: 'check', tone: 'beige', title: 'Photo-only designs', detail: 'A design with just your photo and no text can now be sent.' },
        ],
      },
    ],
  },
  {
    version: '0.6.0',
    summary: 'Your own photo in Creative Studio, checked in your browser and never uploaded.',
    sections: [
      {
        title: 'Added',
        changes: [
          { icon: 'brush', tone: 'forest', title: 'Your own photo', detail: 'Add a photo to a design, or to a keychain’s personalised back, and see it engraved in sepia brown on the wood. Family, friends, pets and places are all welcome.' },
          { icon: 'pen', tone: 'terra', title: 'Crop your photo', detail: 'Move and zoom the photo into its space on the piece, or fit the whole photo with plain wood around it.' },
          { icon: 'sparkle', tone: 'beige', title: 'Your photo stays yours', detail: 'Photos stay in this browser and are never uploaded. Each is checked here for inappropriate content first. If you request the design, you send the photo yourself from the request’s page.' },
        ],
      },
    ],
  },
  {
    version: '0.5.0',
    summary: 'The Android app’s new look and features: a new Home, the Shop, Discover and a guided tour.',
    sections: [
      {
        title: 'Added',
        changes: [
          { icon: 'home', tone: 'forest', title: 'A new Home', detail: 'A seasonal banner, your latest designs, shortcuts to keychains, coasters, bookmarks and desk decor, featured products and how it works. Resume your last design from the button at the bottom; its arrow opens your other design and My orders.' },
          { icon: 'pen', tone: 'terra', title: 'Customise Home', detail: 'Use the pen at the top (or Customise Home on a computer) to move, remove or add the parts of Home. The layout is kept in this browser.' },
          { icon: 'sparkle', tone: 'beige', title: 'A Christmas banner', detail: 'Lights, snow, a snowman and a cottage on a hill, following the time of day: sunrise, day, sunset and night. Pick a time with the clock button, or leave it Live.' },
          { icon: 'store', tone: 'forest', title: 'The Shop', detail: 'Every product, with a Filter for type, price, wood and availability, and an order to sort by. Your choices show as chips you can take off one by one.' },
          { icon: 'discover', tone: 'terra', title: 'Discover', detail: 'The woods we use, how to care for your pieces, and Woodimension Labs, in one place.' },
          { icon: 'brush', tone: 'beige', title: 'Real wood', detail: 'The Rounded tag keychain in Creative Studio shows real birch, photographed from Woodimension’s own pieces, front and back.' },
          { icon: 'discover', tone: 'forest', title: 'A tour of the website', detail: 'New visitors are offered a quick guided tour of Home after the welcome tour. Anyone can take it from Settings › Take the app tour.' },
          { icon: 'collection', tone: 'terra', title: 'A lamp over your shelf', detail: 'Turn on Shelf lighting in Settings › Experimental: a lamp hangs over your display shelf, with dust floating in its light.' },
        ],
      },
      {
        title: 'Changed',
        changes: [
          { icon: 'home', tone: 'beige', title: 'Tabs like the app', detail: 'Home, Collection, Studio, Discover and Shop. My orders and Settings are at the top of the page on phones, and in the side menu on computers.' },
          { icon: 'sparkle', tone: 'forest', title: 'Material 3 Expressive', detail: 'A raised navigation pill with a new shape behind the chosen tab each time, buttons that squish and spring, and joined button groups.' },
        ],
      },
    ],
  },
  {
    version: '0.4.1',
    summary: 'Woodimension’s own care guide.',
    sections: [
      {
        title: 'Changed',
        changes: [
          { icon: 'sparkle', tone: 'forest', title: 'Woodimension’s care guide', detail: 'The care on every product and piece page now comes from Woodimension’s own Birch Wood Care Guide, with advice for keychains, bookmarks and coasters.' },
        ],
      },
    ],
  },
  {
    version: '0.4.0',
    summary: 'Real keychain sizes and prices, and the back of your keychain.',
    sections: [
      {
        title: 'Added',
        changes: [
          { icon: 'studio', tone: 'forest', title: 'Real keychain sizes', detail: 'Keychains come in Small (6.1 × 3.4 cm), Medium (8.3 × 4.6 cm) and Large (10.4 × 5.8 cm), 3 mm birch. Choose one in Creative Studio; the preview and Woodimension’s laser files use the real measurements.' },
          { icon: 'shop', tone: 'terra', title: 'Real prices', detail: 'Small €5, Medium €7, Large €10; Shield, Heart and Flower €1 more. Paid when you collect.' },
          { icon: 'sparkle', tone: 'beige', title: 'The back of your keychain', detail: 'Every keychain has the Woodimension logo on its back. For €2 more, personalise it: the logo on one side, a short line, and your text or a picture opposite. See it in Creative Studio’s Back section.' },
        ],
      },
    ],
  },
  {
    version: '0.3.0',
    summary: 'Previews drawn exactly as they’re engraved, every Appearance option from the app, and giving a piece as a gift.',
    sections: [
      {
        title: 'Added',
        changes: [
          { icon: 'settings', tone: 'forest', title: 'Every Appearance option from the app', detail: 'Settings now has colour themes (Woodimension, Forest, Ocean, Lavender, Rose, Honey, Slate or your own colours), Pure black, high contrast, highlight strength, button borders, the app font, bold text, text size, centimetres or inches, tab names on or off, animation strength and haptic feedback where your browser allows it. All kept in this browser only.' },
          { icon: 'forward', tone: 'beige', title: 'Swipe between tabs', detail: 'On a phone or tablet, swipe sideways on a tab to move to the next one, in your page transition. The page follows your finger: halfway is half the animation, and it only changes when you let go. Turn it on in Settings › Buttons and navigation.' },
          { icon: 'sparkle', tone: 'terra', title: 'Animations', detail: 'Settings › Animations shows every page transition (Slide, Fade, Zoom, Card swipe, Depth stack, Expand, Living) and navigation bar style (Calm, Bouncy, Jelly, Liquid, Hop, Magnet), each playing by itself. Tap one to use it.' },
          { icon: 'collection', tone: 'beige', title: 'Give a piece as a gift', detail: 'A piece Woodimension verified can now be given from its passport: make a one-time gift code, send it, and the piece moves to the new owner when they enter it. You can cancel until then.' },
          { icon: 'orders', tone: 'forest', title: 'Email us', detail: 'Help & support has an Email us button that opens your own email app. Nothing is filled in about you. The privacy note lists Woodimension’s three mailboxes and what each is for.' },
        ],
      },
      {
        title: 'Changed',
        changes: [
          { icon: 'studio', tone: 'terra', title: 'Previews match the engraving', detail: 'Designs are drawn from the same shapes, patterns and fonts Woodimension uses to cut and engrave them, so text breaks and patterns sit exactly where they will on the wood. The five engraving fonts are now fixed and the same everywhere, so letterforms may look slightly different from before. Product pages show the piece’s approximate size.' },
        ],
      },
    ],
  },
  {
    version: '0.2.21',
    summary: 'News, polls, Help & support and staff notices, with nothing collected about you.',
    sections: [
      {
        title: 'Added',
        changes: [
          { icon: 'check', tone: 'forest', title: 'Woodimension collects no data from you', detail: 'No analytics, no tracking, no automatic reports and no usage statistics. Only what you start yourself ever reaches Woodimension: a request you send, a vote you cast, a message you write. Nothing else is attached.' },
          { icon: 'orders', tone: 'terra', title: 'Help & support', detail: 'In Settings. Write to Woodimension if you want to; only the words you type are sent. Read the replies on the page and delete a conversation whenever you like. Closed ones are deleted after 90 days, and just opening the page sends nothing.' },
          { icon: 'sparkle', tone: 'beige', title: 'Notices from Woodimension', detail: 'A card on Home when Woodimension has something to say, like a short pause to online features. It only reads; nothing about you is sent.' },
          { icon: 'labs', tone: 'forest', title: 'Labs from Woodimension', detail: 'Woodimension Labs shows the projects Woodimension publishes, and keeps the built-in ones until then.' },
          { icon: 'orders', tone: 'forest', title: 'Pickup code', detail: 'An order that’s ready to collect shows a QR code to show at the counter, with a full-screen version. It holds your order reference and a one-time pickup code; Woodimension scans it and checks your piece with you before handing it over.' },
          { icon: 'collection', tone: 'terra', title: 'Register real certificate codes', detail: 'My pieces › Register now checks the code with Woodimension, like the app, and adds the piece with its serial number, wood and the day it was made. Only the code is sent, with this browser’s random guest identity.' },
          { icon: 'sparkle', tone: 'beige', title: 'Receive a gift', detail: 'Someone gave you a piece? Type their gift code in My pieces and it becomes yours, with a new private code.' },
          { icon: 'sparkle', tone: 'terra', title: 'Request a feature', detail: 'Have an idea for Woodimension? Settings › Request a feature (or the button in Help & support) opens a short form. Only what you type is sent, and you can delete it whenever you like.' },
        ],
      },
      {
        title: 'Fixed',
        changes: [
          { icon: 'orders', tone: 'beige', title: 'Your own cancel', detail: 'When you cancel a request, "Cancelled by you." now stays on its timeline instead of showing as a message from Woodimension.' },
        ],
      },
      {
        title: 'Changed',
        changes: [
          { icon: 'sparkle', tone: 'forest', title: 'A new icon and logo', detail: 'Woodimension’s new wooden W is the site’s icon (in the browser tab, on your home screen and when installed), and the header says “Craft with imagination”. Links to the site now show the new logo.' },
          { icon: 'check', tone: 'beige', title: 'Easier with a keyboard', detail: 'Arrow keys move between the choices in polls, Help & support and Settings; Enter or Space picks one.' },
          { icon: 'shop', tone: 'terra', title: 'Everything since 0.2.17 in one step', detail: 'This version also carries all the online work since 0.2.17: requests and orders, the online catalogue, news and community polls, as described in 0.2.17.' },
        ],
      },
    ],
  },
  {
    version: '0.2.17',
    summary: 'Connected to Woodimension: send requests, follow orders, news and polls.',
    sections: [
      {
        title: 'Added',
        changes: [
          { icon: 'orders', tone: 'forest', title: 'Requests and orders reach Woodimension', detail: 'Send a manufacturing request, follow its progress, read updates and cancel it until it is approved. Nothing is shown as sent until Woodimension has it; offline, it says so instead of queueing the request.' },
          { icon: 'shop', tone: 'terra', title: 'Online catalogue', detail: 'Products Woodimension publishes replace the built-in samples, and are kept in this browser for offline.' },
          { icon: 'labs', tone: 'beige', title: 'News and real polls', detail: 'Woodimension’s news appears on Home and in Labs. Community polls are real: one anonymous vote each, and results show when Woodimension shares them.' },
        ],
      },
      {
        title: 'Changed',
        changes: [
          { icon: 'check', tone: 'forest', title: 'Anonymous guest identity', detail: 'To make your orders yours, this browser gets a random guest identity with no name, email or phone number. Clearing the browser’s data forgets it.' },
        ],
      },
    ],
  },
  {
    version: '0.2.16',
    summary: 'Open pages now switch to new versions by themselves.',
    sections: [
      {
        title: 'Fixed',
        changes: [
          { icon: 'check', tone: 'forest', title: 'Old version number and old screens', detail: 'A page that was already open, or the installed web app, could keep showing an old version (for example 0.1.4) until it had been reloaded twice. It now reloads itself when a new version is ready, and checks whenever you come back to it. In Creative Studio, Review & request and the welcome tour it asks first, so no work is lost.' },
        ],
      },
    ],
  },
  {
    version: '0.2.15',
    summary: 'Woodimension Labs, like the Android app’s.',
    sections: [
      {
        title: 'Added',
        changes: [
          { icon: 'labs', tone: 'forest', title: 'Projects by stage', detail: 'Material experiments, prototypes, ideas being explored and planned work, each opening to its details and development progress.' },
          { icon: 'check', tone: 'terra', title: 'Sample community polls', detail: 'The Android demo build’s three sample polls. One vote each, kept in this browser; no results are shown because there are no real votes.' },
          { icon: 'sparkle', tone: 'beige', title: 'Feature previews and workshop news', detail: 'Turn on Feature previews in Settings › Experimental for early looks at ideas. Workshop news lists Woodimension’s announcements, and can put the spruce news back on Home.' },
        ],
      },
    ],
  },
  {
    version: '0.2.1',
    summary: 'A fuller collection: a display shelf, official collections, passports and every badge.',
    sections: [
      {
        title: 'Added',
        changes: [
          { icon: 'collection', tone: 'forest', title: 'Display shelf', detail: 'Show your pieces as a grid, a list or on a virtual shelf in birch or spruce. Tap a piece, then a spot, to arrange it; tap a placed piece to move it or take it off.' },
          { icon: 'check', tone: 'terra', title: 'Official collections', detail: 'Everyday Essentials, Desk Set and Home & Gifts, with your progress towards each.' },
          { icon: 'store', tone: 'beige', title: 'Woodimension Passports', detail: 'Every piece has a passport page with its details, care, repair and end-of-life notes. Share passport image never includes your private registration code, which stays hidden until you tap Show.' },
          { icon: 'trophy', tone: 'forest', title: 'All twelve badges', detail: 'The same badges as the Android app, each with its own page and progress. Ones that need the Android app or Woodimension’s service say so.' },
        ],
      },
      {
        title: 'Changed',
        changes: [
          { icon: 'collection', tone: 'terra', title: 'My pieces', detail: 'Product passports is now called My pieces, and pieces can be marked as favourites.' },
        ],
      },
    ],
  },
  {
    version: '0.2.0',
    summary: 'Order tracking, like the Android app’s.',
    sections: [
      {
        title: 'Added',
        changes: [
          { icon: 'orders', tone: 'forest', title: 'Order tracking pages', detail: 'Open any order to see its status, a progress bar across the nine production stages, Woodimension’s latest message, the details (references, price, estimated collection) and a dated timeline. Newly reached stages fill in the first time you see them.' },
          { icon: 'check', tone: 'terra', title: 'Orders grouped like the app', detail: 'My Orders sorts requests and orders into Awaiting approval, Active orders, Ready for collection, Completed, and Cancelled or declined.' },
        ],
      },
      {
        title: 'Changed',
        changes: [
          { icon: 'sparkle', tone: 'beige', title: 'The app’s sample orders', detail: 'The examples are now the same six as the Android demo build, including a delayed order, changes requested and a declined request. You can hide them with Show sample orders.' },
        ],
      },
    ],
  },
  {
    version: '0.1.9',
    summary: 'Undo, redo and reset in Creative Studio.',
    sections: [
      {
        title: 'Added',
        changes: [
          { icon: 'brush', tone: 'forest', title: 'Undo and redo', detail: 'Step back and forward through up to 50 changes in Creative Studio. Typing a word counts as one step. On a keyboard, Ctrl+Z undoes and Ctrl+Shift+Z or Ctrl+Y redoes.' },
          { icon: 'back', tone: 'terra', title: 'Reset', detail: 'Go back to the last saved version of a design, or to a fresh one if it isn’t saved. It asks first if you have unsaved changes, and Undo brings your changes back.' },
        ],
      },
    ],
  },
  {
    version: '0.1.8',
    summary: 'Review & request: see how a saved design becomes a manufacturing request.',
    sections: [
      {
        title: 'Added',
        changes: [
          { icon: 'check', tone: 'forest', title: 'Review & request', detail: 'From a saved design (in Creative Studio or your collection), check its reference, material, dimensions, estimated price and every customisation, add instructions for Woodimension, and request manufacturing.' },
          { icon: 'orders', tone: 'terra', title: 'Awaiting approval', detail: 'Requests appear at the top of My Orders, where you can withdraw them. In the web preview a request is a sample kept in this browser: it isn’t sent to Woodimension and won’t move on by itself.' },
        ],
      },
    ],
  },
  {
    version: '0.1.7',
    summary: 'A page for every product, like the Android app’s.',
    sections: [
      {
        title: 'Added',
        changes: [
          { icon: 'shop', tone: 'forest', title: 'Product pages', detail: 'See details on any catalogue card opens its page: starting price, price range, materials, dimensions, availability and customisation in one place, the personalisation options, and how to look after it.' },
          { icon: 'brush', tone: 'terra', title: 'Ways in', detail: 'From a product page, design it in Creative Studio (keychains, bookmarks and coasters) or register one you already own.' },
        ],
      },
      {
        title: 'Fixed',
        changes: [
          { icon: 'check', tone: 'beige', title: 'Show all versions button', detail: 'The button at the bottom of What’s new had no background. It now looks like the other buttons.' },
        ],
      },
    ],
  },
  {
    version: '0.1.6',
    summary: 'The Android app’s newer look: round back buttons, bolder navigation and an experimental fading top bar.',
    sections: [
      {
        title: 'Added',
        changes: [
          { icon: 'sparkle', tone: 'forest', title: 'Fading interfaces (experimental)', detail: 'Turn it on in Settings › Experimental. On phones the top bar stays at the top, and content softly blurs and fades into it as you scroll.' },
        ],
      },
      {
        title: 'Changed',
        changes: [
          { icon: 'back', tone: 'terra', title: 'Round back buttons', detail: 'Settings and What’s new have a round back button at the top left on phones, which takes you back to where you were.' },
          { icon: 'home', tone: 'beige', title: 'Bolder navigation', detail: 'The tab names in the navigation bar and sidebar are bold.' },
          { icon: 'check', tone: 'forest', title: 'A tidier What’s new', detail: 'This page opens on the newest version. Show all versions and their features, at the bottom, brings back the rest.' },
        ],
      },
    ],
  },
  {
    version: '0.1.5',
    summary: 'An even quicker welcome tour that rests when you do, and Balanced animations.',
    sections: [
      {
        title: 'Changed',
        changes: [
          { icon: 'sparkle', tone: 'forest', title: 'Quicker welcome tour', detail: 'On your first visit the progress line now comes in with the text after 2 seconds, and Next follows after 3.' },
          { icon: 'settings', tone: 'terra', title: 'Balanced', detail: 'The middle animation style in Settings is now called Balanced instead of Default.' },
        ],
      },
      {
        title: 'Fixed',
        changes: [
          { icon: 'check', tone: 'beige', title: 'Tour rests when idle', detail: 'The wavy progress line and the turning shape in the tour now pause 10 seconds after your last touch or key, to save battery, and carry on at the next one.' },
        ],
      },
    ],
  },
  {
    version: '0.1.4',
    summary: 'A quicker start to the welcome tour.',
    sections: [
      {
        title: 'Changed',
        changes: [
          { icon: 'sparkle', tone: 'forest', title: 'Quicker welcome tour', detail: 'On your first visit the progress line now appears after 3 seconds and Next after 4, instead of 5 and 6.' },
        ],
      },
    ],
  },
  {
    version: '0.1.3',
    summary: 'A welcome tour and this What’s new screen.',
    sections: [
      {
        title: 'Added',
        changes: [
          { icon: 'sparkle', tone: 'forest', title: 'Welcome tour', detail: 'The same five-page introduction as the Android app greets you on your first visit, building up one piece at a time. Swipe or use Next and Back, or Skip it any time.' },
          { icon: 'settings', tone: 'terra', title: 'Replay introduction', detail: 'See the welcome tour again from Settings › Help.' },
          { icon: 'check', tone: 'beige', title: 'What’s new', detail: 'Everything that has been added, changed or fixed in each version, in Settings › Help.' },
          { icon: 'back', tone: 'forest', title: 'Tour controls', detail: 'The wavy progress line has rounded ends like the app’s, and Back fades in from the bottom-left corner with a small bounce.' },
        ],
      },
    ],
  },
  {
    version: '0.1.2',
    summary: 'Motion like the Android app, new icons and a smoother navigation bar.',
    sections: [
      {
        title: 'Added',
        changes: [
          { icon: 'forward', tone: 'forest', title: 'Page transitions', detail: 'Tabs slide in from the side you tapped, Settings slides over the page, and content further down fades in as you scroll. Performance mode uses a quick slide; Reduce motion a short crossfade.' },
          { icon: 'home', tone: 'terra', title: 'Sliding navigation bubble', detail: 'The highlight behind the current tab springs from tab to tab, and buttons, chips and icons shrink slightly when pressed and bounce back.' },
        ],
      },
      {
        title: 'Changed',
        changes: [
          { icon: 'studio', tone: 'beige', title: 'New icons', detail: 'Line icons in the navigation bar and for Settings. The old text symbols looked different on each phone.' },
        ],
      },
      {
        title: 'Fixed',
        changes: [
          { icon: 'home', tone: 'forest', title: 'Navigation bar corners', detail: 'The corners no longer turn square for a moment while changing pages.' },
          { icon: 'check', tone: 'terra', title: 'Taps and long presses', detail: 'No more blue box over buttons when tapped, and long-pressing the navigation bar no longer selects or copies its labels.' },
          { icon: 'collection', tone: 'beige', title: 'Collection tabs', detail: 'The third tab, Achievements, was cut off on phones.' },
          { icon: 'store', tone: 'forest', title: 'Buttons on touch screens', detail: 'Buttons and cards no longer stay raised after being tapped.' },
        ],
      },
    ],
  },
  {
    version: '0.1.1',
    summary: 'Published on the web, with the full catalogue and a much more capable Studio and collection.',
    sections: [
      {
        title: 'Added',
        changes: [
          { icon: 'shop', tone: 'forest', title: 'Four more products', detail: 'Miniature Personalised Sign, Custom Photo Frame, Wooden 3D Model Kit and Desk Organiser, so the catalogue matches the Android app.' },
          { icon: 'collection', tone: 'terra', title: 'Manage your designs', detail: 'Open, edit, save as a copy, delete, export and import designs, or back up everything to one file.' },
          { icon: 'trophy', tone: 'beige', title: 'Product passports', detail: 'Codes are checked against the Android format, duplicates are caught, and entries can be removed.' },
          { icon: 'home', tone: 'forest', title: 'Home screen and offline', detail: 'Proper icons for iPhone and Android home screens, and the fonts now work offline.' },
          { icon: 'store', tone: 'terra', title: 'Android app link', detail: 'Android visitors see a link to the full app; everyone else a note that the app is Android-only.' },
        ],
      },
      {
        title: 'Changed',
        changes: [
          { icon: 'brush', tone: 'beige', title: 'Creative Studio', detail: 'Every option now changes the preview, and changing product keeps the shape valid.' },
          { icon: 'settings', tone: 'forest', title: 'Themes and motion', detail: 'System follows your device’s light or dark setting, the browser bar matches the theme, and your device’s reduce-motion setting is respected.' },
          { icon: 'orders', tone: 'terra', title: 'Order timeline on phones', detail: 'The steps become a vertical list, and the navigation labels are bigger.' },
        ],
      },
      {
        title: 'Fixed',
        changes: [
          { icon: 'check', tone: 'beige', title: 'Saving files', detail: 'Exports now download in Safari and Firefox, and the browser is asked to keep your designs (important on iPhone).' },
          { icon: 'sparkle', tone: 'forest', title: 'Screen readers', detail: 'Switches, choices, tabs and the current page are announced properly.' },
        ],
      },
    ],
  },
  {
    version: '0.1.0',
    summary: 'The first browser preview of Woodimension.',
    sections: [
      {
        title: 'Added',
        changes: [
          { icon: 'home', tone: 'forest', title: 'Woodimension in a browser', detail: 'Home, catalogue, Creative Studio, collection, demo orders, Labs and settings for iPhone, iPad, Huawei and computers.' },
        ],
      },
    ],
  },
]

export function WhatsNew({ navigate }: { navigate: Navigate }) {
  // Only the newest version at first, like the app; the rest on request.
  const [showAll, setShowAll] = useState(false)
  const shown = showAll ? RELEASES : RELEASES.slice(0, 1)
  return (
    <div className="page whats-new-page">
      <button className="back-link" onClick={() => navigate('settings')}><span className="round-back" aria-hidden="true"><Icon name="back" /></span>Settings</button>
      <header className="page-header">
        <span className="eyebrow">Woodimension Web</span>
        <h1>What’s new</h1>
        <p>Everything that has been added, changed or fixed in the web version, newest first. You’re using version {APP_VERSION}.</p>
      </header>
      {shown.map((release) => (
        <section className="release-card" key={release.version} aria-labelledby={`release-${release.version}`}>
          <div className="release-head">
            <h2 id={`release-${release.version}`}>Version {release.version}</h2>
            {release.version === APP_VERSION && <span className="tag forest">This version</span>}
          </div>
          <p className="release-summary">{release.summary}</p>
          {release.sections.map((section) => (
            <div className="release-section" key={section.title}>
              <h3>{section.title}</h3>
              <ul>
                {section.changes.map((change) => (
                  <li key={change.title}>
                    <span className={`change-icon tone-${change.tone}`} aria-hidden="true"><Icon name={change.icon} /></span>
                    <span><strong>{change.title}</strong><small>{change.detail}</small></span>
                  </li>
                ))}
              </ul>
            </div>
          ))}
        </section>
      ))}
      {RELEASES.length > 1 && (
        <button className="button tonal show-all" onClick={() => setShowAll((v) => !v)} aria-expanded={showAll}>
          {showAll ? 'Show only the newest version' : 'Show all versions and their features'}
        </button>
      )}
    </div>
  )
}
