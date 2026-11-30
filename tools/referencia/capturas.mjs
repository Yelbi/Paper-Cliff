// Captura las 12 pantallas del prototipo de la Fase 1 en claro y oscuro (24 PNG de 824x1784).
// Uso: node capturas.mjs
import { chromium } from 'playwright';
import { mkdirSync, readFileSync, existsSync } from 'node:fs';
import { createServer } from 'node:http';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const aqui = dirname(fileURLToPath(import.meta.url));
const disenio = resolve(aqui, '../../design');
const tipos = { '.html': 'text/html; charset=utf-8', '.js': 'text/javascript; charset=utf-8', '.webp': 'image/webp', '.png': 'image/png' };

// El prototipo se carga a sí mismo con fetch, así que no sirve abrirlo con file://: se sirve por HTTP local.
const servidor = createServer((req, res) => {
  const ruta = resolve(disenio, '.' + decodeURIComponent(new URL(req.url, 'http://x').pathname));
  if (!ruta.startsWith(disenio) || !existsSync(ruta)) { res.writeHead(404).end(); return; }
  const ext = ruta.slice(ruta.lastIndexOf('.'));
  res.writeHead(200, { 'content-type': tipos[ext] ?? 'application/octet-stream' }).end(readFileSync(ruta));
});
await new Promise((r) => servidor.listen(0, '127.0.0.1', r));
const pagina = `http://127.0.0.1:${servidor.address().port}/fase1-referencia.dc.html`;
const salida = resolve(aqui, '../../design/referencia/capturas');
mkdirSync(salida, { recursive: true });

const pausa = (ms) => new Promise((r) => setTimeout(r, ms));

const escritas = [];

async function capturar(esquema) {
  const navegador = await chromium.launch();
  try {
  const contexto = await navegador.newContext({
    viewport: { width: 1280, height: 1000 }, // >= 952 px de alto: zoom = 1
    deviceScaleFactor: 2,
    colorScheme: esquema === 'claro' ? 'light' : 'dark',
    locale: 'es-DO',
  });
  const page = await contexto.newPage();
  // Reloj congelado. El runtime del prototipo (support.js) se apoya en setTimeout para arrancar, así que
  // pausar el reloj antes de cargar lo deja colgado. En su lugar: la fecha queda fija a las 9:41 y se anula
  // el único setInterval(…, 250) del componente (su "tick"), que es el que mueve la cuenta atrás (se queda
  // en 07:42), el carrusel de bienvenida y la barra de la IA. Las transiciones CSS se esperan en listo().
  await page.clock.install({ time: new Date('2026-11-27T09:41:00') });
  await page.addInitScript(() => {
    const original = window.setInterval.bind(window);
    window.setInterval = (fn, ms, ...resto) => (ms === 250 ? 0 : original(fn, ms, ...resto));
  });
  await page.goto(pagina, { waitUntil: 'load' });

  const telefono = page.locator('div[style*="412px"][style*="892px"]');
  await telefono.waitFor({ state: 'visible', timeout: 60000 });
  await page.clock.setFixedTime(new Date('2026-11-27T09:41:00'));
  const indice = (texto) => page.locator('aside').getByText(texto, { exact: true });
  const enTelefono = (texto) => telefono.getByText(texto, { exact: true });

  async function listo(nombre) {
    await page.evaluate(async () => {
      await document.fonts.ready;
      const imgs = [...document.querySelectorAll('img')];
      await Promise.all(imgs.map((i) => (i.complete ? null : new Promise((r) => { i.onload = i.onerror = r; }))));
    });
    await pausa(1600); // transiciones CSS (1,1 s) que no dependen del reloj simulado
    // Una imagen rota también tiene complete = true: se exige naturalWidth > 0 en las del teléfono.
    const rotas = await telefono.evaluate((el) => [...el.querySelectorAll('img')].filter((i) => i.naturalWidth === 0).map((i) => i.getAttribute('src')));
    if (rotas.length) throw new Error(`[${nombre}-${esquema}] imagen(es) sin cargar: ${rotas.join(', ')}`);
  }
  async function foto(nombre) {
    await listo(nombre);
    const caja = await telefono.boundingBox();
    if (Math.round(caja.width) !== 412 || Math.round(caja.height) !== 892) throw new Error(`tamaño inesperado ${caja.width}x${caja.height}`);
    await telefono.screenshot({ path: resolve(salida, `${nombre}-${esquema}.png`), animations: 'disabled' });
    escritas.push(`${nombre}-${esquema}.png`);
    console.log(`${nombre}-${esquema}.png`);
  }

  // Bienvenida y permisos (ninguno concedido)
  await indice('Bienvenida y permisos').click();
  await telefono.getByText('Empezar').first().waitFor();
  await foto('bienvenida');
  await telefono.getByText('Empezar').first().click();
  await telefono.getByText('Dos permisos y listo.').waitFor();
  await foto('permisos');

  // Conceder los obligatorios con los diálogos de mentira y seguir
  await enTelefono('Permitir').first().click();
  await enTelefono('Permitir todo').click();
  await enTelefono('Activar').click();
  await enTelefono('Permitir').last().click(); // botón del diálogo, que queda encima de la fila
  await enTelefono('Continuar').click();
  await telefono.getByText('¿Por dónde empezamos?').waitFor();
  await foto('primer-paso');

  // Inicio
  await indice('Inicio').click();
  await telefono.getByText('Mis carruseles').waitFor();
  await foto('inicio-bloqueo');
  await enTelefono('Inicio').first().click();
  await foto('inicio-inicio');

  // Crear carrusel, tres pasos
  await indice('Crear carrusel').click();
  await foto('crear-1');
  await enTelefono('Siguiente').click();
  await foto('crear-2');
  await enTelefono('Siguiente').click();
  await foto('crear-3');

  // Vista previa (id 1045, herramienta Filtros)
  await indice('Vista previa bloqueo / inicio').click();
  await enTelefono('Aplicar fondo').waitFor();
  await foto('vista-previa-bloqueo');
  await enTelefono('Inicio').first().click();
  await foto('vista-previa-inicio');
  await enTelefono('Aplicar fondo').click();
  await telefono.getByText('Aplicar en').waitFor();
  await foto('aplicar');

  // Ajustes
  await indice('Ajustes y batería').click();
  await telefono.getByText('Ajustes', { exact: true }).first().waitFor();
  await foto('ajustes');

  } finally {
    await navegador.close();
  }
}

try {
  await capturar('claro');
  await capturar('oscuro');
} finally {
  servidor.close();
}
if (escritas.length !== 24 || new Set(escritas).size !== 24) throw new Error(`se esperaban 24 PNG y se escribieron ${escritas.length}`);
console.log(`OK: ${escritas.length} PNG en ${salida}`);
