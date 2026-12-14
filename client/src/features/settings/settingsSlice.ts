import { createSlice, PayloadAction } from '@reduxjs/toolkit';
import { API_BASE_URL } from '../../services/api/axiosInstance';

export type ThemeMode = 'light' | 'dark' | 'system';

interface SettingsState {
  themeMode: ThemeMode;
  effectiveTheme: 'light' | 'dark';
  sidebarCollapsed: boolean;
  isBackendOnline: boolean;
  lastBackendPing: number | null;
  backendUrl: string;
  audioVolume: number;
}

const getSystemPreference = (): 'light' | 'dark' => {
  if (typeof window !== 'undefined' && window.matchMedia) {
    return window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light';
  }
  return 'light';
};

const getSavedThemeMode = (): ThemeMode => {
  if (typeof window !== 'undefined') {
    const saved = localStorage.getItem('standnote_theme_preference');
    if (saved === 'light' || saved === 'dark' || saved === 'system') {
      return saved as ThemeMode;
    }
  }
  return 'system'; // Default requirement
};

const resolveEffectiveTheme = (mode: ThemeMode): 'light' | 'dark' => {
  if (mode === 'system') {
    return getSystemPreference();
  }
  return mode;
};

const applyThemeToDOM = (effective: 'light' | 'dark') => {
  if (typeof window !== 'undefined') {
    if (effective === 'dark') {
      document.documentElement.classList.add('dark');
    } else {
      document.documentElement.classList.remove('dark');
    }
  }
};

const initialMode = getSavedThemeMode();
const initialEffective = resolveEffectiveTheme(initialMode);
applyThemeToDOM(initialEffective);

const initialState: SettingsState = {
  themeMode: initialMode,
  effectiveTheme: initialEffective,
  sidebarCollapsed: false,
  isBackendOnline: true,
  lastBackendPing: null,
  backendUrl: API_BASE_URL,
  audioVolume: 0.85,
};

export const settingsSlice = createSlice({
  name: 'settings',
  initialState,
  reducers: {
    setThemeMode(state, action: PayloadAction<ThemeMode>) {
      const mode = action.payload;
      state.themeMode = mode;
      state.effectiveTheme = resolveEffectiveTheme(mode);
      if (typeof window !== 'undefined') {
        localStorage.setItem('standnote_theme_preference', mode);
      }
      applyThemeToDOM(state.effectiveTheme);
    },
    syncSystemTheme(state) {
      if (state.themeMode === 'system') {
        state.effectiveTheme = getSystemPreference();
        applyThemeToDOM(state.effectiveTheme);
      }
    },
    setSidebarCollapsed(state, action: PayloadAction<boolean>) {
      state.sidebarCollapsed = action.payload;
    },
    toggleSidebar(state) {
      state.sidebarCollapsed = !state.sidebarCollapsed;
    },
    setBackendStatus(state, action: PayloadAction<{ isOnline: boolean; lastPing?: number }>) {
      state.isBackendOnline = action.payload.isOnline;
      if (action.payload.lastPing) {
        state.lastBackendPing = action.payload.lastPing;
      }
    },
    setAudioVolume(state, action: PayloadAction<number>) {
      state.audioVolume = action.payload;
    },
  },
});

export const {
  setThemeMode,
  syncSystemTheme,
  setSidebarCollapsed,
  toggleSidebar,
  setBackendStatus,
  setAudioVolume,
} = settingsSlice.actions;

export default settingsSlice.reducer;
