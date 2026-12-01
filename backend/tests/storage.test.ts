import { afterAll, beforeAll, describe, it } from "vitest";
import { assertFails, assertSucceeds, initializeTestEnvironment, type RulesTestEnvironment } from "@firebase/rules-unit-testing";
import { ref, uploadBytes, getBytes, deleteObject } from "firebase/storage";
import { readFileSync } from "node:fs";

let env: RulesTestEnvironment;
beforeAll(async () => {
  env = await initializeTestEnvironment({
    projectId: "demo-woodimension",
    storage: { rules: readFileSync("storage.rules", "utf8"), host: "127.0.0.1", port: 9199 },
  });
});
afterAll(async () => { await env.cleanup(); });

const anon = (uid: string) => env.authenticatedContext(uid, { firebase: { sign_in_provider: "anonymous" } }).storage();
const admin = () => env.authenticatedContext("owner-1", { admin: true }).storage();
const nobody = () => env.unauthenticatedContext().storage();
const png = new Uint8Array([137, 80, 78, 71]);
const png_meta = { contentType: "image/png" };

describe("storage rules", () => {
  it("lets only staff upload product photos, and anyone read them", async () => {
    await assertSucceeds(uploadBytes(ref(admin(), "products/keychain/a.png"), png, png_meta));
    await assertFails(uploadBytes(ref(anon("alice"), "products/keychain/b.png"), png, png_meta));
    await assertFails(uploadBytes(ref(nobody(), "products/keychain/c.png"), png, png_meta));
    await assertSucceeds(getBytes(ref(nobody(), "products/keychain/a.png")));
    await assertFails(uploadBytes(ref(admin(), "products/keychain/d.txt"), new Uint8Array([1]), { contentType: "text/plain" }));
  });
  it("keeps a customer's design previews private to them and staff", async () => {
    await assertSucceeds(uploadBytes(ref(anon("alice"), "designs/alice/p.png"), png, png_meta));
    await assertSucceeds(getBytes(ref(anon("alice"), "designs/alice/p.png")));
    await assertFails(getBytes(ref(anon("bob"), "designs/alice/p.png")));
    await assertFails(getBytes(ref(nobody(), "designs/alice/p.png")));
    await assertSucceeds(getBytes(ref(admin(), "designs/alice/p.png")));
    await assertFails(uploadBytes(ref(anon("bob"), "designs/alice/q.png"), png, png_meta));
    await assertFails(uploadBytes(ref(anon("alice"), "designs/alice/not-an-image.txt"), new Uint8Array([1]), { contentType: "text/plain" }));
    await assertSucceeds(deleteObject(ref(anon("alice"), "designs/alice/p.png")));
  });
  it("refuses any other path", async () => {
    await assertFails(uploadBytes(ref(admin(), "random/file.png"), png, png_meta));
    await assertFails(getBytes(ref(admin(), "random/file.png")));
  });
});
