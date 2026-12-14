import {
  Camera,
  Color3,
  Constants,
  Layer,
  MaterialPluginBase,
  Mesh,
  MeshBuilder,
  RawTexture,
  Scene,
  ShaderLanguage,
  StandardMaterial,
  type AbstractMesh,
  type Material,
  type MaterialDefines,
  type UniformBuffer,
} from "@babylonjs/core";
import { SURFACE_COLORS } from "../terrain/terrain";

/**
 * The web's share of the desktop's TD-113 look (V08), within what WebGL in a browser does well and cheaply:
 * - terrain: the six PBR splat layers (Grass, Sand, Snow, Gravel, Rock, Dirt) blended per pixel from the desktop's weights, each with
 *   world-space tiled procedural detail and a small bump, and triplanar strata on cliffs (no texture downloads);
 * - atmosphere: the sky's zenith-to-horizon gradient behind the scene and distance fog in perspective views;
 * - water: depth-tinted shallow-to-deep colour, a softer edge and foam where the water meets the shore.
 * The parts that stay on the desktop (weather particles, height fog, time of day, reflections, caustics, waterfall mist) are listed in
 * {@link atmosphereLook}'s `notDrawn` and in the backend support matrix. The arithmetic here is plain and tested headless.
 */

// ---- Atmosphere ------------------------------------------------------------------------------------------------------------

export interface Rgb {
  r: number;
  g: number;
  b: number;
}

/** What the web draws of an AtmosphereComponent, read from its saved fields with the desktop's defaults. */
export interface AtmosphereLook {
  zenith: Rgb;
  horizon: Rgb;
  fog: { color: Rgb; start: number; end: number } | null;
  /** The component's features the web does not draw (empty when it draws everything this component asks for). */
  notDrawn: string[];
  /** Multiplier on the sun's brightness (the desktop's `sunlight`, 0 to {@link MAX_SUNLIGHT}); dims the sun disc (V08-002). */
  sunlight: number;
}

/** Largest sunlight multiplier, as the desktop's `AtmosphereComponent.MAX_SUNLIGHT`. */
export const MAX_SUNLIGHT = 4;

/** The desktop `AtmosphereComponent` defaults for a field a file does not have (a clear day). */
const DEFAULT_ZENITH: Rgb = { r: 0.24, g: 0.47, b: 0.85 };
const DEFAULT_HORIZON: Rgb = { r: 0.72, g: 0.83, b: 0.94 };
const DEFAULT_FOG_START = 6000;
const DEFAULT_FOG_END = 40000;

function field(data: Record<string, unknown>, key: string, fallback: number): number {
  const value = data[key];
  return typeof value === "number" && Number.isFinite(value) ? value : fallback;
}

function rgb(data: Record<string, unknown>, prefix: string, fallback: Rgb): Rgb {
  return { r: field(data, `${prefix}R`, fallback.r), g: field(data, `${prefix}G`, fallback.g), b: field(data, `${prefix}B`, fallback.b) };
}

/** Reads an AtmosphereComponent's data into what the web draws; throws when the fog range is inverted (the desktop refuses it too). */
export function atmosphereLook(data: Record<string, unknown>): AtmosphereLook {
  const zenith = rgb(data, "zenith", DEFAULT_ZENITH);
  const horizon = rgb(data, "horizon", DEFAULT_HORIZON);
  const fogOn = data["fog"] !== false;
  const start = field(data, "fogStart", DEFAULT_FOG_START);
  const end = field(data, "fogEnd", DEFAULT_FOG_END);
  if (fogOn && !(end > start)) throw new Error(`Atmosphere fogEnd must be greater than fogStart: ${start} to ${end}`);
  const notDrawn: string[] = [];
  const weather = typeof data["weather"] === "string" ? String(data["weather"]) : "CLEAR";
  if (weather !== "CLEAR" && field(data, "weatherIntensity", 0) > 0) notDrawn.push(`${weather.toLowerCase()} weather`);
  if (data["heightFog"] === true) notDrawn.push("height fog");
  if (data["timeOfDayEnabled"] === true) notDrawn.push("time of day");
  const sunlight = Math.max(0, Math.min(MAX_SUNLIGHT, field(data, "sunlight", 1)));
  return { zenith, horizon, fog: fogOn ? { color: rgb(data, "fog", horizon), start, end } : null, notDrawn, sunlight };
}

/**
 * The sky's colour at {@code t} from the top of the view (0) to the bottom (1): zenith eased into horizon, so most of the sky is a
 * clear blue and the haze sits near the horizon (the desktop's banded analytical sky, sampled down the screen).
 */
export function skyColorAt(look: AtmosphereLook, t: number): Rgb {
  const clamped = Math.max(0, Math.min(1, t));
  const eased = clamped * clamped * (3 - 2 * clamped);
  return {
    r: look.zenith.r + (look.horizon.r - look.zenith.r) * eased,
    g: look.zenith.g + (look.horizon.g - look.zenith.g) * eased,
    b: look.zenith.b + (look.horizon.b - look.zenith.b) * eased,
  };
}

/** Rows of the sky gradient texture: enough that 8-bit steps do not band on a 1080-pixel-high view once filtered. */
export const SKY_GRADIENT_ROWS = 128;

/** A 1 × {@link SKY_GRADIENT_ROWS} RGBA gradient, top row first (zenith) to bottom row (horizon). */
export function skyGradientPixels(look: AtmosphereLook): Uint8Array {
  const pixels = new Uint8Array(SKY_GRADIENT_ROWS * 4);
  for (let row = 0; row < SKY_GRADIENT_ROWS; row++) {
    const c = skyColorAt(look, row / (SKY_GRADIENT_ROWS - 1));
    // Texture rows run bottom-up: the top of the view is the last row
    const at = (SKY_GRADIENT_ROWS - 1 - row) * 4;
    pixels[at] = Math.round(Math.max(0, Math.min(1, c.r)) * 255);
    pixels[at + 1] = Math.round(Math.max(0, Math.min(1, c.g)) * 255);
    pixels[at + 2] = Math.round(Math.max(0, Math.min(1, c.b)) * 255);
    pixels[at + 3] = 255;
  }
  return pixels;
}

