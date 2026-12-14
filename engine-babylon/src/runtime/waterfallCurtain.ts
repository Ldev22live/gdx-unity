import {
  Constants,
  MaterialPluginBase,
  RawTexture,
  ShaderLanguage,
  type Material,
  type MaterialDefines,
  type Scene,
  type UniformBuffer,
} from "@babylonjs/core";

/**
 * The waterfall curtain's falling foam on the web (V08-002): a port of the desktop `WaterfallPbrShader`'s curtain (mode 0) at its
 * default MEDIUM quality — two layers of the desktop's foam and streak noise scrolling down at the flow speed, foam at the lip and the
 * plunge base, soft side, top and bottom edges — on the web's flat curtain. The noise is the desktop's `WaterProceduralTextures` foam
 * (blue) and streak (alpha) channels, computed with the same hash. The desktop's curved curtain shape is not drawn.
 */

/** Pixels per side of the noise texture, as the desktop's `WaterProceduralTextures.SIZE`. */
export const CURTAIN_NOISE_SIZE = 256;
/** Desktop `WaterfallComponent` default foam intensity. */
const DEFAULT_CURTAIN_FOAM = 0.85;
/** The desktop's curtain scroll: `flowSpeed × 0.0045` noise tiles per second. */
export const CURTAIN_SPEED_PER_FLOW = 0.0045;

/** The desktop's integer hash to [0, 1] (`WaterProceduralTextures.hash01`), with Java's 32-bit integer arithmetic. */
export function noiseHash01(x: number, y: number, seed: number): number {
  let n = (Math.imul(x, 374761393) + Math.imul(y, 668265263) + Math.imul(seed, 1442695041)) | 0;
  n = Math.imul(n ^ (n >>> 13), 1274126177);
  n ^= n >>> 16;
  return (n & 0xffff) / 65535;
}

/** The desktop's tileable value noise (`periodicValueNoise`): smoothstep-blended hashes on a {@code period}² lattice. */
export function periodicValueNoise(u: number, v: number, period: number, seed: number): number {
  const fx = (((u % 1) + 1) % 1) * period;
  const fy = (((v % 1) + 1) % 1) * period;
  const x0 = Math.floor(fx) % period;
  const y0 = Math.floor(fy) % period;
  const x1 = (x0 + 1) % period;
  const y1 = (y0 + 1) % period;
  let tx = fx - Math.floor(fx);
  let ty = fy - Math.floor(fy);
  tx = tx * tx * (3 - 2 * tx);
  ty = ty * ty * (3 - 2 * ty);
  const h00 = noiseHash01(x0, y0, seed);
  const h10 = noiseHash01(x1, y0, seed);
  const h01 = noiseHash01(x0, y1, seed);
  const h11 = noiseHash01(x1, y1, seed);
  const a = h00 + (h10 - h00) * tx;
  const b = h01 + (h11 - h01) * tx;
  return a + (b - a) * ty;
}

const clamp01 = (value: number) => Math.max(0, Math.min(1, value));

/** The desktop's lacy foam pattern (`cellularFoam`): three noise octaves with a ridged contrast. */
export function cellularFoam(u: number, v: number): number {
  const fbm = periodicValueNoise(u, v, 8, 17) * 0.52 + periodicValueNoise(u, v, 16, 43) * 0.32 + periodicValueNoise(u, v, 32, 97) * 0.16;
  const ridge = 1 - Math.abs(fbm * 2 - 1);
  return clamp01(ridge * ridge * 0.65 + fbm * 0.45);
}

/** The desktop's stretched falling-streak noise (`verticalStreak`). */
export function verticalStreak(u: number, v: number): number {
  const fine = periodicValueNoise(u, v, 24, 131);
  const stretched = periodicValueNoise(u * 2, v * 0.5, 12, 211);
  const ripple = 0.5 + 0.5 * Math.sin(Math.PI * 2 * (10 * u + 2 * v + stretched * 0.45));
  return clamp01(stretched * 0.5 + fine * 0.25 + ripple * 0.25);
}

let cachedNoise: Uint8Array | null = null;

