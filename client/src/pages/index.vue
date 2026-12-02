<template>
  <v-container class="fill-height d-flex align-center justify-center" :fluid="isFlipped">
    <div class="align-center fill-height flex-grow-1 d-flex flex-column">
      <v-img class="mb-4" height="150" width="150" id="logo" src="/img/logo.svg" />

      <div class="text-center">
        <h1 class="text-display-large font-weight-bold title ma-0">BenThere</h1>
        <div class="text-body-medium font-weight-light mb-n1">{{ $t('pageHomeLogoWelcome') }}</div>
      </div>

      <div class="py-4" />

      <FlipContainer class="flex-grow-1 d-flex flex-column" variant="tonal" direction="horizontal" v-model="isFlipped">
        <template #front="{ flip, setLoading }">
          <v-card-title>{{ $t('pageHomeUserPositionTitle') }}</v-card-title>
          <v-card-subtitle>{{ $t('pageHomeUserPositionSubtitle') }}</v-card-subtitle>
          <v-card-text>
            <div class="text-body-large">
              <GpsInput
                v-model="userPosition"
              />
            </div>
          </v-card-text>
          <v-card-actions>
            <v-spacer />
            <v-btn color="primary" variant="elevated" :disabled="userPosition?.valid !== true" @click="getHills(flip, setLoading)">Rank by duration</v-btn>
          </v-card-actions>
        </template>

        <template #back="{ flip, setLoading }">
          <div class="d-flex flex-column flex-grow-1">
            <v-card-title>{{ $t('pageHomeRankedHillsTitle') }}</v-card-title>
            <v-card-subtitle>{{ $t('pageHomeRankedHillsSubtitle') }}</v-card-subtitle>
            <v-card-text>
              <v-chip-group column v-model="selectedHillTypes" variant="elevated" multiple mandatory color="primary">
                <v-chip
                  v-for="hillType in allHillTypes"
                  :value="hillType.title"
                  :prepend-icon="hillType.icon"
                  :text="hillType.title"
                  :color="hillType.color"
                  @dblclick.stop="selectOnly(hillType.title)"
                >
                  <template #append>
                    <v-avatar variant="tonal" end :text="`${hillType.count}`" />
                  </template>
                </v-chip>
              </v-chip-group>
            </v-card-text>
            <MapComponent
              v-if="visibleHills && visibleHills.length > 0 && isFlipped"
              class="flex-grow-1"
              :hills="visibleHills"
              v-model="userPosition"
              :mode="hasDistance ? 'distance' : 'hills'"
              @hill-clicked="getRoute"
              @deselect-route="resetRoute"
              :route="currentRoute"
              ref="backMap"
              height="85vh"
            />
            <v-card-actions>
              <v-spacer />
              <v-btn color="primary" variant="elevated" @click="flip(); setLoading(false);">Go back</v-btn>
            </v-card-actions>
          </div>
        </template>
      </FlipContainer>
    </div>
  </v-container>
</template>

<script lang="ts" setup>
  import { apiPostHillDistances, apiPostHills, apiPostRoute } from '@/plugins/api'
  import { hillConfigs } from '@/plugins/types'
  import type { LatLng } from '@/plugins/types/base'
  import type { RouteResponse, ViewHill } from '@/plugins/types/ben-there'

  const userPosition = ref<LatLng>({
    lat: 0,
    lng: 0,
    valid: false,
  })
  const hills = ref<ViewHill[]>([])
  const currentRoute = ref<RouteResponse>()
  const hasDistance = ref(false)
  const isFlipped = ref(false)
  const backMap = useTemplateRef('backMap')

  const selectedHillTypes = ref<string[]>([])

  const visibleHills = computed(() => {
    return (hills.value ?? []).filter(h => selectedHillTypes.value.includes(h.types[0]))
  })

  const allHillTypes = computed(() => Object.values(hillConfigs))
  watch(allHillTypes, async newValue => {
    selectedHillTypes.value = (newValue ?? []).map(ht => ht.title)
  }, { immediate: true })

  watch(isFlipped, async newValue => {
    if (newValue) {
      nextTick(() => {
        backMap.value?.invalidateSize()
        window.scrollTo(0, document.body.scrollHeight)
      })
    }
  })

  function selectOnly (value: string) {
    selectedHillTypes.value = [value]
  }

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
        const counts: Record<string, number> = {}

        const copy = JSON.parse(JSON.stringify(hills.value)) as ViewHill[]
        copy.forEach((h, i) => {
          counts[h.types[0]] = (counts[h.types[0]] ?? 0) + 1
          h.distance = table.distances[0][i] ?? 0
          h.duration = table.durations[0][i] ?? 0
        })
        hills.value = copy
        Object.keys(counts).forEach(key => {
          hillConfigs[key].count = counts[key]
        })
        flip()

        nextTick(() => {
          hasDistance.value = true
        })
      }).finally(() => setLoading(false))
    }
  }

  function resetRoute () {
    currentRoute.value = undefined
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
