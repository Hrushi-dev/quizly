import React, { useMemo, useState } from 'react';
import { QRCodeSVG } from 'qrcode.react';
import {
  Check,
  Copy,
  Download,
  MoreVertical,
  PlusSquare,
  Share,
  Smartphone,
  WifiOff,
} from 'lucide-react';
import { useOnlineStatus, usePWAInstall } from '../hooks/usePWAInstall';
import { copyTextSafely } from '../lib/api';
import { Button } from './ui/Button';
import { ModalSheet } from './ui/ModalSheet';

export const PWAInstallButton: React.FC<{ compact?: boolean }> = ({
  compact = false,
}) => {
  const { isInstallable, isInstalled, isIOS, install } = usePWAInstall();
  const [showGuide, setShowGuide] = useState(false);
  const [platformTab, setPlatformTab] = useState<'ios' | 'android'>(() =>
    isIOS ? 'ios' : 'ios'
  );
  const [copiedUrl, setCopiedUrl] = useState(false);

  const isInIframe = useMemo(() => {
    try {
      return typeof window !== 'undefined' && window.self !== window.top;
    } catch {
      return true;
    }
  }, []);

  const appUrl =
    typeof window !== 'undefined' ? window.location.origin : '';

  if (isInstalled) {
    return null;
  }

  const handleTrigger = async () => {
    if (isInstallable) {
      const accepted = await install();
      if (accepted) return;
    }
    setPlatformTab(isIOS ? 'ios' : 'ios');
    setShowGuide(true);
  };

  const handleCopyAppUrl = async () => {
    if (!appUrl) return;
    const ok = await copyTextSafely(appUrl);
    if (ok) {
      setCopiedUrl(true);
      window.setTimeout(() => setCopiedUrl(false), 1800);
    }
  };

  return (
    <>
      {compact ? (
        <Button
          variant="secondary"
          size="icon"
          onClick={() => void handleTrigger()}
          aria-label="Add to Phone"
          title="Install on Phone"
        >
          {isInstallable ? (
            <Download className="h-4 w-4 qz-accent-text" />
          ) : (
            <Smartphone className="h-4 w-4 qz-accent-text" />
          )}
        </Button>
      ) : (
        <Button
          variant={isInstallable ? 'primary' : 'secondary'}
          size="sm"
          onClick={() => void handleTrigger()}
        >
          {isInstallable ? (
            <Download className="h-3.5 w-3.5 shrink-0" />
          ) : (
            <Smartphone className="h-3.5 w-3.5 qz-accent-text shrink-0" />
          )}
          <span>Install App</span>
        </Button>
      )}

      <ModalSheet
        open={showGuide}
        onClose={() => setShowGuide(false)}
        title="Add QUIZLY to Phone"
        subtitle="Full-screen home screen app"
        maxWidthClass="max-w-sm"
      >
        {appUrl && (
          <div className="rounded-2xl qz-well border qz-border p-3.5 flex items-center gap-3.5">
            <div className="rounded-xl bg-white p-2 shrink-0">
              <QRCodeSVG
                value={appUrl}
                size={76}
                level="M"
                bgColor="#FFFFFF"
                fgColor="#0B0B0C"
              />
            </div>
            <div className="min-w-0 flex-1 space-y-2">
              <p className="text-xs font-medium qz-text">Scan with camera</p>
              <Button
                variant="secondary"
                size="sm"
                onClick={() => void handleCopyAppUrl()}
              >
                {copiedUrl ? (
                  <Check className="h-3.5 w-3.5 text-[var(--qz-success)]" />
                ) : (
                  <Copy className="h-3.5 w-3.5" />
                )}
                <span>{copiedUrl ? 'Copied' : 'Copy Link'}</span>
              </Button>
            </div>
          </div>
        )}

        <div
          role="tablist"
          aria-label="Phone platform"
          className="mt-4 grid grid-cols-2 p-1 rounded-full qz-segmented"
        >
          <button
            type="button"
            role="tab"
            aria-selected={platformTab === 'ios'}
            onClick={() => setPlatformTab('ios')}
            className={`min-h-[34px] rounded-full text-xs font-medium transition-colors cursor-pointer ${
              platformTab === 'ios'
                ? 'qz-segmented-active'
                : 'qz-text-secondary'
            }`}
          >
            iPhone (Safari)
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={platformTab === 'android'}
            onClick={() => setPlatformTab('android')}
            className={`min-h-[34px] rounded-full text-xs font-medium transition-colors cursor-pointer ${
              platformTab === 'android'
                ? 'qz-segmented-active'
                : 'qz-text-secondary'
            }`}
          >
            Android (Chrome)
          </button>
        </div>

        {platformTab === 'ios' ? (
          <ol className="mt-4 space-y-3 text-xs qz-text">
            <li className="flex items-center gap-3">
              <div className="h-8 w-8 rounded-full bg-[var(--qz-accent-soft)] qz-accent-text flex items-center justify-center shrink-0">
                <Share className="h-3.5 w-3.5" />
              </div>
              <span>Open in Safari &amp; tap Share</span>
            </li>
            <li className="flex items-center gap-3">
              <div className="h-8 w-8 rounded-full bg-[var(--qz-accent-soft)] qz-accent-text flex items-center justify-center shrink-0">
                <PlusSquare className="h-3.5 w-3.5" />
              </div>
              <span>Tap Add to Home Screen</span>
            </li>
          </ol>
        ) : (
          <ol className="mt-4 space-y-3 text-xs qz-text">
            <li className="flex items-center gap-3">
              <div className="h-8 w-8 rounded-full bg-[var(--qz-accent-soft)] qz-accent-text flex items-center justify-center shrink-0">
                <MoreVertical className="h-3.5 w-3.5" />
              </div>
              <span>Open in Chrome &amp; tap Menu</span>
            </li>
            <li className="flex items-center gap-3">
              <div className="h-8 w-8 rounded-full bg-[var(--qz-accent-soft)] qz-accent-text flex items-center justify-center shrink-0">
                <Download className="h-3.5 w-3.5" />
              </div>
              <span>Tap Install App</span>
            </li>
          </ol>
        )}

        {isInIframe && (
          <p className="mt-3 text-[11px] qz-text-muted text-center">
            Open the copied link outside an embedded preview to install.
          </p>
        )}

        <Button
          variant="primary"
          size="md"
          fullWidth
          onClick={() => setShowGuide(false)}
          className="mt-5"
        >
          Done
        </Button>
      </ModalSheet>
    </>
  );
};

export const OfflineIndicator: React.FC = () => {
  const isOnline = useOnlineStatus();

  if (isOnline) return null;

  return (
    <div
      role="status"
      className="fixed top-3 left-1/2 -translate-x-1/2 z-50 mt-safe flex items-center gap-2 rounded-full bg-[var(--qz-warning)] px-3.5 py-1.5 text-xs font-semibold text-[#0B0B0C] shadow-lg"
    >
      <WifiOff className="h-3.5 w-3.5 shrink-0" />
      <span>Offline</span>
    </div>
  );
};
