<template>
  <div>
    <div class="d-flex ga-3 align-center flex-wrap" v-if="model">
      <v-number-input
        v-model="model.lat"
        class="flex-grow-1"
        hide-details
        clearable
        :precision="5"
        :label="$t('formLabelLatitude')"
      />

      <UseGeolocation v-slot="{ coords: { latitude, longitude }, isSupported }">
        <v-btn :icon="mdiMapMarker" @click="setGps(latitude, longitude)" v-if="isSupported" />
      </UseGeolocation>

      <v-number-input
        v-model="model.lng"
        class="flex-grow-1"
        hide-details
        clearable
        :precision="5"
        :label="$t('formLabelLongitude')"
      />
    </div>
    <MapComponent class="mt-5" v-model="model" height="500px" />
  </div>
</template>

<script setup lang="ts">
  import type { LatLng } from '@/plugins/types/base'
  import { isValidLatLng } from '@/plugins/util'
  import { mdiMapMarker } from '@mdi/js'
  import { UseGeolocation } from '@vueuse/components'

  const model = defineModel<LatLng>({
    default: () => {
      return {
        lat: 0,
        lng: 0,
        valid: false,
      }
    }
  })

  function setGps (lat: number, lng: number) {
    if (isFinite(lat) && isFinite(lng)) {
      model.value = {
        lat: lat,
        lng: lng,
        valid: true,
      }
    }
  }

  watch([() => model.value.lat, () => model.value.lng], async ([newLat, newLng]) => {
    if (newLat !== undefined && newLng !== undefined && isValidLatLng(newLat, newLng)) {
      model.value.valid = true
    }
  })
</script>
