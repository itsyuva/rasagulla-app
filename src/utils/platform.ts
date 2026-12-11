// ============================================================================
// Rasagulla Platform Detection Layer (Dual-Target: Vercel Web PWA + Capacitor APK)
// Zero Node.js or Vercel serverless imports — 100% browser & WebView safe.
// ============================================================================

export interface CapacitorHttpResponse {
  data: unknown;
  status: number;
  headers: Record<string, string>;
  url?: string;
}

export interface CapacitorHttpPlugin {
  get(options: {
    url: string;
    headers?: Record<string, string>;
    connectTimeout?: number;
    readTimeout?: number;
    responseType?: "text" | "json" | "arraybuffer" | "blob";
  }): Promise<CapacitorHttpResponse>;
}

export interface CapacitorGlobal {
  isNativePlatform?: () => boolean;
  getPlatform?: () => string;
  Plugins?: {
    CapacitorHttp?: CapacitorHttpPlugin;
    [key: string]: unknown;
  };
}

declare global {
  interface Window {
    Capacitor?: CapacitorGlobal;
    AndroidBridge?: {
      exitApp?: () => void;
      downloadAndInstallApk?: (url: string, fileName?: string) => void;
      [key: string]: unknown;
    };
  }
}

/**
 * Returns true inside the compiled Capacitor Android / Android TV APK
 * (or native Android WebView bridge), false in any standard web browser.
 */
export function isNativeApp(): boolean {
  if (typeof window === "undefined") return false;
  try {
    if (typeof window.Capacitor?.isNativePlatform === "function") {
      return Boolean(window.Capacitor.isNativePlatform());
    }
    if (window.AndroidBridge && typeof window.AndroidBridge === "object") {
      return true;
    }
  } catch {
    return false;
  }
  return false;
}

/**
 * Returns true when running in a Desktop, Mobile, or Smart TV Web Browser (Vercel / PWA).
 */
export function isWebApp(): boolean {
  return !isNativeApp();
}

/**
 * Returns true on touch-capable phones and tablets.
 */
export function isTouchDevice(): boolean {
  if (typeof window === "undefined") return false;
  try {
    if ("ontouchstart" in window) return true;
    if (typeof navigator !== "undefined" && (navigator.maxTouchPoints || 0) > 0) return true;
    if (typeof window.matchMedia === "function" && window.matchMedia("(pointer: coarse)").matches) {
      return true;
    }
  } catch {
    return false;
  }
  return false;
}

/**
 * Returns true on Android TV, Fire TV, Google TV, Smart TV browsers, or large 10-foot displays.
 */
export function isTVLayout(): boolean {
  if (typeof window === "undefined") return false;
  try {
    const ua = typeof navigator !== "undefined" ? navigator.userAgent || "" : "";
    if (/\b(?:AFT[A-Z0-9]+|BRAVIA|Android\s+TV|SmartTV|SMART-TV|GoogleTV|HbbTV|Tizen|Web0S|MIBOX|SHIELD)\b/i.test(ua)) {
      return true;
    }
    const wideViewport = (window.innerWidth || 0) >= 1280;
    const noHoverNoTouch =
      !isTouchDevice() &&
      typeof window.matchMedia === "function" &&
      window.matchMedia("(hover: none)").matches;
    return wideViewport && noHoverNoTouch;
  } catch {
    return false;
  }
}
