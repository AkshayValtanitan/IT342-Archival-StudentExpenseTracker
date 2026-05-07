import React, { useEffect, useState } from "react";
import axios from "axios";
import { useNavigate } from "react-router-dom";
import "./DashboardPage.css";

const API = "http://localhost:8080";

const DashboardPage = ({ username }) => {
    const [user, setUser] = useState(null);
    const [expenses, setExpenses] = useState([]);
    const [groups, setGroups] = useState([]);
    const [message, setMessage] = useState("");
    const navigate = useNavigate();

    const [invites, setInvites] = useState([]);

    useEffect(() => {
        if (!username) { setMessage("You must be logged in."); return; }
        fetchAll();
    }, [username]);

    const fetchAll = async () => {
    try {
        const [userRes, expRes, grpRes, invRes] = await Promise.all([
            axios.get(`${API}/api/user/me`, { withCredentials: true }),
            axios.get(`${API}/api/expenses`, { withCredentials: true }),
            axios.get(`${API}/api/groups`, { withCredentials: true }),
            axios.get(`${API}/api/groups/invites`, { withCredentials: true }),
        ]);
        if (userRes.data.success) setUser(userRes.data.data);
        if (expRes.data.success) setExpenses(expRes.data.data);
        if (grpRes.data.success) setGroups(grpRes.data.data);
        if (invRes.data.success) setInvites(invRes.data.data);
    } catch (err) {
        setMessage("Failed to load dashboard.");
    }
};

    const handleInviteResponse = async (inviteId, action) => {
        try {
            await axios.post(
                `${API}/api/groups/invites/${inviteId}/respond?action=${action}`,
                {},
                { withCredentials: true }
            );
            fetchAll();
        } catch (err) {
            console.error("Failed to respond to invite");
        }
    };

    const totalSpent = expenses.reduce((sum, e) => sum + parseFloat(e.amount), 0);
    const personalCount = expenses.filter(e => e.type === "PERSONAL").length;
    const groupCount = expenses.filter(e => e.type === "GROUP").length;
    const recent = expenses.slice(0, 5);

    if (!username) return (
        <div className="dash-container">
            <p className="dash-message">{message}</p>
        </div>
    );

    return (
        <div className="dash-container">
            {/* Welcome */}
            <div className="dash-welcome">
                <div className="dash-avatar">
                    {user?.name?.charAt(0).toUpperCase() ?? "?"}
                </div>
                <div>
                    <h2 className="dash-welcome-title">Welcome back, {user?.name}!</h2>
                    <p className="dash-welcome-sub">{user?.email}</p>
                </div>
            </div>

            {/* Stat cards */}
            <div className="dash-stats">
                <div className="dash-stat-card">
                    <div className="dash-stat-label">Total Spent</div>
                    <div className="dash-stat-value">₱{totalSpent.toFixed(2)}</div>
                    <div className="dash-stat-sub">{expenses.length} expenses</div>
                </div>
                <div className="dash-stat-card">
                    <div className="dash-stat-label">Personal</div>
                    <div className="dash-stat-value">{personalCount}</div>
                    <div className="dash-stat-sub">personal expenses</div>
                </div>
                <div className="dash-stat-card">
                    <div className="dash-stat-label">Group</div>
                    <div className="dash-stat-value">{groupCount}</div>
                    <div className="dash-stat-sub">group expenses</div>
                </div>
                <div className="dash-stat-card">
                    <div className="dash-stat-label">Groups</div>
                    <div className="dash-stat-value">{groups.length}</div>
                    <div className="dash-stat-sub">active groups</div>
                </div>
            </div>

            {invites.length > 0 && (
                <div className="dash-invites">
                    <div className="dash-card-title" style={{ marginBottom: "12px" }}>
                        📬 Pending Invites ({invites.length})
                    </div>
                    {invites.map(inv => (
                        <div key={inv.id} className="dash-invite-item">
                            <div>
                                <div className="dash-invite-group">{inv.groupName}</div>
                                <div className="dash-invite-meta">Invited by {inv.invitedBy}</div>
                            </div>
                            <div className="dash-invite-actions">
                                <button className="dash-accept-btn" onClick={() => handleInviteResponse(inv.id, "accept")}>Accept</button>
                                <button className="dash-decline-btn" onClick={() => handleInviteResponse(inv.id, "decline")}>Decline</button>
                            </div>
                        </div>
                    ))}
                </div>
            )}

            <div className="dash-grid">
                {/* Recent expenses */}
                <div className="dash-card">
                    <div className="dash-card-header">
                        <span className="dash-card-title">Recent Expenses</span>
                        <button className="dash-exp-btn" onClick={() => navigate("/expenses", { state: { openAdd: true } })}>+ Add Expense</button>
                        <button className="dash-link-btn" onClick={() => navigate("/expenses")}>
                            View all →
                        </button>
                    </div>
                    {recent.length === 0 ? (
                        <p className="dash-empty">No expenses yet. <span className="dash-link-btn" onClick={() => navigate("/expenses")}>Add one</span></p>
                    ) : (
                        <table className="dash-table">
                            <thead>
                                <tr>
                                    <th>Description</th>
                                    <th>Category</th>
                                    <th>Date</th>
                                    <th>Amount</th>
                                    <th>Type</th>
                                </tr>
                            </thead>
                            <tbody>
                                {recent.map(e => (
                                    <tr key={e.id}>
                                        <td>{e.description}</td>
                                        <td><span className="dash-badge">{e.category}</span></td>
                                        <td>{e.date}</td>
                                        <td className="dash-amount">₱{parseFloat(e.amount).toFixed(2)}</td>
                                        <td><span className={`dash-type ${e.type.toLowerCase()}`}>{e.type}</span></td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    )}
                </div>

                {/* Groups summary */}
                <div className="dash-card">
                    <div className="dash-card-header">
                        <span className="dash-card-title">My Groups</span>
                        <button className="dash-link-btn" onClick={() => navigate("/groups")}>
                            View all →
                        </button>
                    </div>
                    {groups.length === 0 ? (
                        <p className="dash-empty">No groups yet. <span className="dash-link-btn" onClick={() => navigate("/groups")}>Create one</span></p>
                    ) : (
                        groups.map(g => (
                            <div key={g.id} className="dash-group-item" onClick={() => navigate(`/groups/${g.id}`)}>
                                <div className="dash-group-icon">👥</div>
                                <div>
                                    <div className="dash-group-name">{g.name}</div>
                                    <div className="dash-group-meta">{g.memberCount} members</div>
                                </div>
                                <span className="dash-arrow">→</span>
                            </div>
                        ))
                    )}
                </div>
            </div>

            {!user && <p className="dash-message">{message || "Loading..."}</p>}
        </div>
    );
};

export default DashboardPage;