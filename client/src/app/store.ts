import { configureStore } from '@reduxjs/toolkit';
import authReducer from '../features/auth/slices/authSlice';
import meetingsReducer from '../features/meetings/slices/meetingsSlice';
import transcriptReducer from '../features/transcripts/transcriptSlice';
import summaryReducer from '../features/summaries/summarySlice';
import actionItemsReducer from '../features/action-items/actionItemsSlice';
import uploadReducer from '../features/uploads/uploadSlice';
import settingsReducer from '../features/settings/settingsSlice';

export const store = configureStore({
  reducer: {
    auth: authReducer,
    meetings: meetingsReducer,
    transcripts: transcriptReducer,
    summaries: summaryReducer,
    actionItems: actionItemsReducer,
    uploads: uploadReducer,
    settings: settingsReducer,
  },
  middleware: (getDefaultMiddleware) =>
    getDefaultMiddleware({
      serializableCheck: false,
    }),
});

export type RootState = ReturnType<typeof store.getState>;
export type AppDispatch = typeof store.dispatch;
