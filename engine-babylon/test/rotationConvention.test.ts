import { NullEngine, Quaternion, Scene, TransformNode, Vector3 } from "@babylonjs/core";
import { describe, expect, it } from "vitest";
import { toYawPitchRoll } from "../src/runtime/Animation";

/**
 * The web side of the shared rotation convention (UVSG v3 review §3), against the same table as the desktop's
 * `RotationConventionTest`: right-handed, Y up; (yaw about Y, pitch about X, roll about Z) in degrees, composed as
 * q = qYaw · qPitch · qRoll; Rotate By multiplies onto the current rotation. Scene files carry the quaternion as is.
 */
const TO_RADIANS = Math.PI / 180;
const DIGITS = 5;

/** yaw, pitch, roll (degrees) and the expected quaternion x, y, z, w (up to sign). */
const CASES: [number, number, number, number, number, number, number][] = [
  [90, 0, 0, 0, 0.7071068, 0, 0.7071068],
  [0, 90, 0, 0.7071068, 0, 0, 0.7071068],
  [0, 0, 90, 0, 0, 0.7071068, 0.7071068],
  [30, 45, 60, 0.4396797, 0.02226, 0.3604234, 0.8223632],
  [-120, 10, 200, -0.8571903, 0.1068957, 0.4774233, -0.1608261],
];

const euler = (yaw: number, pitch: number, roll: number) => Quaternion.RotationYawPitchRoll(yaw * TO_RADIANS, pitch * TO_RADIANS, roll * TO_RADIANS);

type Quat = [number, number, number, number];

function expectSameRotation(expected: Quat, actual: Quaternion): void {
  const sign = Math.sign(expected[0] * actual.x + expected[1] * actual.y + expected[2] * actual.z + expected[3] * actual.w);
  expect(sign).not.toBe(0);
  expect(sign * actual.x).toBeCloseTo(expected[0], DIGITS);
  expect(sign * actual.y).toBeCloseTo(expected[1], DIGITS);
  expect(sign * actual.z).toBeCloseTo(expected[2], DIGITS);
  expect(sign * actual.w).toBeCloseTo(expected[3], DIGITS);
}

describe("rotation convention (web)", () => {
  it("should compose yaw, pitch and roll about Y, X and Z like the desktop", () => {
    for (const [yaw, pitch, roll, x, y, z, w] of CASES) expectSameRotation([x, y, z, w], euler(yaw, pitch, roll));
  });

  it("should turn the forward axis by the right-hand rule in a right-handed scene", () => {
    const scene = new Scene(new NullEngine());
    scene.useRightHandedSystem = true;
    const node = new TransformNode("probe", scene);
    node.rotationQuaternion = euler(90, 0, 0);
    node.computeWorldMatrix(true);
    const forward = Vector3.TransformNormal(new Vector3(0, 0, -1), node.getWorldMatrix());
    expect(forward.x).toBeCloseTo(-1, DIGITS);
    expect(forward.z).toBeCloseTo(0, DIGITS);
    scene.dispose();
  });

  it("should report a rotation as yaw, pitch and roll in x, y and z", () => {
    const angles = toYawPitchRoll(euler(30, 45, 60));
    expect(angles.x).toBeCloseTo(30, 3);
    expect(angles.y).toBeCloseTo(45, 3);
    expect(angles.z).toBeCloseTo(60, 3);
  });

  it("should apply Rotate By in the entity's own frame (current times delta)", () => {
    const turned = euler(90, 0, 0).multiply(euler(0, 90, 0));
    const expected = euler(90, 90, 0);
    expectSameRotation([expected.x, expected.y, expected.z, expected.w], turned);
  });
});
