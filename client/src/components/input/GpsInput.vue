<template>
  <div>
    <div class="d-flex ga-3 align-center" v-if="model">
      <v-number-input
        v-model="model.lat"
        class="flex-grow-1"
        hide-details
        clearable
        :precision="5"
        :label="$t('formLabelLatitude')"
      />

      <v-btn :icon="mdiMapMarker" @click="setGps" v-if="supportsGps" />

      <v-number-input
        v-model="model.lng"
        class="flex-grow-1"
        hide-details
        clearable
        :precision="5"
        :label="$t('formLabelLongitude')"
      />
    </div>
    <MapComponent @location-selected="setCenter" />
  </div>
</template>

<script setup lang="ts">
  import type { LatLng } from '@/plugins/types/base'
  import { mdiMapMarker } from '@mdi/js'

  const model = defineModel<LatLng>({
    default: () => {
      return {
        lat: 0,
        lng: 0,
        valid: false,
      }
    }
  })

  const loading = defineModel<boolean>('loading', {
    default: false,
  })

  const supportsGps = computed(() => navigator.geolocation !== undefined && navigator.geolocation !== null)

  function setCenter (latLng: LatLng) {
    model.value = {
      lat: latLng.lat,
      lng: latLng.lng,
      valid: true,
    }
  }

  function setGps () {
    loading.value = true
    navigator.geolocation.getCurrentPosition(geolocation => {
      console.log(model.value, geolocation.coords)
      if (model.value && geolocation && geolocation.coords) {
        model.value = {
          lat: geolocation.coords.latitude,
          lng: geolocation.coords.longitude,
          valid: true,
        }
        loading.value = false
      }
    }, null, { timeout: 5000 })
  }
</script>
