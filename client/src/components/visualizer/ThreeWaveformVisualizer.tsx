import React, { useEffect, useRef } from 'react';
import * as THREE from 'three';
import { RoomEnvironment } from 'three/examples/jsm/environments/RoomEnvironment.js';

interface ThreeWaveformVisualizerProps {
  isPlaying: boolean;
  playbackRate?: number;
  currentTime?: number;
  className?: string;
}

export const ThreeWaveformVisualizer: React.FC<ThreeWaveformVisualizerProps> = ({
  isPlaying,
  playbackRate = 1.0,
  currentTime = 0,
  className = '',
}) => {
  const mountRef = useRef<HTMLDivElement>(null);
  const stateRef = useRef({ isPlaying, playbackRate, currentTime });

  // Keep ref up to date so animation loop does not restart on prop changes
  useEffect(() => {
    stateRef.current = { isPlaying, playbackRate, currentTime };
  }, [isPlaying, playbackRate, currentTime]);

  useEffect(() => {
    const container = mountRef.current;
    if (!container) return;

    let animationFrameId: number;
    let timeoutId: number;

    // Detect Software WebGL
    const isSoftwareGl = (() => {
      const gl = document.createElement('canvas').getContext('webgl2');
      if (!gl) return true;
      const ext = gl.getExtension('WEBGL_debug_renderer_info');
      const param = ext ? ext.UNMASKED_RENDERER_WEBGL : gl.RENDERER;
      const gpu = String(gl.getParameter(param));
      gl.getExtension('WEBGL_lose_context')?.loseContext();
      return /SwiftShader|llvmpipe|softpipe|Software|Basic Render/i.test(gpu);
    })();

    const width = container.clientWidth || 320;
    const height = container.clientHeight || 180;

    // 1. Scene & Camera
    const scene = new THREE.Scene();
    const camera = new THREE.PerspectiveCamera(36, width / height, 0.1, 50);
    camera.position.set(0, 1.2, 4.2);
    camera.lookAt(0, 0, 0);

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
    renderer.toneMappingExposure = 1.15;
    renderer.shadowMap.enabled = !isSoftwareGl;
    renderer.shadowMap.type = THREE.PCFSoftShadowMap;

    container.appendChild(renderer.domElement);

    // 3. Studio Environment Map (RoomEnvironment)
    const pmremGenerator = new THREE.PMREMGenerator(renderer);
    scene.environment = pmremGenerator.fromScene(new RoomEnvironment(), 0.04).texture;
    pmremGenerator.dispose();

    // 4. Lighting Rig (Warm Key Light + Cool Hemisphere Fill)
    const keyLight = new THREE.DirectionalLight(0xfed4a0, 2.5); // Warm Peach
    keyLight.position.set(3, 4, 3);
    keyLight.castShadow = !isSoftwareGl;
    scene.add(keyLight);

    const fillLight = new THREE.HemisphereLight(0xb87baa, 0x2a1c2a, 1.2); // Cool Mauve to Deep Plum
    scene.add(fillLight);

    // 5. Procedural 3D Composite Model (3-12 parts)
    const visualizerGroup = new THREE.Group();
    scene.add(visualizerGroup);

    // Part 1: Outer Brushed Resonance Torus
    const outerTorusGeo = new THREE.TorusGeometry(1.2, 0.035, 16, 64);
    const outerTorusMat = new THREE.MeshStandardMaterial({
      color: 0x9c638f,
      roughness: 0.25,
      metalness: 0.85,
    });
    const outerTorus = new THREE.Mesh(outerTorusGeo, outerTorusMat);
    outerTorus.rotation.x = Math.PI / 2.6;
    visualizerGroup.add(outerTorus);

    // Part 2: Inner Peach Frequency Orbit
    const innerTorusGeo = new THREE.TorusGeometry(0.85, 0.025, 16, 48);
    const innerTorusMat = new THREE.MeshStandardMaterial({
      color: 0xfed4a0,
      roughness: 0.2,
      metalness: 0.9,
    });
    const innerTorus = new THREE.Mesh(innerTorusGeo, innerTorusMat);
    innerTorus.rotation.x = -Math.PI / 3;
    visualizerGroup.add(innerTorus);

    // Part 3: Central Neural Audio Core
    const coreGeo = new THREE.IcosahedronGeometry(0.42, 2);
    const coreMat = new THREE.MeshStandardMaterial({
      color: 0xb87baa,
      roughness: 0.15,
      metalness: 0.65,
      wireframe: false,
    });
    const coreMesh = new THREE.Mesh(coreGeo, coreMat);
    visualizerGroup.add(coreMesh);

    // Part 4: Dynamic Waveform Frequency Bars (Instanced Mesh)
    const barCount = 28;
    const barGeo = new THREE.CylinderGeometry(0.02, 0.02, 0.5, 8);
    barGeo.translate(0, 0.25, 0); // pivot at base
    const barMat = new THREE.MeshStandardMaterial({
      color: 0xfed4a0,
      roughness: 0.3,
      metalness: 0.7,
    });
    const barInstanced = new THREE.InstancedMesh(barGeo, barMat, barCount);
    barInstanced.instanceMatrix.setUsage(THREE.DynamicDrawUsage);
    visualizerGroup.add(barInstanced);

    // Part 5: Soft Contact Shadow Base
    const shadowGeo = new THREE.PlaneGeometry(2.4, 2.4);
    const shadowMat = new THREE.MeshBasicMaterial({
      color: 0x1b111b,
      transparent: true,
      opacity: 0.35,
      depthWrite: false,
    });
    const shadowMesh = new THREE.Mesh(shadowGeo, shadowMat);
    shadowMesh.rotation.x = -Math.PI / 2;
    shadowMesh.position.y = -0.9;
    scene.add(shadowMesh);

    // Reusable scratch matrices and vectors
    const dummy = new THREE.Object3D();
    const clock = new THREE.Clock();

    // Loop Pacing on Software WebGL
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

    let dynamicScale = 1.0;
    let isDisposed = false;
    let isIntersecting = true;
    let prefersReducedMotion =
      typeof window !== 'undefined' &&
      window.matchMedia('(prefers-reduced-motion: reduce)').matches;

    const shouldAnimate = () => !isDisposed && isIntersecting && !prefersReducedMotion;

    const renderFrame = (delta: number, time: number) => {
      const { isPlaying: playing, playbackRate: rate } = stateRef.current;

      const targetScale = playing ? 1.0 + Math.sin(time * 6 * rate) * 0.12 : 0.85;
      dynamicScale = THREE.MathUtils.damp(dynamicScale, targetScale, 6, delta);

      // Rotate group gently
      const rotSpeed = playing ? 0.8 * rate : 0.15;
      visualizerGroup.rotation.y += delta * rotSpeed;
      outerTorus.rotation.z += delta * 0.4 * rotSpeed;
      innerTorus.rotation.y += delta * -0.6 * rotSpeed;

      // Pulse central core
      coreMesh.scale.setScalar(dynamicScale);

      // Modulate frequency bars
      for (let i = 0; i < barCount; i++) {
        const angle = (i / barCount) * Math.PI * 2;
        const radius = 0.95;
        const x = Math.cos(angle) * radius;
        const z = Math.sin(angle) * radius;

        // Wave formula based on angle and playback state
        const wave = playing
          ? Math.sin(time * 8 * rate + i * 0.5) * 0.4 + 0.6
          : 0.2 + Math.sin(time * 2 + i * 0.3) * 0.08;

        dummy.position.set(x, -0.2, z);
        dummy.scale.set(1, Math.max(0.1, wave * dynamicScale), 1);
        dummy.lookAt(0, 0, 0);
        dummy.rotation.x += Math.PI / 2;
        dummy.updateMatrix();
        barInstanced.setMatrixAt(i, dummy.matrix);
      }
      barInstanced.instanceMatrix.needsUpdate = true;

      renderer.render(scene, camera);
    };

    const scheduleNextFrame = () => {
      if (!shouldAnimate()) return;
      if (isSoftwareGl) {
        afterDraw(animate);
      } else {
        animationFrameId = requestAnimationFrame(animate);
      }
    };

    const animate = () => {
      if (!shouldAnimate()) return;
      const delta = clock.getDelta();
      const time = clock.getElapsedTime();
      renderFrame(delta, time);
      scheduleNextFrame();
    };

    // Always render an initial crisp static frame, then animate only when visible and allowed
    renderFrame(0.016, 0);
    if (shouldAnimate()) {
      scheduleNextFrame();
    }

    const mediaQuery = window.matchMedia('(prefers-reduced-motion: reduce)');
    const handleMotionChange = () => {
      prefersReducedMotion = mediaQuery.matches;
      cancelAnimationFrame(animationFrameId);
      clearTimeout(timeoutId);
      if (shouldAnimate()) {
        clock.getDelta();
        scheduleNextFrame();
      }
    };
    mediaQuery.addEventListener('change', handleMotionChange);

    let observer: IntersectionObserver | null = null;
    if (typeof IntersectionObserver !== 'undefined') {
      observer = new IntersectionObserver(
        (entries) => {
          const entry = entries[0];
          if (!entry) return;
          isIntersecting = entry.isIntersecting;
          cancelAnimationFrame(animationFrameId);
          clearTimeout(timeoutId);
          if (shouldAnimate()) {
            clock.getDelta();
            scheduleNextFrame();
          }
        },
        { threshold: 0.05 }
      );
      observer.observe(container);
    }

    // Handle container resize
    const handleResize = () => {
      if (!container) return;
      const newW = container.clientWidth || 320;
      const newH = container.clientHeight || 180;
      camera.aspect = newW / newH;
      camera.updateProjectionMatrix();
      renderer.setSize(newW, newH);
      if (!shouldAnimate()) {
        renderer.render(scene, camera);
      }
    };

    window.addEventListener('resize', handleResize);

    return () => {
      isDisposed = true;
      window.removeEventListener('resize', handleResize);
      mediaQuery.removeEventListener('change', handleMotionChange);
      observer?.disconnect();
      cancelAnimationFrame(animationFrameId);
      clearTimeout(timeoutId);

      // Resource cleanup
      outerTorusGeo.dispose();
      outerTorusMat.dispose();
      innerTorusGeo.dispose();
      innerTorusMat.dispose();
      coreGeo.dispose();
      coreMat.dispose();
      barGeo.dispose();
      barMat.dispose();
      shadowGeo.dispose();
      shadowMat.dispose();
      renderer.dispose();
      if (renderer.domElement && container.contains(renderer.domElement)) {
        container.removeChild(renderer.domElement);
      }
    };
  }, []);

  return (
    <div className={`relative flex items-center justify-center overflow-hidden rounded-xl bg-gradient-to-b from-[#0F172A] to-[#0B101E] border border-white/10 touch-pan-y ${className}`}>
      <div ref={mountRef} className="w-full h-full min-h-[160px] cursor-grab active:cursor-grabbing touch-pan-y" />
      {/* Sleek bottom indicator with zero occluding widgets */}
      <div className="absolute bottom-2.5 px-3 py-1 bg-[#0B101E]/85 border border-white/15 rounded-md text-[11px] font-medium text-[#60B1FF] tracking-wide flex items-center gap-2 pointer-events-none">
        <span className={`w-1.5 h-1.5 rounded-full ${isPlaying ? 'bg-[#0084FF]' : 'bg-slate-400'}`} />
        <span>{isPlaying ? `Waveform Live (${playbackRate}x)` : 'Audio Paused · Ready'}</span>
      </div>
    </div>
  );
};
