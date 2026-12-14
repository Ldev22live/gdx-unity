import { Color3, Matrix, Mesh, MeshBuilder, StandardMaterial, Vector3, VertexBuffer, VertexData } from "@babylonjs/core";
import { WATER_COLOR, parseTerrainFile, terrainGeometry, terrainSize, type TerrainData } from "../terrain/terrain";
import { heightAt } from "../terrain/terrainStroke";
import { shorelineColor, shorelineParams, SPLAT0_KIND, SPLAT1_KIND, splatBuffers, TerrainSplatPlugin } from "./environmentLook";
import type { BuiltScene, PendingTerrain } from "./SceneBuilder";
import type { TextFetcher } from "./SpriteLoader";

/** Where a `.terrain` named by a scene (for example `terrains/Valley.terrain`) is found by the browser. */
export type TerrainSource = (path: string) => string;
export const defaultTerrainSource: TerrainSource = (path) => path;

const fetchText: TextFetcher = async (url) => {
  const response = await fetch(url);
  if (!response.ok) throw new Error(`${response.status} ${response.statusText} for ${url}`);
  return response.text();
};

/** Ground is matte, like the desktop's terrain (roughness 0.95): a faint highlight only. */
const GROUND_SPECULAR = 0.03;
/** Water catches highlights, like the desktop's (roughness 0.15). */
const WATER_SPECULAR = 0.5;

/** What went wrong loading one terrain; the scene still shows everything else. */
export interface TerrainFailure {
  entityName: string;
  path: string;
  message: string;
}

/** The mesh of a terrain read from its file, under {@code pending}'s entity, and its water when it has some (roadmap M3.11). */
export function createTerrainMeshes(built: BuiltScene, pending: PendingTerrain, data: TerrainData): Mesh[] {
  const scene = built.scene;
  const geometry = terrainGeometry(data);
  const ground = new Mesh(`${pending.entity.name} terrain`, scene);
  const vertexData = new VertexData();
  vertexData.positions = geometry.positions;
  vertexData.normals = geometry.normals;
  vertexData.colors = geometry.colors;
  vertexData.indices = geometry.indices;
  vertexData.applyToMesh(ground);
  // The six splat weights (V08, TD-113): the splat material draws each layer's tiled detail; the vertex colours stay as the fallback
  const buffers = splatBuffers(geometry.splat);
  ground.setVerticesData(SPLAT0_KIND, buffers.splat0, false, 4);
  ground.setVerticesData(SPLAT1_KIND, buffers.splat1, false, 2);
  const material = new StandardMaterial(`${pending.entity.name} ground`, scene);
  material.diffuseColor = Color3.White();
  material.specularColor = new Color3(GROUND_SPECULAR, GROUND_SPECULAR, GROUND_SPECULAR);
  material.backFaceCulling = false; // a hole shows the underside
  const splat = scene.getEngine().isWebGPU ? null : new TerrainSplatPlugin(material);
  ground.material = material;
  // With the splat material the layers are the colour; without it (WebGPU) the vertex colours are
  ground.useVertexColors = splat === null;
  ground.hasVertexAlpha = false;
  ground.parent = pending.entity.node;
  ground.metadata = { entityId: pending.entity.id, terrain: true, resolution: { x: data.resolutionX, z: data.resolutionZ } };
  ground.receiveShadows = built.shadowGenerators.length > 0;
  for (const generator of built.shadowGenerators) generator.addShadowCaster(ground);
  const meshes = [ground];
  if (data.waterLevel !== null) {
    const size = terrainSize(data);
    const water = MeshBuilder.CreateGround(`${pending.entity.name} water`, { width: size.x, height: size.z }, scene);
    water.position.y = data.waterLevel;
    const waterMaterial = new StandardMaterial(`${pending.entity.name} water`, scene);
    waterMaterial.diffuseColor = new Color3(WATER_COLOR.r, WATER_COLOR.g, WATER_COLOR.b);
    waterMaterial.specularColor = new Color3(WATER_SPECULAR, WATER_SPECULAR, WATER_SPECULAR);
    waterMaterial.alpha = WATER_COLOR.a;
    waterMaterial.backFaceCulling = false;
    water.material = waterMaterial;
    water.parent = pending.entity.node;
    water.metadata = { entityId: pending.entity.id, terrainWater: true };
    meshes.push(water);
  }
  pending.entity.meshes.push(...meshes);
  tintWaterOverTerrain(built, ground, data);
  return meshes;
}

