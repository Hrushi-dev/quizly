import React, { useState } from 'react';
import {
  Check,
  LogOut,
  Monitor,
  Moon,
  Smartphone,
  Sun,
  User,
} from 'lucide-react';
import { useAuth } from '../../contexts/AuthContext';
import type { ThemePreference } from '../../hooks/useTheme';
import { PWAInstallButton } from '../PWAControls';
import { Badge } from '../ui/Badge';
import { Button } from '../ui/Button';

interface SettingsViewProps {
  themePreference: ThemePreference;
  onChangeTheme: (pref: ThemePreference) => void;
  onNotify: (message: string) => void;
}

export const SettingsView: React.FC<SettingsViewProps> = ({
  themePreference,
  onChangeTheme,
  onNotify,
}) => {
  const { profile, updateDisplayName, signOutUser, authBusy } = useAuth();
  const [nameInput, setNameInput] = useState(profile?.displayName || '');
  const [savingName, setSavingName] = useState(false);

  if (!profile) return null;

  const handleSaveName = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!nameInput.trim() || nameInput.trim() === profile.displayName) return;
    setSavingName(true);
    try {
      await updateDisplayName(nameInput);
      onNotify('Name updated.');
    } catch {
      onNotify('Could not update name.');
    } finally {
      setSavingName(false);
    }
  };

  return (
    <div className="space-y-4">
      {/* Profile Card */}
      <section className="rounded-2xl qz-card p-5 space-y-4">
        <div className="flex items-center gap-3.5">
          {profile.photoURL ? (
            <img
              src={profile.photoURL}
              alt={profile.displayName}
              referrerPolicy="no-referrer"
              className="h-12 w-12 rounded-full object-cover shrink-0 border qz-border"
            />
          ) : (
            <div className="h-12 w-12 rounded-full bg-[var(--qz-accent-soft)] border border-[var(--qz-accent-border)] qz-accent-text flex items-center justify-center shrink-0">
              <User className="h-5 w-5" />
            </div>
          )}
          <div className="min-w-0 flex-1">
            <div className="flex items-center gap-2 flex-wrap">
              <h2 className="font-display text-base font-semibold qz-text truncate">
                {profile.displayName}
              </h2>
              <Badge tone="accent" className="rounded-full">
                {profile.role === 'teacher' ? 'Teacher' : 'Student'}
              </Badge>
            </div>
            <p className="text-xs qz-text-secondary truncate">{profile.email}</p>
          </div>
        </div>

        <form onSubmit={handleSaveName} className="pt-4 border-t qz-border flex gap-2">
          <input
            id="settings-display-name"
            type="text"
            maxLength={100}
            value={nameInput}
            onChange={(e) => setNameInput(e.target.value)}
            aria-label="Display Name"
            className="flex-1 min-h-[42px] rounded-full qz-input px-4 text-sm"
          />
          <Button
            type="submit"
            variant="primary"
            size="md"
            loading={savingName}
            disabled={!nameInput.trim() || nameInput.trim() === profile.displayName}
          >
            <Check className="h-4 w-4" />
            <span>Save</span>
          </Button>
        </form>
      </section>

      {/* Theme Card */}
      <section className="rounded-2xl qz-card p-5 space-y-3">
        <h3 className="text-xs font-semibold uppercase tracking-wider qz-text-muted">
          Theme
        </h3>
        <div className="grid grid-cols-3 p-1 rounded-full qz-segmented">
          {(
            [
              { id: 'dark', label: 'Dark', icon: Moon },
              { id: 'light', label: 'Light', icon: Sun },
              { id: 'system', label: 'Auto', icon: Monitor },
            ] as const
          ).map((opt) => {
            const Icon = opt.icon;
            const active = themePreference === opt.id;
            return (
              <button
                key={opt.id}
                type="button"
                onClick={() => onChangeTheme(opt.id)}
                className={`min-h-[38px] rounded-full text-xs font-medium flex items-center justify-center gap-1.5 transition-colors cursor-pointer ${
                  active ? 'qz-segmented-active' : 'qz-text-secondary'
                }`}
              >
                <Icon className="h-3.5 w-3.5" />
                <span>{opt.label}</span>
              </button>
            );
          })}
        </div>
      </section>

      {/* Mobile App */}
      <section className="rounded-2xl qz-card p-5 flex items-center justify-between gap-3">
        <div className="flex items-center gap-3">
          <div className="h-10 w-10 rounded-full bg-[var(--qz-accent-soft)] qz-accent-text flex items-center justify-center shrink-0">
            <Smartphone className="h-4 w-4" />
          </div>
          <div>
            <h3 className="text-sm font-semibold qz-text">Home Screen App</h3>
            <p className="text-xs qz-text-muted">Full-screen mobile mode</p>
          </div>
        </div>
        <PWAInstallButton />
      </section>

      {/* Sign Out */}
      <Button
        variant="danger"
        size="lg"
        fullWidth
        loading={authBusy}
        onClick={() => void signOutUser()}
      >
        <LogOut className="h-4 w-4" />
        <span>Sign Out</span>
      </Button>
    </div>
  );
};
