import { defineConfig } from 'vite';
import { resolve } from 'path';

export default defineConfig({
  build: {
    outDir: 'dist',
    emptyOutDir: false,
    lib: {
      entry: resolve(__dirname, 'src/content/google-meet.ts'),
      name: 'StandNoteGoogleMeetContent',
      formats: ['iife'],
      fileName: () => 'assets/content-google-meet.js',
    },
  },
});
