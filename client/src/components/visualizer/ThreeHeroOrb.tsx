import React, { useEffect, useRef } from 'react';
import * as THREE from 'three';
import { RoomEnvironment } from 'three/examples/jsm/environments/RoomEnvironment.js';

interface ThreeHeroOrbProps {
  className?: string;
}

export const ThreeHeroOrb: React.FC<ThreeHeroOrbProps> = ({ className = '' }) => {
  const mountRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const container = mountRef.current;
    if (!container) return;

    let animationFrameId: number;
    let timeoutId: number;

    const isSoftwareGl = (() => {
      const gl = document.createElement('canvas').getContext('webgl2');
      if (!gl) return true;
      const ext = gl.getExtension('WEBGL_debug_renderer_info');
      const param = ext ? ext.UNMASKED_RENDERER_WEBGL : gl.RENDERER;
      const gpu = String(gl.getParameter(param));
      gl.getExtension('WEBGL_lose_context')?.loseContext();
      return /SwiftShader|llvmpipe|softpipe|Software|Basic Render/i.test(gpu);
    })();

    const width = container.clientWidth || 400;
    const height = container.clientHeight || 400;

    // 1. Scene & Camera
    const scene = new THREE.Scene();
    const camera = new THREE.PerspectiveCamera(40, width / height, 0.1, 50);
    camera.position.set(0, 0, 4.5);

    // 2. Renderer
    const renderer = new THREE.WebGLRenderer({
      antialias: !isSoftwareGl,
      alpha: true,
      powerPreference: 'high-performance',
    });
    renderer.setSize(width, height);
    renderer.setPixelRatio(isSoftwareGl ? 1 : Math.min(window.devicePixelRatio, 2));
    renderer.outputColorSpace = THREE.SRGBColorSpace;
    renderer.toneMapping = THREE.ACESFilmicToneMapping;
    renderer.toneMappingExposure = 1.2;

    container.appendChild(renderer.domElement);

    // 3. Environment
    const pmremGenerator = new THREE.PMREMGenerator(renderer);
    scene.environment = pmremGenerator.fromScene(new RoomEnvironment(), 0.04).texture;
    pmremGenerator.dispose();

    // 4. Lighting Rig
    const warmKeyLight = new THREE.DirectionalLight(0xfed4a0, 3.0); // Peach
    warmKeyLight.position.set(4, 3, 4);
    scene.add(warmKeyLight);

    const coolFillLight = new THREE.HemisphereLight(0xb87baa, 0x2a1c2a, 1.5); // Mauve to Plum
    scene.add(coolFillLight);

    // 5. Composite Procedural 3D Subject (THREE.Group)
    const orbGroup = new THREE.Group();
    scene.add(orbGroup);

    // Part 1: Outer Mauve Resonance Torus
    const outerTorusGeo = new THREE.TorusGeometry(1.4, 0.04, 16, 64);
    const outerTorusMat = new THREE.MeshStandardMaterial({
      color: 0x9c638f,
      roughness: 0.25,
      metalness: 0.85,
    });
    const outerTorus = new THREE.Mesh(outerTorusGeo, outerTorusMat);
    outerTorus.rotation.x = Math.PI / 3;
    orbGroup.add(outerTorus);

    // Part 2: Inner Peach Equatorial Track
    const innerTorusGeo = new THREE.TorusGeometry(1.05, 0.03, 16, 48);
    const innerTorusMat = new THREE.MeshStandardMaterial({
      color: 0xfed4a0,
      roughness: 0.2,
      metalness: 0.9,
    });
    const innerTorus = new THREE.Mesh(innerTorusGeo, innerTorusMat);
    innerTorus.rotation.y = Math.PI / 4;
    orbGroup.add(innerTorus);

    // Part 3: Central Neural Core Sphere
    const coreGeo = new THREE.IcosahedronGeometry(0.65, 3);
    const coreMat = new THREE.MeshStandardMaterial({
      color: 0xb87baa,
      roughness: 0.18,
      metalness: 0.75,
      wireframe: false,
    });
    const coreMesh = new THREE.Mesh(coreGeo, coreMat);
    orbGroup.add(coreMesh);

    // Part 4: Dynamic Waveform Sound Nodes (Lathe / Cylinders)
    const nodeCount = 32;
    const nodeGeo = new THREE.CylinderGeometry(0.02, 0.02, 0.35, 8);
    nodeGeo.translate(0, 0.175, 0);
    const nodeMat = new THREE.MeshStandardMaterial({
      color: 0xfed4a0,
      roughness: 0.3,
      metalness: 0.8,
    });
    const nodeInstanced = new THREE.InstancedMesh(nodeGeo, nodeMat, nodeCount);
    orbGroup.add(nodeInstanced);

    // Part 5: Soft Contact Shadow Base
    const shadowGeo = new THREE.PlaneGeometry(2.8, 2.8);
    const shadowMat = new THREE.MeshBasicMaterial({
      color: 0x1b111b,
      transparent: true,
      opacity: 0.4,
      depthWrite: false,
    });
    const shadowMesh = new THREE.Mesh(shadowGeo, shadowMat);
    shadowMesh.rotation.x = -Math.PI / 2;
    shadowMesh.position.y = -1.2;
    scene.add(shadowMesh);

    const dummy = new THREE.Object3D();
    const clock = new THREE.Clock();

    let targetRotX = 0;
    let targetRotY = 0;

    const handlePointerMove = (e: MouseEvent) => {
      const rect = container.getBoundingClientRect();
      const x = (e.clientX - rect.left) / rect.width - 0.5;
      const y = (e.clientY - rect.top) / rect.height - 0.5;
      targetRotY = x * 0.8;
      targetRotX = y * 0.8;
    };

    window.addEventListener('mousemove', handlePointerMove);

    function afterDraw(cb: () => void) {
      const gl = renderer.getContext() as WebGL2RenderingContext;
      const sync = gl.fenceSync(gl.SYNC_GPU_COMMANDS_COMPLETE, 0);
      gl.flush();
      const poll = () => {
        const state = sync && gl.getSyncParameter(sync, gl.SYNC_STATUS);
        if (state === gl.UNSIGNALED) {
          timeoutId = window.setTimeout(poll, 5);
        } else {
          gl.deleteSync(sync);
          timeoutId = window.setTimeout(cb, 80);
        }
      };
      timeoutId = window.setTimeout(poll, 5);
    }

    const animate = () => {
      const delta = clock.getDelta();
      const time = clock.getElapsedTime();

      // Smooth exponential damping on rotation
      orbGroup.rotation.y = THREE.MathUtils.damp(orbGroup.rotation.y, targetRotY + time * 0.3, 4, delta);
      orbGroup.rotation.x = THREE.MathUtils.damp(orbGroup.rotation.x, targetRotX, 4, delta);

      outerTorus.rotation.z += delta * 0.25;
      innerTorus.rotation.y += delta * -0.35;

      // Pulse central core gently
      const pulse = 1.0 + Math.sin(time * 2.5) * 0.05;
      coreMesh.scale.setScalar(pulse);

      // Modulate nodal sound bars around equator
      for (let i = 0; i < nodeCount; i++) {
        const angle = (i / nodeCount) * Math.PI * 2;
        const radius = 1.15;
        const x = Math.cos(angle) * radius;
        const z = Math.sin(angle) * radius;
        const heightScale = Math.sin(time * 5 + i * 0.4) * 0.5 + 0.7;

        dummy.position.set(x, 0, z);
        dummy.scale.set(1, heightScale, 1);
        dummy.lookAt(0, 0, 0);
        dummy.rotation.x += Math.PI / 2;
        dummy.updateMatrix();
        nodeInstanced.setMatrixAt(i, dummy.matrix);
      }
      nodeInstanced.instanceMatrix.needsUpdate = true;

      renderer.render(scene, camera);

      if (isSoftwareGl) {
        afterDraw(animate);
      } else {
        animationFrameId = requestAnimationFrame(animate);
      }
    };

    animate();

    const handleResize = () => {
      if (!container) return;
      const newW = container.clientWidth || 400;
      const newH = container.clientHeight || 400;
      camera.aspect = newW / newH;
      camera.updateProjectionMatrix();
      renderer.setSize(newW, newH);
    };

    window.addEventListener('resize', handleResize);

    return () => {
      window.removeEventListener('mousemove', handlePointerMove);
      window.removeEventListener('resize', handleResize);
      cancelAnimationFrame(animationFrameId);
      clearTimeout(timeoutId);

      outerTorusGeo.dispose();
      outerTorusMat.dispose();
      innerTorusGeo.dispose();
      innerTorusMat.dispose();
      coreGeo.dispose();
      coreMat.dispose();
      nodeGeo.dispose();
      nodeMat.dispose();
      shadowGeo.dispose();
      shadowMat.dispose();
      renderer.dispose();
      if (renderer.domElement && container.contains(renderer.domElement)) {
        container.removeChild(renderer.domElement);
      }
    };
  }, []);

  return (
    <div className={`relative flex items-center justify-center ${className}`}>
      <div ref={mountRef} className="w-full h-full min-h-[320px] max-h-[460px] cursor-grab active:cursor-grabbing" />
    </div>
  );
};
