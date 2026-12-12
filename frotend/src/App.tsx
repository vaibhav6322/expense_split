import { useEffect, useMemo, useRef, useState, type FormEvent, type ReactNode } from "react";
import {
  ArrowDownLeft,
  ArrowLeftRight,
  ArrowUpRight,
  Check,
  ChevronDown,
  ChevronRight,
  CircleHelp,
  CreditCard,
  LayoutDashboard,
  LogOut,
  Plus,
  ReceiptText,
  Users,
  UserPlus,
  Wallet,
  X,
} from "lucide-react";
import { api, ApiError, clearAuth, readStoredAuth, saveAuth, type StoredAuth } from "./api";
import type {
  Expense,
  Group,
  GroupBalances,
  GroupDetails,
  Settlement,
  SettlementSuggestion,
} from "./types";

type Page = "overview" | "expenses" | "balances" | "settlements";

function money(amount: number, currency: string): string {
  try {
    return new Intl.NumberFormat(undefined, {
      style: "currency",
      currency,
      maximumFractionDigits: 2,
    }).format(amount);
  } catch {
    return `${currency} ${amount.toFixed(2)}`;
  }
}

function initials(name: string): string {
  return name
    .trim()
    .split(/\s+/)
    .slice(0, 2)
    .map((part) => part[0]?.toUpperCase() ?? "")
    .join("");
}

function dateLabel(date: string): string {
  return new Intl.DateTimeFormat(undefined, {
    month: "short",
    day: "numeric",
    year: "numeric",
  }).format(new Date(date));
}

function AuthScreen({ onAuthenticated }: { onAuthenticated: (auth: StoredAuth) => void }) {
  const [mode, setMode] = useState<"login" | "register">("login");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [displayName, setDisplayName] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  async function submit(event: FormEvent) {
    event.preventDefault();
    setError("");
    setLoading(true);
    try {
      const response =
        mode === "login"
          ? await api.login(email, password)
          : await api.register(email, password, displayName);
      onAuthenticated(saveAuth(response));
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : "Something went wrong.");
    } finally {
      setLoading(false);
    }
  }

  return (
    <main className="auth-page">
      <div className="auth-aside">
        <div className="brand brand-light"><span className="brand-icon"><ArrowLeftRight size={19} /></span> splitwise</div>
        <div className="auth-story">
          <span className="eyebrow eyebrow-light">LESS BACK-AND-FORTH. MORE GOOD TIMES.</span>
          <h1>Good company.<br /><span>Clear balances.</span></h1>
          <p>Keep shared expenses simple, so the moments together are what you remember.</p>
          <div className="story-note">
            <div className="story-avatars"><span>J</span><span>M</span><span>A</span><span>+2</span></div>
            <span>Everyone’s on the same page.</span>
            <Check size={17} />
          </div>
        </div>
        <div className="auth-footer">Made for trips, dinners, and everything in between.</div>
      </div>
      <section className="auth-form-side">
        <div className="auth-form-wrap">
          <span className="eyebrow">YOUR SHARED WALLET</span>
          <h2>{mode === "login" ? "Welcome back" : "Make it official"}</h2>
          <p className="muted">{mode === "login" ? "Sign in to pick up where you left off." : "Create your account and start splitting."}</p>
          <div className="auth-switch">
            <button className={mode === "login" ? "active" : ""} onClick={() => { setMode("login"); setError(""); }}>Sign in</button>
            <button className={mode === "register" ? "active" : ""} onClick={() => { setMode("register"); setError(""); }}>Create account</button>
          </div>
          <form onSubmit={submit} className="stack-form">
            {mode === "register" && (
              <label>
                Your name
                <input value={displayName} onChange={(event) => setDisplayName(event.target.value)} placeholder="Alex Morgan" maxLength={100} required />
              </label>
            )}
            <label>
              Email address
              <input type="email" autoComplete="email" value={email} onChange={(event) => setEmail(event.target.value)} placeholder="you@example.com" maxLength={320} required />
            </label>
            <label>
              Password
              <input type="password" autoComplete={mode === "login" ? "current-password" : "new-password"} value={password} onChange={(event) => setPassword(event.target.value)} placeholder={mode === "register" ? "At least 12 characters" : "Your password"} minLength={mode === "register" ? 12 : 1} maxLength={72} required />
              {mode === "register" && <span className="field-note">Use at least 12 characters.</span>}
            </label>
            {error && <div className="inline-error" role="alert">{error}</div>}
            <button className="button button-primary button-wide" disabled={loading}>
              {loading ? "One moment…" : mode === "login" ? "Sign in" : "Create account"}
              {!loading && <ChevronRight size={17} />}
            </button>
          </form>
          <p className="auth-legal">By continuing, you agree to keep things fair and friendly.</p>
        </div>
      </section>
    </main>
  );
}

