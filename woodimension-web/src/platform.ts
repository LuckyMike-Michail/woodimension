/** Where the Android app is published (same as UpdateConfig.RELEASES_PAGE in the Android app). */
export const ANDROID_RELEASES_URL = 'https://github.com/LuckyMike-Michail/woodimension/releases/latest'

const ua = typeof navigator === 'undefined' ? '' : navigator.userAgent

/** Android phones and tablets, including Huawei EMUI devices, can install the Android app. HarmonyOS NEXT cannot. */
export const isAndroid = /Android/i.test(ua) && !/OpenHarmony|HarmonyOS NEXT|ArkWeb/i.test(ua)
export const isIOS = /iPhone|iPad|iPod/i.test(ua) || (/Macintosh/i.test(ua) && typeof navigator !== 'undefined' && navigator.maxTouchPoints > 1)
export const isStandalone = typeof window !== 'undefined' && (window.matchMedia?.('(display-mode: standalone)').matches || (navigator as Navigator & { standalone?: boolean }).standalone === true)
