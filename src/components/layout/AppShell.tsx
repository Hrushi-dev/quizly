import React from 'react';
import { motion } from 'motion/react';
import { Moon, Sun } from 'lucide-react';
import type { UserProfile } from '../../types/quiz';
import { Badge } from '../ui/Badge';
import { Button } from '../ui/Button';

export interface NavTabItem {
  id: string;
  label: string;
  icon: React.ComponentType<{ className?: string }>;
  isCenterAction?: boolean;
}

interface AppShellProps {
  profile: UserProfile;
  tabs: NavTabItem[];
  activeTab: string;
  onSelectTab: (tabId: string) => void;
  title?: string;
  greeting?: string;
  headerRight?: React.ReactNode;
  isDark: boolean;
  onToggleTheme: () => void;
  hideChrome?: boolean;
  children: React.ReactNode;
}

export const AppShell: React.FC<AppShellProps> = ({
  profile,
  tabs,
  activeTab,
  onSelectTab,
  title,
  greeting,
  headerRight,
  isDark,
  onToggleTheme,
  hideChrome = false,
  children,
}) => {
  const isTeacher = profile.role === 'teacher';

  if (hideChrome) {
    return (
      <div
        data-role={profile.role}
        className="min-h-dvh-ios qz-canvas qz-text"
      >
        {children}
      </div>
    );
  }

  const firstName =
    profile.displayName.trim().split(/\s+/)[0]?.toUpperCase() || 'USER';

  // TEACHER SHELL: Structured Deep Navy + Crimson Studio (Desktop top nav + mobile floating dock)
  if (isTeacher) {
    return (
      <div
        data-role="teacher"
        className="min-h-dvh-ios flex flex-col qz-canvas qz-text"
      >
        <header className="sticky top-0 z-30 pt-safe bg-[var(--qz-nav-bg)] backdrop-blur-xl border-b qz-border">
          <div className="max-w-5xl mx-auto px-4 sm:px-6 h-15 flex items-center justify-between gap-4">
            <div className="flex items-center gap-3 min-w-0">
              <img
                src="/logo-mark.png"
                alt="QUIZLY"
                className="h-7 w-7 rounded-lg object-cover shrink-0"
              />
              <span className="font-display text-sm font-bold tracking-wider uppercase qz-text">
                QUIZLY
              </span>
              <Badge tone="accent" className="hidden sm:inline-flex">
                Educator Studio
              </Badge>
            </div>

            {/* Desktop Structured Studio Navigation */}
            <nav
              aria-label="Teacher studio navigation"
              className="hidden md:flex items-center gap-1 p-1 rounded-full qz-segmented"
            >
              {tabs.map((tab) => {
                const Icon = tab.icon;
                const active = activeTab === tab.id;
                return (
                  <button
                    key={tab.id}
                    type="button"
                    onClick={() => onSelectTab(tab.id)}
                    className={`min-h-[34px] px-3.5 rounded-full text-xs font-medium inline-flex items-center gap-1.5 transition-colors whitespace-nowrap cursor-pointer ${
                      active
                        ? 'qz-btn-primary'
                        : 'qz-text-secondary hover:qz-text'
                    }`}
                  >
                    <Icon className="h-3.5 w-3.5" />
                    <span>{tab.label}</span>
                  </button>
                );
              })}
            </nav>

            <div className="flex items-center gap-2 shrink-0">
              {headerRight}
              <Button
                variant="secondary"
                size="icon"
                onClick={onToggleTheme}
                aria-label="Toggle color theme"
              >
                {isDark ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
              </Button>
            </div>
          </div>
        </header>

        <motion.main
          key={activeTab}
          initial={{ opacity: 0, y: 6 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.16, ease: [0.16, 1, 0.3, 1] }}
          className="flex-1 ios-scroll w-full max-w-5xl mx-auto px-4 sm:px-6 pt-5 pb-28 md:pb-12 pl-safe pr-safe"
        >
          {children}
        </motion.main>

        {/* Mobile Floating Pill Bottom Dock */}
        <nav
          aria-label="Mobile studio navigation"
          className="md:hidden fixed bottom-4 left-1/2 -translate-x-1/2 z-40 mb-safe w-[calc(100%-2rem)] max-w-md"
        >
          <div className="rounded-full bg-[var(--qz-nav-bg)] backdrop-blur-xl border border-[var(--qz-border-strong)] shadow-[var(--qz-shadow-float)] px-3 py-1.5 flex items-center justify-around gap-1">
            {tabs.map((tab) => {
              const Icon = tab.icon;
              const isActive = activeTab === tab.id;

              if (tab.isCenterAction) {
                return (
                  <button
                    key={tab.id}
                    type="button"
                    onClick={() => onSelectTab(tab.id)}
                    aria-label={tab.label}
                    className={`h-12 w-12 -my-1 rounded-full flex items-center justify-center transition-transform active:scale-95 cursor-pointer qz-btn-primary ${
                      isActive ? 'ring-2 ring-[var(--qz-accent-border)]' : ''
                    }`}
                  >
                    <Icon className="h-5 w-5" />
                  </button>
                );
              }

              return (
                <button
                  key={tab.id}
                  type="button"
                  onClick={() => onSelectTab(tab.id)}
                  className={`min-h-[44px] flex-1 rounded-full flex flex-col items-center justify-center gap-0.5 transition-colors active:scale-95 cursor-pointer ${
                    isActive
                      ? 'text-[var(--qz-text)] bg-[var(--qz-nav-surface)]'
                      : 'text-[var(--qz-nav-muted)] hover:text-[var(--qz-text)]'
                  }`}
                >
                  <Icon className="h-[18px] w-[18px]" />
                  <span className="text-[10px] font-medium leading-none whitespace-nowrap">
                    {tab.label}
                  </span>
                </button>
              );
            })}
          </div>
        </nav>
      </div>
    );
  }

  // STUDENT SHELL: Energetic Blue Participation App (Centered mobile-first flow + floating dock)
  return (
    <div
      data-role="student"
      className="min-h-dvh-ios flex flex-col qz-canvas qz-text"
    >
      <header className="w-full max-w-2xl mx-auto px-5 pt-safe">
        <div className="pt-5 pb-3 flex items-center justify-between gap-3">
          {greeting ? (
            <div className="min-w-0">
              <p className="text-xs font-medium qz-text-secondary">
                {greeting},
              </p>
              <h1 className="font-serif-editorial text-2xl sm:text-[28px] font-semibold tracking-wide qz-text truncate">
                {firstName}
              </h1>
            </div>
          ) : (
            <div className="flex items-center gap-2.5 min-w-0">
              <img
                src="/logo-mark.png"
                alt="QUIZLY"
                className="h-7 w-7 rounded-lg object-cover shrink-0"
              />
              <h1 className="font-display text-lg font-bold tracking-tight qz-text truncate">
                {title}
              </h1>
            </div>
          )}

          <div className="flex items-center gap-2 shrink-0">
            {headerRight}
            <Button
              variant="secondary"
              size="icon"
              onClick={onToggleTheme}
              aria-label="Toggle color theme"
            >
              {isDark ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
            </Button>
          </div>
        </div>
      </header>

      <motion.main
        key={activeTab}
        initial={{ opacity: 0, y: 6 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.16, ease: [0.16, 1, 0.3, 1] }}
        className="flex-1 ios-scroll w-full max-w-2xl mx-auto px-5 pt-2 pb-28 pl-safe pr-safe"
      >
        {children}
      </motion.main>

      {/* Floating Pill Bottom Navigation Dock */}
      <nav
        aria-label="Student navigation"
        className="fixed bottom-4 left-1/2 -translate-x-1/2 z-40 mb-safe w-[calc(100%-2rem)] max-w-md"
      >
        <div className="rounded-full bg-[var(--qz-nav-bg)] backdrop-blur-xl border border-[var(--qz-border-strong)] shadow-[var(--qz-shadow-float)] px-3 py-1.5 flex items-center justify-around gap-1">
          {tabs.map((tab) => {
            const Icon = tab.icon;
            const isActive = activeTab === tab.id;
            return (
              <button
                key={tab.id}
                type="button"
                onClick={() => onSelectTab(tab.id)}
                className={`min-h-[44px] flex-1 rounded-full flex flex-col items-center justify-center gap-0.5 transition-colors active:scale-95 cursor-pointer ${
                  isActive
                    ? 'text-[var(--qz-text)] bg-[var(--qz-nav-surface)]'
                    : 'text-[var(--qz-nav-muted)] hover:text-[var(--qz-text)]'
                }`}
              >
                <Icon className="h-[18px] w-[18px]" />
                <span className="text-[10px] font-medium leading-none whitespace-nowrap">
                  {tab.label}
                </span>
              </button>
            );
          })}
        </div>
      </nav>
    </div>
  );
};
