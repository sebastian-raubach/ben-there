<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import type { VCard } from 'vuetify/components'

type FlipDirection = 'horizontal' | 'vertical'
type LoadingValue = boolean | string

const props = withDefaults(
  defineProps<{
    direction?: FlipDirection
    durationMs?: number
    frontLoading?: LoadingValue
    backLoading?: LoadingValue
  }>(),
  {
    direction: 'horizontal',
    durationMs: 500,
    frontLoading: false,
    backLoading: false,
  },
)

const isFlipped = defineModel<boolean>({
  default: false,
})
const showBackInFlow = ref(false)
const innerHeight = ref<number | undefined>(undefined)
const localFrontLoading = ref<LoadingValue>(false)
const localBackLoading = ref<LoadingValue>(false)

const sceneRef = ref<HTMLElement | null>(null)
const frontCardRef = ref<InstanceType<typeof VCard> | null>(null)
const backCardRef = ref<InstanceType<typeof VCard> | null>(null)

let rafId: number | undefined
let finishTimer: ReturnType<typeof setTimeout> | undefined
let resizeObserver: ResizeObserver | undefined

const effectiveFrontLoading = computed(() => {
  return props.frontLoading || localFrontLoading.value
})

const effectiveBackLoading = computed(() => {
  return props.backLoading || localBackLoading.value
})

function setFrontLoading(value: LoadingValue) {
  localFrontLoading.value = value
}

function setBackLoading(value: LoadingValue) {
  localBackLoading.value = value
}

function getCardHeight(card: InstanceType<typeof VCard> | null): number {
  const el = card?.$el as HTMLElement | undefined
  return el ? el.offsetHeight : 0
}

function getTargetHeight(state: boolean): number {
  return getCardHeight(state ? backCardRef.value : frontCardRef.value)
}

async function triggerFlip(targetState?: boolean) {
  const nextState = typeof targetState === 'boolean' ? targetState : !isFlipped.value
  if (nextState === isFlipped.value) {
    return
  }

  if (rafId !== undefined) {
    cancelAnimationFrame(rafId)
  }
  if (finishTimer !== undefined) {
    clearTimeout(finishTimer)
  }

  await nextTick()

  const currentHeight = getCardHeight(isFlipped.value ? backCardRef.value : frontCardRef.value)
  const targetHeight = getTargetHeight(nextState)

  if (currentHeight > 0 && targetHeight > 0 && currentHeight !== targetHeight) {
    innerHeight.value = currentHeight

    rafId = requestAnimationFrame(() => {
      rafId = requestAnimationFrame(() => {
        innerHeight.value = getTargetHeight(nextState)
        isFlipped.value = nextState
      })
    })
  } else {
    isFlipped.value = nextState
  }

  finishTimer = setTimeout(() => {
    showBackInFlow.value = nextState
    innerHeight.value = undefined
  }, props.durationMs)
}

onMounted(() => {
  if (!sceneRef.value || typeof ResizeObserver === 'undefined') {
    return
  }

  resizeObserver = new ResizeObserver(() => {
    if (innerHeight.value !== undefined) {
      innerHeight.value = getTargetHeight(isFlipped.value)
    }
  })

  resizeObserver.observe(sceneRef.value)
})

onBeforeUnmount(() => {
  if (rafId !== undefined) {
    cancelAnimationFrame(rafId)
  }
  if (finishTimer !== undefined) {
    clearTimeout(finishTimer)
  }
  resizeObserver?.disconnect()
})

const innerStyle = computed(() => {
  const angle = isFlipped.value ? 180 : 0
  const transform =
    props.direction === 'vertical'
      ? `rotateX(${angle}deg)`
      : `rotateY(${angle}deg)`

  return {
    transform,
    height: innerHeight.value !== undefined ? `${innerHeight.value}px` : undefined,
    transitionDuration: `${props.durationMs}ms`,
  }
})

const backTransform = computed(() => {
  return props.direction === 'vertical' ? 'rotateX(180deg)' : 'rotateY(180deg)'
})

defineExpose({
  triggerFlip,
  isFlipped,
  setFrontLoading,
  setBackLoading,
})
</script>

<template>
  <div ref="sceneRef" class="flip-scene">
    <div class="flip-inner" :style="innerStyle">
      <v-card
        ref="frontCardRef"
        class="flip-face"
        :class="{
          'is-flow': !showBackInFlow,
          'is-overlay': showBackInFlow,
        }"
        :loading="effectiveFrontLoading"
        elevation="3"
      >
        <slot
          name="front"
          :flip="triggerFlip"
          :set-loading="setFrontLoading"
          :loading="effectiveFrontLoading"
        />
      </v-card>

      <v-card
        ref="backCardRef"
        class="flip-face flip-back"
        :class="{
          'is-flow': showBackInFlow,
          'is-overlay': !showBackInFlow,
        }"
        :loading="effectiveBackLoading"
        elevation="3"
        :style="{ transform: backTransform }"
      >
        <slot
          name="back"
          :flip="triggerFlip"
          :set-loading="setBackLoading"
          :loading="effectiveBackLoading"
        />
      </v-card>
    </div>
  </div>
</template>

<style scoped>
.flip-scene {
  width: 100%;
  perspective: 1200px;
}

.flip-inner {
  position: relative;
  width: 100%;
  transform-style: preserve-3d;
  transition-property: transform, height;
  transition-timing-function: cubic-bezier(0.4, 0, 0.2, 1);
}

.flip-face {
  width: 100%;
  backface-visibility: hidden;
  -webkit-backface-visibility: hidden;
}

.flip-face.is-flow {
  position: relative;
  z-index: 2;
}

.flip-face.is-overlay {
  position: absolute;
  top: 0;
  left: 0;
  z-index: 1;
}
</style>