function Modal({ title, children, onClose }: { title: string; children: ReactNode; onClose: () => void }) {
  return (
    <div className="modal-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose(); }}>
      <section className="modal-card" role="dialog" aria-modal="true" aria-label={title}>
        <div className="modal-head">
          <div><span className="eyebrow">A LITTLE HOUSEKEEPING</span><h2>{title}</h2></div>
          <button className="icon-button" aria-label="Close dialog" onClick={onClose}><X size={19} /></button>
        </div>
        {children}
      </section>
    </div>
  );
}

function CreateGroupModal({ onClose, onCreate }: { onClose: () => void; onCreate: (name: string, currency: string) => Promise<void> }) {
  const [name, setName] = useState("");
  const [currency, setCurrency] = useState("USD");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);
  async function submit(event: FormEvent) {
    event.preventDefault();
    setLoading(true);
    setError("");
    try {
      await onCreate(name.trim(), currency.trim().toUpperCase());
      onClose();
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : "Could not create group.");
    } finally {
      setLoading(false);
    }
  }
  return (
    <Modal title="Start a new group" onClose={onClose}>
      <form className="stack-form modal-form" onSubmit={submit}>
        <label>Group name<input value={name} onChange={(event) => setName(event.target.value)} placeholder="Summer in the city" maxLength={100} required /></label>
        <label>Currency <span className="label-aside">ISO 4217 code</span><input value={currency} onChange={(event) => setCurrency(event.target.value)} placeholder="USD" maxLength={3} minLength={3} pattern="[A-Za-z]{3}" required /></label>
        <p className="field-note">Everyone in this group will share expenses in this currency.</p>
        {error && <div className="inline-error" role="alert">{error}</div>}
        <button className="button button-primary button-wide" disabled={loading}>{loading ? "Creating…" : "Create group"}<ChevronRight size={17} /></button>
      </form>
    </Modal>
  );
}

function AddMemberModal({
  groupName,
  onClose,
  onAdd,
}: {
  groupName: string;
  onClose: () => void;
  onAdd: (email: string) => Promise<void>;
}) {
  const [email, setEmail] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  async function submit(event: FormEvent) {
    event.preventDefault();
    setError("");
    setLoading(true);
    try {
      await onAdd(email.trim());
      onClose();
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : "Could not add this person.");
    } finally {
      setLoading(false);
    }
  }

  return (
    <Modal title={`Add people to ${groupName}`} onClose={onClose}>
      <form className="stack-form modal-form" onSubmit={submit}>
        <label>
          Their email address
          <input type="email" autoComplete="email" value={email} onChange={(event) => setEmail(event.target.value)} placeholder="friend@example.com" maxLength={320} required />
        </label>
        <p className="field-note">They need an account first. This adds an existing user; it does not send an email invitation.</p>
        {error && <div className="inline-error" role="alert">{error}</div>}
        <button className="button button-primary button-wide" disabled={loading}>
          {loading ? "Adding…" : "Add to group"}<UserPlus size={16} />
        </button>
      </form>
    </Modal>
  );
}

