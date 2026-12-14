/**
 * The Studio view's camera arithmetic (V08, the desktop's V02 isometric ergonomics): orthographic extents, wheel zoom that keeps the
 * point under the pointer still, Fit World / Fit Selection framing, and grid and snap steps. Plain numbers and vectors, no Babylon, so
 * it is tested headless; `EditorApp` applies the results to the orbit camera.
 */

export interface Vec3 {
  x: number;
  y: number;
  z: number;
}

/** Orbit angles (Babylon `ArcRotateCamera` alpha and beta, radians) and projection of each Studio camera choice. */
export const STUDIO_VIEWS = {
  // The desktop's ViewKind.ISOMETRIC: from (+X, +Y, +Z) towards the target, so 45 degrees round and arctan(1/sqrt 2) = 35.26 degrees
  // down (beta is measured from straight up); the three scene axes are equally foreshortened
  isometric: { alpha: Math.PI / 4, beta: Math.atan(Math.SQRT2), orthographic: true },
  // Beta must stay off 0, where the orbit camera's up direction is undefined
  top: { alpha: Math.PI / 2, beta: 0.0001, orthographic: true },
  perspective: { alpha: Math.PI / 2, beta: 1.1, orthographic: false },
} as const;

/** One wheel notch (deltaY 100, a typical mouse) zooms by about this factor; trackpads send smaller deltas and zoom less. */
export const WHEEL_ZOOM_PER_100 = 1.15;
/** The orthographic half-height (scene units) is kept within these limits so the view never collapses or flies away. */
export const MIN_HALF_HEIGHT = 2;
export const MAX_HALF_HEIGHT = 200_000;
/** Framing leaves this much room around what is framed. */
export const FIT_MARGIN = 1.15;
/** The desktop's `TransformSnapSettings` defaults: 10 units, 15 degrees, 0.1 scale. */
export const SNAP_TRANSLATION = 10;
export const SNAP_ROTATION_DEGREES = 15;
export const SNAP_SCALE = 0.1;
/** About this many grid lines span the framed world, rounded to a 1-2-5 step. */
export const GRID_LINES_ACROSS = 12;

/** The zoom factor for a wheel event's {@code deltaY}: above 1 zooms out (wheel towards the user), below 1 zooms in. */
export function wheelZoomFactor(deltaY: number): number {
  if (!Number.isFinite(deltaY)) return 1;
  const clamped = Math.max(-500, Math.min(500, deltaY));
  return Math.pow(WHEEL_ZOOM_PER_100, clamped / 100);
}

/** The orthographic frustum for a half-height and a width/height aspect, centred on the camera. */
export function orthoExtents(halfHeight: number, aspect: number): { left: number; right: number; top: number; bottom: number } {
  if (!(halfHeight > 0)) throw new Error(`halfHeight must be positive: ${halfHeight}`);
  if (!(aspect > 0)) throw new Error(`aspect must be positive: ${aspect}`);
  return { left: -halfHeight * aspect, right: halfHeight * aspect, top: halfHeight, bottom: -halfHeight };
}

/**
 * Zooms an orthographic view by {@code factor} about the pointer at normalised device coordinates {@code (ndcX, ndcY)} (-1..1, y up):
 * the world point under the pointer stays under it. {@code right} and {@code up} are the camera's unit screen axes in world space.
 */
export function zoomOrthoAtPointer(
  view: { halfHeight: number; target: Vec3 },
  right: Vec3,
  up: Vec3,
  ndcX: number,
  ndcY: number,
  aspect: number,
  factor: number,
): { halfHeight: number; target: Vec3 } {
  if (!(factor > 0)) throw new Error(`zoom factor must be positive: ${factor}`);
  const halfHeight = Math.max(MIN_HALF_HEIGHT, Math.min(MAX_HALF_HEIGHT, view.halfHeight * factor));
  const shrink = view.halfHeight - halfHeight;
  const dx = ndcX * aspect * shrink;
  const dy = ndcY * shrink;
  return {
    halfHeight,
    target: {
      x: view.target.x + right.x * dx + up.x * dy,
      y: view.target.y + right.y * dx + up.y * dy,
      z: view.target.z + right.z * dx + up.z * dy,
    },
  };
}

/**
 * Zooms a perspective orbit by {@code factor} towards a world point under the pointer: the radius scales and the target moves the same
 * share of the way to the point, so the point stays (nearly) under the pointer. Null {@code point} zooms about the centre.
 */
export function zoomPerspectiveAtPoint(view: { radius: number; target: Vec3 }, point: Vec3 | null, factor: number,
  minRadius: number, maxRadius: number): { radius: number; target: Vec3 } {
  if (!(factor > 0)) throw new Error(`zoom factor must be positive: ${factor}`);
  const radius = Math.max(minRadius, Math.min(maxRadius, view.radius * factor));
  if (point === null) return { radius, target: { ...view.target } };
  const share = 1 - radius / view.radius;
  return {
    radius,
    target: {
      x: view.target.x + (point.x - view.target.x) * share,
      y: view.target.y + (point.y - view.target.y) * share,
      z: view.target.z + (point.z - view.target.z) * share,
    },
  };
}

