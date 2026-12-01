// Copies the shared order status spec next to the functions' source, so the deployed
// functions folder is self-contained. Run by `npm run build` and `npm test` in functions/.
import { copyFileSync, mkdirSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const root = join(dirname(fileURLToPath(import.meta.url)), "..");
mkdirSync(join(root, "functions", "src"), { recursive: true });
copyFileSync(join(root, "spec", "order-status.json"), join(root, "functions", "src", "order-status.json"));
console.log("copied spec/order-status.json -> functions/src/order-status.json");
