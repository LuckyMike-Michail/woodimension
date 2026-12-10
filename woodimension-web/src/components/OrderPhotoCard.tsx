import { useEffect, useState } from 'react'
import { hasBackPhoto, hasPhoto, type Design } from '../data/design'
import { ORDERS_EMAIL } from '../data/mailboxes'
import { orderPhotos, sendOrderPhotos } from '../data/photos'

/**
 * A request whose design has the customer's photo: the photo was never uploaded, so the customer sends it to
 * Woodimension themselves from here (the share sheet, or their own email app). Like the app's OrderPhotoCard.
 */
export function OrderPhotoCard({ reference, design, items }: { reference: string; design: Design; items?: { design: Design }[] }) {
  const [files, setFiles] = useState<File[] | null>(null)
  const [note, setNote] = useState('')
  const withPhoto = (items?.length ? items.map((i) => i.design) : [design]).some((d) => hasPhoto(d) || hasBackPhoto(d))
  useEffect(() => {
    if (!withPhoto) return
    let live = true
    void orderPhotos(reference).then((f) => { if (live) setFiles(f) })
    return () => { live = false }
  }, [reference, withPhoto])
  if (!withPhoto || files === null) return null
  const send = async () => {
    setNote('')
    const how = await sendOrderPhotos(reference, files)
    if (how === 'downloaded') setNote(`The photo was saved to your downloads and your email app opened: attach the photo and send it to ${ORDERS_EMAIL}.`)
  }
  return (
    <section className="card message-card" aria-label="Your photo">
      <strong>Your photo</strong>
      <p>{files.length
        ? 'Woodimension doesn’t collect photos, so it wasn’t sent with your request. Send it so it can be engraved. Woodimension checks every photo before engraving, and deletes it once your request ends.'
        : `This design has your photo, but it isn’t in this browser any more. Email it to ${ORDERS_EMAIL} with your order reference ${reference}.`}</p>
      {files.length > 0 && <button className="button tonal" onClick={send}>{files.length > 1 ? 'Send my photos' : 'Send my photo'}</button>}
      {note && <p className="muted-note" role="status">{note}</p>}
    </section>
  )
}
