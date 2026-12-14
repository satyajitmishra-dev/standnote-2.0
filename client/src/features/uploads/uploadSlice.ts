import { createSlice, PayloadAction } from '@reduxjs/toolkit';

interface UploadState {
  isModalOpen: boolean;
  isUploading: boolean;
  progress: number;
  error: string | null;
  uploadedMeetingId: string | null;
}

const initialState: UploadState = {
  isModalOpen: false,
  isUploading: false,
  progress: 0,
  error: null,
  uploadedMeetingId: null,
};

export const uploadSlice = createSlice({
  name: 'uploads',
  initialState,
  reducers: {
    openUploadModal(state) {
      state.isModalOpen = true;
      state.progress = 0;
      state.error = null;
      state.uploadedMeetingId = null;
    },
    closeUploadModal(state) {
      state.isModalOpen = false;
      state.isUploading = false;
    },
    setUploadProgress(state, action: PayloadAction<number>) {
      state.progress = action.payload;
    },
    setUploadState(state, action: PayloadAction<{ isUploading: boolean; error?: string | null }>) {
      state.isUploading = action.payload.isUploading;
      if (action.payload.error !== undefined) {
        state.error = action.payload.error;
      }
    },
    setUploadedMeetingId(state, action: PayloadAction<string>) {
      state.uploadedMeetingId = action.payload;
      state.isUploading = false;
      state.progress = 100;
    },
    resetUploadState(state) {
      state.isUploading = false;
      state.progress = 0;
      state.error = null;
      state.uploadedMeetingId = null;
    },
  },
});

export const {
  openUploadModal,
  closeUploadModal,
  setUploadProgress,
  setUploadState,
  setUploadedMeetingId,
  resetUploadState,
} = uploadSlice.actions;

export default uploadSlice.reducer;
