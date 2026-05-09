import React, { useState, useEffect } from 'react';
import Navbar from '../components/Navbar';
import SkillChart from '../components/SkillChart';
import SkillChips from '../components/SkillChips';
import AdviceCards from '../components/AdviceCards';
import ScoreGauge from '../components/ScoreGauge';
import Loader from '../components/Loader';
import { resumeAPI } from '../api';
import { extractScore, extractSkills } from '../utils/parseAI';

export default function HistoryPage() {
  const [resumes, setResumes]       = useState([]);
  const [loading, setLoading]       = useState(true);
  const [selected, setSelected]     = useState(null);
  const [activeTab, setActiveTab]   = useState('analysis');

  useEffect(() => {
    resumeAPI.getMyResumes()
      .then(res => {
        const all = (res.data.data || []).filter(r => r.analysisResult);
        setResumes(all);
        if (all.length > 0) setSelected(all[0]);
      })
      .catch(console.error)
      .finally(() => setLoading(false));
  }, []);

  const score  = selected ? extractScore(selected.analysisResult) : null;
  const skills = selected
    ? extractSkills(
        `${selected.analysisResult || ''}\n${selected.adviceResult || ''}`,
        selected.targetRole || ''
      )
    : [];

  return (
    <div className="page-wrapper">
      {loading && <Loader text="Loading history..." />}
      <Navbar />

      <main className="main-content">
        <div className="page-header">
          <h1 className="page-title">History</h1>
          <p className="page-subtitle">Review all your past resume analyses and track skill trends.</p>
        </div>

        {/* Skill Frequency Chart */}
        <div className="card">
          <div className="card-title">Skill Frequency Across All Analyses</div>
          <SkillChart resumes={resumes} />
        </div>

        {resumes.length === 0 ? (
          <div className="card">
            <div className="empty-state">
              <span className="empty-state-icon">🗂️</span>
              <p className="empty-state-text">No analyzed resumes yet. Go to Dashboard to upload and analyze your first resume.</p>
            </div>
          </div>
        ) : (
          <div className="card-grid" style={{ alignItems:'start' }}>

            {/* Left: list */}
            <div>
              <div className="card" style={{ padding:0, overflow:'hidden' }}>
                <div style={{ padding:'16px 20px', borderBottom:'1px solid var(--border)' }}>
                  <div className="card-title" style={{ marginBottom:0 }}>
                    All Analyses · {resumes.length}
                  </div>
                </div>
                <div style={{ maxHeight:'520px', overflowY:'auto' }}>
                  {resumes.map(r => {
                    const sc = extractScore(r.analysisResult);
                    const isActive = selected?.id === r.id;
                    return (
                      <div key={r.id}
                        onClick={() => { setSelected(r); setActiveTab('analysis'); }}
                        style={{
                          padding:'14px 20px',
                          borderBottom:'1px solid var(--border)',
                          cursor:'pointer',
                          background: isActive ? 'var(--surface2)' : 'transparent',
                          borderLeft: isActive ? '3px solid var(--accent)' : '3px solid transparent',
                          transition:'all 0.15s',
                        }}>
                        <div style={{ fontSize:'0.88rem', fontWeight:600, color:'var(--text)', marginBottom:4 }}>
                          📄 {r.fileName}
                        </div>
                        <div style={{ fontSize:'0.75rem', color:'var(--text-muted)', fontFamily:'var(--mono)', marginBottom:6 }}>
                          {r.uploadedAt} &nbsp;·&nbsp; 🎯 {r.targetRole || 'N/A'}
                        </div>
                        {sc !== null && (
                          <span style={{
                            fontSize:'0.72rem', fontFamily:'var(--mono)',
                            color: sc >= 7 ? 'var(--green)' : sc >= 5 ? 'var(--yellow)' : 'var(--red)',
                            fontWeight:700,
                          }}>
                            ▸ ATS {sc}/10
                          </span>
                        )}
                      </div>
                    );
                  })}
                </div>
              </div>
            </div>

            {/* Right: detail */}
            {selected && (
              <div>
                {/* Score + Skills */}
                <div className="card">
                  <div className="card-title">Score & Skills</div>
                  <ScoreGauge score={score} />
                  <div style={{ marginTop:20 }}>
                    <SkillChips skills={skills} />
                  </div>
                </div>

                {/* Results */}
                <div className="card">
                  <div className="card-title">
                    {selected.targetRole || 'Analysis'} Results
                  </div>
                  <div className="result-tabs">
                    {['analysis','advice','raw'].map(t => (
                      <button key={t} className={`result-tab ${activeTab === t ? 'active' : ''}`}
                              onClick={() => setActiveTab(t)}>
                        {{ analysis:'📋 Analysis', advice:'🎯 Advice', raw:'📄 Raw' }[t]}
                      </button>
                    ))}
                  </div>

                  {activeTab === 'analysis' && (
                    <>
                      <AdviceCards text={selected.analysisResult} />
                    </>
                  )}
                  {activeTab === 'advice'   && (
                    <>
                      <AdviceCards text={selected.adviceResult} />
                    </>
                  )}
                  {activeTab === 'raw'      && (
                    <>
                      <div className="raw-output">{selected.analysisResult}</div>
                      <div className="raw-output" style={{ marginTop:12 }}>{selected.adviceResult}</div>
                    </>
                  )}
                </div>
              </div>
            )}
          </div>
        )}
      </main>
    </div>
  );
}
