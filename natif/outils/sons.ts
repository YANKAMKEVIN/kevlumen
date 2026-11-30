/**
 * Banque de sons des versions natives, rendue hors ligne depuis le synthé du jeu web
 * (src/app/audio.ts) : mêmes cloches, mêmes clics, même nappe d'accords.
 * Les applis natives jouent ces fichiers avec les lecteurs du système (SoundPool, AVAudioEngine) :
 * aucune synthèse en direct, donc aucun coût processeur pendant la partie.
 *
 *   npm run natif:sons      # régénère natif/composeApp/src/commonMain/composeResources/files/sons/*.wav (déterministe)
 */
import { mkdirSync, writeFileSync } from 'node:fs';
import { OfflineAudioContext } from 'node-web-audio-api';
import { Snd } from '../../src/app/audio';
import { mulberry32 } from './fixtures';

const RATE = 44100;
/** Gain commun à tous les fichiers (le jeu web joue très bas) : l'équilibre entre les sons est gardé. */
const GAIN = 2.5;
const OUT = new URL('../composeApp/src/commonMain/composeResources/files/sons/', import.meta.url);

/** Accès aux rouages du synthé web (graphe audio et nappe). */
interface Internals {
  n: unknown;
  chord(notes: number[], t0: number, dur: number): void;
  bell(f: number, vol: number, t?: number, dec?: number): void;
}
const S = Snd as unknown as Internals;

/** Monte le graphe du jeu web (compresseur, réverbération, bus de la nappe) sur un contexte hors ligne. */
function rig(seconds: number): OfflineAudioContext {
  const c = new OfflineAudioContext(1, Math.ceil(seconds * RATE), RATE);
  const master = c.createGain(); master.gain.value = 0.9; master.connect(c.destination);
  const comp = c.createDynamicsCompressor(); comp.threshold.value = -18; comp.ratio.value = 3; comp.connect(master);
  const rev = c.createConvolver();
  const len = c.sampleRate * 4.2, ir = c.createBuffer(2, len, c.sampleRate);
  for (let ch = 0; ch < 2; ch++) { const d = ir.getChannelData(ch); for (let i = 0; i < len; i++) d[i] = (Math.random() * 2 - 1) * Math.pow(1 - i / len, 2.6); }
  rev.buffer = ir;
  const revG = c.createGain(); revG.gain.value = 0.55; rev.connect(revG); revG.connect(comp);
  const dry = c.createGain(); dry.gain.value = 0.7; dry.connect(comp);
  const padBus = c.createGain(); padBus.gain.value = 0.16;
  const lp = c.createBiquadFilter(); lp.type = 'lowpass'; lp.frequency.value = 900; lp.Q.value = 0.4;
  padBus.connect(lp); lp.connect(rev); lp.connect(dry);
  S.n = { ctx: c, master, rev, dry, padBus };
  return c;
}

function wav(samples: Float32Array): Buffer {
  const buf = Buffer.alloc(44 + samples.length * 2);
  buf.write('RIFF', 0);
  buf.writeUInt32LE(36 + samples.length * 2, 4);
  buf.write('WAVEfmt ', 8);
  buf.writeUInt32LE(16, 16);
  buf.writeUInt16LE(1, 20);
  buf.writeUInt16LE(1, 22);
  buf.writeUInt32LE(RATE, 24);
  buf.writeUInt32LE(RATE * 2, 28);
  buf.writeUInt16LE(2, 32);
  buf.writeUInt16LE(16, 34);
  buf.write('data', 36);
  buf.writeUInt32LE(samples.length * 2, 40);
  samples.forEach((v, k) => buf.writeInt16LE(Math.round(Math.max(-1, Math.min(1, v * GAIN)) * 32767), 44 + k * 2));
  return buf;
}

/** Retire le silence final (seuil -66 dB) pour des fichiers courts. */
function trim(s: Float32Array): Float32Array {
  let end = s.length;
  while (end > 1 && Math.abs(s[end - 1] ?? 0) * GAIN < 0.0005) end--;
  return s.slice(0, Math.min(s.length, end + Math.round(RATE * 0.01)));
}

/** Rend un son ; le hasard (réverbération) est tiré d'une graine fixée par le nom : fichiers reproductibles. */
async function render(name: string, seconds: number, play: () => void): Promise<void> {
  const real = Math.random;
  Math.random = mulberry32([...name].reduce((h, c) => h * 31 + c.charCodeAt(0), 7) >>> 0);
  try {
    const ctx = rig(seconds);
    play();
    const out = await ctx.startRendering();
    writeFileSync(new URL(`${name}.wav`, OUT), wav(trim(out.getChannelData(0))));
  } finally {
    Math.random = real;
  }
}

const mtof = (m: number): number => 440 * Math.pow(2, (m - 69) / 12);
const CHORDS = [[48, 55, 59, 62, 64], [45, 52, 55, 60, 64], [41, 48, 52, 55, 57, 64], [43, 50, 55, 57, 62]];
const PENT = [72, 74, 76, 79, 81, 84, 86, 88];

/**
 * Ambiance : le cycle des quatre accords du jeu web (9 s chacun, 36 s) et ses cloches pentatoniques,
 * bouclé sans couture (la fin des accords et la réverbération reviennent au début).
 */
async function music(): Promise<void> {
  const real = Math.random;
  Math.random = mulberry32(2026);
  const cycle = 36;
  const tail = 8;
  try {
    const ctx = rig(cycle + tail);
    for (let k = 0; k < 4; k++) S.chord(CHORDS[k] as number[], 0.1 + k * 9, 11);
    let t = 3;
    while (t < cycle) {
      S.bell(mtof(PENT[(Math.random() * PENT.length) | 0] as number), 0.035, t + 0.05, 3.5);
      t += 2.5 + Math.random() * 5;
    }
    const out = (await ctx.startRendering()).getChannelData(0);
    const loopLen = cycle * RATE;
    const loop = out.slice(0, loopLen);
    for (let k = 0; k < tail * RATE && loopLen + k < out.length; k++) loop[k] = (loop[k] ?? 0) + (out[loopLen + k] ?? 0);
    writeFileSync(new URL('ambiance.wav', OUT), wav(loop));
  } finally {
    Math.random = real;
  }
}

/** Nombre de notes de cristal (gamme du jeu web). */
export const CRYSTAL_NOTES = 8;

async function main(): Promise<void> {
  mkdirSync(OUT, { recursive: true });
  await render('pivot', 0.6, () => Snd.rotate());
  await render('prise', 0.6, () => Snd.pick());
  await render('pose', 0.7, () => Snd.place());
  await render('retour', 0.6, () => Snd.back());
  await render('indice', 3, () => Snd.hint());
  for (let k = 0; k < CRYSTAL_NOTES; k++) await render(`cristal_${k}`, 3.6, () => Snd.crystal(k));
  await render('ombre', 1.2, () => Snd.dark());
  await render('victoire', 5, () => Snd.win());
  await music();
  console.log('sons rendus dans composeApp/src/commonMain/composeResources/files/sons');
}

void main();