/** The curtain noise texture (RGBA, {@link CURTAIN_NOISE_SIZE} square): foam in blue, streaks in alpha, as the desktop's texture. */
export function curtainNoisePixels(): Uint8Array {
  if (cachedNoise) return cachedNoise;
  const size = CURTAIN_NOISE_SIZE;
  const pixels = new Uint8Array(size * size * 4);
  for (let y = 0; y < size; y++) {
    const v = y / size;
    for (let x = 0; x < size; x++) {
      const u = x / size;
      const at = (y * size + x) * 4;
      pixels[at + 2] = Math.round(cellularFoam(u, v) * 255);
      pixels[at + 3] = Math.round(verticalStreak(u, v) * 255);
    }
  }
  cachedNoise = pixels;
  return pixels;
}

/** A WaterfallComponent's `foamIntensity` (desktop default 0.85), within 0 to 1. */
export function curtainFoamIntensity(data: Record<string, unknown>): number {
  const value = data["foamIntensity"];
  return clamp01(typeof value === "number" && Number.isFinite(value) ? value : DEFAULT_CURTAIN_FOAM);
}

const smoothstep = (edge0: number, edge1: number, x: number) => {
  const t = clamp01((x - edge0) / (edge1 - edge0));
  return t * t * (3 - 2 * t);
};

/**
 * The desktop curtain's foam amount at height {@code v} (the lip 0 to the plunge base 1) for the sampled {@code streak} and {@code foam}
 * noise: lip foam, base foam and streak foam, times the intensity. The shader evaluates the same.
 */
export function curtainFoamAmount(v: number, streak: number, foam: number, intensity: number): number {
  const lipFoam = (1 - smoothstep(0.02, 0.22, v)) * 0.78;
  const baseFoam = smoothstep(0.66, 0.98, v) * 0.95;
  const streakFoam = smoothstep(0.42, 0.84, streak * 0.65 + foam * 0.35) * 0.72;
  return clamp01((lipFoam + baseFoam + streakFoam) * intensity);
}

/** The curtain's edge fade at ({@code u}, {@code v}): soft sides, a soft top and a soft bottom, as the desktop. */
export function curtainEdgeFade(u: number, v: number): number {
  return smoothstep(0, 0.14, u) * (1 - smoothstep(0.86, 1, u)) * smoothstep(0, 0.05, v) * (1 - smoothstep(0.92, 1, v));
}

/**
 * The curtain foam on the waterfall's standard material. The curtain coordinates come from the plane's own vertices (width and height
 * in a uniform), so no UV set is needed. The foam whitens the diffuse colour before lighting, as the desktop's foam is lit, and sets
 * the opacity as the desktop does.
 */
export class WaterfallCurtainPlugin extends MaterialPluginBase {
  private size = { width: 1, height: 1 };
  private seconds = 0;
  private speed = 0;
  private intensity = 0;
  private texture: RawTexture | null = null;

  constructor(material: Material) {
    super(material, "WaterfallCurtain", 205, { WATERFALLCURTAIN: false }, true, true);
  }

  /** Sets the curtain's size, scroll speed (noise tiles per second), foam intensity and noise texture; intensity 0 switches it off. */
  configure(width: number, height: number, speed: number, intensity: number, texture: RawTexture): void {
    this.size = { width: Math.max(width, 1e-3), height: Math.max(height, 1e-3) };
    this.speed = speed;
    this.intensity = intensity;
    this.texture = texture;
    this.markAllDefinesAsDirty();
  }

  /** Moves the foam to {@code seconds}. */
  setTime(seconds: number): void {
    this.seconds = seconds;
  }

  /** The time the foam was last moved to (for tests). */
  get time(): number {
    return this.seconds;
  }

  override getClassName(): string {
    return "WaterfallCurtainPlugin";
  }

  override isCompatible(shaderLanguage: ShaderLanguage): boolean {
    return shaderLanguage === ShaderLanguage.GLSL;
  }

  override prepareDefines(defines: MaterialDefines): void {
    defines["WATERFALLCURTAIN"] = this.intensity > 0 && this.texture !== null;
  }

  override getSamplers(samplers: string[]): void {
    samplers.push("waterfallNoiseSampler");
  }