/** Draws the sky gradient behind everything and sets the scene's fog; returns the background layer (owned by the scene). */
export function applyAtmosphere(scene: Scene, look: AtmosphereLook): Layer {
  const texture = RawTexture.CreateRGBATexture(skyGradientPixels(look), 1, SKY_GRADIENT_ROWS, scene, false, false,
    Constants.TEXTURE_BILINEAR_SAMPLINGMODE);
  texture.wrapU = Constants.TEXTURE_CLAMP_ADDRESSMODE;
  texture.wrapV = Constants.TEXTURE_CLAMP_ADDRESSMODE;
  const layer = new Layer("sky", null, scene, true);
  layer.texture = texture;
  scene.clearColor.set(look.horizon.r, look.horizon.g, look.horizon.b, 1);
  if (look.fog) {
    scene.fogMode = Scene.FOGMODE_LINEAR;
    scene.fogColor = new Color3(look.fog.color.r, look.fog.color.g, look.fog.color.b);
    scene.fogStart = look.fog.start;
    scene.fogEnd = look.fog.end;
    // Distance fog belongs to perspective views; an orthographic overview sits far back and would be fogged over
    scene.onBeforeRenderObservable.add(() => {
      scene.fogEnabled = scene.activeCamera?.mode !== Camera.ORTHOGRAPHIC_CAMERA;
    });
  } else {
    scene.fogMode = Scene.FOGMODE_NONE;
  }
  return layer;
}

// ---- Sun disc (V08-002) -------------------------------------------------------------------------------------------------

/** A sun lower than this (the y of the unit direction towards it) is below the horizon and not drawn, as on the desktop. */
const SUN_BELOW_HORIZON = -0.05;
/** Height band (in the y of the direction towards the sun) over which a rising sun fades in. */
const SUN_RISE_BAND = 0.2;
/** Share of the light's intensity the disc shows, and its cap, as the desktop's `AtmosphereRenderer`. */
const SUN_STRENGTH_SCALE = 0.75;
const SUN_MAX_STRENGTH = 1.2;
/** A sun fainter than this is not drawn. */
const SUN_MIN_STRENGTH = 0.02;
/**
 * The desktop's three additive glows as (radius as a share of the view height, centre alpha per unit strength, cap): the wide
 * forward-scatter halo, the inner glow and the core disc. Each fades linearly from its centre to its rim.
 */
export const SUN_GLOWS: readonly { radius: number; alpha: number; cap: number }[] = [
  { radius: 0.24, alpha: 0.16, cap: Infinity },
  { radius: 0.095, alpha: 0.34, cap: Infinity },
  { radius: 0.024, alpha: 0.85, cap: 0.92 },
];
/** Pixels per side of the sun glow texture. */
export const SUN_TEXTURE_SIZE = 128;

/** What the sky draws for the sun: the unit direction towards it, its tint and how strong it shows. */
export interface SunLook {
  toSun: { x: number; y: number; z: number };
  tint: Rgb;
  strength: number;
}

/**
 * The sun disc the desktop draws for a directional light (V08-002): towards the light (the opposite of its direction), faded in just
 * above the horizon; null when it is below the horizon or too faint to see.
 *
 * @param intensity the light's intensity already multiplied by the atmosphere's sunlight
 */
export function sunLook(direction: { x: number; y: number; z: number }, tint: Rgb, intensity: number): SunLook | null {
  const length = Math.hypot(direction.x, direction.y, direction.z);
  if (!(length > 0)) return null;
  const toSun = { x: -direction.x / length, y: -direction.y / length, z: -direction.z / length };
  if (toSun.y <= SUN_BELOW_HORIZON) return null;
  const visibility = Math.max(0, Math.min(1, (toSun.y - SUN_BELOW_HORIZON) / SUN_RISE_BAND));
  const strength = Math.max(0, Math.min(SUN_MAX_STRENGTH, intensity * SUN_STRENGTH_SCALE)) * visibility;
  return strength > SUN_MIN_STRENGTH ? { toSun, tint, strength } : null;
}

/**
 * A {@link SUN_TEXTURE_SIZE}-square RGBA texture of the three glows over the halo's width: colour the tint (the core a little
 * whiter), alpha the summed glow, so additive blending (source alpha, one) adds the glows as the desktop does.
 */
export function sunGlowPixels(sun: SunLook): Uint8Array {
  const size = SUN_TEXTURE_SIZE;
  const pixels = new Uint8Array(size * size * 4);
  const halo = SUN_GLOWS[0]!.radius;
  const core = SUN_GLOWS[SUN_GLOWS.length - 1]!;
  for (let y = 0; y < size; y++) {
    for (let x = 0; x < size; x++) {
      // Distance from the centre as a share of the view height (the texture spans the halo's diameter)
      const d = (Math.hypot(x + 0.5 - size / 2, y + 0.5 - size / 2) / (size / 2)) * halo;
      let alpha = 0;
      let coreAlpha = 0;
      for (const glow of SUN_GLOWS) {
        if (d >= glow.radius) continue;
        const a = Math.min(glow.cap, glow.alpha * sun.strength) * (1 - d / glow.radius);
        alpha += a;
        if (glow === core) coreAlpha = a;
      }
      const whiten = alpha > 0 ? coreAlpha / alpha : 0;
      const at = (y * size + x) * 4;
      pixels[at] = Math.round(Math.min(1, sun.tint.r * (1 + 0.08 * whiten)) * 255);
      pixels[at + 1] = Math.round(Math.min(1, sun.tint.g * (1 + 0.06 * whiten)) * 255);
      pixels[at + 2] = Math.round(Math.min(1, sun.tint.b * (1 + 0.02 * whiten)) * 255);
      pixels[at + 3] = Math.round(Math.min(1, alpha) * 255);
    }
  }
  return pixels;
}

