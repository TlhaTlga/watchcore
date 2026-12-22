import { Suspense, useEffect, useMemo, useRef } from "react";
import { Canvas, useFrame, useLoader, useThree } from "@react-three/fiber";
import * as THREE from "three";
import cloudsTextureUrl from "../../assets/earth/clouds.webp";
import dayTextureUrl from "../../assets/earth/day.webp";
import nightTextureUrl from "../../assets/earth/night.webp";
import normalTextureUrl from "../../assets/earth/normal.webp";
import specularTextureUrl from "../../assets/earth/specular.webp";

const earthVertexShader = `
  varying vec2 vUv;
  varying vec3 vWorldNormal;
  varying vec3 vWorldPosition;

  void main() {
    vUv = uv;
    vec4 worldPosition = modelMatrix * vec4(position, 1.0);
    vWorldPosition = worldPosition.xyz;
    vWorldNormal = normalize(mat3(modelMatrix) * normal);
    gl_Position = projectionMatrix * viewMatrix * worldPosition;
  }
`;

const earthFragmentShader = `
  uniform sampler2D uDayTexture;
  uniform sampler2D uNightTexture;
  uniform sampler2D uNormalTexture;
  uniform sampler2D uSpecularTexture;
  uniform vec3 uSunDirection;

  varying vec2 vUv;
  varying vec3 vWorldNormal;
  varying vec3 vWorldPosition;

  mat3 cotangentFrame(vec3 normal, vec3 position, vec2 uv) {
    vec3 positionX = dFdx(position);
    vec3 positionY = dFdy(position);
    vec2 uvX = dFdx(uv);
    vec2 uvY = dFdy(uv);
    vec3 positionYPerpendicular = cross(positionY, normal);
    vec3 positionXPerpendicular = cross(normal, positionX);
    vec3 tangent = positionYPerpendicular * uvX.x + positionXPerpendicular * uvY.x;
    vec3 bitangent = positionYPerpendicular * uvX.y + positionXPerpendicular * uvY.y;
    float inverseScale = inversesqrt(max(dot(tangent, tangent), dot(bitangent, bitangent)));
    return mat3(tangent * inverseScale, bitangent * inverseScale, normal);
  }

  void main() {
    vec3 baseNormal = normalize(vWorldNormal);
    vec3 sampledNormal = texture2D(uNormalTexture, vUv).xyz * 2.0 - 1.0;
    sampledNormal.xy *= 0.58;
    vec3 surfaceNormal = normalize(cotangentFrame(baseNormal, vWorldPosition, vUv) * sampledNormal);
    vec3 sunDirection = normalize(uSunDirection);
    vec3 viewDirection = normalize(cameraPosition - vWorldPosition);

    float sunAmount = dot(surfaceNormal, sunDirection);
    float daylight = smoothstep(-0.12, 0.24, sunAmount);
    vec3 rawDayColor = texture2D(uDayTexture, vUv).rgb;
    float dayLuminance = dot(rawDayColor, vec3(0.2126, 0.7152, 0.0722));
    vec3 dayColor = mix(vec3(dayLuminance), rawDayColor, 0.84);
    dayColor *= vec3(0.94, 0.98, 0.96);
    vec3 nightColor = texture2D(uNightTexture, vUv).rgb * 1.72;
    vec3 litDayColor = dayColor * (0.32 + max(sunAmount, 0.0) * 1.12);
    vec3 color = mix(nightColor, litDayColor, daylight);

    float specularMask = texture2D(uSpecularTexture, vUv).r;
    vec3 halfDirection = normalize(sunDirection + viewDirection);
    float specular = pow(max(dot(surfaceNormal, halfDirection), 0.0), 72.0);
    color += vec3(0.18, 0.48, 0.56) * specular * specularMask * daylight * 0.28;

    float rim = pow(1.0 - max(dot(baseNormal, viewDirection), 0.0), 2.7);
    color += vec3(0.02, 0.38, 0.48) * rim * 0.26;

    gl_FragColor = vec4(color, 1.0);
    #include <tonemapping_fragment>
    #include <colorspace_fragment>
  }
`;