function AddExpenseModal({
  group,
  members,
  onClose,
  onCreate,
}: {
  group: Group;
  members: GroupDetails["members"];
  onClose: () => void;
  onCreate: (expense: Parameters<typeof api.createExpense>[1]) => Promise<void>;
}) {
  const activeMembers = members.filter((member) => member.active);
  const [description, setDescription] = useState("");
  const [amount, setAmount] = useState("");
  const [payer, setPayer] = useState(activeMembers[0]?.userId ?? "");
  const [splitMethod, setSplitMethod] = useState<"EQUAL" | "EXACT" | "PERCENTAGE">("EQUAL");
  const [selected, setSelected] = useState<string[]>(activeMembers.map((member) => member.userId));
  const [shares, setShares] = useState<Record<string, string>>({});
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  function toggleMember(userId: string) {
    setSelected((current) => current.includes(userId) ? current.filter((id) => id !== userId) : [...current, userId]);
  }
  function setShare(userId: string, value: string) {
    setShares((current) => ({ ...current, [userId]: value }));
  }
  async function submit(event: FormEvent) {
    event.preventDefault();
    setError("");
    if (!selected.length) {
      setError("Choose at least one person to split this expense with.");
      return;
    }
    const splits = selected.map((userId) => ({
      userId,
      ...(splitMethod === "EXACT" ? { amount: Number(shares[userId] ?? 0) } : {}),
      ...(splitMethod === "PERCENTAGE" ? { percentage: Number(shares[userId] ?? 0) } : {}),
    }));
    setLoading(true);
    try {
      await onCreate({
        payerUserId: payer,
        description: description.trim(),
        totalAmount: Number(amount),
        splitMethod,
        splits,
      });
      onClose();
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : "Could not add expense.");
    } finally {
      setLoading(false);
    }
  }

  return (
    <Modal title="Add an expense" onClose={onClose}>
      <form className="stack-form modal-form" onSubmit={submit}>
        <label>What was it for?<input value={description} onChange={(event) => setDescription(event.target.value)} placeholder="Dinner, groceries, train tickets…" maxLength={500} required /></label>
        <div className="form-row">
          <label>Amount ({group.currencyCode})<input type="number" inputMode="decimal" min="0.01" step="0.01" value={amount} onChange={(event) => setAmount(event.target.value)} placeholder="0.00" required /></label>
          <label>Paid by<select value={payer} onChange={(event) => setPayer(event.target.value)} required>{activeMembers.map((member) => <option key={member.userId} value={member.userId}>{member.displayName}</option>)}</select></label>
        </div>
        <label>Split type<select value={splitMethod} onChange={(event) => setSplitMethod(event.target.value as typeof splitMethod)}><option value="EQUAL">Split equally</option><option value="EXACT">Enter exact amounts</option><option value="PERCENTAGE">Split by percentage</option></select></label>
        <div className="split-picker">
          <div className="split-picker-head"><span>Split between</span><span>{selected.length} selected</span></div>
          {activeMembers.map((member) => (
            <label className="split-person" key={member.userId}>
              <input type="checkbox" checked={selected.includes(member.userId)} onChange={() => toggleMember(member.userId)} />
              <span className="avatar avatar-small">{initials(member.displayName)}</span>
              <span className="split-person-name">{member.displayName}</span>
              {splitMethod !== "EQUAL" && selected.includes(member.userId) && (
                <span className="share-input-wrap">
                  <input aria-label={`${member.displayName} ${splitMethod === "EXACT" ? "amount" : "percentage"}`} type="number" inputMode="decimal" min="0" step="0.01" max={splitMethod === "PERCENTAGE" ? 100 : undefined} value={shares[member.userId] ?? ""} onChange={(event) => setShare(member.userId, event.target.value)} placeholder="0" required />
                  <span>{splitMethod === "EXACT" ? group.currencyCode : "%"}</span>
                </span>
              )}
            </label>
          ))}
        </div>
        {error && <div className="inline-error" role="alert">{error}</div>}
        <button className="button button-primary button-wide" disabled={loading || !activeMembers.length}>{loading ? "Saving…" : "Save expense"}<ChevronRight size={17} /></button>
      </form>
    </Modal>
  );
}

function ExpenseRow({ expense, currency, onReverse }: { expense: Expense; currency: string; onReverse: (expense: Expense) => void }) {
  return (
    <div className={`expense-row ${expense.reversed ? "is-reversed" : ""}`}>
      <div className="expense-icon"><ReceiptText size={18} /></div>
      <div className="expense-main">
        <strong>{expense.description}</strong>
        <span>Paid by {expense.payerDisplayName} · {dateLabel(expense.occurredAt)}</span>
      </div>
      <div className="expense-amount">
        <strong>{money(expense.totalAmount, currency)}</strong>
        <span>{expense.reversed ? "Reversed" : expense.splitMethod.toLowerCase()}</span>
      </div>
      {!expense.reversed && <button className="text-button reverse-button" onClick={() => onReverse(expense)}>Reverse</button>}
    </div>
  );
}

