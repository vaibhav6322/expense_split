import type {
  AuthResponse,
  Expense,
  Group,
  GroupBalances,
  GroupDetails,
  GroupMember,
  Settlement,
  SettlementSuggestion,
} from "./types";

const API_ROOT = "/api/v1";
const AUTH_STORAGE_KEY = "expense-split-auth";

export interface StoredAuth {
  token: string;
  user: AuthResponse["user"];
}

export class ApiError extends Error {
  readonly status: number;

  constructor(
    message: string,
    status: number,
  ) {
    super(message);
    this.name = "ApiError";
    this.status = status;
  }
}

export function readStoredAuth(): StoredAuth | null {
  const stored = localStorage.getItem(AUTH_STORAGE_KEY);
  if (!stored) return null;

  try {
    return JSON.parse(stored) as StoredAuth;
  } catch {
    localStorage.removeItem(AUTH_STORAGE_KEY);
    return null;
  }
}

export function saveAuth(response: AuthResponse): StoredAuth {
  const auth = { token: response.accessToken, user: response.user };
  localStorage.setItem(AUTH_STORAGE_KEY, JSON.stringify(auth));
  return auth;
}

export function clearAuth(): void {
  localStorage.removeItem(AUTH_STORAGE_KEY);
}

async function request<T>(
  path: string,
  options: RequestInit = {},
): Promise<T> {
  const auth = readStoredAuth();
  const headers = new Headers(options.headers);
  if (options.body) headers.set("Content-Type", "application/json");
  if (auth?.token) headers.set("Authorization", `Bearer ${auth.token}`);

  const response = await fetch(`${API_ROOT}${path}`, { ...options, headers });
  if (!response.ok) {
    let message = `Request failed (${response.status})`;
    try {
      const body: unknown = await response.json();
      if (body && typeof body === "object") {
        const detail = "detail" in body ? body.detail : undefined;
        const title = "title" in body ? body.title : undefined;
        const reason = "message" in body ? body.message : undefined;
        if (typeof detail === "string") message = detail;
        else if (typeof reason === "string") message = reason;
        else if (typeof title === "string") message = title;
      }
    } catch {
      // Some HTTP errors have no JSON response body.
    }
    throw new ApiError(message, response.status);
  }

  if (response.status === 204) return undefined as T;
  return (await response.json()) as T;
}

export const api = {
  login: (email: string, password: string) =>
    request<AuthResponse>("/auth/login", {
      method: "POST",
      body: JSON.stringify({ email, password }),
    }),
  register: (email: string, password: string, displayName: string) =>
    request<AuthResponse>("/auth/register", {
      method: "POST",
      body: JSON.stringify({ email, password, displayName }),
    }),
  groups: () => request<Group[]>("/groups"),
  group: (id: string) => request<GroupDetails>(`/groups/${id}`),
  createGroup: (name: string, currencyCode: string) =>
    request<GroupDetails>("/groups", {
      method: "POST",
      body: JSON.stringify({ name, currencyCode }),
    }),
  addMember: (groupId: string, email: string) =>
    request<GroupMember>(`/groups/${groupId}/members`, {
      method: "POST",
      body: JSON.stringify({ email }),
    }),
  expenses: (groupId: string) =>
    request<Expense[]>(`/groups/${groupId}/expenses`),
  createExpense: (
    groupId: string,
    expense: {
      payerUserId: string;
      description: string;
      totalAmount: number;
      splitMethod: "EQUAL" | "EXACT" | "PERCENTAGE";
      splits: Array<{
        userId: string;
        amount?: number;
        percentage?: number;
      }>;
    },
  ) =>
    request<Expense>(`/groups/${groupId}/expenses`, {
      method: "POST",
      body: JSON.stringify(expense),
    }),
  balances: (groupId: string) =>
    request<GroupBalances>(`/groups/${groupId}/balances`),
  suggestions: (groupId: string) =>
    request<SettlementSuggestion[]>(`/groups/${groupId}/settlement-suggestions`),
  settlements: (groupId: string) =>
    request<Settlement[]>(`/groups/${groupId}/settlements`),
  createSettlement: (
    groupId: string,
    settlement: {
      payingUserId: string;
      receivingUserId: string;
      amount: number;
    },
  ) =>
    request<Settlement>(`/groups/${groupId}/settlements`, {
      method: "POST",
      body: JSON.stringify(settlement),
    }),
  reverseExpense: (groupId: string, expenseId: string, reason: string) =>
    request<Expense>(`/groups/${groupId}/expenses/${expenseId}`, {
      method: "DELETE",
      body: JSON.stringify({ reason }),
    }),
  reverseSettlement: (groupId: string, settlementId: string, reason: string) =>
    request<Settlement>(`/groups/${groupId}/settlements/${settlementId}`, {
      method: "DELETE",
      body: JSON.stringify({ reason }),
    }),
};
