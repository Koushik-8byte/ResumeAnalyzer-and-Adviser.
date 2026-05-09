import React, { useEffect, useState } from 'react';
import Navbar from '../components/Navbar';
import SkillChart from '../components/SkillChart';
import Loader from '../components/Loader';
import { adminAPI } from '../api';
import { extractScore } from '../utils/parseAI';

export default function AdminPage() {
  const [resumes, setResumes] = useState([]);
  const [loading, setLoading] = useState(true);
  const [search,  setSearch]  = useState('');

  useEffect(() => {
    adminAPI.getAllResumes()
      .then(res => setResumes(res.data.data || []))
      .catch(err => {
        if (err.response?.status === 403) {
          alert('Access denied. Admin only.');
        }
      })
      .finally(() => setLoading(false));
  }, []);

  const analyzed = resumes.filter(r => r.analysisResult);
  const scores   = analyzed.map(r => extractScore(r.analysisResult)).filter(s => s !== null);
  const avgScore = scores.length ? (scores.reduce((a,b) => a+b, 0) / scores.length).toFixed(1) : '--';

  const filtered = resumes.filter(r =>
    r.fileName?.toLowerCase().includes(search.toLowerCase()) ||
    r.targetRole?.toLowerCase().includes(search.toLowerCase())
  );

  return (
    <div className="page-wrapper">
      {loading && <Loader text="Loading admin data..." />}
      <Navbar />

      <main className="main-content">
        <div className="page-header">
          <h1 className="page-title">Admin Panel</h1>
          <p className="page-subtitle">Manage all users and resume analytics across the platform.</p>
        </div>

        {/* Stats */}
        <div className="stat-grid">
          <div className="stat-card">
            <div className="stat-value">{resumes.length}</div>
            <div className="stat-label">Total Resumes</div>
          </div>
          <div className="stat-card">
            <div className="stat-value">{analyzed.length}</div>
            <div className="stat-label">Analyzed</div>
          </div>
          <div className="stat-card">
            <div className="stat-value">{avgScore}</div>
            <div className="stat-label">Avg ATS Score</div>
          </div>
        </div>

        {/* Skill Chart */}
        <div className="card">
          <div className="card-title">Platform-wide Skill Frequency</div>
          <SkillChart resumes={analyzed} />
        </div>

        {/* Table */}
        <div className="card">
          <div style={{ display:'flex', justifyContent:'space-between', alignItems:'center', marginBottom:16 }}>
            <div className="card-title" style={{ marginBottom:0 }}>All Resume Records</div>
            <input className="form-input"
              style={{ width:240 }}
              type="text"
              placeholder="🔍 Search by filename or role..."
              value={search}
              onChange={e => setSearch(e.target.value)} />
          </div>

          <div style={{ overflowX:'auto' }}>
            <table className="admin-table">
              <thead>
                <tr>
                  <th>#</th>
                  <th>File Name</th>
                  <th>Target Role</th>
                  <th>ATS Score</th>
                  <th>Status</th>
                  <th>Uploaded</th>
                </tr>
              </thead>
              <tbody>
                {filtered.length === 0 ? (
                  <tr>
                    <td colSpan={6} style={{ textAlign:'center', color:'var(--text-dim)', padding:'28px' }}>
                      No records found.
                    </td>
                  </tr>
                ) : (
                  filtered.map((r, i) => {
                    const sc = extractScore(r.analysisResult);
                    return (
                      <tr key={r.id}>
                        <td style={{ color:'var(--text-dim)', fontFamily:'var(--mono)' }}>{i + 1}</td>
                        <td style={{ color:'var(--text)', fontWeight:500 }}>📄 {r.fileName}</td>
                        <td>{r.targetRole || '—'}</td>
                        <td>
                          {sc !== null
                            ? <span style={{
                                fontFamily:'var(--mono)', fontWeight:700,
                                color: sc >= 7 ? 'var(--green)' : sc >= 5 ? 'var(--yellow)' : 'var(--red)',
                              }}>{sc}/10</span>
                            : <span style={{ color:'var(--text-dim)' }}>—</span>
                          }
                        </td>
                        <td>
                          <span className={`badge ${r.analysisResult ? 'badge-success' : 'badge-warn'}`}>
                            {r.analysisResult ? '✅ Done' : '⏳ Pending'}
                          </span>
                        </td>
                        <td style={{ fontFamily:'var(--mono)', fontSize:'0.75rem' }}>{r.uploadedAt || '—'}</td>
                      </tr>
                    );
                  })
                )}
              </tbody>
            </table>
          </div>
        </div>
      </main>
    </div>
  );
}
