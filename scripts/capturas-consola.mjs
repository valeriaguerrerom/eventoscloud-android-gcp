// Captura la consola de Firebase Emulator Suite: datos de Cloud Firestore y usuarios de Authentication.
import { chromium } from "playwright";

const nav = await chromium.launch();
const pagina = await nav.newPage({ viewport: { width: 1500, height: 950 } });
const capturas = [
  ["http://localhost:4000/firestore/default/data/organizaciones/org-demo/eventos", "evidencias/10_consola_firestore.png"],
  ["http://localhost:4000/auth", "evidencias/11_consola_auth.png"],
];
for (const [url, archivo] of capturas) {
  try {
    await pagina.goto(url, { waitUntil: "load", timeout: 60000 });
    await pagina.waitForTimeout(6000);
    await pagina.screenshot({ path: archivo, fullPage: true });
    console.log("Captura lista:", archivo);
  } catch (e) {
    console.log("No se pudo capturar", archivo, e.message);
  }
}
await nav.close();