/** Centre alpha of the orthographic sun glow per unit strength, its cap, and how much a high sun weakens it (desktop values). */
const SUN_ORTHO_GLOW_ALPHA = 0.14;
const SUN_ORTHO_GLOW_CAP = 0.2;
const SUN_ORTHO_HIGH_SUN_FADE = 0.5;
const SUN_ORTHO_HIGH_SUN_LIMIT = 0.85;
/** Share of the view height the orthographic glow band covers, from the bottom (the desktop's horizon in orthographic views). */
export const SUN_ORTHO_BAND_SHARE = 0.45;

/**
 * Alpha at the bottom of the warm band the desktop draws instead of a disc in orthographic and isometric views: a lower sun glows
 * more.
 */
export function sunOrthoGlowAlpha(sun: SunLook): number {
  const fade = 1 - Math.min(sun.toSun.y, SUN_ORTHO_HIGH_SUN_LIMIT) * SUN_ORTHO_HIGH_SUN_FADE;
  return Math.max(0, Math.min(SUN_ORTHO_GLOW_CAP, SUN_ORTHO_GLOW_ALPHA * sun.strength * fade));
}

/** A 1 × {@link SKY_GRADIENT_ROWS} RGBA texture of the orthographic glow band: the sun's tint, alpha fading upwards to 0 (rows bottom-up). */
export function sunOrthoGlowPixels(sun: SunLook): Uint8Array {
  const pixels = new Uint8Array(SKY_GRADIENT_ROWS * 4);
  const alpha = sunOrthoGlowAlpha(sun);
  for (let row = 0; row < SKY_GRADIENT_ROWS; row++) {
    const height = row / (SKY_GRADIENT_ROWS - 1);
    const at = row * 4;
    pixels[at] = Math.round(Math.max(0, Math.min(1, sun.tint.r)) * 255);
    pixels[at + 1] = Math.round(Math.max(0, Math.min(1, sun.tint.g)) * 255);
    pixels[at + 2] = Math.round(Math.max(0, Math.min(1, sun.tint.b)) * 255);
    pixels[at + 3] = Math.round(Math.max(0, alpha * (1 - height / SUN_ORTHO_BAND_SHARE)) * 255);
  }
  return pixels;
}

/** Share of the camera's far plane at which the sun billboard sits, so it is behind the world but not clipped. */
const SUN_DEPTH_SHARE = 0.9;

/**
 * Adds the sun disc and halo to the sky (V08-002): a billboard that keeps its place in the sky as the camera moves, sized each frame so
 * the halo spans the same share of the view height as on the desktop, drawn after the sky and hidden by anything in front of it. Like
 * the desktop, orthographic and isometric views show a warm glow band low in the sky instead ({@link sunOrthoGlowPixels}).
 *
 * @return the billboard (owned by the scene)
 */
export function addSunDisc(scene: Scene, sun: SunLook): Mesh {
  const glowTexture = RawTexture.CreateRGBATexture(sunOrthoGlowPixels(sun), 1, SKY_GRADIENT_ROWS, scene, false, false,
    Constants.TEXTURE_BILINEAR_SAMPLINGMODE);
  glowTexture.wrapU = Constants.TEXTURE_CLAMP_ADDRESSMODE;
  glowTexture.wrapV = Constants.TEXTURE_CLAMP_ADDRESSMODE;
  glowTexture.hasAlpha = true;
  // Drawn after the sky layer (layers draw in the order they are made), added on top of it
  const glow = new Layer("sun glow", null, scene, true);
  glow.texture = glowTexture;
  glow.alphaBlendingMode = Constants.ALPHA_ADD;
  const texture = RawTexture.CreateRGBATexture(sunGlowPixels(sun), SUN_TEXTURE_SIZE, SUN_TEXTURE_SIZE, scene, false, false,
    Constants.TEXTURE_BILINEAR_SAMPLINGMODE);
  texture.hasAlpha = true;
  const material = new StandardMaterial("sun disc material", scene);
  material.disableLighting = true;
  material.emissiveTexture = texture;
  material.opacityTexture = texture;
  material.alphaMode = Constants.ALPHA_ADD;
  material.disableDepthWrite = true;
  material.backFaceCulling = false;
  material.fogEnabled = false;
  const disc = MeshBuilder.CreatePlane("sun disc", { size: 1 }, scene);
  disc.material = material;
  disc.billboardMode = Mesh.BILLBOARDMODE_ALL;
  disc.isPickable = false;
  disc.applyFog = false;
  disc.doNotSyncBoundingInfo = true;
  disc.alwaysSelectAsActiveMesh = true;
  scene.onBeforeRenderObservable.add(() => {
    const camera = scene.activeCamera;
    disc.isVisible = camera !== null && camera.mode !== Camera.ORTHOGRAPHIC_CAMERA;
    glow.isEnabled = camera !== null && camera.mode === Camera.ORTHOGRAPHIC_CAMERA;
    if (!camera || !disc.isVisible) return;
    const distance = camera.maxZ * SUN_DEPTH_SHARE;
    // Kept at the same offset from the camera, so the sun stays put in the sky however the camera moves
    const eye = camera.globalPosition;
    disc.position.set(eye.x + sun.toSun.x * distance, eye.y + sun.toSun.y * distance, eye.z + sun.toSun.z * distance);
    disc.scaling.setAll(sunBillboardSize(distance, camera.fov));
  });
  return disc;
}