const atmosphereVertexShader = `
  varying vec3 vNormal;
  varying vec3 vViewDirection;

  void main() {
    vec4 viewPosition = modelViewMatrix * vec4(position, 1.0);
    vNormal = normalize(normalMatrix * normal);
    vViewDirection = normalize(-viewPosition.xyz);
    gl_Position = projectionMatrix * viewPosition;
  }
`;

const atmosphereFragmentShader = `
  varying vec3 vNormal;
  varying vec3 vViewDirection;

  void main() {
    float fresnel = pow(1.0 - abs(dot(vNormal, vViewDirection)), 3.2);
    gl_FragColor = vec4(0.16, 0.80, 0.88, fresnel * 0.34);
    #include <tonemapping_fragment>
    #include <colorspace_fragment>
  }
`;

function EarthModel({
  onWebGLReady,
  pointerX,
  pointerY,
  reducedMotion,
  scrollProgress,
}) {
  const groupRef = useRef(null);
  const cloudRef = useRef(null);
  const rotationRef = useRef(0);
  const { gl, size, viewport } = useThree();
  const [
    dayTexture,
    nightTexture,
    cloudsTexture,
    normalTexture,
    specularTexture,
  ] = useLoader(THREE.TextureLoader, [
    dayTextureUrl,
    nightTextureUrl,
    cloudsTextureUrl,
    normalTextureUrl,
    specularTextureUrl,
  ]);

  useEffect(() => {
    const colorTextures = [dayTexture, nightTexture, cloudsTexture];
    colorTextures.forEach((texture) => {
      texture.colorSpace = THREE.SRGBColorSpace;
    });

    const maxAnisotropy = Math.min(gl.capabilities.getMaxAnisotropy(), 8);
    [
      dayTexture,
      nightTexture,
      cloudsTexture,
      normalTexture,
      specularTexture,
    ].forEach((texture) => {
      texture.anisotropy = maxAnisotropy;
      texture.wrapS = THREE.RepeatWrapping;
      texture.needsUpdate = true;
    });
    onWebGLReady(true);
  }, [
    cloudsTexture,
    dayTexture,
    gl,
    nightTexture,
    normalTexture,
    onWebGLReady,
    specularTexture,
  ]);

  const earthUniforms = useMemo(
    () => ({
      uDayTexture: { value: dayTexture },
      uNightTexture: { value: nightTexture },
      uNormalTexture: { value: normalTexture },
      uSpecularTexture: { value: specularTexture },
      uSunDirection: {
        value: new THREE.Vector3(-1.0, 0.18, 0.22).normalize(),
      },
    }),
    [dayTexture, nightTexture, normalTexture, specularTexture],
  );

  useFrame((_, delta) => {
    const group = groupRef.current;
    if (!group) {
      return;
    }

    const progress = reducedMotion ? 0.74 : scrollProgress.get();
    const sceneProgress = THREE.MathUtils.clamp((progress - 0.08) / 0.3, 0, 1);
    const easedProgress =
      sceneProgress * sceneProgress * (3 - 2 * sceneProgress);
    const rawExitProgress = THREE.MathUtils.clamp(
      (progress - 0.34) / 0.22,
      0,
      1,
    );
    const exitProgress =
      rawExitProgress * rawExitProgress * (3 - 2 * rawExitProgress);
    const compactLayout = size.width < 760;
    const startX = compactLayout ? 0.08 : 0.22;
    const stagedX = compactLayout
      ? 0.45
      : THREE.MathUtils.clamp(viewport.width * 0.28, 1.12, 1.62);
    const exitX = compactLayout
      ? viewport.width * 0.72 + 0.8
      : viewport.width * 0.72 + 1.4;
    const startScale = compactLayout ? 1.08 : 1.58;
    const stagedScale = compactLayout ? 0.55 : 0.72;
    const stagedY = THREE.MathUtils.lerp(
      0.08,
      compactLayout ? 0.38 : -0.1,
      easedProgress,
    );
    const targetX = THREE.MathUtils.lerp(
      THREE.MathUtils.lerp(startX, stagedX, easedProgress),
      exitX,
      exitProgress,
    );
    const targetY = THREE.MathUtils.lerp(
      stagedY,
      compactLayout ? 0.15 : 0.28,
      exitProgress,
    );
    const targetScale = THREE.MathUtils.lerp(
      THREE.MathUtils.lerp(startScale, stagedScale, easedProgress),
      compactLayout ? 0.3 : 0.4,
      exitProgress,
    );

    rotationRef.current += reducedMotion ? 0 : delta * 0.006;
    const targetRotationX = pointerY.get() * 0.035;
    const targetRotationY =
      -1.45 -
      easedProgress * 0.9 +
      exitProgress * 0.5 +
      rotationRef.current +
      pointerX.get() * 0.075;

    group.position.x = THREE.MathUtils.damp(
      group.position.x,
      targetX,
      5.4,
      delta,
    );
    group.position.y = THREE.MathUtils.damp(
      group.position.y,
      targetY,
      5.4,
      delta,
    );
    const nextScale = THREE.MathUtils.damp(
      group.scale.x,
      targetScale,
      5.2,
      delta,
    );
    group.scale.setScalar(nextScale);
    group.rotation.x = THREE.MathUtils.damp(
      group.rotation.x,
      targetRotationX,
      4.6,
      delta,
    );
    group.rotation.y = THREE.MathUtils.damp(
      group.rotation.y,
      targetRotationY,
      4.6,
      delta,
    );

    if (cloudRef.current && !reducedMotion) {
      cloudRef.current.rotation.y += delta * 0.008;
    }
  });

  return (
    <group ref={groupRef} rotation={[0, -1.54, -0.08]}>
      <mesh>
        <sphereGeometry args={[1, 128, 128]} />
        <shaderMaterial
          fragmentShader={earthFragmentShader}
          uniforms={earthUniforms}
          vertexShader={earthVertexShader}
        />
      </mesh>

      <mesh ref={cloudRef} scale={1.012}>
        <sphereGeometry args={[1, 96, 96]} />
        <meshBasicMaterial
          blending={THREE.AdditiveBlending}
          color="#c7f2f2"
          depthWrite={false}
          map={cloudsTexture}
          opacity={0.22}
          transparent
        />
      </mesh>

      <mesh scale={1.075}>
        <sphereGeometry args={[1, 96, 96]} />
        <shaderMaterial
          blending={THREE.AdditiveBlending}
          depthWrite={false}
          fragmentShader={atmosphereFragmentShader}
          side={THREE.BackSide}
          transparent
          vertexShader={atmosphereVertexShader}
        />
      </mesh>
    </group>
  );
}

