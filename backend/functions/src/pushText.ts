/**
 * What an order push says. The words are generic on purpose: they never name the product, price or any
 * detail, and the app shows them as "Woodimension · Order update" on a locked screen. [category] is the key of the
 * customer's own notification switch in the app (NotificationCategory.key), so a category they switched off stays off.
 */
export interface OrderPush { category: "design_approval" | "changes_requested" | "manufacturing" | "ready_for_collection"; title: string; body: string }

export function orderPush(status: string): OrderPush | undefined {
  switch (status) {
    case "approved": return { category: "design_approval", title: "Your design was approved", body: "Open Woodimension to see the price and what happens next." };
    case "awaiting_customer": return { category: "changes_requested", title: "Woodimension has a question", body: "A change is needed on your request. Open the app to reply." };
    case "declined": return { category: "changes_requested", title: "An update on your request", body: "Open Woodimension to read the message." };
    case "material_preparation": case "engraving": case "finishing": case "quality_inspection":
      return { category: "manufacturing", title: "Your order is in progress", body: "It has moved to a new stage. Open the app to follow it." };
    case "ready_for_collection": return { category: "ready_for_collection", title: "Ready for collection", body: "Your order can be collected. Open the app for details." };
    case "shipped": return { category: "ready_for_collection", title: "Your order is on its way", body: "Open the app for the tracking reference." };
    default: return undefined; // submitted, under review, cancelled, collected, completed: no push
  }
}
