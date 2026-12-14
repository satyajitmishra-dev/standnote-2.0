import { createSlice, createAsyncThunk, PayloadAction } from '@reduxjs/toolkit';
import { ActionItem, ActionItemStatus } from '../../types/meeting';
import { actionItemsService } from './services/actionItemsService';

interface ActionItemsState {
  items: ActionItem[];
  filterStatus: 'all' | ActionItemStatus;
  isLoading: boolean;
  error: string | null;
}

const initialState: ActionItemsState = {
  items: [],
  filterStatus: 'all',
  isLoading: false,
  error: null,
};

export const fetchActionItems = createAsyncThunk('actionItems/fetchActionItems', async (_, { rejectWithValue }) => {
  try {
    return await actionItemsService.getActionItems();
  } catch (err: any) {
    return rejectWithValue(err.message || 'Failed to load action items');
  }
});

export const toggleActionItemStatus = createAsyncThunk(
  'actionItems/toggleStatus',
  async ({ id, currentStatus }: { id: string; currentStatus: ActionItemStatus }, { rejectWithValue }) => {
    try {
      const nextStatus: ActionItemStatus = currentStatus === 'completed' ? 'pending' : 'completed';
      return await actionItemsService.updateStatus(id, nextStatus);
    } catch (err: any) {
      return rejectWithValue(err.message || 'Failed to update action item');
    }
  }
);

export const addActionItem = createAsyncThunk(
  'actionItems/addItem',
  async (item: Partial<ActionItem>, { rejectWithValue }) => {
    try {
      return await actionItemsService.createActionItem(item);
    } catch (err: any) {
      return rejectWithValue(err.message || 'Failed to add action item');
    }
  }
);

export const actionItemsSlice = createSlice({
  name: 'actionItems',
  initialState,
  reducers: {
    setFilterStatus(state, action: PayloadAction<ActionItemsState['filterStatus']>) {
      state.filterStatus = action.payload;
    },
  },
  extraReducers: (builder) => {
    builder
      .addCase(fetchActionItems.pending, (state) => {
        state.isLoading = true;
      })
      .addCase(fetchActionItems.fulfilled, (state, action: PayloadAction<ActionItem[]>) => {
        state.isLoading = false;
        state.items = action.payload;
      })
      .addCase(fetchActionItems.rejected, (state, action) => {
        state.isLoading = false;
        state.error = action.payload as string;
      })
      .addCase(toggleActionItemStatus.fulfilled, (state, action: PayloadAction<ActionItem>) => {
        const index = state.items.findIndex((i) => i.id === action.payload.id);
        if (index !== -1) {
          state.items[index] = action.payload;
        }
      })
      .addCase(addActionItem.fulfilled, (state, action: PayloadAction<ActionItem>) => {
        state.items.unshift(action.payload);
      });
  },
});

export const { setFilterStatus } = actionItemsSlice.actions;
export default actionItemsSlice.reducer;