/** Width in scene units of the sun billboard at {@code distance}: the halo's diameter as a share of the view height at that distance. */
export function sunBillboardSize(distance: number, verticalFov: number): number {
  return 2 * SUN_GLOWS[0]!.radius * 2 * distance * Math.tan(verticalFov / 2);
}

// ---- Water shoreline ----------------------------------------------------------------------------------------------------

/** The water fields the shoreline tint reads (a WaterBodyComponent's, with the desktop's defaults). */
export interface ShorelineParams {
  deep: Rgb;
  shallow: Rgb;
  /** Depth (scene units) over which shallow turns to deep. */
  depthTransition: number;
  opacity: number;
  foam: number;
}

/** Depth (scene units) of the foam band along the shore, as a share of the depth transition. */
export const FOAM_BAND_SHARE = 0.18;
/** Opacity right at the waterline, so the shore shows through and the edge is soft. */
export const SHORE_ALPHA = 0.25;

export function shorelineParams(data: Record<string, unknown>): ShorelineParams {
  const deep = rgb(data, "color", { r: 0.12, g: 0.38, b: 0.46 });
  return {
    deep,
    shallow: rgb(data, "shallow", deep),
    depthTransition: Math.max(1, field(data, "depthTransitionDistance", 120)),
    opacity: Math.max(0, Math.min(1, field(data, "opacity", 0.7))),
    foam: Math.max(0, Math.min(1, field(data, "foamIntensity", 0.5))),
  };
}

// ---- Water ripples (V08-002) ---------------------------------------------------------------------------------------------

/** Ripple texture tiles per scene unit, as the desktop's `WaterPbrShader` (`worldUv = position.xz * 0.0022`). */
export const RIPPLE_TILES_PER_UNIT = 0.0022;
/** Sideways drift of the ripples in tiles per second (the desktop's `drift * 0.35`, with `drift = t * 0.028`). */
const RIPPLE_DRIFT_TILES_PER_SECOND = 0.028 * 0.35;
/** Pixels per side of the ripple normal map (the desktop's `WaterProceduralTextures.SIZE`). */
export const RIPPLE_TEXTURE_SIZE = 256;
/** Slope scale from height differences to normals (the desktop's `generateRgbaBytes` strength). */
const RIPPLE_SLOPE = 3.2;
/** Desktop `WaterBodyComponent` default normal strength. */
const DEFAULT_RIPPLE_STRENGTH = 0.75;

/** The desktop's tileable ripple height at (u, v) in [0, 1): six periodic sine octaves (`WaterProceduralTextures.rippleHeight`). */
export function rippleHeight(u: number, v: number): number {
  const twoPi = Math.PI * 2;
  const h = 0.34 * Math.sin(twoPi * (2 * u + v))
    + 0.26 * Math.sin(twoPi * (-3 * u + 2 * v + 0.17))
    + 0.17 * Math.sin(twoPi * (5 * u + 4 * v + 0.41))
    + 0.12 * Math.sin(twoPi * (-4 * u + 6 * v + 0.73))
    + 0.06 * Math.sin(twoPi * (9 * u - 7 * v + 0.29))
    + 0.05 * Math.sin(twoPi * (11 * u + 13 * v + 0.61));
  return h * 0.5 + 0.5;
}

let ripplePixelsCache: Uint8Array | null = null;

/**
 * The ripple normal map (RGBA, {@link RIPPLE_TEXTURE_SIZE} square, tangent-space normal in RGB), made from {@link rippleHeight} with the
 * desktop's central differences so the pattern and its slopes match; it wraps seamlessly. Made once and shared.
 */
export function rippleNormalPixels(): Uint8Array {
  if (ripplePixelsCache) return ripplePixelsCache;
  const size = RIPPLE_TEXTURE_SIZE;
  const height = new Float32Array(size * size);
  for (let y = 0; y < size; y++) for (let x = 0; x < size; x++) height[y * size + x] = rippleHeight(x / size, y / size);
  const pixels = new Uint8Array(size * size * 4);
  for (let y = 0; y < size; y++) {
    for (let x = 0; x < size; x++) {
      const dx = (height[y * size + ((x + 1) % size)]! - height[y * size + ((x - 1 + size) % size)]!) * RIPPLE_SLOPE;
      const dy = (height[((y + 1) % size) * size + x]! - height[((y - 1 + size) % size) * size + x]!) * RIPPLE_SLOPE;
      const inv = 1 / Math.hypot(dx, dy, 1);
      const at = (y * size + x) * 4;
      pixels[at] = Math.round((-dx * inv * 0.5 + 0.5) * 255);
      pixels[at + 1] = Math.round((-dy * inv * 0.5 + 0.5) * 255);
      pixels[at + 2] = Math.round((inv * 0.5 + 0.5) * 255);
      pixels[at + 3] = 255;
    }
  }
  ripplePixelsCache = pixels;
  return pixels;
}

/** How strongly the web's ripples bend the light: the water's `normalStrength` (desktop default 0.75), 0 for none. */
export function rippleStrength(data: Record<string, unknown>): number {
  return Math.max(0, Math.min(2, field(data, "normalStrength", DEFAULT_RIPPLE_STRENGTH)));
}

/**
 * The ripple texture's offset in tiles after {@code seconds}: carried along the flow direction at the flow speed and drifting slowly
 * sideways, as the desktop's first ripple octave.
 */
export function rippleOffset(seconds: number, flowX: number, flowZ: number, flowSpeed: number): { u: number; v: number } {
  const length = Math.hypot(flowX, flowZ);
  const fx = length > 0 ? flowX / length : 1;
  const fz = length > 0 ? flowZ / length : 0;
  const along = flowSpeed * seconds * RIPPLE_TILES_PER_UNIT;
  const side = seconds * RIPPLE_DRIFT_TILES_PER_SECOND;
  // Sampling at uv − flow × shift moves the pattern along +flow; the perpendicular is (−fz, fx)
  return { u: -fx * along + -fz * side, v: -fz * along + fx * side };
}

