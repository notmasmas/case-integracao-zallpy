export const paths = {
  landing: "/",
  login: "/login",
  registration: "/cadastro",
  faq: "/faq",
  customer: {
    home: "/cliente",
    tickets: "/cliente/chamados",
    monitoring:"/cliente/monitoramento"
  },
  support: {
    home: "/suporte",
    tickets: "/suporte/chamados",
    score: "/suporte/avaliacao",
  },
  manager: {
    home: "/gerente",
    tickets: "/gerente/chamados",
  },
} as const;

export type UserRole = "CUSTOMER" | "SUPPORT" | "MANAGER";

const homePaths: Record<UserRole, string> = {
  CUSTOMER: paths.customer.home,
  SUPPORT: paths.support.home,
  MANAGER: paths.manager.home,
};

export function isUserRole(value: string): value is UserRole {
  return value === "CUSTOMER" || value === "SUPPORT" || value === "MANAGER";
}

export function homePath(role: UserRole) {
  return homePaths[role];
}

export const expiredSessionSearch = {
  key: "sessao",
  value: "expirada",
} as const;

export type SessionEndReason = "expirada" | "inatividade" | "ausente";

export function isSessionEndReason(
  value: string | null,
): value is SessionEndReason {
  return value === "expirada" || value === "inatividade" || value === "ausente";
}

export function sessionEndedLoginPath(reason: SessionEndReason) {
  return `${paths.login}?${expiredSessionSearch.key}=${reason}`;
}

export function expiredSessionLoginPath() {
  return sessionEndedLoginPath(expiredSessionSearch.value);
}

export type Session = {
  role: UserRole;
  name: string;
  accessToken: string;
};

const sessionKey = "ecovolt.session";

export function saveSession(session: Session) {
  sessionStorage.setItem(sessionKey, JSON.stringify(session));
}

export function clearSession() {
  sessionStorage.removeItem(sessionKey);
}

export function loadSession(): Session | null {
  const raw = sessionStorage.getItem(sessionKey);
  if (!raw) {
    return null;
  }

  try {
    const parsed = JSON.parse(raw) as Session;
    if (!isUserRole(parsed.role)) {
      return null;
    }
    return parsed;
  } catch {
    return null;
  }
}
