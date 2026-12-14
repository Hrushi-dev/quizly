import React, {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useState,
} from 'react';
import {
  onAuthStateChanged,
  signInWithPopup,
  signOut,
  type User,
} from 'firebase/auth';
import { auth, googleProvider } from '../lib/firebase';
import {
  createUserProfile,
  getUserProfile,
  updateUserDisplayName,
} from '../lib/firestoreService';
import type { UserProfile, UserRole } from '../types/quiz';

interface AuthContextValue {
  firebaseUser: User | null;
  profile: UserProfile | null;
  authReady: boolean;
  authBusy: boolean;
  authError: string | null;
  pendingJoinCode: string;
  setPendingJoinCode: (code: string) => void;
  clearPendingJoinCode: () => void;
  intendedRole: UserRole | null;
  signInWithGoogleForRole: (
    role: UserRole,
    mode: 'login' | 'signup'
  ) => Promise<void>;
  completeOnboarding: (role: UserRole, displayName: string) => Promise<void>;
  updateDisplayName: (displayName: string) => Promise<void>;
  signOutUser: () => Promise<void>;
  clearAuthError: () => void;
}

const AuthContext = createContext<AuthContextValue | null>(null);

function readInitialJoinCode(): string {
  if (typeof window === 'undefined') return '';
  const params = new URLSearchParams(window.location.search);
  const urlCode = (params.get('code') || '')
    .trim()
    .toUpperCase()
    .replace(/[^A-Z0-9]/g, '')
    .slice(0, 6);
  if (urlCode.length === 6) {
    try {
      window.sessionStorage.setItem('quizkit_pending_code', urlCode);
    } catch {
      // Ignore private mode restrictions
    }
    return urlCode;
  }
  try {
    return window.sessionStorage.getItem('quizkit_pending_code') || '';
  } catch {
    return '';
  }
}

const PROFILE_CACHE_PREFIX = 'quizly_profile_v1_';

function readCachedProfile(uid: string): UserProfile | null {
  if (typeof window === 'undefined') return null;
  try {
    const raw = window.localStorage.getItem(`${PROFILE_CACHE_PREFIX}${uid}`);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as Partial<UserProfile>;
    if (
      parsed &&
      parsed.uid === uid &&
      (parsed.role === 'teacher' || parsed.role === 'student') &&
      typeof parsed.displayName === 'string'
    ) {
      return parsed as UserProfile;
    }
    return null;
  } catch {
    return null;
  }
}

