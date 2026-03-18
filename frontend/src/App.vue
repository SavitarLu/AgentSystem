<template>
  <router-view />
</template>

<style>
:root {
  font-family: Inter, -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif;
  color: #1f2d3d;
  background:
    radial-gradient(circle at top, rgba(64, 158, 255, 0.18), transparent 32%),
    linear-gradient(135deg, #eef5ff 0%, #f8fbff 45%, #f3f6fb 100%);
}

* {
  box-sizing: border-box;
}

body {
  margin: 0;
  min-width: 320px;
}

button,
input {
  font: inherit;
}

#app {
  min-height: 100vh;
}
</style>