function App() {
  const [auth, setAuth] = useState<StoredAuth | null>(() => readStoredAuth());
  const [groups, setGroups] = useState<Group[]>([]);
  const [selectedGroupId, setSelectedGroupId] = useState("");
  const [details, setDetails] = useState<GroupDetails | null>(null);
  const [expenses, setExpenses] = useState<Expense[]>([]);
  const [balances, setBalances] = useState<GroupBalances | null>(null);
  const [suggestions, setSuggestions] = useState<SettlementSuggestion[]>([]);
  const [settlements, setSettlements] = useState<Settlement[]>([]);
  const [page, setPage] = useState<Page>("overview");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [showCreateGroup, setShowCreateGroup] = useState(false);
  const [showAddExpense, setShowAddExpense] = useState(false);
  const [showAddMember, setShowAddMember] = useState(false);
  const [showGroupMenu, setShowGroupMenu] = useState(false);
  const [settling, setSettling] = useState("");
  const groupSwitcherRef = useRef<HTMLDivElement>(null);

  const selectedGroup = details?.group ?? groups.find((group) => group.id === selectedGroupId) ?? null;
  const activeMembers = details?.members.filter((member) => member.active) ?? [];
  const totalSpent = useMemo(() => expenses.reduce((sum, expense) => sum + (expense.reversed ? 0 : Number(expense.totalAmount)), 0), [expenses]);

  async function refreshGroup(groupId: string) {
    setLoading(true);
    setError("");
    try {
      const [groupData, expenseData, balanceData, suggestionData, settlementData] = await Promise.all([
        api.group(groupId),
        api.expenses(groupId),
        api.balances(groupId),
        api.suggestions(groupId),
        api.settlements(groupId),
      ]);
      setDetails(groupData);
      setExpenses(expenseData);
      setBalances(balanceData);
      setSuggestions(suggestionData);
      setSettlements(settlementData);
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : "Could not load this group.");
      if (requestError instanceof ApiError && requestError.status === 401) {
        clearAuth();
        setAuth(null);
      }
    } finally {
      setLoading(false);
    }
  }

  async function loadGroups(preferredGroupId?: string) {
    const result = await api.groups();
    setGroups(result);
    const nextId = preferredGroupId ?? selectedGroupId ?? result[0]?.id ?? "";
    if (nextId && result.some((group) => group.id === nextId)) {
      setSelectedGroupId(nextId);
      await refreshGroup(nextId);
    } else {
      setSelectedGroupId("");
      setDetails(null);
      setExpenses([]);
      setBalances(null);
      setSuggestions([]);
      setSettlements([]);
    }
  }

  useEffect(() => {
    if (!auth) return;
    loadGroups().catch((requestError: unknown) => {
      if (requestError instanceof ApiError && requestError.status === 401) {
        clearAuth();
        setAuth(null);
        return;
      }
      setError(requestError instanceof Error ? requestError.message : "Could not load your groups.");
    });
    // Load once per signed-in session; group changes are handled by the selector.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [auth?.token]);

  useEffect(() => {
    if (!showGroupMenu) return;
    function dismissMenu(event: PointerEvent) {
      if (!groupSwitcherRef.current?.contains(event.target as Node)) {
        setShowGroupMenu(false);
      }
    }
    function closeOnEscape(event: KeyboardEvent) {
      if (event.key === "Escape") setShowGroupMenu(false);
    }
    document.addEventListener("pointerdown", dismissMenu);
    document.addEventListener("keydown", closeOnEscape);
    return () => {
      document.removeEventListener("pointerdown", dismissMenu);
      document.removeEventListener("keydown", closeOnEscape);
    };
  }, [showGroupMenu]);

  function chooseGroup(groupId: string) {
    setShowGroupMenu(false);
    setSelectedGroupId(groupId);
    setPage("overview");
    if (groupId) refreshGroup(groupId).catch(() => undefined);
  }

  async function createGroup(name: string, currency: string) {
    const result = await api.createGroup(name, currency);
    setNotice(`${result.group.name} is ready. Invite your people to get started.`);
    await loadGroups(result.group.id);
  }

  async function createExpense(expense: Parameters<typeof api.createExpense>[1]) {
    if (!selectedGroupId) return;
    await api.createExpense(selectedGroupId, expense);
    setNotice("Expense added. The group balances are up to date.");
    await refreshGroup(selectedGroupId);
  }

  async function addMember(email: string) {
    if (!selectedGroupId) return;
    const member = await api.addMember(selectedGroupId, email);
    setNotice(`${member.displayName} joined the group.`);
    await refreshGroup(selectedGroupId);
  }

  async function recordSettlement(suggestion: SettlementSuggestion) {
    if (!selectedGroupId) return;
    const key = `${suggestion.payingUserId}-${suggestion.receivingUserId}`;
    setSettling(key);
    setError("");
    try {
      await api.createSettlement(selectedGroupId, {
        payingUserId: suggestion.payingUserId,
        receivingUserId: suggestion.receivingUserId,
        amount: Number(suggestion.amount),
      });
      setNotice("Settlement recorded. Nice and even.");
      await refreshGroup(selectedGroupId);
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : "Could not record settlement.");
    } finally {
      setSettling("");
    }
  }

  async function reverseExpense(expense: Expense) {
    const reason = window.prompt(`Why are you reversing “${expense.description}”?`);
    if (!reason?.trim() || !selectedGroupId) return;
    try {
      await api.reverseExpense(selectedGroupId, expense.id, reason.trim());
      setNotice("Expense reversed. The original record has been kept.");
      await refreshGroup(selectedGroupId);
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : "Could not reverse this expense.");
    }
  }

  async function reverseSettlement(settlement: Settlement) {
    const reason = window.prompt("Why are you reversing this settlement?");
    if (!reason?.trim() || !selectedGroupId) return;
    try {
      await api.reverseSettlement(selectedGroupId, settlement.id, reason.trim());
      setNotice("Settlement reversed.");
      await refreshGroup(selectedGroupId);
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : "Could not reverse this settlement.");
    }
  }

  function signOut() {
    clearAuth();
    setAuth(null);
    setGroups([]);
    setDetails(null);
  }

  if (!auth) return <AuthScreen onAuthenticated={setAuth} />;

  const pageItems: { id: Page; label: string; icon: typeof LayoutDashboard }[] = [
    { id: "overview", label: "Overview", icon: LayoutDashboard },
    { id: "expenses", label: "Expenses", icon: ReceiptText },
    { id: "balances", label: "Balances", icon: ArrowLeftRight },
    { id: "settlements", label: "Settlements", icon: CreditCard },
  ];

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <a className="brand" href="#" onClick={(event) => { event.preventDefault(); setPage("overview"); }}><span className="brand-icon"><ArrowLeftRight size={19} /></span> splitwise<span className="brand-dot">.</span></a>
        <div className="side-label">YOUR SPACE</div>
        <div className="group-switcher" ref={groupSwitcherRef}>
          <button
            className={`group-switcher-button ${showGroupMenu ? "open" : ""}`}
            aria-label="Choose a group"
            aria-haspopup="menu"
            aria-expanded={showGroupMenu}
            onClick={() => setShowGroupMenu((open) => !open)}
          >
            <span className="group-switcher-icon"><Users size={16} /></span>
            <span className="group-switcher-copy">
              <span className="group-switcher-label">CURRENT GROUP</span>
              <strong>{selectedGroup?.name ?? "Choose a group"}</strong>
            </span>
            <ChevronDown className="group-switcher-chevron" size={16} />
          </button>
          {showGroupMenu && (
            <div className="group-menu" role="menu" aria-label="Your groups">
              <span className="group-menu-heading">SWITCH GROUP</span>
              {groups.map((group, index) => (
                <button
                  className={`group-menu-option ${group.id === selectedGroupId ? "active" : ""}`}
                  key={group.id}
                  role="menuitemradio"
                  aria-checked={group.id === selectedGroupId}
                  onClick={() => chooseGroup(group.id)}
                >
                  <span className={`group-menu-avatar tone-${index % 5}`}>{initials(group.name)}</span>
                  <span className="group-menu-name">{group.name}</span>
                  {group.id === selectedGroupId && <Check size={15} />}
                </button>
              ))}
              {groups.length === 0 && <span className="group-menu-empty">No groups yet. Create one to get started.</span>}
              <div className="group-menu-divider" />
              <button className="group-menu-create" role="menuitem" onClick={() => { setShowGroupMenu(false); setShowCreateGroup(true); }}>
                <Plus size={16} /> Create a new group
              </button>
            </div>
          )}
        </div>
        <button className="new-group-button" onClick={() => setShowCreateGroup(true)}><Plus size={16} /> New group</button>
        <div className="side-label nav-label">MENU</div>
        <nav className="main-nav" aria-label="Main navigation">
          {pageItems.map(({ id, label, icon: Icon }) => (
            <button key={id} className={`nav-item ${page === id ? "selected" : ""}`} onClick={() => setPage(id)} disabled={!selectedGroupId}>
              <Icon size={17} strokeWidth={1.8} /><span>{label}</span>{id === "expenses" && expenses.length > 0 && <span className="nav-count">{expenses.length}</span>}
            </button>
          ))}
        </nav>
        <div className="sidebar-spacer" />
        <div className="side-help"><CircleHelp size={17} /><div><strong>Need a hand?</strong><span>Keep it simple. Split fairly.</span></div></div>
        <button className="profile-button" onClick={signOut}>
          <span className="avatar">{initials(auth.user.displayName)}</span>
          <span className="profile-copy"><strong>{auth.user.displayName}</strong><span>{auth.user.email}</span></span>
          <LogOut size={16} />
        </button>
      </aside>

      <main className="main-content">
        <header className="topbar">
          <div className="breadcrumb"><span>Workspace</span><ChevronRight size={14} /><strong>{selectedGroup?.name ?? "Your groups"}</strong></div>
          <div className="topbar-right">
            <span className="online-indicator"><i /> All synced</span>
            <button className="top-avatar avatar" title={auth.user.displayName}>{initials(auth.user.displayName)}</button>
          </div>
        </header>

        <div className="page-content">
          {(error || notice) && (
            <div className={`toast ${error ? "toast-error" : "toast-success"}`} role={error ? "alert" : "status"}>
              <span>{error || notice}</span><button aria-label="Dismiss" onClick={() => { setError(""); setNotice(""); }}><X size={16} /></button>
            </div>
          )}

          {!selectedGroup ? (
            <section className="welcome-empty">
              <div className="empty-art"><span><Users size={31} /></span><i className="art-dot art-dot-one" /><i className="art-dot art-dot-two" /><i className="art-ring" /></div>
              <span className="eyebrow">A FRESH START</span>
              <h1>Good things are<br />better <em>shared.</em></h1>
              <p>Create a group for the people you share with. Add an expense, and we’ll keep the numbers tidy.</p>
              <button className="button button-primary" onClick={() => setShowCreateGroup(true)}><Plus size={17} /> Create your first group</button>
              <span className="empty-footnote">Trips, roommates, dinner crews — you name it.</span>
            </section>
          ) : (
            <>
              <div className="page-heading">
                <div>
                  <span className="eyebrow">{selectedGroup.name.toUpperCase()} · {activeMembers.length} PEOPLE</span>
                  <h1>{page === "overview" ? "The big picture" : page === "expenses" ? "Every little thing" : page === "balances" ? "Who owes what" : "Settling up"}</h1>
                  <p>{page === "overview" ? "A clear view of your shared spending." : page === "expenses" ? "All the group’s shared expenses in one place." : page === "balances" ? "See where everyone stands right now." : "Suggested payments to bring everyone even."}</p>
                </div>
                <div className="page-actions">
                  {selectedGroup.createdByUserId === auth.user.id && <button className="button button-secondary" onClick={() => setShowAddMember(true)}><UserPlus size={16} /> Add people</button>}
                  <button className="button button-primary" onClick={() => setShowAddExpense(true)}><Plus size={17} /> Add expense</button>
                </div>
              </div>

              {loading && <div className="loading-bar"><span /></div>}

              {page === "overview" && (
                <>
                  <section className="summary-grid">
                    <div className="summary-card summary-primary">
                      <div className="summary-top"><span>Total shared</span><span className="summary-icon"><Wallet size={17} /></span></div>
                      <strong>{money(totalSpent, selectedGroup.currencyCode)}</strong>
                      <span className="summary-caption">Across {expenses.filter((expense) => !expense.reversed).length} expenses</span>
                      <div className="card-sparkline"><span /><span /><span /><span /><span /><span /><span /><span /><span /><span /><span /><span /></div>
                    </div>
                    <div className="summary-card">
                      <div className="summary-top"><span>People</span><span className="summary-icon warm"><Users size={17} /></span></div>
                      <strong>{activeMembers.length}</strong>
                      <span className="summary-caption">In this group</span>
                      <div className="member-stack">{activeMembers.slice(0, 5).map((member, index) => <span className={`avatar avatar-overlap tone-${index % 5}`} title={member.displayName} key={member.userId}>{initials(member.displayName)}</span>)}{activeMembers.length > 5 && <span className="avatar avatar-overlap more-members">+{activeMembers.length - 5}</span>}</div>
                    </div>
                    <div className="summary-card">
                      <div className="summary-top"><span>To settle</span><span className="summary-icon blue"><ArrowLeftRight size={17} /></span></div>
                      <strong>{suggestions.length}</strong>
                      <span className="summary-caption">{suggestions.length === 1 ? "payment suggestion" : "payment suggestions"}</span>
                      <button className="card-link" onClick={() => setPage("settlements")}>See suggestions <ChevronRight size={14} /></button>
                    </div>
                  </section>

                  <section className="content-grid">
                    <div className="panel recent-panel">
                      <div className="panel-heading"><div><h2>Recent expenses</h2><p>The latest from your group</p></div><button className="text-button" onClick={() => setPage("expenses")}>See all <ChevronRight size={15} /></button></div>
                      {expenses.length ? <div className="expense-list">{expenses.slice(0, 5).map((expense) => <ExpenseRow key={expense.id} expense={expense} currency={selectedGroup.currencyCode} onReverse={reverseExpense} />)}</div> : <div className="panel-empty"><span className="empty-icon"><ReceiptText size={19} /></span><strong>No expenses just yet</strong><span>Add the first one and we’ll take it from there.</span></div>}
                    </div>
                    <div className="panel balance-panel">
                      <div className="panel-heading"><div><h2>Balances</h2><p>Where everyone stands</p></div><button className="icon-button subtle" onClick={() => setPage("balances")} aria-label="View all balances"><ChevronRight size={18} /></button></div>
                      <BalanceList balances={balances} currency={selectedGroup.currencyCode} limit={5} />
                    </div>
                  </section>

                  <section className="lower-grid">
                    <div className="panel people-panel">
                      <div className="panel-heading"><div><h2>Your people</h2><p>Everyone in {selectedGroup.name}</p></div>{selectedGroup.createdByUserId === auth.user.id ? <button className="text-button" onClick={() => setShowAddMember(true)}><UserPlus size={14} /> Add people</button> : <span className="member-count-pill">{activeMembers.length} members</span>}</div>
                      <div className="people-list">{activeMembers.slice(0, 4).map((member, index) => <div className="person-row" key={member.userId}><span className={`avatar tone-${index % 5}`}>{initials(member.displayName)}</span><span className="person-copy"><strong>{member.displayName}</strong><span>{member.email}</span></span><i className="member-status" /></div>)}</div>
                    </div>
                    <div className="settle-card">
                      <span className="settle-decoration settle-decoration-one" /><span className="settle-decoration settle-decoration-two" />
                      <span className="settle-icon"><ArrowLeftRight size={19} /></span>
                      <span className="eyebrow">KEEP IT EASY</span>
                      <h2>Ready to<br />settle up?</h2>
                      <p>We’ve worked out the simplest way to get everyone even.</p>
                      <button onClick={() => setPage("settlements")}>View suggestions <ArrowUpRight size={16} /></button>
                    </div>
                  </section>
                </>
              )}

              {page === "expenses" && (
                <section className="panel full-panel">
                  <div className="panel-heading"><div><h2>Expense history</h2><p>{expenses.length} records · reversed entries stay in your history</p></div><span className="member-count-pill">{money(totalSpent, selectedGroup.currencyCode)} total</span></div>
                  {expenses.length ? <div className="expense-list">{expenses.map((expense) => <ExpenseRow key={expense.id} expense={expense} currency={selectedGroup.currencyCode} onReverse={reverseExpense} />)}</div> : <div className="panel-empty"><span className="empty-icon"><ReceiptText size={19} /></span><strong>No shared expenses</strong><span>When someone adds an expense, it’ll show up here.</span></div>}
                </section>
              )}

              {page === "balances" && (
                <section className="balance-page-grid">
                  <div className="panel full-panel">
                    <div className="panel-heading"><div><h2>Member balances</h2><p>Positive means they’re owed; negative means they owe.</p></div><span className="member-count-pill">{selectedGroup.currencyCode}</span></div>
                    <BalanceList balances={balances} currency={selectedGroup.currencyCode} />
                  </div>
                  <div className="balance-note"><span className="note-icon"><CircleHelp size={18} /></span><div><strong>How to read this</strong><p>Balances are calculated from expenses, shares, and recorded settlements. Suggestions make it easier to settle the group with fewer payments.</p></div></div>
                </section>
              )}

              {page === "settlements" && (
                <div className="settlements-grid">
                  <section className="panel full-panel">
                    <div className="panel-heading"><div><h2>Suggested payments</h2><p>A simple way to get the group back to even.</p></div><span className="member-count-pill">{suggestions.length} to go</span></div>
                    {suggestions.length ? <div className="suggestion-list">{suggestions.map((suggestion) => {
                      const key = `${suggestion.payingUserId}-${suggestion.receivingUserId}`;
                      return <div className="suggestion-row" key={key}><span className="avatar tone-3">{initials(suggestion.payingDisplayName)}</span><strong>{suggestion.payingDisplayName}</strong><ArrowRightLine /><span className="avatar tone-1">{initials(suggestion.receivingDisplayName)}</span><strong>{suggestion.receivingDisplayName}</strong><span className="suggestion-amount">{money(Number(suggestion.amount), selectedGroup.currencyCode)}</span><button className="button button-dark button-small" disabled={settling === key} onClick={() => recordSettlement(suggestion)}>{settling === key ? "Saving…" : "Mark paid"}</button></div>;
                    })}</div> : <div className="panel-empty"><span className="empty-icon success-icon"><Check size={19} /></span><strong>You’re all settled</strong><span>There are no payments waiting to be made.</span></div>}
                  </section>
                  <section className="panel full-panel">
                    <div className="panel-heading"><div><h2>Past settlements</h2><p>Payments already recorded for this group.</p></div><span className="member-count-pill">{settlements.length} records</span></div>
                    {settlements.length ? <div className="settlement-history">{settlements.map((settlement) => <div className={`history-row ${settlement.reversed ? "is-reversed" : ""}`} key={settlement.id}><span className="settlement-check"><Check size={15} /></span><div className="history-copy"><strong>{settlement.payingDisplayName} paid {settlement.receivingDisplayName}</strong><span>{dateLabel(settlement.settledAt)}{settlement.reversed ? " · Reversed" : ""}</span></div><strong className="history-amount">{money(Number(settlement.amount), selectedGroup.currencyCode)}</strong>{!settlement.reversed && <button className="text-button reverse-button" onClick={() => reverseSettlement(settlement)}>Reverse</button>}</div>)}</div> : <div className="panel-empty compact-empty"><strong>No settlements yet</strong><span>Completed payments will appear here.</span></div>}
                  </section>
                </div>
              )}
            </>
          )}
        </div>
      </main>

      {showCreateGroup && <CreateGroupModal onClose={() => setShowCreateGroup(false)} onCreate={createGroup} />}
      {showAddMember && selectedGroup && <AddMemberModal groupName={selectedGroup.name} onClose={() => setShowAddMember(false)} onAdd={addMember} />}
      {showAddExpense && selectedGroup && <AddExpenseModal group={selectedGroup} members={details?.members ?? []} onClose={() => setShowAddExpense(false)} onCreate={createExpense} />}
    </div>
  );
}

function ArrowRightLine() {
  return <span className="arrow-line"><i /><ArrowDownLeft size={14} /></span>;
}

function BalanceList({ balances, currency, limit }: { balances: GroupBalances | null; currency: string; limit?: number }) {
  const members = balances?.members ?? [];
  if (!members.length) {
    return <div className="balance-empty"><span>No balances to show yet.</span></div>;
  }
  return (
    <div className="balance-list">
      {members.slice(0, limit).map((member, index) => {
        const amount = Number(member.netBalance);
        const status = amount > 0.005 ? "gets-back" : amount < -0.005 ? "owes" : "settled";
        return <div className="balance-row" key={member.userId}><span className={`avatar tone-${index % 5}`}>{initials(member.displayName)}</span><span className="balance-person"><strong>{member.displayName}</strong><span>{status === "gets-back" ? "gets back" : status === "owes" ? "owes" : "all settled"}</span></span><strong className={`balance-amount ${status}`}>{money(Math.abs(amount), currency)}</strong></div>;
      })}
    </div>
  );
}

export default App;
