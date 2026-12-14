import React, { useState } from 'react';
import { useAppDispatch, useAppSelector } from '../../../app/hooks';
import {
  toggleActionItemStatus,
  addActionItem,
  setFilterStatus,
} from '../actionItemsSlice';
import { ActionItemPriority } from '../../../types/meeting';
import {
  CheckCircle2,
  Circle,
  Plus,
  Search,
  CheckSquare,
  Clock,
  Sparkles,
} from 'lucide-react';

export const ActionItemsPage: React.FC = () => {
  const dispatch = useAppDispatch();
  const { items: actionItems, filterStatus } = useAppSelector(
    (state) => state.actionItems
  );

  const [search, setSearch] = useState('');
  const [priorityFilter, setPriorityFilter] = useState<'all' | ActionItemPriority>('all');
  const [newTask, setNewTask] = useState('');
  const [newAssignee, setNewAssignee] = useState('');
  const [newPriority, setNewPriority] = useState<ActionItemPriority>('medium');
  const [isAdding, setIsAdding] = useState(false);

  const filteredItems = actionItems.filter((item) => {
    const matchesSearch =
      search === '' ||
      item.task.toLowerCase().includes(search.toLowerCase()) ||
      item.assigneeName.toLowerCase().includes(search.toLowerCase());

    const matchesStatus =
      filterStatus === 'all' || item.status === filterStatus;

    const matchesPriority =
      priorityFilter === 'all' || item.priority === priorityFilter;

    return matchesSearch && matchesStatus && matchesPriority;
  });

  const handleCreate = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newTask.trim()) return;

    dispatch(
      addActionItem({
        task: newTask.trim(),
        assigneeName: newAssignee.trim() || 'You',
        priority: newPriority,
        dueDate: new Date(Date.now() + 86400000 * 5).toISOString().split('T')[0],
      })
    );

    setNewTask('');
    setNewAssignee('');
    setIsAdding(false);
  };

  const completedCount = actionItems.filter((i) => i.status === 'completed').length;

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-6">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-4 border-b border-slate-200/60 dark:border-slate-800/60">
        <div>
          <div className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-[11px] font-semibold text-[#0084FF] bg-[#0084FF]/10 dark:bg-[#0084FF]/20 border border-[#0084FF]/20 mb-2">
            <CheckSquare className="w-3 h-3" />
            <span>AI Trackable Deliverables</span>
          </div>
          <h1 className="font-display text-2xl sm:text-3xl font-semibold text-slate-900 dark:text-white tracking-tight">
            Action Items & Deliverables
          </h1>
          <div className="flex items-center gap-2 text-xs text-slate-500 dark:text-slate-400 mt-1 font-mono tabular-nums">
            <span className="text-[#0084FF] dark:text-[#60B1FF] font-semibold">{completedCount} Completed</span>
            <span aria-hidden="true">·</span>
            <span>{actionItems.length - completedCount} Pending Tasks</span>
          </div>
        </div>

        <button
          onClick={() => setIsAdding(!isAdding)}
          className="glass-btn-primary flex items-center gap-2 px-4 py-2.5 text-xs font-semibold self-start sm:self-auto cursor-pointer"
        >
          <Plus className="w-4 h-4" />
          <span>New Deliverable</span>
        </button>
      </div>

      {/* Inline Create Form */}
      {isAdding && (
        <form
          onSubmit={handleCreate}
          className="glass-elevated p-6 space-y-4 rounded-2xl"
        >
          <h3 className="text-xs font-semibold uppercase tracking-wider text-slate-900 dark:text-white">
            Create Trackable Deliverable
          </h3>
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <input
              type="text"
              value={newTask}
              onChange={(e) => setNewTask(e.target.value)}
              placeholder="Task deliverable description..."
              className="glass-surface sm:col-span-2 px-3.5 py-2.5 text-xs text-slate-900 dark:text-white rounded-xl focus:outline-none focus:ring-1 focus:ring-[#0084FF]"
            />
            <input
              type="text"
              value={newAssignee}
              onChange={(e) => setNewAssignee(e.target.value)}
              placeholder="Assignee name..."
              className="glass-surface px-3.5 py-2.5 text-xs text-slate-900 dark:text-white rounded-xl focus:outline-none focus:ring-1 focus:ring-[#0084FF]"
            />
          </div>
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pt-1">
            <div className="flex items-center gap-2">
              <span className="text-xs font-medium text-slate-600 dark:text-slate-400">Priority:</span>
              {(['low', 'medium', 'high'] as const).map((p) => (
                <button
                  key={p}
                  type="button"
                  onClick={() => setNewPriority(p)}
                  className={`px-3 py-1 text-xs rounded-lg uppercase font-mono font-semibold transition-all cursor-pointer ${
                    newPriority === p
                      ? 'bg-[#0084FF] text-white shadow-xs'
                      : 'glass-surface text-slate-600 dark:text-slate-400 hover:text-slate-900'
                  }`}
                >
                  {p}
                </button>
              ))}
            </div>
            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={() => setIsAdding(false)}
                className="glass-surface px-4 py-2 text-xs font-medium text-slate-600 dark:text-slate-400 rounded-xl hover:text-slate-900 cursor-pointer"
              >
                Cancel
              </button>
              <button
                type="submit"
                className="glass-btn-primary px-4 py-2 text-xs font-semibold cursor-pointer"
              >
                Save Deliverable
              </button>
            </div>
          </div>
        </form>
      )}

      {/* Filter and Search Bar */}
      <div className="flex flex-col sm:flex-row items-stretch sm:items-center gap-3">
        <div className="relative flex-1">
          <Search className="w-4 h-4 absolute left-3.5 top-1/2 -translate-y-1/2 text-slate-400" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search deliverables by keyword or assignee..."
            className="glass-recessed w-full pl-10 pr-4 py-2.5 text-xs text-slate-900 dark:text-white placeholder:text-slate-400 rounded-xl focus:outline-none focus:ring-1 focus:ring-[#0084FF]"
          />
        </div>

        {/* Status Filter */}
        <div className="glass-recessed flex items-center gap-1 p-1 rounded-xl">
          {(['all', 'pending', 'in_progress', 'completed'] as const).map((status) => (
            <button
              key={status}
              onClick={() => dispatch(setFilterStatus(status))}
              className={`px-3 py-1.5 text-xs font-medium rounded-lg transition-all whitespace-nowrap cursor-pointer ${
                filterStatus === status
                  ? 'glass-surface text-[#0084FF] dark:text-[#60B1FF] font-semibold shadow-xs'
                  : 'text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-white'
              }`}
            >
              {status === 'all'
                ? 'All Tasks'
                : status === 'in_progress'
                ? 'In Progress'
                : status.charAt(0).toUpperCase() + status.slice(1)}
            </button>
          ))}
        </div>
      </div>

      {/* Action Items Flat Table/List for High Readability */}
      <div className="glass-surface rounded-2xl overflow-hidden divide-y divide-slate-200/60 dark:divide-slate-800/60 shadow-xs">
        {filteredItems.length === 0 ? (
          <div className="p-12 text-center text-xs text-slate-500 dark:text-slate-400">
            No deliverables match the active filter criteria.
          </div>
        ) : (
          filteredItems.map((item) => (
            <div
              key={item.id}
              className="p-4 sm:px-6 flex items-center justify-between gap-4 hover:bg-slate-50/80 dark:hover:bg-slate-900/40 transition-colors"
            >
              <div className="flex items-start gap-3.5 min-w-0 flex-1">
                <button
                  onClick={() =>
                    dispatch(
                      toggleActionItemStatus({
                        id: item.id,
                        currentStatus: item.status,
                      })
                    )
                  }
                  className="mt-0.5 text-slate-400 hover:text-emerald-500 transition-colors shrink-0 cursor-pointer"
                >
                  {item.status === 'completed' ? (
                    <CheckCircle2 className="w-5 h-5 text-emerald-500" />
                  ) : (
                    <Circle className="w-5 h-5" />
                  )}
                </button>

                <div className="min-w-0 flex-1">
                  <p
                    className={`text-sm ${
                      item.status === 'completed'
                        ? 'line-through text-slate-400 dark:text-slate-500'
                        : 'text-slate-900 dark:text-white font-medium'
                    }`}
                  >
                    {item.task}
                  </p>
                  <div className="flex items-center gap-2 text-xs text-slate-500 dark:text-slate-400 mt-1 font-mono">
                    <span className="font-semibold text-[#0084FF] dark:text-[#60B1FF]">{item.assigneeName}</span>
                    <span aria-hidden="true">·</span>
                    <span className="tabular-nums flex items-center gap-1">
                      <Clock className="w-3 h-3 text-slate-400" />
                      Due {item.dueDate}
                    </span>
                  </div>
                </div>
              </div>

              {/* Priority Indicator */}
              <div className="shrink-0 flex items-center gap-3">
                <span
                  className={`text-[11px] font-mono font-semibold uppercase px-2.5 py-0.5 rounded-md ${
                    item.priority === 'high'
                      ? 'bg-rose-500/10 text-rose-600 dark:text-rose-400 border border-rose-500/20'
                      : item.priority === 'medium'
                      ? 'bg-amber-500/10 text-amber-600 dark:text-amber-400 border border-amber-500/20'
                      : 'bg-slate-500/10 text-slate-600 dark:text-slate-400 border border-slate-500/20'
                  }`}
                >
                  {item.priority}
                </span>
              </div>
            </div>
          ))
        )}
      </div>
    </div>
  );
};
