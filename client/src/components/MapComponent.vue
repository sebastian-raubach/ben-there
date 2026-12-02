<template>
  <div :class="`location-map map map-mode-${mode}`" :style="{ height }">
    <div ref="mapElement" class="location-map__inner" />

    <!-- Rendered into the Leaflet popup whenever one is open -->
    <Teleport v-if="activePeak" :to="popupEl">
      <div class="d-flex flex-column ga-1 pa-2">
        <div v-if="mode === 'distance'">{{ activePeak.duration ? `${activePeak.hillName} · ${hillConfigs[activePeak.types[0]]?.title ?? ''} · ${formatSecondsToHHMM(activePeak.duration)} hours` : activePeak.hillName }}</div>
        <div v-else>{{ activePeak.elevation ? `${activePeak.hillName} · ${hillConfigs[activePeak.types[0]]?.title ?? ''} · ${Math.round(activePeak.elevation)} m` : activePeak.hillName }}</div>
        <v-btn size="small" variant="tonal" target="_blank" :href="activePeak.url" text="Walkhighland route" />
      </div>
    </Teleport>
  </div>
  
</template>

<script setup lang="ts">
  import L, { type TileLayer, type Map, Marker, type LatLngExpression } from 'leaflet'
  import 'leaflet/dist/leaflet.css'
  import iconRetinaUrl from 'leaflet/dist/images/marker-icon-2x.png'
  import iconUrl from 'leaflet/dist/images/marker-icon.png'
  import shadowUrl from 'leaflet/dist/images/marker-shadow.png'
  import 'leaflet.locatecontrol/dist/L.Control.Locate.min.css'

  import { LocateControl } from 'leaflet.locatecontrol'

  import type { LatLng } from '@/plugins/types/base'
  import type { RouteResponse, ViewHill } from '@/plugins/types/ben-there'
  import { hillConfigs } from '@/plugins/types'
  import { createMultiColorGradient, getVuetifyColor, GRADIENT_VIRIDIS } from '@/plugins/color'

  // Set the leaflet marker icon
  // @ts-ignore
  delete L.Icon.Default.prototype._getIconUrl
  L.Icon.Default.mergeOptions({
    iconRetinaUrl: iconRetinaUrl,
    iconUrl: iconUrl,
    shadowUrl: shadowUrl,
  })

  const compProps = withDefaults(defineProps<{
    mode?: 'locator' | 'hills' | 'distance' | 'route',
    hills?: ViewHill[],
    route?: RouteResponse,
    height: string
  }>(), {
    mode: 'locator',
  })

  // Detached element Leaflet will use as popup content
  const popupEl = document.createElement('div')
  const mapElement = useTemplateRef('mapElement')

  const activePeak = ref<ViewHill>()

  const store = useCoreStore()

  let themeLayer: TileLayer
  let selectionMarker: Marker
  let layerGroup: L.LayerGroup | null = null
  let canvasRenderer: L.Canvas | null = null
  let map: Map
  let pulseIcon: L.DivIcon
  let routeLayerGroup: L.LayerGroup | null = null
  const popup = L.popup({
    className: 'peak-map__peak-popup',
    closeButton: true,
    offset: [0, 14],
  })
  popup.setContent(popupEl)

  const selectedLocation = defineModel<LatLng>()

  const PeakMarker = L.CircleMarker.extend({
    options: {
      size: 8,
      fillColor: '#2563eb',
      color: '#1e3a8a',
      weight: 1.5,
      opacity: 1,
      fillOpacity: 0.9,
    },

    _updatePath() {
      if (!this._renderer) {
        return
      }
      this._renderer._updatePeak(this)
    },
  })

  L.Canvas.include({
    _updatePeak(layer: any) {
      if (!this._drawing || layer._empty()) {
        return
      }

      const p = layer._point
      const s = layer.options.size
      const ctx = this._ctx

      // Upward triangle (peak) centered around p
      const topX = p.x
      const topY = p.y - s
      const leftX = p.x - s * 0.866
      const bottomY = p.y + s * 0.75
      const rightX = p.x + s * 0.866

      ctx.beginPath()
      ctx.moveTo(topX, topY)
      ctx.lineTo(rightX, bottomY)
      ctx.lineTo(leftX, bottomY)
      ctx.closePath()

      this._fillStroke(ctx, layer)
    },
  })

  function createPeakMarker(latlng: LatLngExpression, options: any) {
    // @ts-expect-error
    return new PeakMarker(latlng, options)
  }

  function buildPulseIcon() {
    return L.divIcon({
      className: 'location-map__marker',
      html: `<span class="location-map__marker-pulse"></span><span class="location-map__marker-core"></span>`,
      iconSize: [18, 18],
      iconAnchor: [9, 9],
    })
  }

  function updateThemeLayer () {
    if (themeLayer) {
      themeLayer.setUrl(`//services.arcgisonline.com/arcgis/rest/services/Canvas/${store.storeIsDarkMode ? 'World_Dark_Gray_Base' : 'World_Light_Gray_Base'}/MapServer/tile/{z}/{y}/{x}`)
    }
  }

  function initMap () {
    if (!mapElement.value) {
      return
    }

    pulseIcon = buildPulseIcon()

    map = L.map(mapElement.value)
    canvasRenderer = L.canvas({ padding: 0.5 })
    map.setView([56.668302075770065, -4.097900390625001], 6)

    themeLayer = L.tileLayer(`//services.arcgisonline.com/arcgis/rest/services/Canvas/${store.storeIsDarkMode ? 'World_Dark_Gray_Base' : 'World_Light_Gray_Base'}/MapServer/tile/{z}/{y}/{x}`, {
      id: store.storeIsDarkMode ? 'Esri Dark Gray Base' : 'Esri Light Gray Base',
      attribution: 'Esri, HERE, Garmin, FAO, NOAA, USGS, © OpenStreetMap contributors, and the GIS User Community',
      maxZoom: 21,
      maxNativeZoom: 15,
    })

    const openstreetmap = L.tileLayer('//tile.openstreetmap.org/{z}/{x}/{y}.png', {
      id: 'OpenStreetMap',
      attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors',
      maxZoom: 21,
      maxNativeZoom: 19,
    })

    // Add an additional satellite layer
    const satellite = L.tileLayer('//server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}', {
      id: 'Esri WorldImagery',
      attribution: 'Tiles &copy; Esri &mdash; Source: Esri, i-cubed, USDA, USGS, AEX, GeoEye, Getmapping, Aerogrid, IGN, IGP, UPR-EGP, and the GIS User Community',
      maxZoom: 21,
      maxNativeZoom: 19,
    })

    const topo = L.tileLayer('//{s}.tile.opentopomap.org/{z}/{x}/{y}.png', {
      id: 'OpenTopoMap',
      attribution: 'Kartendaten: &copy; <a href="https://openstreetmap.org/copyright">OpenStreetMap</a>-Mitwirkende, SRTM | Kartendarstellung: &copy; <a href="http://opentopomap.org">OpenTopoMap</a> (<a href="https://creativecommons.org/licenses/by-sa/3.0/">CC-BY-SA</a>)</code>',
      maxZoom: 19,
      maxNativeZoom: 17,
    })

    map.addLayer(themeLayer)

    const baseMaps = {
      'Theme-based': themeLayer,
      OpenStreetMap: openstreetmap,
      'Esri WorldImagery': satellite,
      OpenTopoMap: topo,
    }

    new LocateControl({
      returnToPrevBounds: true,
    }).addTo(map)

    map.on('click', e => {
      const latLng = e.latlng

      if (compProps.mode === 'locator') {
        selectedLocation.value = {
          lat: latLng.lat,
          lng: latLng.lng,
        }
        // emit('location-selected', selectedLocation.value)
      } else if (!e.propagatedFrom) {
        emit('deselect-route')
      }
    })

    L.control.layers(baseMaps).addTo(map)

    // Disable zoom until focus gained, disable when blur
    map.scrollWheelZoom.disable()
    map.on('focus', () => map.scrollWheelZoom.enable())
    map.on('blur', () => map.scrollWheelZoom.disable())

    const bounds = new L.LatLngBounds([[54.6333, -6.2167], [58.6667, -1.7667]])
    map.fitBounds(bounds, { padding: [40, 40] })

    updateHills()
  }

  function invalidateSize () {
    nextTick(() => map?.invalidateSize())
  }

  function formatSecondsToHHMM (totalSeconds: number) {
    const safeSeconds = Math.max(0, Math.floor(Number(totalSeconds) || 0))
    const hours = Math.floor(safeSeconds / 3600)
    const minutes = Math.floor((safeSeconds % 3600) / 60)

    const pad = (value: number) => String(value).padStart(2, "0")

    return `${hours}:${pad(minutes)}`
  }

  function updateHills() {
    if (!map) {
      return
    }

    selectionMarker?.remove()

    addCurrentPosition(selectedLocation.value)

    if (!layerGroup) {
      layerGroup = L.layerGroup().addTo(map)
    } else {
      layerGroup.clearLayers()
    }

    const bounds = new L.LatLngBounds([])

    const shouldShowHills =
      (compProps.mode === 'hills' || compProps.mode === 'distance') &&
      Boolean(compProps.hills?.length)

    if (!shouldShowHills || !compProps.hills) {
      return
    }

    if (!canvasRenderer) {
      canvasRenderer = L.canvas({ padding: 0.5 })
    }

    let gradient: string[] | undefined
    let minDuration = 0

    if (compProps.mode === 'distance') {
      const durations = compProps.hills.map(h => h.duration ?? 0)
      minDuration = Math.min(...durations)
      const maxDuration = Math.max(...durations)
      const steps = Math.max(1, Math.round((maxDuration - minDuration) / 100))
      gradient = createMultiColorGradient(GRADIENT_VIRIDIS, steps)
    }

    for (const peak of compProps.hills) {
      let fillColor = hillConfigs[peak.types[0]]?.color ?? '#2563eb'

      if (gradient && gradient.length > 0) {
        const rawIndex = Math.floor(((peak.duration ?? minDuration) - minDuration) / 100)
        const clampedIndex = Math.min(gradient.length - 1, Math.max(0, rawIndex))
        fillColor = gradient[clampedIndex]
      }

      const marker = createPeakMarker([peak.latitude, peak.longitude], {
        renderer: canvasRenderer,
        size: 8,
        fillColor,
        color: '#2c3e50',
        weight: 1.2,
        fillOpacity: 0.9,
      })

      let label: string

      if (compProps.mode === 'distance') {
        label = peak.duration ? `${peak.hillName} · ${hillConfigs[peak.types[0]]?.title ?? ''} · ${formatSecondsToHHMM(peak.duration)} hours` : peak.hillName
      } else {
        label = peak.elevation ? `${peak.hillName} · ${hillConfigs[peak.types[0]]?.title ?? ''} · ${Math.round(peak.elevation)} m` : peak.hillName
      }

      marker.bindTooltip(label, {
        direction: 'top',
        offset: [0, -10],
        className: 'peak-map__peak-tooltip',
        opacity: 1,
      })

      marker.on('click', async () => {
        emit('hill-clicked', peak)

        activePeak.value = peak
        popup.setLatLng([peak.latitude, peak.longitude]).openOn(map)
        // Vue renders the teleported content on the next tick, so
        // re-measure the popup so it sizes and positions correctly
        await nextTick()
        popup.update()
      })

      bounds.extend([peak.latitude, peak.longitude])

      layerGroup.addLayer(marker)
    }

    map.fitBounds(bounds, { padding: [40, 40] })

    map.on('popupclose', () => {
      activePeak.value = undefined
    })
  }

  function clearRoute() {
    if (routeLayerGroup) {
      routeLayerGroup.clearLayers()
    }
  }

  function renderOsrmRoute(routeResponse: RouteResponse) {
    if (!map) {
      return
    }

    if (!routeLayerGroup) {
      routeLayerGroup = L.layerGroup().addTo(map)
    } else {
      routeLayerGroup.clearLayers()
    }

    const primaryRoute = routeResponse.routes?.[0]
    if (!primaryRoute?.geometry) {
      return
    }

    // @ts-expect-error
    const routeLayer = L.geoJSON(primaryRoute.geometry, {
      style: {
        color: getVuetifyColor('secondary'),
        weight: 5,
        opacity: 0.85,
      },
    })

    routeLayer.addTo(routeLayerGroup)
    map.fitBounds(routeLayer.getBounds(), { padding: [40, 40] })
  }

  function addCurrentPosition (latLng: LatLng | undefined) {
    if (selectionMarker) {
      selectionMarker.remove()
    }

    if (latLng) {
      selectionMarker = new L.Marker([latLng.lat ?? 0, latLng.lng ?? 0], { icon: pulseIcon, interactive: false })
      selectionMarker.addTo(map)
    }
  }

  watch(selectedLocation, async newValue => addCurrentPosition(newValue), { deep: true })

  watch(() => compProps.route, async newValue => {
    clearRoute()

    if (newValue) {
      renderOsrmRoute(newValue)
    }
  })

  watch(() => store.storeIsDarkMode, async () => updateThemeLayer())

  watch(() => compProps.hills, async () => {
    clearRoute()
    updateHills() 
  }, { deep: true })

  watch(() => compProps.mode, async () => {
    clearRoute()
    updateHills()
  })

  onMounted(() => {
    initMap()
  })
  
  onBeforeUnmount(() => {
    map?.remove()
  })

  defineExpose({
    invalidateSize,
  })

  const emit = defineEmits(['location-selected', 'hill-clicked', 'deselect-route'])
