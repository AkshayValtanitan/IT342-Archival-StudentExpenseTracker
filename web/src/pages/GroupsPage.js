import React, { useEffect, useState } from "react";
import axios from "axios";
import { useNavigate } from "react-router-dom";
import "./GroupsPage.css";

const API = "http://localhost:8080";

const GroupsPage = ({ username }) => {
    const [groups, setGroups] = useState([]);
    const [showModal, setShowModal] = useState(false);
    const [groupName, setGroupName] = useState("");
    const [message, setMessage] = useState("");
    const navigate = useNavigate();

    useEffect(() => {
        if (!username) { navigate("/login"); return; }
        fetchGroups();
    }, [username]);

    const fetchGroups = async () => {
        try {
            const res = await axios.get(`${API}/api/groups`, { withCredentials: true });
            if (res.data.success) setGroups(res.data.data);
        } catch (err) {
            setMessage("Failed to load groups.");
        }
    };

    const handleCreate = async (e) => {
        e.preventDefault();
        try {
            await axios.post(`${API}/api/groups`, { name: groupName }, { withCredentials: true });
            setGroupName("");
            setShowModal(false);
            fetchGroups();
        } catch (err) {
            setMessage(err.response?.data?.message || "Failed to create group.");
        }
    };

    const handleDelete = async (id) => {
        if (!window.confirm("Delete this group? This will also delete all its expenses.")) return;
        try {
            await axios.delete(`${API}/api/groups/${id}`, { withCredentials: true });
            fetchGroups();
        } catch (err) {
            setMessage(err.response?.data?.message || "Failed to delete group.");
        }
    };

    return (
        <div className="grp-container">
            <div className="grp-header">
                <button className="grp-back-btn" onClick={() => navigate("/dashboard")}>← Back</button>
                <div>
                    <h2 className="grp-title">Groups</h2>
                    <p className="grp-sub">Manage your shared expense groups</p>
                </div>
                <button className="grp-add-btn" onClick={() => setShowModal(true)}>+ Create Group</button>
            </div>

            {message && <p className="grp-error">{message}</p>}

            {groups.length === 0 ? (
                <div className="grp-empty">
                    <p>No groups yet.</p>
                    <button className="grp-add-btn" onClick={() => setShowModal(true)}>Create your first group</button>
                </div>
            ) : (
                <div className="grp-grid">
                    {groups.map(g => (
                        <div key={g.id} className="grp-card">
                            <div className="grp-card-top">
                                <div className="grp-icon">👥</div>
                                <div className="grp-card-actions">
                                    <button className="grp-view-btn" onClick={() => navigate(`/groups/${g.id}`)}>View</button>
                                    <button className="grp-del-btn" onClick={() => handleDelete(g.id)}>Delete</button>
                                </div>
                            </div>
                            <div className="grp-name">{g.name}</div>
                            <div className="grp-meta">{g.memberCount} members · Created by {g.createdBy}</div>
                        </div>
                    ))}
                </div>
            )}

            {showModal && (
                <div className="grp-modal-overlay" onClick={() => setShowModal(false)}>
                    <div className="grp-modal" onClick={e => e.stopPropagation()}>
                        <h3 className="grp-modal-title">Create Group</h3>
                        <form onSubmit={handleCreate} className="grp-modal-form">
                            <div className="grp-form-group">
                                <label>Group Name</label>
                                <input type="text" value={groupName} onChange={e => setGroupName(e.target.value)} placeholder="e.g. Boarding House Bills" required />
                            </div>
                            <div className="grp-modal-actions">
                                <button type="button" className="grp-cancel-btn" onClick={() => setShowModal(false)}>Cancel</button>
                                <button type="submit" className="grp-submit-btn">Create</button>
                            </div>
                        </form>
                    </div>
                </div>
            )}
        </div>
    );
};

export default GroupsPage;