function writeCachedProfile(uid: string, profile: UserProfile | null): void {
  if (typeof window === 'undefined') return;
  try {
    const key = `${PROFILE_CACHE_PREFIX}${uid}`;
    if (!profile) {
      window.localStorage.removeItem(key);
    } else {
      window.localStorage.setItem(
        key,
        JSON.stringify({
          uid: profile.uid,
          email: profile.email,
          displayName: profile.displayName,
          photoURL: profile.photoURL,
          role: profile.role,
        })
      );
    }
  } catch {
    // Ignore storage quota or Safari private mode errors
  }
}

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({
  children,
}) => {
  const [firebaseUser, setFirebaseUser] = useState<User | null>(null);
  const [profile, setProfile] = useState<UserProfile | null>(null);
  const [authReady, setAuthReady] = useState(false);
  const [authBusy, setAuthBusy] = useState(false);
  const [authError, setAuthError] = useState<string | null>(null);
  const [intendedRole, setIntendedRole] = useState<UserRole | null>(null);
  const [pendingJoinCode, setPendingJoinCodeState] = useState<string>(
    readInitialJoinCode
  );

  const setPendingJoinCode = useCallback((code: string) => {
    const clean = code
      .trim()
      .toUpperCase()
      .replace(/[^A-Z0-9]/g, '')
      .slice(0, 6);
    setPendingJoinCodeState(clean);
    try {
      if (clean) {
        window.sessionStorage.setItem('quizkit_pending_code', clean);
      } else {
        window.sessionStorage.removeItem('quizkit_pending_code');
      }
    } catch {
      // Ignore
    }
  }, []);

  const clearPendingJoinCode = useCallback(() => {
    setPendingJoinCode('');
    if (typeof window !== 'undefined' && window.location.search.includes('code=')) {
      const url = new URL(window.location.href);
      url.searchParams.delete('code');
      window.history.replaceState({}, '', url.toString());
    }
  }, [setPendingJoinCode]);

  useEffect(() => {
    const unsubscribe = onAuthStateChanged(auth, async (user) => {
      setFirebaseUser(user);
      if (!user) {
        setProfile(null);
        setAuthReady(true);
        return;
      }

      const cached = readCachedProfile(user.uid);
      if (cached) {
        setProfile(cached);
        setAuthReady(true);
      }

      try {
        const existing = await getUserProfile(user.uid);
        setProfile(existing);
        writeCachedProfile(user.uid, existing);
      } catch (err) {
        console.error('Failed loading user profile:', err);
        if (!cached) {
          setProfile(null);
        }
      } finally {
        setAuthReady(true);
      }
    });

    return unsubscribe;
  }, []);

  const signInWithGoogleForRole = useCallback(
    async (role: UserRole, mode: 'login' | 'signup') => {
      setAuthBusy(true);
      setAuthError(null);
      setIntendedRole(role);
      try {
        const result = await signInWithPopup(auth, googleProvider);
        const user = result.user;
        const existing = await getUserProfile(user.uid);

        if (existing) {
          if (existing.role !== role) {
            setAuthError(
              `This Google account is registered as a ${
                existing.role === 'teacher' ? 'Teacher' : 'Student'
              }. Signed you into your ${
                existing.role === 'teacher' ? 'Teacher' : 'Student'
              } workspace.`
            );
          }
          setProfile(existing);
          writeCachedProfile(user.uid, existing);
        } else if (mode === 'login') {
          // Route to one-step onboarding confirmation so user explicitly confirms role & name
          setProfile(null);
        } else {
          // Signup mode: show onboarding confirmation pre-selected with chosen role
          setProfile(null);
        }
      } catch (err) {
        const msg = err instanceof Error ? err.message : String(err);
        const codeMatch = msg.match(/\((auth\/[^)]+)\)/);
        const code = codeMatch ? codeMatch[1] : '';
        if (msg.includes('popup-closed-by-user')) {
          setAuthError('Sign-in popup was closed before completing.');
        } else if (msg.includes('popup-blocked')) {
          setAuthError(
            'Sign-in popup was blocked by your browser. Please allow popups for this site.'
          );
        } else if (msg.includes('unauthorized-domain')) {
          const host =
            typeof window !== 'undefined' ? window.location.hostname : 'this domain';
          setAuthError(
            `Google Sign-In blocked: add "${host}" to Firebase Console → Authentication → Settings → Authorized domains.`
          );
        } else if (msg.includes('operation-not-allowed')) {
          setAuthError(
            'Google Sign-In provider is disabled in Firebase Console → Authentication → Sign-in method.'
          );
        } else {
          setAuthError(
            code
              ? `Google Sign-In failed (${code}).`
              : `Google Sign-In failed: ${msg}`
          );
        }
      } finally {
        setAuthBusy(false);
      }
    },
    []
  );

  const completeOnboarding = useCallback(
    async (role: UserRole, displayName: string) => {
      if (!auth.currentUser) return;
      setAuthBusy(true);
      setAuthError(null);
      try {
        const created = await createUserProfile(
          auth.currentUser,
          role,
          displayName
        );
        setProfile(created);
        writeCachedProfile(auth.currentUser.uid, created);
      } catch (err) {
        const msg = err instanceof Error ? err.message : String(err);
        setAuthError(msg || 'Could not save your profile.');
      } finally {
        setAuthBusy(false);
      }
    },
    []
  );

  const updateDisplayName = useCallback(
    async (displayName: string) => {
      if (!auth.currentUser || !profile) return;
      const trimmed = displayName.trim().slice(0, 100);
      if (!trimmed) return;
      await updateUserDisplayName(auth.currentUser.uid, trimmed);
      const updated = { ...profile, displayName: trimmed };
      setProfile(updated);
      writeCachedProfile(auth.currentUser.uid, updated);
    },
    [profile]
  );

  const signOutUser = useCallback(async () => {
    setAuthBusy(true);
    const uid = auth.currentUser?.uid;
    try {
      await signOut(auth);
      if (uid) writeCachedProfile(uid, null);
      setProfile(null);
      setIntendedRole(null);
      setAuthError(null);
    } finally {
      setAuthBusy(false);
    }
  }, []);

  const clearAuthError = useCallback(() => setAuthError(null), []);

  return (
    <AuthContext.Provider
      value={{
        firebaseUser,
        profile,
        authReady,
        authBusy,
        authError,
        pendingJoinCode,
        setPendingJoinCode,
        clearPendingJoinCode,
        intendedRole,
        signInWithGoogleForRole,
        completeOnboarding,
        updateDisplayName,
        signOutUser,
        clearAuthError,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
