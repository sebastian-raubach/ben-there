/**
 * plugins/vuetify.ts
 *
 * Framework documentation: https://vuetifyjs.com`
 */

// Styles
// import '@mdi/font/css/materialdesignicons.css'
import 'vuetify/styles'

import axios from 'axios'

import { aliases as defaultAliases, mdi } from 'vuetify/iconsets/mdi-svg'
import { createVuetify, type IconAliases } from 'vuetify'

import enGB from '@/plugins/i18n/en_GB.json'
import deDE from '@/plugins/i18n/de_DE.json'

import { createI18n, useI18n } from 'vue-i18n'
import { en, de } from 'vuetify/locale'
import { createVueI18nAdapter } from 'vuetify/locale/adapters/vue-i18n'

// @ts-ignore
enGB.$vuetify = en
// @ts-ignore
deDE.$vuetify = de

const locales = [{
  locale: 'en-GB',
  name: 'British English',
  direction: 'ltr',
  icon: '🇬🇧',
}, {
  locale: 'de-DE',
  name: 'Deutsch - Deutschland',
  direction: 'ltr',
  icon: '🇩🇪',
}]

type MessageType = typeof enGB | typeof deDE

const messages: { [key: string]: MessageType } = {
  en: enGB,
  de: deDE,
}

const i18n = createI18n({
  locale: undefined,
  fallbackLocale: 'en',
  messages,
  legacy: false,
  globalInjection: true,
  warnHtmlMessage: false,
})

// Derive the group separator directly from Intl, locale-aware
function getGroupSeparator (locale: string): string {
  const parts = new Intl.NumberFormat(locale, { useGrouping: true })
    .formatToParts(1_234_567)
  return parts.find(p => p.type === 'group')?.value ?? ','
}

type VuetifyType = ReturnType<typeof createVuetify>

let vuetify: VuetifyType

function getVuetify () {
  return vuetify
}

function initVuetify () {
  const store = useCoreStore()
  // https://vuetifyjs.com/en/introduction/why-vuetify/#feature-guides
  vuetify = createVuetify({
    defaults: {
      VNumberInput: {
        // Derive from the i18n instance's current locale at startup.
        // For reactive locale switching, use a computed in your components instead.
        groupSeparator: getGroupSeparator(i18n.global.locale.value),
      },
    },
    // v3 breakpoints
    display: {
      thresholds: {
        md: 960,
        lg: 1280,
        xl: 1920,
        xxl: 2560,
      },
    },
    components: {
      // VHeatmap,
    },
    icons: {
      defaultSet: 'mdi',
      aliases: defaultAliases,
      sets: {
        mdi,
      },
    },
    theme: {
      defaultTheme: 'system',
      themes: {
        light: {
          dark: false,
          colors: {
            background: '#cad2c5',
            primary: '#38b000',
            secondary: '#007f5f',
            muted: '#868e96',
            info: '#2980b9',
            success: '#27ae60',
            error: '#c0392b',
            warning: '#f39c12',
          },
        },
        dark: {
          dark: true,
          colors: {
            background: '#2f3e46',
            primary: '#38b000',
            secondary: '#007f5f',
            muted: '#868e96',
            info: '#3498db',
            success: '#2ecc71',
            error: '#e74c3c',
            warning: '#f1c40f',
          },
        },
      },
    },
    locale: {
      adapter: createVueI18nAdapter({ i18n, useI18n }),
      messages: { en, de },
    },
  })

  return vuetify
}

function setI18nLanguage (lang: string) {
  if (vuetify) {
    vuetify.locale.current.value = lang
  }
  axios.defaults.headers.common['Accept-Language'] = lang

  let htmlTag = lang
  const underscoreIndex = lang.indexOf('-')
  if (underscoreIndex !== -1) {
    htmlTag = lang.slice(0, underscoreIndex)
  }
  document.querySelector('html')?.setAttribute('lang', htmlTag)

  const match = locales.find(l => l.locale === lang)

  if (match) {
    document.querySelector('html')?.setAttribute('dir', match.direction)
  }

  return lang
}

async function loadLanguageAsync (locale: string) {
  // If different language
  if (i18n.global.locale.value !== locale) {
    // load locale messages with dynamic import
    const messages = await import(
      /* webpackChunkName: "locale-[request]" */ `@/plugins/i18n/${locale.replace('-', '_')}.json`,
    )

    setI18nLanguage(locale)

    // set locale and locale message
    i18n.global.setLocaleMessage(locale, messages.default)
  }

  return nextTick()
}

export {
  initVuetify,
  i18n,
  loadLanguageAsync,
  locales,
  getVuetify,
}