</script>

<style scoped>
.map {
  min-height: 500px;
  /* max-height: 50vh; */
}

.location-map__inner {
  width: 100%;
  height: 100%;
  min-height: inherit;
  max-height: inherit;
}

.map-mode-locator .location-map__inner:hover {
  cursor: crosshair;
}

/* Marker: soft pulsing dot rather than the default Leaflet pin */
:global(.location-map__marker) {
  position: relative;
}
:global(.location-map__marker-core) {
  position: absolute;
  top: 5px;
  left: 5px;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: rgb(var(--v-theme-primary));
  box-shadow: 0 0 0 2px #ffffff;
}
:global(.location-map__marker-pulse) {
  position: absolute;
  top: 0;
  left: 0;
  width: 18px;
  height: 18px;
  border-radius: 50%;
  background: rgba(var(--v-theme-primary), 0.35);
  animation: location-map-pulse 2.2s ease-out infinite;
}
@keyframes location-map-pulse {
  0% {
    transform: scale(0.4);
    opacity: 0.9;
  }
  100% {
    transform: scale(2.2);
    opacity: 0;
  }
}
@media (prefers-reduced-motion: reduce) {
  :global(.location-map__marker-pulse) {
    animation: none;
    opacity: 0.4;
  }
}

/* Peak / summit markers */
:global(.peak-map__peak) {
  filter: drop-shadow(0 1px 1px rgba(15, 23, 42, 0.25));
}
:global(.peak-map__peak-tooltip) {
  background: rgba(255, 255, 255, 0.92) !important;
  backdrop-filter: blur(4px);
  border: none !important;
  box-shadow: 0 1px 3px rgba(15, 23, 42, 0.14) !important;
  border-radius: 999px !important;
  padding: 3px 9px !important;
  font-size: 11px !important;
  font-weight: 500;
  color: #1e2733;
}
:global(.peak-map__peak-tooltip::before) {
  display: none !important;
}
/* Popup container */
:global(.peak-map__peak-popup .leaflet-popup-content-wrapper) {
  background: rgba(255, 255, 255, 0.92) !important;
  backdrop-filter: blur(4px);
  border: none !important;
  box-shadow: 0 1px 3px rgba(15, 23, 42, 0.14) !important;
  border-radius: 14px !important;
  padding: 0 !important;
  color: #1e2733;
}