/**
 * Colours each water body that lies over {@code ground} by its depth there (V08, the desktop's V05 shoreline): shallow near the shore
 * turning deep, a soft edge and foam at the waterline, hidden where the ground rises above the water. Returns how many it tinted.
 */
export function tintWaterOverTerrain(built: BuiltScene, ground: Mesh, data: TerrainData): number {
  ground.computeWorldMatrix(true);
  const terrainWorld = ground.getWorldMatrix();
  const toTerrain = Matrix.Invert(terrainWorld);
  let tinted = 0;
  for (const binding of built.waterAnimations) {
    if (binding.kind !== "water") continue;
    const mesh = binding.mesh;
    const positions = mesh.getVerticesData(VertexBuffer.PositionKind);
    if (!positions) continue;
    mesh.computeWorldMatrix(true);
    const world = mesh.getWorldMatrix();
    const params = shorelineParams(binding.entity.getComponent("WaterBodyComponent")?.data ?? {});
    const colors = new Float32Array((positions.length / 3) * 4);
    let over = 0;
    const point = new Vector3();
    const groundPoint = new Vector3();
    for (let v = 0; v < positions.length / 3; v++) {
      Vector3.TransformCoordinatesFromFloatsToRef(positions[v * 3]!, positions[v * 3 + 1]!, positions[v * 3 + 2]!, world, point);
      const surface = point.y - mesh.position.y; // without the wave's current offset
      const local = Vector3.TransformCoordinates(point, toTerrain);
      const groundHeight = heightAt(data, local.x, local.z);
      let depth = params.depthTransition; // beyond the terrain's edge: open water
      if (!Number.isNaN(groundHeight)) {
        Vector3.TransformCoordinatesFromFloatsToRef(local.x, groundHeight, local.z, terrainWorld, groundPoint);
        depth = surface - groundPoint.y;
        over++;
      }
      const c = shorelineColor(depth, params);
      colors.set([c.r, c.g, c.b, c.a], v * 4);
    }
    if (over === 0) continue;
    mesh.setVerticesData(VertexBuffer.ColorKind, colors, false, 4);
    mesh.useVertexColors = true;
    mesh.hasVertexAlpha = true;
    const material = mesh.material as StandardMaterial;
    material.diffuseColor = Color3.White();
    material.alpha = 1; // the vertex alpha carries the opacity
    mesh.metadata = { ...mesh.metadata, shoreline: true };
    tinted++;
  }
  return tinted;
}

/**
 * Loads the `.terrain` files that Terrain components name and draws them on their entities (roadmap M3.11). A file is read once however
 * many entities use it. A failure is reported, not thrown, and nothing is added when the scene was disposed meanwhile (an editor rebuild).
 */
export async function loadPendingTerrains(
  built: BuiltScene,
  source: TerrainSource = defaultTerrainSource,
  fetcher: TextFetcher = fetchText,
): Promise<TerrainFailure[]> {
  const cache = new Map<string, Promise<TerrainData>>();
  const failures: TerrainFailure[] = [];
  await Promise.all(built.pendingTerrains.map(async (pending) => {
    try {
      let loading = cache.get(pending.path);
      if (!loading) {
        loading = fetcher(source(pending.path)).then(parseTerrainFile);
        cache.set(pending.path, loading);
      }
      const data = await loading;
      if (built.scene.isDisposed) return;
      createTerrainMeshes(built, pending, data);
    } catch (error) {
      failures.push({ entityName: pending.entity.name, path: pending.path, message: error instanceof Error ? error.message : String(error) });
    }
  }));
  built.terrainFailures.push(...failures);
  return failures;
}
