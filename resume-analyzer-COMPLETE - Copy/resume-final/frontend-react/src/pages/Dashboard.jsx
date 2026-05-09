import React, { useState, useEffect } from 'react';
import Navbar from '../components/Navbar';
import UploadArea from '../components/UploadArea';
import ScoreGauge from '../components/ScoreGauge';
import SkillChips from '../components/SkillChips';
import AdviceCards from '../components/AdviceCards';
import Loader from '../components/Loader';
import { resumeAPI } from '../api';
import { extractScore, extractSkills } from '../utils/parseAI';

export default function Dashboard() {
  const [resumes, setResumes]         = useState([]);
  const [selectedFile, setSelectedFile] = useState(null);
  const [loading, setLoading]         = useState(false);
  const [loaderText, setLoaderText]   = useState('');
  const [showModal, setShowModal]     = useState(false);
  const [targetRole, setTargetRole]   = useState('');
  const [analyzeId, setAnalyzeId]     = useState(null);
  const [activeResult, setActiveResult] = useState(null); // the resume being viewed
  const [activeTab, setActiveTab]     = useState('analysis');

  useEffect(() => { fetchResumes(); }, []);

  async function fetchResumes() {
    try {
      const res = await resumeAPI.getMyResumes();
      setResumes(res.data.data || []);
    } catch (err) {
      console.error(err);
    }
  }

  async function handleUpload() {
    if (!selectedFile) return;
    const formData = new FormData();
    formData.append('file', selectedFile);
    setLoaderText('Uploading resume to S3...');
    setLoading(true);
    try {
      await resumeAPI.upload(formData);
      setSelectedFile(null);
      fetchResumes();
    } catch (err) {
      alert(err.response?.data?.message || 'Upload failed.');
    } finally {
      setLoading(false);
    }
  }

  async function handleAnalyze() {
    if (!targetRole.trim()) { alert('Please enter a target role.'); return; }
    setShowModal(false);
    setLoaderText('AI is analyzing your resume...\nThe first Ollama run can take a few minutes while the model loads.');
    setLoading(true);
    try {
      const res = await resumeAPI.analyze(analyzeId, targetRole);
      const updated = res.data.data;
      setActiveResult(updated);
      setActiveTab('analysis');
      fetchResumes();
    } catch (err) {
      if (err.code === 'ECONNABORTED') {
        alert('The request timed out before Ollama finished. Please keep Ollama running and try again.');
      } else {
        alert(err.response?.data?.message || 'Analysis failed. Make sure Ollama is running.');
      }
    } finally {
      setLoading(false);
    }
  }

  async function handleDelete(id) {
    if (!window.confirm('Delete this resume? This cannot be undone.')) return;
    setLoaderText('Deleting...');
    setLoading(true);
    try {
      await resumeAPI.deleteResume(id);
      if (activeResult?.id === id) setActiveResult(null);
      fetchResumes();
    } catch (err) {
      alert('Delete failed.');
    } finally {
      setLoading(false);
    }
  }

  function openResult(resume) {
    setActiveResult(resume);
    setActiveTab('analysis');
    setTimeout(() => document.getElementById('results-section')?.scrollIntoView({ behavior: 'smooth' }), 100);
  }

  const score  = activeResult ? extractScore(activeResult.analysisResult) : null;
  const skills = activeResult
    ? extractSkills(
        `${activeResult.analysisResult || ''}\n${activeResult.adviceResult || ''}`,
        activeResult.targetRole || ''
      )
    : [];

  return (
    <div className="page-wrapper">
      {loading && <Loader text={loaderText} />}
      <Navbar />

      <main className="main-content">
        <div className="page-header">
          <h1 className="page-title">Dashboard</h1>
          <p className="page-subtitle">Upload your resume and get AI-powered analysis and career advice.</p>
        </div>

        {/* ── UPLOAD ── */}
        <div className="card">
          <div className="card-title">Upload Resume</div>
          <UploadArea onFileSelected={setSelectedFile} />
          {selectedFile && (
            <>
              <div className="selected-file-bar">
                📄 <strong>{selectedFile.name}</strong>
                &nbsp;·&nbsp; {(selectedFile.size / 1024).toFixed(1)} KB
              </div>
              <button className="btn btn-primary btn-full" onClick={handleUpload}>
                ⬆️ Upload to S3
              </button>
            </>
          )}
        </div>

        {/* ── RESUME LIST ── */}
        <div className="card">
          <div style={{ display:'flex', justifyContent:'space-between', alignItems:'center', marginBottom:'16px' }}>
            <div className="card-title" style={{ marginBottom:0 }}>My Resumes</div>
            <button className="btn btn-outline btn-sm" onClick={fetchResumes}>🔄 Refresh</button>
          </div>

          {resumes.length === 0 ? (
            <div className="empty-state">
              <span className="empty-state-icon">📋</span>
              <p className="empty-state-text">No resumes uploaded yet.</p>
            </div>
          ) : (
            <div className="resume-list">
              {resumes.map(r => (
                <div className="resume-item" key={r.id}>
                  <div>
                    <div className="resume-item-name">📄 {r.fileName}</div>
                    <div className="resume-item-meta">
                      Uploaded: {r.uploadedAt || 'N/A'}
                      {r.targetRole && <> &nbsp;·&nbsp; 🎯 {r.targetRole}</>}
                    </div>
                    <div style={{ marginTop:6 }}>
                      <span className={`badge ${r.analysisResult ? 'badge-success' : 'badge-warn'}`}>
                        {r.analysisResult ? '✅ Analyzed' : '⏳ Pending'}
                      </span>
                    </div>
                  </div>
                  <div className="resume-item-actions">
                    <button className="btn btn-success btn-sm"
                      onClick={() => { setAnalyzeId(r.id); setTargetRole(''); setShowModal(true); }}>
                      🎯 Analyze
                    </button>
                    {r.analysisResult && (
                      <button className="btn btn-outline btn-sm" onClick={() => openResult(r)}>
                        📊 View
                      </button>
                    )}
                    <button className="btn btn-danger btn-sm" onClick={() => handleDelete(r.id)}>
                      🗑️
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* ── RESULTS ── */}
        {activeResult && (
          <div id="results-section">

            {/* Score + Skills row */}
            <div className="card-grid">
              <div className="card">
                <div className="card-title">ATS Score</div>
                <ScoreGauge score={score} />
              </div>
              <div className="card">
                <div className="card-title">Detected Skills</div>
                <SkillChips skills={skills} />
              </div>
            </div>

            {/* Analysis / Advice tabs */}
            <div className="card">
              <div className="card-title">
                Results for: <span style={{ color:'var(--accent)' }}>{activeResult.targetRole}</span>
              </div>
              <div className="result-tabs">
                {['analysis','advice','raw'].map(t => (
                  <button key={t} className={`result-tab ${activeTab === t ? 'active' : ''}`}
                          onClick={() => setActiveTab(t)}>
                    {{ analysis:'📋 Analysis', advice:'🎯 Career Advice', raw:'📄 Raw Output' }[t]}
                  </button>
                ))}
              </div>

              {activeTab === 'analysis' && (
                <>
                  <AdviceCards text={activeResult.analysisResult} />
                </>
              )}
              {activeTab === 'advice' && (
                <>
                  <AdviceCards text={activeResult.adviceResult} />
                </>
              )}
              {activeTab === 'raw' && (
                <div>
                  <p style={{ fontSize:'0.75rem', color:'var(--text-muted)', marginBottom:10, fontFamily:'var(--mono)' }}>
                    — ANALYSIS OUTPUT —
                  </p>
                  <div className="raw-output">{activeResult.analysisResult}</div>
                  <p style={{ fontSize:'0.75rem', color:'var(--text-muted)', margin:'16px 0 10px', fontFamily:'var(--mono)' }}>
                    — ADVICE OUTPUT —
                  </p>
                  <div className="raw-output">{activeResult.adviceResult}</div>
                </div>
              )}
            </div>
          </div>
        )}
      </main>

      {/* ── ANALYZE MODAL ── */}
      {showModal && (
        <div className="modal-overlay" onClick={(e) => e.target === e.currentTarget && setShowModal(false)}>
          <div className="modal-box">
            <div className="modal-header">
              <span className="modal-title">🎯 Set Target Role</span>
              <button className="modal-close" onClick={() => setShowModal(false)}>×</button>
            </div>
            <p className="modal-desc">
              Enter the job role you are targeting. The AI will assess your resume's fit
              and provide a personalized learning path and career advice.
            </p>
            <div className="form-group">
              <label className="form-label">Target Job Role</label>
              <input className="form-input" type="text"
                placeholder="e.g. Java Developer, DevOps Engineer, Cloud Architect"
                value={targetRole}
                onChange={e => setTargetRole(e.target.value)}
                onKeyDown={e => e.key === 'Enter' && handleAnalyze()} />
            </div>
            <button className="btn btn-primary btn-full" onClick={handleAnalyze}>
              🤖 Analyze & Get Advice
            </button>
          </div>
        </div>
      )}
    </div>
  );
}