/** How much finer the desktop's second ripple octave tiles than the first (`WaterPbrShader`, MEDIUM and HIGH quality). */
export const RIPPLE_OCTAVE2_TILING = 1.85;
/** How much faster the second octave moves along the flow than the first. */
const RIPPLE_OCTAVE2_FLOW = 1.45;
/** The second octave's sideways drift share (the first's is 0.35, counter-scrolling). */
const RIPPLE_OCTAVE2_DRIFT = 0.65;
/** The second octave's fixed phase, so the two octaves never line up. */
const RIPPLE_OCTAVE2_PHASE = { u: 0.37, v: 0.61 };
/** The desktop's octave mix: `n = n1 × 0.58 + n2 × 0.42`. */
export const RIPPLE_OCTAVE1_WEIGHT = 0.58;
export const RIPPLE_OCTAVE2_WEIGHT = 0.42;
/** The desktop's normal scale: the ripple slope times `normalStrength × 0.55` is added to the surface normal. */
const RIPPLE_NORMAL_SCALE = 0.55;

/**
 * The second ripple octave's texture offset at {@code seconds}, as the desktop's `uv2`: the world position times
 * {@link RIPPLE_OCTAVE2_TILING} (applied in the shader), moved 1.45× as fast along the flow, drifting the other way sideways, plus a
 * fixed phase.
 */
export function rippleOffset2(seconds: number, flowX: number, flowZ: number, flowSpeed: number): { u: number; v: number } {
  const length = Math.hypot(flowX, flowZ);
  const fx = length > 0 ? flowX / length : 1;
  const fz = length > 0 ? flowZ / length : 0;
  const along = flowSpeed * seconds * RIPPLE_TILES_PER_UNIT * RIPPLE_OCTAVE2_FLOW;
  const side = seconds * 0.028 * RIPPLE_OCTAVE2_DRIFT;
  // uv2 = … − flow × along − perp × side, with perp = (−fz, fx)
  return { u: -fx * along + fz * side + RIPPLE_OCTAVE2_PHASE.u, v: -fz * along - fx * side + RIPPLE_OCTAVE2_PHASE.v };
}

/** How strongly the second octave tilts the normal: the component's ripple strength × the desktop's normal scale × its octave weight. */
export function rippleOctave2Strength(strength: number): number {
  return strength * RIPPLE_NORMAL_SCALE * RIPPLE_OCTAVE2_WEIGHT;
}

/**
 * The desktop's second ripple octave on a web water surface (V08-002): samples the material's own ripple normal map (its bump texture,
 * the first octave) again at the desktop's finer, faster-moving world UV and tilts the normal by it, so lighting, specular and the sky
 * reflection see both octaves. The first octave's bump level is lowered to the desktop's 0.58 share where this plugin runs.
 */
export class WaterRippleOctavePlugin extends MaterialPluginBase {
  private offset = { u: 0, v: 0 };
  private strength = 0;

  constructor(material: Material) {
    super(material, "WaterRippleOctave", 205, { WATERRIPPLE2: false }, true, true);
  }

  /** Sets the tilt strength ({@link rippleOctave2Strength}; 0 switches the octave off). */
  configure(strength: number): void {
    this.strength = strength;
    this.markAllDefinesAsDirty();
  }

  /** Moves the octave to this frame's offset ({@link rippleOffset2}). */
  setOffset(u: number, v: number): void {
    this.offset.u = u;
    this.offset.v = v;
  }

  override getClassName(): string {
    return "WaterRippleOctavePlugin";
  }

  override isCompatible(shaderLanguage: ShaderLanguage): boolean {
    return shaderLanguage === ShaderLanguage.GLSL;
  }

  override prepareDefines(defines: MaterialDefines): void {
    // Reads the bump texture's sampler, which the shader only declares with BUMP
    defines["WATERRIPPLE2"] = this.strength > 0 && defines["BUMP"] === true;
  }

  override getUniforms(): { ubo: { name: string; size: number; type: string }[]; fragment: string } {
    return { ubo: [{ name: "waterRipple2", size: 4, type: "vec4" }], fragment: "#ifdef WATERRIPPLE2\nuniform vec4 waterRipple2;\n#endif" };
  }

  override bindForSubMesh(uniformBuffer: UniformBuffer): void {
    if (this.strength > 0) uniformBuffer.updateFloat4("waterRipple2", this.offset.u, this.offset.v, this.strength, RIPPLE_OCTAVE2_TILING);
  }

  override getCustomCode(shaderType: string): Record<string, string> | null {
    if (shaderType !== "fragment") return null;
    return {
      CUSTOM_FRAGMENT_BEFORE_LIGHTS: `#ifdef WATERRIPPLE2
vec2 wr2Uv = vPositionW.xz * (${RIPPLE_TILES_PER_UNIT} * waterRipple2.w) + waterRipple2.xy;
vec2 wr2Slope = texture2D(bumpSampler, wr2Uv).rg * 2.0 - 1.0;
normalW = normalize(normalW + vec3(wr2Slope.x, 0.0, wr2Slope.y) * waterRipple2.z);
#endif`,
    };
  }
}

// ---- Water sky reflection (V08-002) --------------------------------------------------------------------------------------

/** Desktop `WaterBodyComponent` default reflection strength. */
const DEFAULT_WATER_REFLECTION = 0.72;
/** The desktop's sky reflection tint without an atmosphere or sky light (its linear (0.28, 0.44, 0.64) in sRGB). */
const DEFAULT_REFLECTION_TINT: Rgb = { r: 0.56, g: 0.69, b: 0.82 };

