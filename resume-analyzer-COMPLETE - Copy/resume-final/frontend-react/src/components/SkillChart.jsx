import React from 'react';
import {
  BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, Cell
} from 'recharts';
import { extractSkills } from '../utils/parseAI';

const COLORS = ['#00d4ff','#00e5a0','#a78bfa','#ffd166','#ff5c7c','#38bdf8'];

/**
 * Builds skill frequency from a list of resume objects.
 * Each resume has analysisResult + adviceResult text.
 */
function buildFrequency(resumes) {
  const freq = {};
  for (const r of resumes) {
    const text = `${r.analysisResult || ''}\n${r.adviceResult || ''}`;
    const skills = extractSkills(text, r.targetRole || '');
    for (const s of skills) {
      freq[s] = (freq[s] || 0) + 1;
    }
  }
  return Object.entries(freq)
    .sort((a, b) => b[1] - a[1])
    .slice(0, 10)
    .map(([skill, count]) => ({ skill, count }));
}

const CustomTooltip = ({ active, payload }) => {
  if (active && payload?.length) {
    return (
      <div style={{
        background:'var(--surface2)', border:'1px solid var(--border2)',
        borderRadius:'8px', padding:'10px 14px', fontSize:'0.8rem',
        fontFamily:'var(--mono)', color:'var(--accent)',
      }}>
        {payload[0].payload.skill}: <strong>{payload[0].value}×</strong>
      </div>
    );
  }
  return null;
};

export default function SkillChart({ resumes }) {
  const data = buildFrequency(resumes || []);

  if (!data.length) {
    return (
      <div className="empty-state">
        <span className="empty-state-icon">📊</span>
        <p className="empty-state-text">Analyze at least one resume to see skill frequency.</p>
      </div>
    );
  }

  return (
    <ResponsiveContainer width="100%" height={220}>
      <BarChart data={data} margin={{ top: 4, right: 10, left: -20, bottom: 0 }}>
        <XAxis
          dataKey="skill"
          tick={{ fill:'#5a7a96', fontSize:11, fontFamily:'Space Mono, monospace' }}
          axisLine={false}
          tickLine={false}
        />
        <YAxis
          tick={{ fill:'#5a7a96', fontSize:11, fontFamily:'Space Mono, monospace' }}
          axisLine={false}
          tickLine={false}
          allowDecimals={false}
        />
        <Tooltip content={<CustomTooltip />} cursor={{ fill:'rgba(0,212,255,0.05)' }} />
        <Bar dataKey="count" radius={[4,4,0,0]}>
          {data.map((_, i) => (
            <Cell key={i} fill={COLORS[i % COLORS.length]}
                  style={{ filter:`drop-shadow(0 0 4px ${COLORS[i % COLORS.length]}66)` }} />
          ))}
        </Bar>
      </BarChart>
    </ResponsiveContainer>
  );
}
