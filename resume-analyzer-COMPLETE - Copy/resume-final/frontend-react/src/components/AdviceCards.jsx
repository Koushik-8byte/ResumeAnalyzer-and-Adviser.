import React from 'react';
import { parseSections } from '../utils/parseAI';

const SECTION_ICONS = {
  'Role Fit': '🎯',
  'Skill Gap': '🔍',
  'Learning Path': '📚',
  'Project': '🛠️',
  'Interview': '💬',
  'Resume Improvement': '✏️',
  'Job Search': '🔎',
  'Strength': '💪',
  'Improvement': '📈',
  'Analysis': '📋',
};

function getIcon(title) {
  for (const [key, icon] of Object.entries(SECTION_ICONS)) {
    if (title.toLowerCase().includes(key.toLowerCase())) return icon;
  }
  return '📌';
}

export default function AdviceCards({ text }) {
  const sections = parseSections(text);

  if (!sections.length) {
    return <p style={{ color:'var(--text-muted)', fontSize:'0.85rem' }}>No advice available.</p>;
  }

  return (
    <div className="advice-grid">
      {sections.map((sec, i) => (
        <div className="advice-card" key={i}>
          <span className="advice-card-icon">{getIcon(sec.title)}</span>
          <div className="advice-card-title">{sec.title}</div>
          <div className="advice-card-body">{sec.content.trim()}</div>
        </div>
      ))}
    </div>
  );
}
