import { defineConfig, loadEnv } from "vite";
import react from "@vitejs/plugin-react";

export default defineConfig(({ mode }) => {
  const nodeProcess = (globalThis as typeof globalThis & {
    process: { cwd: () => string };
  }).process;
  const env = loadEnv(mode, nodeProcess.cwd(), "");

  return {
    base: env.VITE_PUBLIC_BASE ?? "/",
    plugins: [react()],
    server: {
      host: "0.0.0.0",
      port: 3001,
      strictPort: true
    },
    preview: {
      host: "0.0.0.0",
      port: 3001,
      strictPort: true
    }
  };
});
