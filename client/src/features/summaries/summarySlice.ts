import { createSlice, createAsyncThunk, PayloadAction } from '@reduxjs/toolkit';
import { MeetingSummary } from '../../types/meeting';
import { summaryService } from './services/summaryService';
import { updateActiveMeetingSummary } from '../meetings/slices/meetingsSlice';

interface SummaryState {
  isGenerating: boolean;
  activeTab: 'summary' | 'decisions' | 'questions' | 'keypoints';
  error: string | null;
  lastGeneratedSummary: MeetingSummary | null;
}

const initialState: SummaryState = {
  isGenerating: false,
  activeTab: 'summary',
  error: null,
  lastGeneratedSummary: null,
};

export const generateSummaryWithGemini = createAsyncThunk(
  'summaries/generateWithGemini',
  async (
    payload: {
      meetingId?: string;
      transcriptText: string;
      meetingTitle: string;
      duration?: string;
    },
    { dispatch, rejectWithValue }
  ) => {
    try {
      const summary = await summaryService.generateLiveSummary(payload);
      dispatch(updateActiveMeetingSummary(summary));
      return summary;
    } catch (err: any) {
      return rejectWithValue(err.message || 'Gemini summarization failed');
    }
  }
);

export const summarySlice = createSlice({
  name: 'summaries',
  initialState,
  reducers: {
    setActiveSummaryTab(state, action: PayloadAction<SummaryState['activeTab']>) {
      state.activeTab = action.payload;
    },
    clearSummaryError(state) {
      state.error = null;
    },
  },
  extraReducers: (builder) => {
    builder
      .addCase(generateSummaryWithGemini.pending, (state) => {
        state.isGenerating = true;
        state.error = null;
      })
      .addCase(generateSummaryWithGemini.fulfilled, (state, action: PayloadAction<MeetingSummary>) => {
        state.isGenerating = false;
        state.lastGeneratedSummary = action.payload;
      })
      .addCase(generateSummaryWithGemini.rejected, (state, action) => {
        state.isGenerating = false;
        state.error = action.payload as string;
      });
  },
});

export const { setActiveSummaryTab, clearSummaryError } = summarySlice.actions;
export default summarySlice.reducer;
