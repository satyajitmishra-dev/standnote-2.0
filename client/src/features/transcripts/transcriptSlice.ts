import { createSlice, PayloadAction } from '@reduxjs/toolkit';

interface TranscriptState {
  currentTime: number;
  duration: number;
  isPlaying: boolean;
  playbackRate: number;
  searchQuery: string;
  activeSegmentId: string | null;
}

const initialState: TranscriptState = {
  currentTime: 0,
  duration: 2460,
  isPlaying: false,
  playbackRate: 1.0,
  searchQuery: '',
  activeSegmentId: 'ts-1',
};

export const transcriptSlice = createSlice({
  name: 'transcripts',
  initialState,
  reducers: {
    setCurrentTime(state, action: PayloadAction<number>) {
      state.currentTime = action.payload;
    },
    setDuration(state, action: PayloadAction<number>) {
      state.duration = action.payload;
    },
    setIsPlaying(state, action: PayloadAction<boolean>) {
      state.isPlaying = action.payload;
    },
    togglePlaying(state) {
      state.isPlaying = !state.isPlaying;
    },
    setPlaybackRate(state, action: PayloadAction<number>) {
      state.playbackRate = action.payload;
    },
    setTranscriptSearch(state, action: PayloadAction<string>) {
      state.searchQuery = action.payload;
    },
    setActiveSegmentId(state, action: PayloadAction<string | null>) {
      state.activeSegmentId = action.payload;
    },
  },
});

export const {
  setCurrentTime,
  setDuration,
  setIsPlaying,
  togglePlaying,
  setPlaybackRate,
  setTranscriptSearch,
  setActiveSegmentId,
} = transcriptSlice.actions;

export default transcriptSlice.reducer;