/** How strongly the water reflects the sky: its `reflectionStrength` (desktop default 0.72), within 0 to 1. */
export function reflectionStrength(data: Record<string, unknown>): number {
  return Math.max(0, Math.min(1, field(data, "reflectionStrength", DEFAULT_WATER_REFLECTION)));
}

/**
 * The sky colour the water reflects, as the desktop's `SceneRenderer3D.updateWaterReflectionTint`: with an atmosphere, its horizon and
 * zenith mixed 65 / 35 and scaled by its sunlight; else the sky light's colour scaled by its intensity; else a clear blue. In sRGB, as
 * the web's materials shade.
 */
export function waterReflectionTint(atmosphere: AtmosphereLook | null, skyLight: { color: Rgb; intensity: number } | null): Rgb {
  if (atmosphere) {
    const scale = Math.max(0.12, atmosphere.sunlight * 0.85);
    return {
      r: (atmosphere.horizon.r * 0.65 + atmosphere.zenith.r * 0.35) * scale,
      g: (atmosphere.horizon.g * 0.65 + atmosphere.zenith.g * 0.35) * scale,
      b: (atmosphere.horizon.b * 0.65 + atmosphere.zenith.b * 0.35) * scale,
    };
  }
  if (skyLight) {
    const scale = Math.max(0.15, skyLight.intensity);
    return { r: skyLight.color.r * scale, g: skyLight.color.g * scale, b: skyLight.color.b * scale };
  }
  return { ...DEFAULT_REFLECTION_TINT };
}

/**
 * The desktop water shader's Schlick Fresnel (`WaterPbrShader`): how much sky the water reflects where the view meets its surface at
 * {@code cosine} (1 looking straight down, 0 at grazing), scaled by the reflection strength and capped at 0.82.
 */
export function waterFresnel(cosine: number, strength: number): number {
  const om = 1 - Math.max(0, Math.min(1, cosine));
  const om2 = om * om;
  return Math.max(0, Math.min(0.82, (0.02 + 0.98 * om2 * om2 * om) * strength));
}

/** Share of the Fresnel weight the desktop adds as sky colour (`outFresnelTint = tint * fresnel * 0.72`). */
export const REFLECTION_TINT_SHARE = 0.72;

/**
 * Adds the desktop's Fresnel sky reflection to a water surface's standard material (V08-002): the sky tint times {@link waterFresnel}
 * of the (rippled) normal and the view, added to the lit colour as the desktop adds it to the specular light. Planar reflections of
 * the scene are not drawn.
 */
export class WaterReflectionPlugin extends MaterialPluginBase {
  private tint: Rgb = { r: 0, g: 0, b: 0 };
  private strength = 0;

  constructor(material: Material) {
    super(material, "WaterReflection", 210, { WATERREFLECT: false }, true, true);
  }

  /** Sets the sky tint and the reflection strength (0 switches the reflection off). */
  configure(tint: Rgb, strength: number): void {
    this.tint = { ...tint };
    this.strength = strength;
    this.markAllDefinesAsDirty();
  }

  override getClassName(): string {
    return "WaterReflectionPlugin";
  }

  override isCompatible(shaderLanguage: ShaderLanguage): boolean {
    return shaderLanguage === ShaderLanguage.GLSL;
  }

  override prepareDefines(defines: MaterialDefines): void {
    defines["WATERREFLECT"] = this.strength > 0;
  }

  override getUniforms(): { ubo: { name: string; size: number; type: string }[]; fragment: string } {
    return { ubo: [{ name: "waterReflect", size: 4, type: "vec4" }], fragment: "#ifdef WATERREFLECT\nuniform vec4 waterReflect;\n#endif" };
  }

  override bindForSubMesh(uniformBuffer: UniformBuffer): void {
    if (this.strength > 0) uniformBuffer.updateFloat4("waterReflect", this.tint.r, this.tint.g, this.tint.b, this.strength);
  }

  override getCustomCode(shaderType: string): Record<string, string> | null {
    if (shaderType !== "fragment") return null;
    return {
      CUSTOM_FRAGMENT_BEFORE_FOG: `#ifdef WATERREFLECT
float wrOm = 1.0 - clamp(abs(dot(normalW, viewDirectionW)), 0.0, 1.0);
float wrOm2 = wrOm * wrOm;
float wrFresnel = clamp((0.02 + 0.98 * (wrOm2 * wrOm2 * wrOm)) * waterReflect.a, 0.0, 0.82);
color.rgb += waterReflect.rgb * (wrFresnel * ${REFLECTION_TINT_SHARE.toFixed(2)});
#endif`,
    };
  }
}

/** Desktop `WaterBodyComponent` defaults for the fields only the desktop draws (WEB-001). */
/** Desktop `WaterfallComponent` defaults for the fields only the desktop draws (WEB-001). */

/**
 * The features of a WaterBodyComponent that are switched on but that the web does not draw (WEB-001), named for the editor's
 * "Not shown on the web" note like {@link AtmosphereLook.notDrawn}; the fields stay in the file unchanged. Ripples are drawn (one
 * octave of the desktop's three, V08-002); reflections are not.
 */
export function waterNotDrawn(data: Record<string, unknown>): string[] {
  const notDrawn: string[] = [];
  // The sky's Fresnel reflection is drawn (V08-002); reflections of the scene itself are not
  if (data["planarReflection"] === true) notDrawn.push("planar reflections");
  return notDrawn;
}

/**
 * The features of a WaterfallComponent that are switched on but that the web does not draw (WEB-001): the web draws a tinted
 * ribbon, a splash disc and (V08-002) the desktop's mist and splash spray and the curtain's foam shading (`waterfallCurtain.ts`), so
 * nothing the component switches on is left undrawn; kept so a later waterfall feature can be named the same way.
 */
