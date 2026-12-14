import React from 'react';

export const SkeletonBlock: React.FC<{ className?: string }> = ({
  className = '',
}) => <div className={`rounded-lg qz-skeleton ${className}`} aria-hidden="true" />;

export const DashboardSkeleton: React.FC = () => (
  <div className="space-y-6" aria-label="Loading workspace">
    <div className="grid grid-cols-2 lg:grid-cols-4 gap-3">
      {[0, 1, 2, 3].map((i) => (
        <div key={i} className="rounded-xl qz-card p-4 space-y-2.5">
          <SkeletonBlock className="h-3 w-20" />
          <SkeletonBlock className="h-7 w-16" />
        </div>
      ))}
    </div>
    <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
      {[0, 1, 2, 3].map((i) => (
        <div key={i} className="rounded-xl qz-card p-5 space-y-3">
          <SkeletonBlock className="h-4 w-24" />
          <SkeletonBlock className="h-5 w-3/4" />
          <SkeletonBlock className="h-3.5 w-full" />
          <div className="pt-2 flex gap-2">
            <SkeletonBlock className="h-8 w-20" />
            <SkeletonBlock className="h-8 w-24" />
          </div>
        </div>
      ))}
    </div>
  </div>
);
