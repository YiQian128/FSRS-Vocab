const globalScope = globalThis as { litDevMode?: boolean }

if (globalScope.litDevMode === undefined) {
  globalScope.litDevMode = false
}
