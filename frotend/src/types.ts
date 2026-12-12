export interface User {
  id: string;
  email: string;
  displayName: string;
}

export interface AuthResponse {
  tokenType: string;
  accessToken: string;
  expiresAt: string;
  user: User;
}

export interface Group {
  id: string;
  name: string;
  currencyCode: string;
  createdByUserId: string;
  createdAt: string;
}

export interface GroupMember {
  userId: string;
  email: string;
  displayName: string;
  joinedAt: string;
  active: boolean;
}

export interface GroupDetails {
  group: Group;
  members: GroupMember[];
}

export interface ExpenseShare {
  userId: string;
  displayName: string;
  amount: number;
  percentage: number | null;
}

export interface Expense {
  id: string;
  groupId: string;
  payerUserId: string;
  payerDisplayName: string;
  createdByUserId: string;
  description: string;
  totalAmount: number;
  currencyCode: string;
  splitMethod: "EQUAL" | "EXACT" | "PERCENTAGE";
  occurredAt: string;
  createdAt: string;
  reversed: boolean;
  splits: ExpenseShare[];
}

export interface MemberBalance {
  userId: string;
  displayName: string;
  netBalance: number;
}

export interface GroupBalances {
  groupId: string;
  currencyCode: string;
  members: MemberBalance[];
}

export interface SettlementSuggestion {
  payingUserId: string;
  payingDisplayName: string;
  receivingUserId: string;
  receivingDisplayName: string;
  amount: number;
}

export interface Settlement {
  id: string;
  groupId: string;
  payingUserId: string;
  payingDisplayName: string;
  receivingUserId: string;
  receivingDisplayName: string;
  recordedByUserId: string;
  amount: number;
  currencyCode: string;
  settledAt: string;
  createdAt: string;
  reversed: boolean;
}
