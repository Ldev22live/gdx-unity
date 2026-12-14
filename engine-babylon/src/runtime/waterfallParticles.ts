import {
  Color3,
  Color4,
  Constants,
  MeshBuilder,
  RawTexture,
  SolidParticleSystem,
  StandardMaterial,
  type Mesh,
  type Scene,
  type TransformNode,
} from "@babylonjs/core";

/**
 * The waterfall's mist and splash spray on the web (V08-002): a port of the desktop's deterministic `WaterfallParticles` (same hash,
 * life cycles, paths, sizes and alphas), drawn as soft camera-facing billboards. The evaluation is plain arithmetic, tested headless.
 */

/** Particles the web draws at most: the desktop's MEDIUM (default) quality cap; the web has no quality tiers. */
export const WATERFALL_PARTICLE_CAP = 64;
/** Largest particle alpha, as the desktop. */
const MAX_PARTICLE_ALPHA = 0.85;
/** Pixels per side of the soft round particle texture. */
const PUFF_TEXTURE_SIZE = 64;

/** The WaterfallComponent fields the spray reads, with the desktop defaults. */
export interface WaterfallSprayParams {
  width: number;
  height: number;
  flowX: number;
  flowZ: number;
  flowSpeed: number;
  mist: number;
  splash: number;
  maxParticles: number;
  /** How far out from the entity, along the flow, the falling water lands (0 on the web, whose curtain hangs straight down). */
  reach: number;
}

function field(data: Record<string, unknown>, key: string, fallback: number): number {
  const value = data[key];
  return typeof value === "number" && Number.isFinite(value) ? value : fallback;
}

/** Reads a WaterfallComponent's spray fields (desktop defaults for absent ones); the flow direction is made unit length. */
export function waterfallSprayParams(data: Record<string, unknown>): WaterfallSprayParams {
  let flowX = field(data, "flowDirectionX", 0);
  let flowZ = field(data, "flowDirectionZ", 1);
  const length = Math.hypot(flowX, flowZ);
  if (length > 1e-5) {
    flowX /= length;
    flowZ /= length;
  } else {
    flowX = 0;
    flowZ = 1;
  }
  return {
    width: field(data, "width", 180),
    height: field(data, "height", 420),
    flowX,
    flowZ,
    flowSpeed: field(data, "flowSpeed", 260),
    mist: field(data, "mistIntensity", 0.7),
    splash: field(data, "splashIntensity", 0.8),
    maxParticles: Math.max(0, Math.floor(field(data, "maxParticles", 96))),
    reach: 0,
  };
}

/** How many particles the spray uses: none when both mist and splash are off, else the component's maximum within the cap. */
export function waterfallParticleCount(p: WaterfallSprayParams): number {
  if (p.mist <= 0.001 && p.splash <= 0.001) return 0;
  return Math.min(p.maxParticles, WATERFALL_PARTICLE_CAP);
}

/** The desktop's integer hash to [0, 1] (`WaterfallParticles.hash01`), with Java's 32-bit integer arithmetic. */
export function sprayHash01(index: number, salt: number): number {
  let n = (Math.imul(index + 1, 747796405) + Math.imul(salt, 289133645)) | 0;
  n = Math.imul((n >>> ((n >>> 28) + 4)) ^ n, 277803737);
  n ^= n >>> 22;
  return (n & 0xffff) / 65535;
}

/** One particle in the entity's local space. */
export interface SprayParticle {
  x: number;
  y: number;
  z: number;
  radius: number;
  alpha: number;
  mist: boolean;
}

const clamp = (value: number, min: number, max: number) => Math.max(min, Math.min(max, value));

/**
 * The spray at {@code seconds}, as the desktop's `WaterfallParticles.evaluate`: two in three particles are soft mist puffs rising and
 * spreading from the plunge, one in three are splash droplets leaping in an arc; each fades in and out over its life.
 */