/* Content */
:global(.peak-map__peak-popup .leaflet-popup-content) {
  margin: 10px 14px !important;
  font-size: 12px !important;
  font-weight: 500;
  line-height: 1.4;
  color: #1e2733;
}

/* Tip (the little arrow) - same translucent look */
:global(.peak-map__peak-popup .leaflet-popup-tip) {
  display: none;
  /* background: rgba(255, 255, 255, 0.92) !important;
  box-shadow: 0 1px 3px rgba(15, 23, 42, 0.14) !important; */
}

/* Close button */
:global(.peak-map__peak-popup a.leaflet-popup-close-button) {
  top: 16px !important;
  right: 6px !important;
  width: 18px !important;
  height: 18px !important;
  font-size: 14px !important;
  line-height: 18px !important;
  color: #64748b !important;
  border-radius: 50%;
  transition: background 0.15s, color 0.15s;
}
:global(.peak-map__peak-popup a.leaflet-popup-close-button:hover) {
  background: rgba(15, 23, 42, 0.06);
  color: #1e2733 !important;
}
</style>

<style>
/* Dark mode handling */
.v-theme--dark .leaflet-bar a,
.v-theme--dark .leaflet-control-locate a,
.v-theme--dark .leaflet-control-layers {
  background-color: #1e1e1e;
  color: #e0e0e0;
  border-color: #333333;
}

.v-theme--dark .leaflet-control-locate a .leaflet-locate-icon {
  background-color: #e0e0e0;
  color: #1e1e1e;
  border-color: #333333;
}

.v-theme--dark .leaflet-bar a:hover,
.v-theme--dark .leaflet-control-locate a:hover {
  background-color: #2c2c2c;
  color: #ffffff;
}

.v-theme--dark .leaflet-control-attribution {
  background-color: rgba(30, 30, 30, 0.85);
  color: #cccccc;
}

.v-theme--dark .leaflet-control-attribution a {
  color: #90caf9;
}
</style>
