<template>
  <v-container class="fill-height d-flex align-center justify-center">
    <v-responsive class="align-centerfill-height mx-auto flex-grow-0" width="min(100%, 900px)">
      <v-img class="mb-4" height="150" id="logo" src="/img/logo.svg" />

      <div class="text-center">
        <div class="text-body-medium font-weight-light mb-n1">{{ $t('pageHomeLogoWelcome') }}</div>
        <h1 class="text-display-large font-weight-bold title ma-0">BenThere</h1>
      </div>

      <div class="py-4" />

      <FlipContainer variant="tonal" direction="horizontal">
        <template #front="{ flip, setLoading }">
          <v-card-title>{{ $t('pageHomeUserPositionTitle') }}</v-card-title>
          <v-card-subtitle>{{ $t('pageHomeUserPositionSubtitle') }}</v-card-subtitle>
          <v-card-text>
            <div class="text-body-large">
              <GpsInput
                v-model="userPosition"
                v-model:loading="userPositionLoading"
              />
            </div>
          </v-card-text>
          <v-card-actions>
            <v-spacer />
            <v-btn color="primary" variant="elevated" :disabled="userPosition?.valid !== true" @click="getHills(flip, setLoading)">Rank by duration</v-btn>
          </v-card-actions>
        </template>

        <template #back="{ flip, setLoading }">
          <v-card-title>{{ $t('pageHomeRankedHillsTitle') }}</v-card-title>
          <v-card-subtitle>{{ $t('pageHomeRankedHillsSubtitle') }}</v-card-subtitle>
          <MapComponent
            v-if="hills && hills.length > 0"
            :hills="hills"
            :start="userPosition"
            :mode="hasDistance ? 'distance' : 'hills'"
            @hill-clicked="getRoute"
            :route="currentRoute"
          />
          <v-card-actions>
            <v-spacer />
            <v-btn color="primary" variant="elevated" @click="flip(); setLoading(false);">Go back</v-btn>
          </v-card-actions>
        </template>
      </FlipContainer>
    </v-responsive>
  </v-container>
</template>

<script lang="ts" setup>
  import { apiPostHillDistances, apiPostHills, apiPostRoute } from '@/plugins/api'
  import type { LatLng } from '@/plugins/types/base'
  import type { RouteResponse, ViewHill } from '@/plugins/types/ben-there'
  import { useI18n } from 'vue-i18n'

  const { t } = useI18n()

  const userPosition = ref<LatLng>()
  const userPositionLoading = ref<boolean>(false)
  const hills = ref<ViewHill[]>([])
  const currentRoute = ref<RouteResponse>()
  const hasDistance = ref(false)

  function getHills (flip: () => void, setLoading: (loading: boolean) => void) {
    if (hills.value && userPosition.value) {
      setLoading(true)
      apiPostHillDistances({
        hillIds: hills.value.map(h => h.hillId),
        origin: {
          latitude: userPosition.value.lat ?? 0,
          longitude: userPosition.value.lng ?? 0,
        }
      }).then(table => {
        const copy = JSON.parse(JSON.stringify(hills.value)) as ViewHill[]
        copy.forEach((h, i) => {
          h.distance = table.distances[0][i] ?? 0
          h.duration = table.durations[0][i] ?? 0
        })
        hills.value = copy
        flip()

        nextTick(() => {
          hasDistance.value = true
        })
      }).finally(() => setLoading(false))
    }
  }

  function getRoute (hill: ViewHill) {
    if (userPosition.value && hill) {
      apiPostRoute({
        origin: {
          latitude: userPosition.value.lat ?? 0,
          longitude: userPosition.value.lng ?? 0,
        },
        destination: {
          latitude: hill.latitude,
          longitude: hill.longitude,
        }
      }).then(route => {
        currentRoute.value = route
      })
    }
  }

  onMounted(() => {
    apiPostHills()
      .then(h => {
        hills.value = h
      })
  })
</script>
