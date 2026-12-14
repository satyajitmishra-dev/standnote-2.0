import React, { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Bell, CheckCheck, Loader2 } from 'lucide-react';
import { notificationApi, NotificationItem } from '../../lib/api/notification-api';
import { useAppSelector } from '../../app/hooks';

export const NotificationBell: React.FC = () => {
  const navigate = useNavigate();
  const { user } = useAppSelector((state) => state.auth);

  const [open, setOpen] = useState(false);
  const [unreadCount, setUnreadCount] = useState(0);
  const [items, setItems] = useState<NotificationItem[]>([]);
  const [loading, setLoading] = useState(false);

  const fetchUnreadCount = useCallback(async (signal?: AbortSignal) => {
    if (!user) return;
    try {
      const count = await notificationApi.getUnreadCount(signal);
      setUnreadCount(count);
    } catch {
      // Ignore transient/aborted poll errors
    }
  }, [user]);

  useEffect(() => {
    if (!user) {
      setUnreadCount(0);
      setItems([]);
      return;
    }

    const controller = new AbortController();
    void fetchUnreadCount(controller.signal);
    const interval = window.setInterval(() => {
      void fetchUnreadCount(controller.signal);
    }, 20_000);

    return () => {
      controller.abort();
      window.clearInterval(interval);
    };
  }, [user, fetchUnreadCount]);

  const handleToggle = async () => {
    const nextOpen = !open;
    setOpen(nextOpen);
    if (!nextOpen) return;

    setLoading(true);
    try {
      const page = await notificationApi.list(false, 0, 15);
      setItems(page.content ?? []);
      setUnreadCount((page.content ?? []).filter((n) => !n.readAt).length);
    } catch {
      // Keep existing items on transient failure
    } finally {
      setLoading(false);
    }
  };

  const handleMarkAllRead = async () => {
    try {
      await notificationApi.markAllAsRead();
      const nowIso = new Date().toISOString();
      setItems((prev) => prev.map((n) => ({ ...n, readAt: n.readAt ?? nowIso })));
      setUnreadCount(0);
    } catch {
      // Ignore
    }
  };

  const handleItemClick = async (item: NotificationItem) => {
    if (!item.readAt) {
      try {
        await notificationApi.markAsRead(item.id);
        setItems((prev) =>
          prev.map((n) => (n.id === item.id ? { ...n, readAt: new Date().toISOString() } : n))
        );
        setUnreadCount((c) => Math.max(0, c - 1));
      } catch {
        // Ignore
      }
    }
    setOpen(false);
    if (item.meetingId) {
      navigate(`/app/meetings/${item.meetingId}`);
    }
  };

  return (
    <div className="relative">
      <button
        type="button"
        onClick={handleToggle}
        aria-label="Notifications"
        className="relative p-2 rounded-xl text-[#667085] dark:text-[#94A3B8] glass-surface hover:text-[#171B2B] dark:hover:text-[#F8FAFC] transition-colors"
      >
        <Bell className="w-4 h-4" />
        {unreadCount > 0 && (
          <span className="absolute -top-1 -right-1 min-w-[16px] h-4 px-1 rounded-full bg-[#0084FF] text-white text-[10px] font-bold flex items-center justify-center">
            {unreadCount > 9 ? '9+' : unreadCount}
          </span>
        )}
      </button>

      {open && (
        <div className="absolute right-0 mt-2 w-80 rounded-2xl border border-black/10 dark:border-white/10 bg-white dark:bg-[#111827] shadow-xl z-50 overflow-hidden">
          <div className="flex items-center justify-between px-4 py-3 border-b border-black/5 dark:border-white/10">
            <span className="text-xs font-semibold text-[#171B2B] dark:text-[#F8FAFC]">
              Notifications
            </span>
            {unreadCount > 0 && (
              <button
                type="button"
                onClick={handleMarkAllRead}
                className="inline-flex items-center gap-1 text-[11px] font-medium text-[#0084FF] hover:underline"
              >
                <CheckCheck className="w-3.5 h-3.5" />
                <span>Mark all read</span>
              </button>
            )}
          </div>

          <div className="max-h-72 overflow-y-auto divide-y divide-black/5 dark:divide-white/5">
            {loading ? (
              <div className="p-6 flex items-center justify-center">
                <Loader2 className="w-4 h-4 animate-spin text-[#0084FF]" />
              </div>
            ) : items.length === 0 ? (
              <p className="p-5 text-center text-xs text-[#667085] dark:text-[#94A3B8]">
                No notifications yet.
              </p>
            ) : (
              items.map((item) => (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => handleItemClick(item)}
                  className={`w-full text-left px-4 py-3 transition-colors hover:bg-[#F7FAFF] dark:hover:bg-white/5 ${
                    !item.readAt ? 'bg-[#0084FF]/5' : ''
                  }`}
                >
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-xs font-semibold text-[#171B2B] dark:text-[#F8FAFC]">
                      {item.title}
                    </span>
                    {!item.readAt && (
                      <span className="w-2 h-2 rounded-full bg-[#0084FF] shrink-0" />
                    )}
                  </div>
                  <p className="mt-1 text-[11px] text-[#667085] dark:text-[#94A3B8] line-clamp-2">
                    {item.message}
                  </p>
                </button>
              ))
            )}
          </div>
        </div>
      )}
    </div>
  );
};
