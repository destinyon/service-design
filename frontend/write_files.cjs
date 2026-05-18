const fs = require('fs');

fs.writeFileSync('d:/service-design/frontend/src/style.css', `@import "tailwindcss";

:root {
  font-family: Inter, system-ui, Avenir, Helvetica, Arial, sans-serif;
  line-height: 1.5;
  font-weight: 400;

  color-scheme: light dark;
  color: rgba(255, 255, 255, 0.87);
  background-color: #242424;

  font-synthesis: none;
  text-rendering: optimizeLegibility;
  -webkit-font-smoothing: antialiased;
  -moz-osx-font-smoothing: grayscale;
}

@media (prefers-color-scheme: light) {
  :root {
    color: #213547;
    background-color: #ffffff;
  }
}`, 'utf8');

fs.writeFileSync('d:/service-design/frontend/src/App.vue', `<script setup lang="ts">
</script>

<template>
  <div class="h-screen w-screen bg-gray-50 flex flex-col">
    <header class="bg-blue-600 text-white p-4 shadow-md flex justify-between items-center">
      <h1 class="text-2xl font-bold">气象庄园 (Weather Manor)</h1>
      <div class="text-sm">Real-time weather powered by NMC</div>
    </header>
    <main class="flex-1 overflow-hidden">
      <router-view></router-view>
    </main>
  </div>
</template>

<style scoped>
</style>`, 'utf8');