export function waterfallNotDrawn(data: Record<string, unknown>): string[] {
  void data;
  return [];
}

/**
 * The water's colour and opacity at a point {@code depth} scene units above the ground (negative: the ground is above the water there,
 * which is hidden): shallow near the shore turning deep with depth, a soft edge, and foam in a thin band at the waterline.
 */
export function shorelineColor(depth: number, p: ShorelineParams): { r: number; g: number; b: number; a: number } {
  if (depth <= 0) return { ...p.shallow, a: 0 };
  const t = Math.min(1, depth / p.depthTransition);
  const s = t * t * (3 - 2 * t);
  let r = p.shallow.r + (p.deep.r - p.shallow.r) * s;
  let g = p.shallow.g + (p.deep.g - p.shallow.g) * s;
  let b = p.shallow.b + (p.deep.b - p.shallow.b) * s;
  const band = p.depthTransition * FOAM_BAND_SHARE;
  const foam = depth < band ? p.foam * (1 - depth / band) : 0;
  r += (0.95 - r) * foam;
  g += (0.97 - g) * foam;
  b += (0.98 - b) * foam;
  const edge = Math.min(1, depth / band);
  const a = SHORE_ALPHA + (p.opacity - SHORE_ALPHA) * Math.max(edge, s) + (1 - p.opacity) * foam * 0.6;
  return { r, g, b, a: Math.max(0, Math.min(1, a)) };
}

// ---- Terrain splat material ------------------------------------------------------------------------------------------------

/** World units over which each layer's detail repeats (the desktop's world-space tiling: grass coarse, gravel fine). */
export const SPLAT_TILE_SIZES = [160, 120, 220, 70, 260, 140] as const;
/** How strongly each layer's detail bumps the lighting (rock and gravel most, snow least). */
export const SPLAT_BUMP = [0.35, 0.2, 0.12, 0.45, 0.7, 0.3] as const;

const glslVec3 = (c: readonly number[]) => `vec3(${c.map((v) => v.toFixed(4)).join(", ")})`;

/** The layer colours (sRGB, the desktop's swatches) as GLSL constants, so the shader needs no uniform array. */
function layerColorConstants(): string {
  const names = ["GRASS", "SAND", "SNOW", "GRAVEL", "ROCK", "DIRT"];
  return names.map((name, i) => `const vec3 SPLAT_${name} = ${glslVec3(SURFACE_COLORS[i + 1]!)};`).join("\n");
}

const FRAGMENT_DEFINITIONS = `
varying vec4 vSplat0;
varying vec2 vSplat1;
${layerColorConstants()}
float splatHash(vec2 p) { p = fract(p * vec2(123.34, 456.21)); p += dot(p, p + 45.32); return fract(p.x * p.y); }
float splatNoise(vec2 p) {
  vec2 i = floor(p); vec2 f = fract(p); vec2 u = f * f * (3.0 - 2.0 * f);
  return mix(mix(splatHash(i), splatHash(i + vec2(1.0, 0.0)), u.x), mix(splatHash(i + vec2(0.0, 1.0)), splatHash(i + vec2(1.0, 1.0)), u.x), u.y);
}
float splatFbm(vec2 p, float detail) {
  float v = 0.5 * splatNoise(p) + 0.25 * splatNoise(p * 2.03 + 17.1);
  v += 0.125 * detail * splatNoise(p * 4.01 + 41.7) + 0.0625 * detail * splatNoise(p * 8.13 + 7.3);
  return v / (0.75 + 0.1875 * detail);
}
// Fades the finest octaves where a pixel covers more than they can show (procedural mip-mapping)
float splatDetail(vec2 p) { vec2 w = fwidth(p); return 1.0 - smoothstep(0.15, 0.6, max(w.x, w.y)); }
vec3 splatAlbedo(vec3 pos, vec3 n) {
  vec4 w0 = max(vSplat0, 0.0); vec2 w1 = max(vSplat1, 0.0);
  float total = max(w0.x + w0.y + w0.z + w0.w + w1.x + w1.y, 1e-4);
  vec3 c = vec3(0.0);
  vec2 g = pos.xz / ${SPLAT_TILE_SIZES[0].toFixed(1)};
  float gd = splatDetail(g * 8.0);
  float broad = splatNoise(pos.xz / 900.0);
  if (w0.x > 0.004) {
    float m = splatFbm(g, gd);
    vec3 grass = SPLAT_GRASS * mix(0.74, 1.14, m) * mix(0.9, 1.08, broad);
    grass = mix(grass, grass * vec3(1.12, 1.08, 0.78), smoothstep(0.62, 0.9, splatNoise(pos.xz / 320.0)));
    c += grass * w0.x;
  }
  if (w0.y > 0.004) {
    vec2 s = pos.xz / ${SPLAT_TILE_SIZES[1].toFixed(1)};
    c += SPLAT_SAND * mix(0.88, 1.08, splatFbm(s * 3.0, splatDetail(s * 24.0))) * w0.y;
  }
  if (w0.z > 0.004) {
    vec2 s = pos.xz / ${SPLAT_TILE_SIZES[2].toFixed(1)};
    c += SPLAT_SNOW * mix(0.9, 1.03, splatFbm(s, splatDetail(s * 8.0))) * w0.z;
  }
  if (w0.w > 0.004) {
    vec2 s = pos.xz / ${SPLAT_TILE_SIZES[3].toFixed(1)};
    float pebbles = splatNoise(s * 6.0);
    c += SPLAT_GRAVEL * mix(0.7, 1.2, mix(0.5, pebbles, splatDetail(s * 48.0))) * w0.w;
  }
  if (w1.x > 0.004) {
    // Rock: triplanar so cliffs are not stretched, with horizontal strata
    vec3 a = abs(n); a = pow(a, vec3(4.0)); a /= (a.x + a.y + a.z);
    float t = ${SPLAT_TILE_SIZES[4].toFixed(1)};
    float r = splatFbm(pos.zy / t * 2.0, 1.0) * a.x + splatFbm(pos.xz / t * 2.0, 1.0) * a.y + splatFbm(pos.xy / t * 2.0, 1.0) * a.z;
    float strata = 0.5 + 0.5 * sin(pos.y / 22.0 + r * 5.0);
    c += SPLAT_ROCK * mix(0.72, 1.16, r) * mix(0.9, 1.06, strata) * w1.x;
  }
  if (w1.y > 0.004) {
    vec2 s = pos.xz / ${SPLAT_TILE_SIZES[5].toFixed(1)};
    c += SPLAT_DIRT * mix(0.78, 1.12, splatFbm(s * 2.0, splatDetail(s * 16.0))) * w1.y;
  }
  return c / total;
}
// A small bump from each layer's detail, weighted like the colour
vec3 splatBump(vec3 pos, vec3 n) {
  vec4 w0 = max(vSplat0, 0.0); vec2 w1 = max(vSplat1, 0.0);
  float strength = (w0.x * ${SPLAT_BUMP[0]} + w0.y * ${SPLAT_BUMP[1]} + w0.z * ${SPLAT_BUMP[2]} + w0.w * ${SPLAT_BUMP[3]}
    + w1.x * ${SPLAT_BUMP[4]} + w1.y * ${SPLAT_BUMP[5]});
  vec2 p = pos.xz / 48.0;
  float fade = splatDetail(p * 4.0);
  float e = 0.35;
  float h0 = splatFbm(p, fade);
  float hx = splatFbm(p + vec2(e, 0.0), fade);
  float hz = splatFbm(p + vec2(0.0, e), fade);
  vec3 g = vec3(hx - h0, 0.0, hz - h0) / e;
  return normalize(n - strength * fade * 0.6 * g * (1.0 - abs(n.y) * 0.3));
}
`;

