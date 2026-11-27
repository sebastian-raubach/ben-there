<template>
  <v-app>
    <v-app-bar absolute color="background" elevation="0">
      <!-- <v-img
        class="ms-4"
        style="cursor: pointer" @click="$router.push('/')"
        src="/img/logo.svg"
        max-height="40"
        max-width="40"
        contain
      />

      <v-app-bar-title :text="$t('appName')" /> -->

      <v-spacer />

      <v-menu>
          <template #activator="{ props }">
            <v-btn v-bind="props" :icon="mdiTranslate" />
          </template>
          <v-list>
            <v-list-subheader class="text-high-emphasis text-uppercase font-weight-black">{{ $t('menuLocale') }}</v-list-subheader>
            <v-list-item
              @click="changeLocale(language.locale)"
              v-for="language in locales"
              :key="`locale-${language.icon}`"
              :value="language.locale"
              :active="language.locale === store.storeLocale"
            >
              <v-list-item-title>{{ language.name }}</v-list-item-title>
              <template #prepend>
                <span class="me-3">{{ language.icon }}</span>
              </template>
              <template #append>
                <v-icon v-if="language.locale === store.storeLocale" :icon="mdiCheck" />
              </template>
            </v-list-item>
          </v-list>
        </v-menu>

      <v-menu>
        <template #activator="{ props }">
          <v-btn v-bind="props" :icon="mdiThemeLightDark" id="theme-button" />
        </template>
        <v-list slim>
          <v-list-subheader class="text-high-emphasis text-uppercase font-weight-black">{{ $t('dropdownTheme') }}</v-list-subheader>
          <v-list-item :prepend-icon="mdiWhiteBalanceSunny" :active="store.storeTheme === 'light'" @click="store.setTheme('light')" title="Light" />
          <v-list-item :prepend-icon="mdiWeatherNight" :active="store.storeTheme === 'dark'" @click="store.setTheme('dark')" title="Dark" />
          <v-list-item :prepend-icon="mdiDesktopTowerMonitor" :active="store.storeTheme === 'system'" @click="store.setTheme('system')" title="System" />
        </v-list>
      </v-menu>
    </v-app-bar>

    <v-main>
      <div class="h-100">
        <router-view :key="$route.path" class="h-100" />

        <AppFooter />
      </div>
    </v-main>

  </v-app>
</template>

<script lang="ts" setup>
  import { mdiCheck, mdiDesktopTowerMonitor, mdiHome, mdiThemeLightDark, mdiTranslate, mdiWeatherNight, mdiWhiteBalanceSunny } from '@mdi/js'
  import { loadLanguageAsync, locales } from '@/plugins/vuetify'
  import { useTheme } from 'vuetify'
  import { useDark } from '@vueuse/core'

  // Set base URL based on environment
  let baseUrl = './api/'
  if (import.meta.env.VITE_BASE_URL) {
    baseUrl = import.meta.env.VITE_BASE_URL
  }

  const store = useCoreStore()
  const theme = useTheme()
  const isDark = useDark()

  function changeLocale (locale: string) {
    store.setLocale(locale)
  }

  // Listen for theme changes in the store
  watchEffect(() => {
    const str = isDark.value ? 'dark' : 'light'
    theme.setTransitionOrigin(document.querySelector('#theme-button'))
    theme.change(store.storeTheme === 'system' ? str : store.storeTheme, true)
    store.setSystemTheme(str)
  })

  // Listen for changes to store locale and update Vuetify current
  watchEffect(() => {
    loadLanguageAsync(store.storeLocale)
  })

  onBeforeMount(() => {
    loadLanguageAsync(store.storeLocale)
    store.setServerUrl(baseUrl)
  })
</script>
