import React, { useEffect, useState } from "react";
import axios from "axios";
import "./ExpensesPage.css";
import { useLocation, useNavigate } from "react-router-dom";

const API = "http://localhost:8080";

const ExpensesPage = ({ username }) => {
    const [expenses, setExpenses] = useState([]);
    const [categories, setCategories] = useState([]);
    const [groups, setGroups] = useState([]);
    const [showModal, setShowModal] = useState(false);
    const [editTarget, setEditTarget] = useState(null);
    const [filterType, setFilterType] = useState("ALL");
    const [filterCat, setFilterCat] = useState("ALL");
    const [message, setMessage] = useState("");
    const [form, setForm] = useState({
        description: "", amount: "", date: new Date().toISOString().slice(0, 10),
        categoryId: "", type: "PERSONAL", groupId: ""
    });
    const navigate = useNavigate();
    const location = useLocation();

    useEffect(() => {
        if (location.state?.openAdd) {
            openAdd();
        }
    }, [location]);

    useEffect(() => {
        if (!username) { navigate("/login"); return; }
        fetchAll();
    }, [username]);

    const fetchAll = async () => {
        try {
            const [expRes, catRes, grpRes] = await Promise.all([
                axios.get(`${API}/api/expenses`, { withCredentials: true }),
                axios.get(`${API}/api/categories`, { withCredentials: true }),
                axios.get(`${API}/api/groups`, { withCredentials: true }),
            ]);
            if (expRes.data.success) setExpenses(expRes.data.data);
            if (catRes.data.success) setCategories(catRes.data.data);
            if (grpRes.data.success) setGroups(grpRes.data.data);
        } catch (err) {
            setMessage("Failed to load expenses.");
        }
    };

    const openAdd = () => {
        setEditTarget(null);
        setForm({ description: "", amount: "", date: new Date().toISOString().slice(0, 10), categoryId: "", type: "PERSONAL", groupId: "" });
        setShowModal(true);
    };

    const openEdit = (exp) => {
        setEditTarget(exp);
        setForm({
            description: exp.description,
            amount: exp.amount,
            date: exp.date,
            categoryId: exp.categoryId || "",
            type: exp.type,
            groupId: exp.groupId || ""
        });
        setShowModal(true);
    };

    const handleSubmit = async (e) => {
        e.preventDefault();
        try {
            const payload = {
                description: form.description,
                amount: parseFloat(form.amount),
                date: form.date,
                categoryId: form.categoryId ? parseInt(form.categoryId) : null,
                type: form.type,
                groupId: form.type === "GROUP" && form.groupId ? parseInt(form.groupId) : null,
            };

            if (editTarget) {
                await axios.put(`${API}/api/expenses/${editTarget.id}`, payload, { withCredentials: true });
            } else {
                await axios.post(`${API}/api/expenses`, payload, { withCredentials: true });
            }
            setShowModal(false);
            fetchAll();
        } catch (err) {
            setMessage(err.response?.data?.message || "Failed to save expense.");
        }
    };

    const handleDelete = async (id) => {
        if (!window.confirm("Delete this expense?")) return;
        try {
            await axios.delete(`${API}/api/expenses/${id}`, { withCredentials: true });
            fetchAll();
        } catch (err) {
            setMessage("Failed to delete expense.");
        }
    };

    const filtered = expenses.filter(e => {
        const matchType = filterType === "ALL" || e.type === filterType;
        const matchCat = filterCat === "ALL" || e.category === filterCat;
        return matchType && matchCat;
    });

    const total = filtered.reduce((sum, e) => sum + parseFloat(e.amount), 0);

    return (
        <div className="exp-container">
            <div className="exp-header">
                <button className="exp-back-btn" onClick={() => navigate(-1)}>← Back</button>
                <div>
                    <h2 className="exp-title">My Expenses</h2>
                    <p className="exp-sub">Total: ₱{total.toFixed(2)} · {filtered.length} entries</p>
                </div>
                <button className="exp-add-btn" onClick={openAdd}>+ Add Expense</button>
            </div>

            {message && <p className="exp-error">{message}</p>}

            {/* Filters */}
            <div className="exp-filters">
                <select value={filterType} onChange={e => setFilterType(e.target.value)} className="exp-select">
                    <option value="ALL">All Types</option>
                    <option value="PERSONAL">Personal</option>
                    <option value="GROUP">Group</option>
                </select>
                <select value={filterCat} onChange={e => setFilterCat(e.target.value)} className="exp-select">
                    <option value="ALL">All Categories</option>
                    {categories.map(c => <option key={c.id} value={c.name}>{c.name}</option>)}
                </select>
            </div>

            {/* Table */}
            <div className="exp-table-wrap">
                <table className="exp-table">
                    <thead>
                        <tr>
                            <th>Description</th>
                            <th>Category</th>
                            <th>Date</th>
                            <th>Amount</th>
                            <th>Type</th>
                            <th>Group</th>
                            <th>Added By</th>
                            <th>Actions</th>
                        </tr>
                    </thead>
                    <tbody>
                        {filtered.length === 0 ? (
                            <tr><td colSpan={8} className="exp-empty">No expenses found.</td></tr>
                        ) : filtered.map(e => (
                            <tr key={e.id}>
                                <td>{e.description}</td>
                                <td><span className="exp-badge">{e.category}</span></td>
                                <td>{e.date}</td>
                                <td className="exp-amount">₱{parseFloat(e.amount).toFixed(2)}</td>
                                <td><span className={`exp-type ${e.type.toLowerCase()}`}>{e.type}</span></td>
                                <td>{e.groupName || "—"}</td>
                                <td>{e.addedBy}</td>
                                <td>
                                    <div className="exp-actions">
                                        <button className="exp-edit-btn" onClick={() => openEdit(e)}>Edit</button>
                                        <button className="exp-del-btn" onClick={() => handleDelete(e.id)}>Delete</button>
                                    </div>
                                </td>
                            </tr>
                        ))}
                    </tbody>
                </table>
            </div>

            {/* Modal */}
            {showModal && (
                <div className="exp-modal-overlay" onClick={() => setShowModal(false)}>
                    <div className="exp-modal" onClick={e => e.stopPropagation()}>
                        <h3 className="exp-modal-title">{editTarget ? "Edit Expense" : "Add Expense"}</h3>
                        <form onSubmit={handleSubmit} className="exp-modal-form">
                            <div className="exp-form-group">
                                <label>Description</label>
                                <input type="text" value={form.description} onChange={e => setForm({ ...form, description: e.target.value })} required />
                            </div>
                            <div className="exp-form-row">
                                <div className="exp-form-group">
                                    <label>Amount (₱)</label>
                                    <input type="number" step="0.01" value={form.amount} onChange={e => setForm({ ...form, amount: e.target.value })} required />
                                </div>
                                <div className="exp-form-group">
                                    <label>Date</label>
                                    <input type="date" value={form.date} onChange={e => setForm({ ...form, date: e.target.value })} required />
                                </div>
                            </div>
                            <div className="exp-form-group">
                                <label>Category</label>
                                <select value={form.categoryId} onChange={e => setForm({ ...form, categoryId: e.target.value })}>
                                    <option value="">Select category</option>
                                    {categories.map(c => <option key={c.id} value={c.id}>{c.name}</option>)}
                                </select>
                            </div>
                            <div className="exp-form-group">
                                <label>Type</label>
                                <select value={form.type} onChange={e => setForm({ ...form, type: e.target.value, groupId: "" })}>
                                    <option value="PERSONAL">Personal</option>
                                    <option value="GROUP">Group</option>
                                </select>
                            </div>
                            {form.type === "GROUP" && (
                                <div className="exp-form-group">
                                    <label>Group</label>
                                    <select value={form.groupId} onChange={e => setForm({ ...form, groupId: e.target.value })} required>
                                        <option value="">Select group</option>
                                        {groups.map(g => <option key={g.id} value={g.id}>{g.name}</option>)}
                                    </select>
                                </div>
                            )}
                            {message && <p className="exp-error">{message}</p>}
                            <div className="exp-modal-actions">
                                <button type="button" className="exp-cancel-btn" onClick={() => setShowModal(false)}>Cancel</button>
                                <button type="submit" className="exp-submit-btn">{editTarget ? "Update" : "Save"}</button>
                            </div>
                        </form>
                    </div>
                </div>
            )}
        </div>
    );
};

export default ExpensesPage;