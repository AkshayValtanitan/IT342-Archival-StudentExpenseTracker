import React, { useState } from "react";
import { BrowserRouter as Router, Routes, Route, Link, useNavigate } from "react-router-dom";
import RegisterPage from "./features/auth/RegisterPage";
import LoginPage from "./features/auth/LoginPage";
import DashboardPage from "./features/dashboard/DashboardPage";
import ExpensesPage from "./features/expenses/ExpensesPage";
import GroupsPage from "./features/groups/GroupsPage";
import GroupDetailPage from "./features/groups/GroupDetailPage";
import "./features/shared/App.css";

function NavBar({ loggedInUser, onLogout }) {
    const navigate = useNavigate();

    const handleLogout = () => {
        onLogout();
        navigate("/login");
    };

    return (
        <nav className="navbar">
            <Link to="/" className="navbar-logo">
                Student<span>ExpenseTracker</span>
            </Link>

            {!loggedInUser ? (
                <div className="navbar-links">
                    <Link to="/login" className="navbar-link">Sign In</Link>
                    <Link to="/register" className="navbar-link register">Register</Link>
                </div>
            ) : (
                <div className="navbar-user">
                    <div className="navbar-links" style={{ marginRight: "16px" }}>
                        <Link to="/dashboard" className="navbar-link">Dashboard</Link>
                        <Link to="/expenses" className="navbar-link">Expenses</Link>
                        <Link to="/groups" className="navbar-link">Groups</Link>
                    </div>
                    <div className="navbar-user-badge">
                        <div className="navbar-avatar">
                            {loggedInUser.charAt(0).toUpperCase()}
                        </div>
                        <span className="navbar-username">{loggedInUser}</span>
                    </div>
                    <button className="navbar-logout-btn" onClick={handleLogout}>
                        Sign Out
                    </button>
                </div>
            )}
        </nav>
    );
}

function App() {
    const [loggedInUser, setLoggedInUser] = useState("");

    return (
        <Router>
            <NavBar loggedInUser={loggedInUser} onLogout={() => setLoggedInUser("")} />
            <Routes>
                <Route path="/register" element={<RegisterPage />} />
                <Route path="/login" element={<LoginPage onLogin={setLoggedInUser} />} />
                <Route path="/dashboard" element={<DashboardPage username={loggedInUser} />} />
                <Route path="/expenses" element={<ExpensesPage username={loggedInUser} />} />
                <Route path="/groups" element={<GroupsPage username={loggedInUser} />} />
                <Route path="/groups/:id" element={<GroupDetailPage username={loggedInUser} />} />
                <Route path="/" element={<LoginPage onLogin={setLoggedInUser} />} />
            </Routes>
        </Router>
    );
}

export default App;