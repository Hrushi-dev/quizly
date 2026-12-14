import React from 'react';
import { Check, Copy, Link2, Share2 } from 'lucide-react';
import {
  buildJoinLink,
  copyTextSafely,
  shareJoinQuizLink,
} from '../../lib/api';
import type { QuizDocument } from '../../types/quiz';
import { Button } from '../ui/Button';
import { ModalSheet } from '../ui/ModalSheet';

interface QuizShareSheetProps {
  quiz: QuizDocument;
  onClose: () => void;
  onNotify: (message: string) => void;
}

export const QuizShareSheet: React.FC<QuizShareSheetProps> = ({
  quiz,
  onClose,
  onNotify,
}) => {
  const [copiedCode, setCopiedCode] = React.useState(false);
  const [copiedLink, setCopiedLink] = React.useState(false);

  const joinUrl = buildJoinLink(quiz.joinCode);

  const handleCopyCode = async () => {
    const ok = await copyTextSafely(quiz.joinCode);
    if (ok) {
      setCopiedCode(true);
      onNotify(`Join code ${quiz.joinCode} copied.`);
      setTimeout(() => setCopiedCode(false), 1800);
    }
  };

  const handleCopyLink = async () => {
    const ok = await copyTextSafely(joinUrl);
    if (ok) {
      setCopiedLink(true);
      onNotify('Shareable join link copied.');
      setTimeout(() => setCopiedLink(false), 1800);
    }
  };

  const handleNativeShare = async () => {
    const status = await shareJoinQuizLink(quiz.title, quiz.joinCode);
    if (status === 'copied') {
      onNotify('Join link copied to clipboard.');
    } else if (status === 'shared') {
      onNotify('Quiz link shared.');
    }
  };

  return (
    <ModalSheet
      open
      onClose={onClose}
      title="Share Quiz"
      subtitle={quiz.title}
    >
      <div className="rounded-xl bg-[var(--qz-bg-secondary)] border qz-border p-5 text-center">
        <span className="block text-xs font-medium qz-text-secondary">
          6-Character Join Code
        </span>
        <div className="mt-2 font-mono-tabular text-4xl font-bold tracking-[0.22em] qz-accent-text select-all">
          {quiz.joinCode}
        </div>
        <p className="mt-2.5 text-xs qz-text-muted">
          {quiz.questions.length} questions ·{' '}
          {quiz.timeLimitMinutes > 0
            ? `${quiz.timeLimitMinutes} min timer`
            : 'Untimed'}{' '}
          ·{' '}
          {quiz.attemptLimit > 0
            ? `${quiz.attemptLimit} ${quiz.attemptLimit === 1 ? 'attempt' : 'attempts'}`
            : 'Unlimited attempts'}
        </p>
      </div>

      <div className="mt-4 grid grid-cols-2 gap-2.5">
        <Button
          variant="secondary"
          size="md"
          onClick={() => void handleCopyCode()}
        >
          {copiedCode ? (
            <Check className="h-4 w-4 text-[var(--qz-success)]" />
          ) : (
            <Copy className="h-4 w-4" />
          )}
          <span>{copiedCode ? 'Copied' : 'Copy Code'}</span>
        </Button>

        <Button
          variant="secondary"
          size="md"
          onClick={() => void handleCopyLink()}
        >
          {copiedLink ? (
            <Check className="h-4 w-4 text-[var(--qz-success)]" />
          ) : (
            <Link2 className="h-4 w-4" />
          )}
          <span>{copiedLink ? 'Copied' : 'Copy Link'}</span>
        </Button>
      </div>

      <Button
        variant="primary"
        size="lg"
        fullWidth
        onClick={() => void handleNativeShare()}
        className="mt-2.5"
      >
        <Share2 className="h-4 w-4" />
        <span>Share Join Link</span>
      </Button>
    </ModalSheet>
  );
};