/**
 * Frames an axis-aligned box: the target is its centre and the orthographic half-height the smallest that shows all eight corners,
 * seen along the camera's {@code right} and {@code up} axes, with {@link FIT_MARGIN}. The radius suits a perspective view of it.
 */
export function fitBounds(min: Vec3, max: Vec3, right: Vec3, up: Vec3, aspect: number):
  { target: Vec3; halfHeight: number; radius: number } {
  if (!(aspect > 0)) throw new Error(`aspect must be positive: ${aspect}`);
  if (!(min.x <= max.x && min.y <= max.y && min.z <= max.z)) throw new Error("bounds min must not exceed max");
  const target = { x: (min.x + max.x) / 2, y: (min.y + max.y) / 2, z: (min.z + max.z) / 2 };
  let alongRight = 0;
  let alongUp = 0;
  for (const cx of [min.x, max.x]) {
    for (const cy of [min.y, max.y]) {
      for (const cz of [min.z, max.z]) {
        const dx = cx - target.x;
        const dy = cy - target.y;
        const dz = cz - target.z;
        alongRight = Math.max(alongRight, Math.abs(dx * right.x + dy * right.y + dz * right.z));
        alongUp = Math.max(alongUp, Math.abs(dx * up.x + dy * up.y + dz * up.z));
      }
    }
  }
  const halfHeight = Math.max(MIN_HALF_HEIGHT, Math.max(alongUp, alongRight / aspect) * FIT_MARGIN);
  const diagonal = Math.hypot(max.x - min.x, max.y - min.y, max.z - min.z);
  return { target, halfHeight, radius: Math.max(diagonal * 1.3, 10) };
}

/**
 * The camera's unit screen axes for orbit angles (Babylon's ArcRotateCamera: position = target + r (cos a sin b, cos b, sin a sin b)).
 * The editor's scenes are right-handed like the desktop's (`scene.useRightHandedSystem`), where screen right is the opposite of a
 * left-handed scene's; up and forward are the same in both.
 */
export function screenAxes(alpha: number, beta: number, rightHanded = true): { right: Vec3; up: Vec3; forward: Vec3 } {
  // From the camera to the target
  const forward = { x: -Math.cos(alpha) * Math.sin(beta), y: -Math.cos(beta), z: -Math.sin(alpha) * Math.sin(beta) };
  // Left-handed right = up(0,1,0) x forward, normalised; straight down (beta ~ 0) falls back to the alpha direction
  let right = { x: forward.z, y: 0, z: -forward.x };
  let length = Math.hypot(right.x, right.z);
  if (length < 1e-6) {
    right = { x: Math.sin(alpha), y: 0, z: -Math.cos(alpha) };
    length = 1;
  }
  right = { x: right.x / length, y: 0, z: right.z / length };
  // up = forward x right (left-handed); the right-handed right is its mirror and gives the same up
  const up = {
    x: forward.y * right.z - forward.z * right.y,
    y: forward.z * right.x - forward.x * right.z,
    z: forward.x * right.y - forward.y * right.x,
  };
  if (rightHanded) right = { x: -right.x, y: -right.y, z: -right.z };
  const upLength = Math.hypot(up.x, up.y, up.z);
  return { right, up: { x: up.x / upLength, y: up.y / upLength, z: up.z / upLength }, forward };
}

/**
 * Whether the ground grid is drawn: when it is switched on and the view is orthographic (isometric or top). A perspective view sees the
 * plane edge-on past the world, where its lines would cross the sky, so it keeps the grid switched on but does not draw it.
 */
export function gridDrawn(gridOn: boolean, view: keyof typeof STUDIO_VIEWS): boolean {
  return gridOn && STUDIO_VIEWS[view].orthographic;
}

/** Rounds {@code value} to the nearest multiple of {@code step}; a step of 0 or less leaves it as it is (snap off). */
export function snap(value: number, step: number): number {
  if (!(step > 0)) return value;
  return Math.round(value / step) * step;
}

/** A 1-2-5 grid step giving about {@link GRID_LINES_ACROSS} lines across {@code span} scene units. */
export function gridStep(span: number): number {
  if (!(span > 0)) throw new Error(`grid span must be positive: ${span}`);
  const raw = span / GRID_LINES_ACROSS;
  const magnitude = Math.pow(10, Math.floor(Math.log10(raw)));
  const normalised = raw / magnitude;
  const nice = normalised < 1.5 ? 1 : normalised < 3.5 ? 2 : normalised < 7.5 ? 5 : 10;
  return nice * magnitude;
}

/** The pointer's normalised device coordinates (-1..1, y up) from its offset inside a {@code width} × {@code height} canvas. */
export function pointerNdc(offsetX: number, offsetY: number, width: number, height: number): { x: number; y: number } {
  if (!(width > 0) || !(height > 0)) throw new Error(`canvas size must be positive: ${width} x ${height}`);
  return { x: (offsetX / width) * 2 - 1, y: 1 - (offsetY / height) * 2 };
}