export function evaluateSpray(p: WaterfallSprayParams, seconds: number, out: SprayParticle[] = []): SprayParticle[] {
  const count = waterfallParticleCount(p);
  out.length = count;
  const rx = p.flowZ;
  const rz = -p.flowX;
  const speedScale = 0.45 + p.flowSpeed / 420;
  for (let i = 0; i < count; i++) {
    const seedA = sprayHash01(i, 11);
    const seedB = sprayHash01(i, 29);
    const seedC = sprayHash01(i, 53);
    const mist = i % 3 !== 0;
    const lifeCycle = (mist ? 2.4 : 1.15) / Math.max(0.35, speedScale);
    let age = (seconds / lifeCycle + seedA) % 1;
    if (age < 0) age += 1;
    const across = (seedB - 0.5) * p.width * (mist ? 0.95 + 0.55 * age : 0.85 + 0.35 * age);
    const outward = p.reach + (seedC - 0.25) * p.width * 0.25 + age * (mist ? p.width * 0.48 : p.width * 0.34);
    let y: number;
    let radius: number;
    let alpha: number;
    if (mist) {
      y = 10 + age * Math.min(p.height * 0.42, 210) + Math.sin(age * Math.PI * 2 + seedB * 6) * 8;
      radius = clamp(p.width * (0.2 + 0.34 * age), 18, 130);
      alpha = Math.sin(age * Math.PI) * 0.38 * p.mist;
    } else {
      const arc = 4 * age * (1 - age);
      y = 6 + arc * Math.min(p.height * 0.24, 105);
      radius = clamp(p.width * (0.11 + 0.14 * age), 10, 65);
      alpha = Math.sin(age * Math.PI) * 0.62 * p.splash;
    }
    const particle = out[i] ?? { x: 0, y: 0, z: 0, radius: 0, alpha: 0, mist };
    particle.x = rx * across + p.flowX * outward;
    particle.y = y;
    particle.z = rz * across + p.flowZ * outward;
    particle.radius = radius;
    particle.alpha = clamp(alpha, 0, MAX_PARTICLE_ALPHA);
    particle.mist = mist;
    out[i] = particle;
  }
  return out;
}

/** A soft round puff: white, alpha falling smoothly from the centre to 0 at the rim. */
export function puffPixels(): Uint8Array {
  const size = PUFF_TEXTURE_SIZE;
  const pixels = new Uint8Array(size * size * 4);
  for (let y = 0; y < size; y++) {
    for (let x = 0; x < size; x++) {
      const d = Math.min(1, Math.hypot(x + 0.5 - size / 2, y + 0.5 - size / 2) / (size / 2));
      const at = (y * size + x) * 4;
      pixels[at] = 255;
      pixels[at + 1] = 255;
      pixels[at + 2] = 255;
      pixels[at + 3] = Math.round((1 - d * d) * (1 - d * d) * 255);
    }
  }
  return pixels;
}

/** The web spray of one waterfall: its billboards and the per-frame update. */
export interface WaterfallSpray {
  mesh: Mesh;
  update(seconds: number): void;
}

/**
 * Adds the waterfall's mist and splash spray under {@code parent} (the entity's node), or returns null when the component switches both
 * off. Mist is tinted towards the waterfall's colour, splash droplets nearly white, as on the desktop.
 */
export function createWaterfallSpray(scene: Scene, name: string, parent: TransformNode, data: Record<string, unknown>): WaterfallSpray | null {
  const params = waterfallSprayParams(data);
  const count = waterfallParticleCount(params);
  if (count === 0) return null;
  const tint = new Color3(field(data, "colorR", 0.62), field(data, "colorG", 0.84), field(data, "colorB", 0.94));
  const sps = new SolidParticleSystem(`${name} spray`, scene, { updatable: true, isPickable: false });
  const quad = MeshBuilder.CreatePlane("spray quad", { size: 1 }, scene);
  sps.addShape(quad, count);
  quad.dispose();
  sps.billboard = true;
  const mesh = sps.buildMesh();
  mesh.parent = parent;
  mesh.isPickable = false;
  mesh.alwaysSelectAsActiveMesh = true;
  // Each particle's alpha is its vertex colour's alpha
  mesh.useVertexColors = true;
  mesh.hasVertexAlpha = true;
  const texture = RawTexture.CreateRGBATexture(puffPixels(), PUFF_TEXTURE_SIZE, PUFF_TEXTURE_SIZE, scene, false, false,
    Constants.TEXTURE_BILINEAR_SAMPLINGMODE);
  texture.hasAlpha = true;
  const material = new StandardMaterial(`${name} spray material`, scene);
  material.disableLighting = true;
  material.emissiveColor = Color3.White();
  material.opacityTexture = texture;
  material.disableDepthWrite = true;
  material.backFaceCulling = false;
  mesh.material = material;
  mesh.metadata = { waterfallSpray: true };
  const state: SprayParticle[] = [];
  const mistColor = new Color3(0.85 + 0.15 * tint.r, 0.85 + 0.15 * tint.g, 0.85 + 0.15 * tint.b);
  const splashColor = new Color3(0.95, 0.97, 1);
  sps.updateParticle = (particle) => {
    const s = state[particle.idx];
    if (!s) return particle;
    particle.position.set(s.x, s.y, s.z);
    particle.scaling.setAll(s.radius * 2);
    const c = s.mist ? mistColor : splashColor;
    // Reuse each particle's colour: no allocation per frame
    if (!particle.color) particle.color = new Color4();
    particle.color.set(c.r, c.g, c.b, s.alpha);
    return particle;
  };
  const update = (seconds: number) => {
    evaluateSpray(params, seconds, state);
    // Billboards face the active camera; a scene still being set up has none yet
    if (scene.activeCamera) sps.setParticles();
  };
  update(0);
  return { mesh, update };
}
