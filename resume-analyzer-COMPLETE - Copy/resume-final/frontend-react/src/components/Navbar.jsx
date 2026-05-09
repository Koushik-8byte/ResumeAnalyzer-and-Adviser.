import React from 'react';
import { NavLink, useNavigate } from 'react-router-dom';

export default function Navbar() {
  const navigate = useNavigate();
  const user = JSON.parse(localStorage.getItem('currentUser') || 'null');

  function logout() {
    localStorage.removeItem('token');
    localStorage.removeItem('currentUser');
    navigate('/login');
  }

  const isAdmin = user?.role === 'ROLE_ADMIN';

  return (
    <nav className="navbar">
      <NavLink to="/dashboard" className="navbar-brand">
        RESUME<span>.</span>AI
      </NavLink>

      <div className="navbar-nav">
        <NavLink to="/dashboard" className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
          Dashboard
        </NavLink>
        <NavLink to="/history" className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
          History
        </NavLink>
        {isAdmin && (
          <NavLink to="/admin" className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
            Admin
          </NavLink>
        )}
        <span className="nav-user">👤 {user?.username}</span>
        <button className="btn btn-outline btn-sm" onClick={logout}>Logout</button>
      </div>
    </nav>
  );
}
