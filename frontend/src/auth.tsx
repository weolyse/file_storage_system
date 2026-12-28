import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from "react";
import { ApiRequestError, authApi, type UserProfile } from "./api";

const sessionKey = "file-storage.auth-session";

interface StoredSession {
  accessToken: string;
  expiresAt: number;
}

interface AuthContextValue {
  user: UserProfile | null;
  accessToken: string | null;
  isRestoring: boolean;
  restoreError: string | null;
  signIn: (email: string, password: string) => Promise<void>;
  signOut: () => void;
  retryRestore: () => void;
}

const AuthContext = createContext<AuthContextValue | null>(null);

function readSession(): StoredSession | null {
  const serialized = sessionStorage.getItem(sessionKey);
  if (!serialized) return null;

  try {
    const value: unknown = JSON.parse(serialized);
    if (
      typeof value === "object" &&
      value !== null &&
      "accessToken" in value &&
      typeof value.accessToken === "string" &&
      "expiresAt" in value &&
      typeof value.expiresAt === "number" &&
      Number.isFinite(value.expiresAt) &&
      value.expiresAt > Date.now()
    ) {
      return { accessToken: value.accessToken, expiresAt: value.expiresAt };
    }
  } catch {
    sessionStorage.removeItem(sessionKey);
    return null;
  }

  sessionStorage.removeItem(sessionKey);
  return null;
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UserProfile | null>(null);
  const [accessToken, setAccessToken] = useState<string | null>(null);
  const [expiresAt, setExpiresAt] = useState<number | null>(null);
  const [isRestoring, setIsRestoring] = useState(true);
  const [restoreError, setRestoreError] = useState<string | null>(null);
  const [restoreAttempt, setRestoreAttempt] = useState(0);

  useEffect(() => {
    let active = true;
    const savedSession = readSession();

    if (!savedSession) {
      setIsRestoring(false);
      return () => {
        active = false;
      };
    }

    setIsRestoring(true);
    setRestoreError(null);
    void authApi
      .me(savedSession.accessToken)
      .then((profile) => {
        if (!active) return;
        setAccessToken(savedSession.accessToken);
        setExpiresAt(savedSession.expiresAt);
        setUser(profile);
      })
      .catch((error: unknown) => {
        if (!active) return;
        if (error instanceof ApiRequestError && error.status === 401) {
          sessionStorage.removeItem(sessionKey);
          setAccessToken(null);
          setExpiresAt(null);
          setUser(null);
        } else {
          setRestoreError(
            error instanceof Error ? error.message : "Couldn't restore your session.",
          );
        }
      })
      .finally(() => {
        if (active) setIsRestoring(false);
      });

    return () => {
      active = false;
    };
  }, [restoreAttempt]);

  useEffect(() => {
    if (expiresAt === null) return;
    const remaining = expiresAt - Date.now();
    if (remaining <= 0) {
      sessionStorage.removeItem(sessionKey);
      setAccessToken(null);
      setExpiresAt(null);
      setUser(null);
      return;
    }

    const timeout = window.setTimeout(() => {
      sessionStorage.removeItem(sessionKey);
      setAccessToken(null);
      setExpiresAt(null);
      setUser(null);
    }, remaining);
    return () => window.clearTimeout(timeout);
  }, [expiresAt]);

  const signIn = useCallback(async (email: string, password: string) => {
    const token = await authApi.login({ email, password });
    const expiresAt = Date.now() + token.expiresIn * 1000;
    const profile = await authApi.me(token.accessToken);

    sessionStorage.setItem(
      sessionKey,
      JSON.stringify({ accessToken: token.accessToken, expiresAt }),
    );
    setAccessToken(token.accessToken);
    setExpiresAt(expiresAt);
    setUser(profile);
    setRestoreError(null);
  }, []);

  const signOut = useCallback(() => {
    sessionStorage.removeItem(sessionKey);
    setAccessToken(null);
    setExpiresAt(null);
    setUser(null);
    setRestoreError(null);
  }, []);

  const retryRestore = useCallback(() => {
    setRestoreAttempt((attempt) => attempt + 1);
  }, []);

  const value = useMemo(
    () => ({
      user,
      accessToken,
      isRestoring,
      restoreError,
      signIn,
      signOut,
      retryRestore,
    }),
    [user, accessToken, isRestoring, restoreError, signIn, signOut, retryRestore],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const value = useContext(AuthContext);
  if (!value) {
    throw new Error("useAuth must be used within AuthProvider.");
  }
  return value;
}
