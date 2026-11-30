// Referencia de Chrome para los filtros: pinta cuadrados con cada filtro CSS y escribe en stdout
// {filtro: {colorHex: [r,g,b]}} (JSON UTF-8). Uso: node filtros.mjs > ../../app/src/test/resources/filtros-chrome.json
import { chromium } from 'playwright';

const filtros = {
  'Papel': 'sepia(.22) saturate(.85) brightness(1.04) contrast(.96)',
  'Mono': 'grayscale(1) contrast(1.08)',
  'Frío': 'saturate(.9) hue-rotate(-12deg) brightness(1.03)',
  'Cálido': 'sepia(.3) saturate(1.25) hue-rotate(-8deg)',
  'Noche': 'brightness(.68) contrast(1.12) saturate(.75)',
};
const colores = ['#FFFFFF', '#000000', '#808080', '#FF0000', '#00FF00', '#0000FF', '#3366E6', '#F6F5F1', '#B37A4C', '#2E7D32', '#FFC107', '#7B1FA2'];
const lado = 10;

const navegador = await chromium.launch();
try {
  const pagina = await (await navegador.newContext({ viewport: { width: colores.length * lado, height: Object.keys(filtros).length * lado }, deviceScaleFactor: 1 })).newPage();
  const celdas = Object.values(filtros).map((css, fila) => colores.map((c, col) =>
    `<div style="position:absolute;left:${col * lado}px;top:${fila * lado}px;width:${lado}px;height:${lado}px;background:${c};filter:${css}"></div>`).join('')).join('');
  await pagina.setContent(`<body style="margin:0;background:#fff">${celdas}</body>`);
  const png = await pagina.screenshot();
  // Decodifica el PNG dentro de la página para leer los píxeles.
  const px = await pagina.evaluate(async ({ b64, n, lado, cols, filas }) => {
    const img = new Image(); img.src = 'data:image/png;base64,' + b64; await img.decode();
    const cv = document.createElement('canvas'); cv.width = img.width; cv.height = img.height;
    const g = cv.getContext('2d', { colorSpace: 'srgb' }); g.drawImage(img, 0, 0);
    const out = [];
    for (let f = 0; f < filas; f++) for (let c = 0; c < cols; c++) out.push(Array.from(g.getImageData(c * lado + lado / 2, f * lado + lado / 2, 1, 1).data.slice(0, 3)));
    return out;
  }, { b64: png.toString('base64'), n: 0, lado, cols: colores.length, filas: Object.keys(filtros).length });
  const res = {};
  Object.keys(filtros).forEach((nombre, f) => { res[nombre] = {}; colores.forEach((c, i) => { res[nombre][c] = px[f * colores.length + i]; }); });
  process.stdout.write(JSON.stringify(res, null, 1) + '\n');
} finally { await navegador.close(); }
