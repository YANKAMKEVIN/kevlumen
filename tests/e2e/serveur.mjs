// Serveur local des tests de bout en bout : sert dist/ sous /kevlumen/ (comme GitHub Pages)
// sur un port tiré au hasard entre 5200 et 5999 (machine partagée : jamais un port par défaut,
// jamais un serveur déjà lancé par quelqu'un d'autre), puis vérifie que la page servie est bien KevLumen.
import { spawn } from 'node:child_process';
import { connect, createServer } from 'node:net';

const sleep = ms => new Promise(r => setTimeout(r, ms));

/** Le port est-il libre ? (on essaie de l'ouvrir nous-mêmes) */
const free = port => new Promise(res => {
  const s = createServer();
  s.once('error', () => res(false));
  s.listen(port, '127.0.0.1', () => s.close(() => res(true)));
});

const accepts = port => new Promise(res => {
  const c = connect(port, '127.0.0.1', () => { c.end(); res(true); });
  c.on('error', () => res(false));
});

/** Lance le serveur ; renvoie { url, port, stop }. Échoue si la page servie n'est pas le jeu. */
export async function startServer() {
  let port = 0;
  for (let k = 0; k < 50 && !port; k++) {
    const p = 5200 + Math.floor(Math.random() * 800);
    if (await free(p)) port = p;
  }
  if (!port) throw new Error('aucun port libre entre 5200 et 5999');
  const proc = spawn(process.execPath, ['tools/serve.mjs', 'dist'], { stdio: 'ignore', env: { ...process.env, PORT: String(port), BASE_PATH: '/kevlumen/' } });
  const stop = () => proc.kill();
  for (let i = 0; i < 100 && !(await accepts(port)); i++) await sleep(100);
  const url = `http://127.0.0.1:${port}/kevlumen/index.html`;
  const html = await fetch(url).then(r => r.text()).catch(() => '');
  if (!html.includes('<title>KevLumen</title>') || !html.includes('id="bPlay"')) {
    stop();
    throw new Error(`la page servie sur le port ${port} n'est pas KevLumen`);
  }
  return { url, port, stop };
}
