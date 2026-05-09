import React from 'react';

const ICONS = {
  Java: '☕', Python: '🐍', JavaScript: '🟨', TypeScript: '🔷',
  React: '⚛️', Docker: '🐳', Kubernetes: '☸️', AWS: '☁️', Git: '🔀',
  PostgreSQL: '🐘', MongoDB: '🍃', Redis: '⚡', 'Spring Boot': '🌿',
};

export default function SkillChips({ skills, label = 'Detected Skills' }) {
  if (!skills || skills.length === 0) {
    return (
      <div>
        <p style={{ fontSize:'0.82rem', color:'var(--text-dim)' }}>No skills detected.</p>
      </div>
    );
  }

  return (
    <div>
      <p style={{ fontSize:'0.75rem', color:'var(--text-muted)', marginBottom:'10px', fontFamily:'var(--mono)', letterSpacing:'0.5px' }}>
        {label} · {skills.length} found
      </p>
      <div className="skill-chips">
        {skills.map((skill) => (
          <span key={skill} className="chip chip-found" title={skill}>
            {ICONS[skill] ? `${ICONS[skill]} ` : ''}{skill}
          </span>
        ))}
      </div>
    </div>
  );
}