/**
 * The terrain splat material (V08): a plugin on Babylon's standard material that replaces the vertex colour with the six-layer
 * procedural splat and bumps the normal, so the scene's lights, shadows and fog still apply. GLSL (WebGL) only.
 */
export class TerrainSplatPlugin extends MaterialPluginBase {
  constructor(material: Material) {
    super(material, "TerrainSplat", 200, { TERRAINSPLAT: false }, true, true);
  }

  override getClassName(): string {
    return "TerrainSplatPlugin";
  }

  override isCompatible(shaderLanguage: ShaderLanguage): boolean {
    return shaderLanguage === ShaderLanguage.GLSL;
  }

  override prepareDefines(defines: MaterialDefines, _scene: Scene, mesh: AbstractMesh): void {
    defines["TERRAINSPLAT"] = mesh.isVerticesDataPresent(SPLAT0_KIND) && mesh.isVerticesDataPresent(SPLAT1_KIND);
  }

  override getAttributes(attributes: string[], _scene: Scene, mesh: AbstractMesh): void {
    if (mesh.isVerticesDataPresent(SPLAT0_KIND) && mesh.isVerticesDataPresent(SPLAT1_KIND)) attributes.push(SPLAT0_KIND, SPLAT1_KIND);
  }

  override getCustomCode(shaderType: string): Record<string, string> | null {
    if (shaderType === "vertex") {
      return {
        CUSTOM_VERTEX_DEFINITIONS: `#ifdef TERRAINSPLAT\nattribute vec4 ${SPLAT0_KIND};\nattribute vec2 ${SPLAT1_KIND};\nvarying vec4 vSplat0;\nvarying vec2 vSplat1;\n#endif`,
        CUSTOM_VERTEX_MAIN_END: `#ifdef TERRAINSPLAT\nvSplat0 = ${SPLAT0_KIND};\nvSplat1 = ${SPLAT1_KIND};\n#endif`,
      };
    }
    return {
      CUSTOM_FRAGMENT_DEFINITIONS: `#ifdef TERRAINSPLAT\n${FRAGMENT_DEFINITIONS}\n#endif`,
      // Into the base colour, where vertex colours go: the standard material clamps the light before multiplying by it, so the ground is
      // exactly as bright as the vertex-coloured terrain it replaces
      CUSTOM_FRAGMENT_UPDATE_DIFFUSE: "#ifdef TERRAINSPLAT\nbaseColor.rgb *= splatAlbedo(vPositionW, normalW);\n#endif",
      CUSTOM_FRAGMENT_BEFORE_LIGHTS: "#ifdef TERRAINSPLAT\nnormalW = splatBump(vPositionW, normalW);\n#endif",
    };
  }
}

/** Vertex buffer kinds of the splat weights: layers 0-3 (Grass, Sand, Snow, Gravel) and 4-5 (Rock, Dirt). */
export const SPLAT0_KIND = "splat0";
export const SPLAT1_KIND = "splat1";

/** Splits six weights per point into the two vertex buffers the splat material reads. */
export function splatBuffers(splat: Float32Array): { splat0: Float32Array; splat1: Float32Array } {
  if (splat.length % 6 !== 0) throw new Error(`splat weights must come in sixes: ${splat.length}`);
  const points = splat.length / 6;
  const splat0 = new Float32Array(points * 4);
  const splat1 = new Float32Array(points * 2);
  for (let p = 0; p < points; p++) {
    for (let i = 0; i < 4; i++) splat0[p * 4 + i] = splat[p * 6 + i]!;
    splat1[p * 2] = splat[p * 6 + 4]!;
    splat1[p * 2 + 1] = splat[p * 6 + 5]!;
  }
  return { splat0, splat1 };
}
