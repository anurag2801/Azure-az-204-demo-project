// src/App.jsx
import { Routes, Route, Link } from 'react-router-dom';
import { useIsAuthenticated, useMsal } from "@azure/msal-react";
import { loginRequest } from "./authConfig";
import SignUp from './components/SignUp';
import Dashboard from './components/Dashboard';

export default function App() {
    const isAuthenticated = useIsAuthenticated();
    const { instance } = useMsal();

    const handleLogin = () => instance.loginPopup(loginRequest);
    const handleLogout = () => instance.logoutPopup();

    return (
        <div style={{ padding: '20px', fontFamily: 'sans-serif' }}>
            <nav style={{ marginBottom: '20px', paddingBottom: '10px', borderBottom: '1px solid #ccc' }}>
                <Link to="/" style={{ marginRight: '15px' }}>Home</Link>
                {!isAuthenticated && <Link to="/signup" style={{ marginRight: '15px' }}>Sign Up</Link>}
                {isAuthenticated && <Link to="/dashboard" style={{ marginRight: '15px' }}>Dashboard</Link>}
                
                {!isAuthenticated ? (
                    <button onClick={handleLogin}>Log In</button>
                ) : (
                    <button onClick={handleLogout}>Log Out</button>
                )}
            </nav>

            <Routes>
                <Route path="/" element={<h2>Financial Portal Home</h2>} />
                <Route path="/signup" element={<SignUp />} />
                <Route path="/dashboard" element={
                    isAuthenticated ? <Dashboard /> : <h2>Please log in to view this page.</h2>
                } />
            </Routes>
        </div>
    );
}