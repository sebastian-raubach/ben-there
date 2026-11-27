// Utilities
import { defineStore } from 'pinia'

let name = import.meta.env.VUE_APP_INSTANCE_NAME

if (!name) {
  name = 'ben-there-' + window.location.pathname
}

export const useCoreStore = defineStore('coreStore', {
  state: () => ({
    serverUrl: null as (string | null),
    locale: 'en-GB',
    darkMode: null as (boolean | null),
    systemTheme: 'dark',
    theme: 'light',
  }),
  getters: {
    storeLocale: (state): string => (state.locale || 'en-GB').replace('_', '-'),
    storeDarkMode: (state): boolean | null => state.darkMode,
    storeTheme: (state): string => state.theme,
    storeIsDarkMode: (state): boolean => (state.theme === 'system' ? state.systemTheme : state.theme) === 'dark',
    storeSystemTheme: (state): string => state.systemTheme || 'dark',
    storeServerUrl: (state): string | null => state.serverUrl,
  },
  actions: {
    setServerUrl (newServerUrl: string) {
      this.serverUrl = newServerUrl
    },
    setLocale (newLocale: string) {
      this.locale = newLocale
    },
    setSystemTheme (newSystemTheme: string) {
      this.systemTheme = newSystemTheme
    },
    setDarkMode (newDarkMode: boolean) {
      this.darkMode = newDarkMode
    },
    setTheme (newTheme: string) {
      this.theme = newTheme

      if (newTheme !== 'system') {
        this.setDarkMode(newTheme === 'dark')
      }
    },
  },
  persist: {
    key: name,
  },
})