function WebGLContextObserver({ onWebGLReady }) {
  const { gl } = useThree();

  useEffect(() => {
    const canvas = gl.domElement;

    function handleContextLost(event) {
      event.preventDefault();
      onWebGLReady(false);
    }

    function handleContextRestored() {
      onWebGLReady(true);
    }

    canvas.addEventListener("webglcontextlost", handleContextLost);
    canvas.addEventListener("webglcontextrestored", handleContextRestored);

    return () => {
      canvas.removeEventListener("webglcontextlost", handleContextLost);
      canvas.removeEventListener("webglcontextrestored", handleContextRestored);
    };
  }, [gl, onWebGLReady]);

  return null;
}

export default function EarthScene({ onWebGLReady, ...props }) {
  return (
    <div className="earth-canvas" aria-hidden="true">
      <Canvas
        camera={{ fov: 34, near: 0.1, far: 100, position: [0, 0, 4.8] }}
        dpr={[1, 1.5]}
        gl={{
          alpha: true,
          antialias: true,
          powerPreference: "high-performance",
          toneMapping: THREE.ACESFilmicToneMapping,
          toneMappingExposure: 1.08,
        }}
      >
        <WebGLContextObserver onWebGLReady={onWebGLReady} />
        <Suspense fallback={null}>
          <EarthModel onWebGLReady={onWebGLReady} {...props} />
        </Suspense>
      </Canvas>
    </div>
  );
}
