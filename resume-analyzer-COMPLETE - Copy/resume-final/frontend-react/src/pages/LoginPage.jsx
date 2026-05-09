import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { authAPI } from '../api';
import Loader from '../components/Loader';

export default function LoginPage() {
  const navigate = useNavigate();
  const [tab, setTab]         = useState('login');
  const [loading, setLoading] = useState(false);
  const [error, setError]     = useState('');
  const [success, setSuccess] = useState('');

  const [loginForm, setLoginForm]     = useState({ username:'', password:'' });
  const [registerForm, setRegisterForm] = useState({ username:'', email:'', password:'' });

  async function handleLogin(e) {
    e.preventDefault();
    setError('');
    if (!loginForm.username || !loginForm.password) {
      setError('Please fill in all fields.');
      return;
    }
    setLoading(true);
    try {
      const res = await authAPI.login(loginForm);
      const { token, username, role } = res.data;
      localStorage.setItem('token', token);
      localStorage.setItem('currentUser', JSON.stringify({ username, role }));
      navigate('/dashboard');
    } catch (err) {
      setError(err.response?.data?.message || 'Invalid credentials. Please try again.');
    } finally {
      setLoading(false);
    }
  }

  async function handleRegister(e) {
    e.preventDefault();
    setError('');
    setSuccess('');
    const { username, email, password } = registerForm;
    if (!username || !email || !password) {
      setError('All fields are required.');
      return;
    }
    setLoading(true);
    try {
      await authAPI.register(registerForm);
      setSuccess('✅ Account created! Please log in.');
      setTimeout(() => { setTab('login'); setSuccess(''); }, 1800);
    } catch (err) {
      setError(err.response?.data?.message || 'Registration failed. Please try again.');
    } finally {
      setLoading(false);
    }
  }

  return (
    <>
      {loading && <Loader text="Please wait..." />}
      <div className="auth-page">
        <div className="auth-card">
          <div className="auth-logo">⬡ RESUME.AI</div>
          <h1 className="auth-title">
            {tab === 'login' ? 'Welcome Back' : 'Get Started'}
          </h1>
          <p className="auth-subtitle">
            {tab === 'login'
              ? 'Sign in to analyze your resume'
              : 'Create a free account to begin'}
          </p>

          <div className="auth-tabs">
            <button className={`auth-tab ${tab === 'login' ? 'active' : ''}`}
                    onClick={() => { setTab('login'); setError(''); setSuccess(''); }}>
              Login
            </button>
            <button className={`auth-tab ${tab === 'register' ? 'active' : ''}`}
                    onClick={() => { setTab('register'); setError(''); setSuccess(''); }}>
              Register
            </button>
          </div>

          {tab === 'login' ? (
            <form onSubmit={handleLogin}>
              <div className="form-group">
                <label className="form-label">Username</label>
                <input className="form-input" type="text" placeholder="Enter your username"
                  value={loginForm.username}
                  onChange={e => setLoginForm({ ...loginForm, username: e.target.value })} />
              </div>
              <div className="form-group">
                <label className="form-label">Password</label>
                <input className="form-input" type="password" placeholder="Enter your password"
                  value={loginForm.password}
                  onChange={e => setLoginForm({ ...loginForm, password: e.target.value })} />
              </div>
              {error && <p className="auth-error">{error}</p>}
              <button type="submit" className="btn btn-primary btn-full">Login →</button>
            </form>
          ) : (
            <form onSubmit={handleRegister}>
              <div className="form-group">
                <label className="form-label">Username</label>
                <input className="form-input" type="text" placeholder="Choose a username"
                  value={registerForm.username}
                  onChange={e => setRegisterForm({ ...registerForm, username: e.target.value })} />
              </div>
              <div className="form-group">
                <label className="form-label">Email</label>
                <input className="form-input" type="email" placeholder="Enter your email"
                  value={registerForm.email}
                  onChange={e => setRegisterForm({ ...registerForm, email: e.target.value })} />
              </div>
              <div className="form-group">
                <label className="form-label">Password</label>
                <input className="form-input" type="password" placeholder="Create a password"
                  value={registerForm.password}
                  onChange={e => setRegisterForm({ ...registerForm, password: e.target.value })} />
              </div>
              {error   && <p className="auth-error">{error}</p>}
              {success && <p className="auth-success">{success}</p>}
              <button type="submit" className="btn btn-primary btn-full">Create Account →</button>
            </form>
          )}
        </div>
      </div>
    </>
  );
}