  override getUniforms(): { ubo: { name: string; size: number; type: string }[]; vertex: string; fragment: string } {
    const declarations = "#ifdef WATERFALLCURTAIN\nuniform vec4 waterfallCurtain;\nuniform vec4 waterfallFoam;\n#endif";
    return {
      ubo: [
        { name: "waterfallCurtain", size: 4, type: "vec4" },
        { name: "waterfallFoam", size: 4, type: "vec4" },
      ],
      vertex: declarations,
      fragment: declarations,
    };
  }

  override bindForSubMesh(uniformBuffer: UniformBuffer): void {
    if (this.intensity <= 0 || !this.texture) return;
    uniformBuffer.updateFloat4("waterfallCurtain", this.size.width, this.size.height, this.seconds, this.speed);
    uniformBuffer.updateFloat4("waterfallFoam", this.intensity, 0, 0, 0);
    uniformBuffer.setTexture("waterfallNoiseSampler", this.texture);
  }

  override getCustomCode(shaderType: string): Record<string, string> | null {
    if (shaderType === "vertex") {
      return {
        CUSTOM_VERTEX_DEFINITIONS: "#ifdef WATERFALLCURTAIN\nvarying vec2 vWfUv;\n#endif",
        // u across the curtain, v from the lip (top) down to the plunge base
        CUSTOM_VERTEX_MAIN_END: "#ifdef WATERFALLCURTAIN\nvWfUv = vec2(position.x / waterfallCurtain.x + 0.5, 0.5 - position.y / waterfallCurtain.y);\n#endif",
      };
    }
    return {
      CUSTOM_FRAGMENT_DEFINITIONS: `#ifdef WATERFALLCURTAIN\nvarying vec2 vWfUv;\nuniform sampler2D waterfallNoiseSampler;\n#endif`,
      CUSTOM_FRAGMENT_UPDATE_DIFFUSE: `#ifdef WATERFALLCURTAIN
float wfT = waterfallCurtain.z * waterfallCurtain.w;
vec4 wfA = texture2D(waterfallNoiseSampler, vec2(vWfUv.x * 2.2, vWfUv.y * 1.8 - wfT));
vec4 wfB = texture2D(waterfallNoiseSampler, vec2(vWfUv.x * 3.8 + 0.31, vWfUv.y * 2.9 - wfT * 1.48));
float wfStreak = wfA.a * 0.55 + wfB.a * 0.45;
float wfFoamNoise = wfA.b * 0.50 + wfB.b * 0.50;
float wfLip = (1.0 - smoothstep(0.02, 0.22, vWfUv.y)) * 0.78;
float wfBase = smoothstep(0.66, 0.98, vWfUv.y) * 0.95;
float wfStreakFoam = smoothstep(0.42, 0.84, wfStreak * 0.65 + wfFoamNoise * 0.35) * 0.72;
float wfFoam = clamp((wfLip + wfBase + wfStreakFoam) * waterfallFoam.x, 0.0, 1.0);
float wfFade = smoothstep(0.0, 0.14, vWfUv.x) * (1.0 - smoothstep(0.86, 1.0, vWfUv.x)) * smoothstep(0.0, 0.05, vWfUv.y) * (1.0 - smoothstep(0.92, 1.0, vWfUv.y));
diffuseColor = mix(diffuseColor, vec3(0.90, 0.94, 0.98), wfFoam * 0.90);
alpha = clamp(wfFade * mix(alpha * 0.75, 0.96, wfFoam), 0.0, 0.96);
#endif`,
    };
  }
}

/** Creates the curtain noise texture (mipmapped, repeating) for {@link WaterfallCurtainPlugin}. */
export function createCurtainNoiseTexture(scene: Scene, name: string): RawTexture {
  const texture = RawTexture.CreateRGBATexture(curtainNoisePixels(), CURTAIN_NOISE_SIZE, CURTAIN_NOISE_SIZE, scene, true, false,
    Constants.TEXTURE_TRILINEAR_SAMPLINGMODE);
  texture.name = name;
  texture.wrapU = Constants.TEXTURE_WRAP_ADDRESSMODE;
  texture.wrapV = Constants.TEXTURE_WRAP_ADDRESSMODE;
  return texture;
}
