import React, { useEffect, useState } from "react";
import axios from "axios";
import { useParams, useNavigate } from "react-router-dom";
import "./GroupDetailPage.css";

const API = "http://localhost:8080";

const GroupDetailPage = ({ username }) => {
    const { id } = useParams();
    const navigate = useNavigate();
    const [group, setGroup] = useState(null);
    const [expenses, setExpenses] = useState([]);
    const [categories, setCategories] = useState([]);
    const [memberEmail, setMemberEmail] = useState("");
    const [showExpModal, setShowExpModal] = useState(false);
    const [editTarget, setEditTarget] = useState(null);
    const [message, setMessage] = useState("");
    const [memberMessage, setMemberMessage] = useState("");
    const [form, setForm] = useState({
        description: "", amount: "", date: new Date().toISOString().slice(0, 10), categoryId: ""
    });

    useEffect(() => {
        if (!username) { navigate("/login"); return; }
        fetchAll();
    }, [username, id]);

    const fetchAll = async () => {
        try {
            const [grpRes, expRes, catRes] = await Promise.all([
                axios.get(`${API}/api/groups/${id}`, { withCredentials: true }),
                axios.get(`${API}/api/expenses`, { withCredentials: true }),
                axios.get(`${API}/api/categories`, { withCredentials: true }),
            ]);
            if (grpRes.data.success) setGroup(grpRes.data.data);
            if (expRes.data.success) {
                setExpenses(expRes.data.data.filter(e => e.groupId == id));
            }
            if (catRes.data.success) setCategories(catRes.data.data);
        } catch (err) {
            setMessage("Failed to load group.");
        }
    };

    const openAdd = () => {
        setEditTarget(null);
        setForm({ description: "", amount: "", date: new Date().toISOString().slice(0, 10), categoryId: "" });
        setShowExpModal(true);
    };

    const openEdit = (exp) => {
        setEditTarget(exp);
        setForm({ description: exp.description, amount: exp.amount, date: exp.date, categoryId: exp.categoryId || "" });
        setShowExpModal(true);
    };

    const handleExpenseSubmit = async (e) => {
        e.preventDefault();
        try {
            const payload = {
                description: form.description,
                amount: parseFloat(form.amount),
                date: form.date,
                categoryId: form.categoryId ? parseInt(form.categoryId) : null,
                type: "GROUP",
                groupId: parseInt(id),
            };
            if (editTarget) {
                await axios.put(`${API}/api/expenses/${editTarget.id}`, payload, { withCredentials: true });
            } else {
                await axios.post(`${API}/api/expenses`, payload, { withCredentials: true });
            }
            setShowExpModal(false);
            fetchAll();
        } catch (err) {
            setMessage(err.response?.data?.message || "Failed to save expense.");
        }
    };

    const handleDeleteExpense = async (expId) => {
        if (!window.confirm("Delete this expense?")) return;
        try {
            await axios.delete(`${API}/api/expenses/${expId}`, { withCredentials: true });
            fetchAll();
        } catch (err) {
            setMessage("Failed to delete expense.");
        }
    };

    const handleAddMember = async (e) => {
        e.preventDefault();
        try {
            await axios.post(`${API}/api/groups/${id}/members`, { email: memberEmail }, { withCredentials: true });
            setMemberEmail("");
            setMemberMessage("Member added successfully.");
            fetchAll();
        } catch (err) {
            setMemberMessage(err.response?.data?.message || "Failed to add member.");
        }
    };

    const handleRemoveMember = async (userId) => {
        if (!window.confirm("Remove this member?")) return;
        try {
            await axios.delete(`${API}/api/groups/${id}/members/${userId}`, { withCredentials: true });
            fetchAll();
        } catch (err) {
            setMemberMessage(err.response?.data?.message || "Failed to remove member.");
        }
    };

    const total = expenses.reduce((sum, e) => sum + parseFloat(e.amount), 0);

    if (!group) return <div className="gd-container"><p className="gd-message">{message || "Loading..."}</p></div>;

    return (
        <div className="gd-container">
            <button className="gd-back" onClick={() => navigate("/groups")}>← Back to Groups</button>

            <div className="gd-header">
                <div>
                    <h2 className="gd-title">{group.name}</h2>
                    <p className="gd-sub">Created by {group.createdBy} · {group.members?.length} members</p>
                </div>
                <button className="gd-add-btn" onClick={openAdd}>+ Add Expense</button>
            </div>

            {message && <p className="gd-error">{message}</p>}

            <div className="gd-total">
                Total Group Spending: <strong>₱{total.toFixed(2)}</strong>
            </div>

            <div className="gd-grid">
                {/* Expenses */}
                <div className="gd-card">
                    <h3 className="gd-card-title">Group Expenses</h3>
                    {expenses.length === 0 ? (
                        <p className="gd-empty">No expenses yet.</p>
                    ) : (
                        <table className="gd-table">
                            <thead>
                                <tr>
                                    <th>Description</th>
                                    <th>Category</th>
                                    <th>Date</th>
                                    <th>Amount</th>
                                    <th>Added By</th>
                                    <th>Actions</th>
                                </tr>
                            </thead>
                            <tbody>
                                {expenses.map(e => (
                                    <tr key={e.id}>
                                        <td>{e.description}</td>
                                        <td><span className="gd-badge">{e.category}</span></td>
                                        <td>{e.date}</td>
                                        <td className="gd-amount">₱{parseFloat(e.amount).toFixed(2)}</td>
                                        <td>{e.addedBy}</td>
                                        <td>
                                            <div className="gd-actions">
                                                <button className="gd-edit-btn" onClick={() => openEdit(e)}>Edit</button>
                                                <button className="gd-del-btn" onClick={() => handleDeleteExpense(e.id)}>Delete</button>
                                            </div>
                                        </td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    )}
                </div>

                {/* Members */}
                <div className="gd-card">
                    <h3 className="gd-card-title">Members</h3>
                    {memberMessage && <p className="gd-member-msg">{memberMessage}</p>}

                    <form onSubmit={handleAddMember} className="gd-add-member">
                        <input
                            type="email"
                            placeholder="Add member by email"
                            value={memberEmail}
                            onChange={e => setMemberEmail(e.target.value)}
                            required
                        />
                        <button type="submit">Add</button>
                    </form>

                    <ul className="gd-members-list">
                        {group.members?.map(m => (
                            <li key={m.id} className="gd-member-item">
                                <div className="gd-member-avatar">{m.name.charAt(0).toUpperCase()}</div>
                                <div>
                                    <div className="gd-member-name">{m.name}</div>
                                    <div className="gd-member-email">{m.email}</div>
                                </div>
                                <button className="gd-remove-btn" onClick={() => handleRemoveMember(m.id)}>Remove</button>
                            </li>
                        ))}
                    </ul>
                </div>
            </div>

            {/* Expense modal */}
            {showExpModal && (
                <div className="gd-modal-overlay" onClick={() => setShowExpModal(false)}>
                    <div className="gd-modal" onClick={e => e.stopPropagation()}>
                        <h3 className="gd-modal-title">{editTarget ? "Edit Expense" : "Add Group Expense"}</h3>
                        <form onSubmit={handleExpenseSubmit} className="gd-modal-form">
                            <div className="gd-form-group">
                                <label>Description</label>
                                <input type="text" value={form.description} onChange={e => setForm({ ...form, description: e.target.value })} required />
                            </div>
                            <div className="gd-form-row">
                                <div className="gd-form-group">
                                    <label>Amount (₱)</label>
                                    <input type="number" step="0.01" value={form.amount} onChange={e => setForm({ ...form, amount: e.target.value })} required />
                                </div>
                                <div className="gd-form-group">
                                    <label>Date</label>
                                    <input type="date" value={form.date} onChange={e => setForm({ ...form, date: e.target.value })} required />
                                </div>
                            </div>
                            <div className="gd-form-group">
                                <label>Category</label>
                                <select value={form.categoryId} onChange={e => setForm({ ...form, categoryId: e.target.value })}>
                                    <option value="">Select category</option>
                                    {categories.map(c => <option key={c.id} value={c.id}>{c.name}</option>)}
                                </select>
                            </div>
                            <div className="gd-modal-actions">
                                <button type="button" className="gd-cancel-btn" onClick={() => setShowExpModal(false)}>Cancel</button>
                                <button type="submit" className="gd-submit-btn">{editTarget ? "Update" : "Save"}</button>
                            </div>
                        </form>
                    </div>
                </div>
            )}
        </div>
    );
};

export default GroupDetailPage;