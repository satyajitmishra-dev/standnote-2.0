import { createSlice, createAsyncThunk, PayloadAction } from '@reduxjs/toolkit';
import { Meeting, MeetingStats, MeetingFilterOptions } from '../../../types/meeting';
import { meetingsService } from '../services/meetingsService';

interface MeetingsState {
  items: Meeting[];
  activeMeeting: Meeting | null;
  stats: MeetingStats | null;
  filters: MeetingFilterOptions;
  isLoading: boolean;
  isDetailLoading: boolean;
  error: string | null;
}

const initialFilters: MeetingFilterOptions = {
  searchQuery: '',
  typeFilter: 'all',
  statusFilter: 'all',
  sortBy: 'date_desc',
  dateRange: 'all',
};

const initialState: MeetingsState = {
  items: [],
  activeMeeting: null,
  stats: null,
  filters: initialFilters,
  isLoading: false,
  isDetailLoading: false,
  error: null,
};

export const fetchMeetings = createAsyncThunk('meetings/fetchMeetings', async (explicitOrgId: string | undefined, { getState, rejectWithValue }) => {
  try {
    const orgId = explicitOrgId || (getState() as any).auth?.activeOrgId;
    return await meetingsService.getMeetings(orgId);
  } catch (err: any) {
    return rejectWithValue(err.message || 'Failed to fetch meetings');
  }
});

export const fetchMeetingDetail = createAsyncThunk('meetings/fetchMeetingDetail', async (id: string, { getState, rejectWithValue }) => {
  try {
    const orgId = (getState() as any).auth?.activeOrgId;
    return await meetingsService.getMeetingById(id, orgId);
  } catch (err: any) {
    return rejectWithValue(err.message || 'Failed to fetch meeting detail');
  }
});

export const fetchMeetingStats = createAsyncThunk('meetings/fetchMeetingStats', async (_, { getState, rejectWithValue }) => {
  try {
    const orgId = (getState() as any).auth?.activeOrgId;
    return await meetingsService.getMeetingStats(orgId);
  } catch (err: any) {
    return rejectWithValue(err.message || 'Failed to fetch meeting stats');
  }
});

export const createNewMeeting = createAsyncThunk(
  'meetings/createNewMeeting',
  async (meeting: Partial<Meeting>, { getState, rejectWithValue }) => {
    try {
      const orgId = (getState() as any).auth?.activeOrgId;
      return await meetingsService.createMeeting(meeting, orgId);
    } catch (err: any) {
      return rejectWithValue(err.message || 'Failed to create meeting');
    }
  }
);

export const removeMeeting = createAsyncThunk('meetings/removeMeeting', async (id: string, { getState, rejectWithValue }) => {
  try {
    const orgId = (getState() as any).auth?.activeOrgId;
    await meetingsService.deleteMeeting(id, orgId);
    return id;
  } catch (err: any) {
    return rejectWithValue(err.message || 'Failed to delete meeting');
  }
});

export const meetingsSlice = createSlice({
  name: 'meetings',
  initialState,
  reducers: {
    setSearchQuery(state, action: PayloadAction<string>) {
      state.filters.searchQuery = action.payload;
    },
    setTypeFilter(state, action: PayloadAction<MeetingFilterOptions['typeFilter']>) {
      state.filters.typeFilter = action.payload;
    },
    setStatusFilter(state, action: PayloadAction<MeetingFilterOptions['statusFilter']>) {
      state.filters.statusFilter = action.payload;
    },
    setSortBy(state, action: PayloadAction<MeetingFilterOptions['sortBy']>) {
      state.filters.sortBy = action.payload;
    },
    resetFilters(state) {
      state.filters = initialFilters;
    },
    setActiveMeeting(state, action: PayloadAction<Meeting | null>) {
      state.activeMeeting = action.payload;
    },
    updateActiveMeetingSummary(state, action: PayloadAction<any>) {
      if (state.activeMeeting) {
        state.activeMeeting.summary = action.payload;
      }
    },
  },
  extraReducers: (builder) => {
    builder
      // fetchMeetings
      .addCase(fetchMeetings.pending, (state) => {
        state.isLoading = true;
        state.error = null;
      })
      .addCase(fetchMeetings.fulfilled, (state, action: PayloadAction<Meeting[]>) => {
        state.isLoading = false;
        state.items = action.payload;
        if (!state.activeMeeting && action.payload.length > 0) {
          state.activeMeeting = action.payload[0];
        }
      })
      .addCase(fetchMeetings.rejected, (state, action) => {
        state.isLoading = false;
        state.error = action.payload as string;
      })
      // fetchMeetingDetail
      .addCase(fetchMeetingDetail.pending, (state) => {
        state.isDetailLoading = true;
      })
      .addCase(fetchMeetingDetail.fulfilled, (state, action: PayloadAction<Meeting | null>) => {
        state.isDetailLoading = false;
        state.activeMeeting = action.payload;
      })
      .addCase(fetchMeetingDetail.rejected, (state, action) => {
        state.isDetailLoading = false;
        state.error = action.payload as string;
      })
      // fetchMeetingStats
      .addCase(fetchMeetingStats.fulfilled, (state, action: PayloadAction<MeetingStats>) => {
        state.stats = action.payload;
      })
      // createNewMeeting
      .addCase(createNewMeeting.fulfilled, (state, action: PayloadAction<Meeting>) => {
        state.items.unshift(action.payload);
        state.activeMeeting = action.payload;
      })
      // removeMeeting
      .addCase(removeMeeting.fulfilled, (state, action: PayloadAction<string>) => {
        state.items = state.items.filter((m) => m.id !== action.payload);
        if (state.activeMeeting?.id === action.payload) {
          state.activeMeeting = state.items[0] || null;
        }
      });
  },
});

export const {
  setSearchQuery,
  setTypeFilter,
  setStatusFilter,
  setSortBy,
  resetFilters,
  setActiveMeeting,
  updateActiveMeetingSummary,
} = meetingsSlice.actions;

export default meetingsSlice.reducer;
