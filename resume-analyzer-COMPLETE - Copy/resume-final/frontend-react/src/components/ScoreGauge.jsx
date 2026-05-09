import React from 'react';

/**
 * SVG semi-circle gauge for ATS score (0–10)
 */
export default function ScoreGauge({ score }) {
  const safeScore = score ?? 0;
  const pct = Math.min(safeScore / 10, 1);

  // Arc parameters
  const cx = 100, cy = 100, r = 72;
  const startAngle = -180;
  const totalDeg = 180;
  const endDeg = startAngle + totalDeg * pct;

  function polarToXY(deg, radius) {
    const rad = (deg * Math.PI) / 180;
    return { x: cx + radius * Math.cos(rad), y: cy + radius * Math.sin(rad) };
  }

  const start = polarToXY(startAngle, r);
  const end   = polarToXY(endDeg, r);
  const largeArc = pct > 0.5 ? 1 : 0;

  const trackPath  = `M ${polarToXY(startAngle,r).x} ${polarToXY(startAngle,r).y} A ${r} ${r} 0 1 1 ${polarToXY(startAngle + totalDeg,r).x} ${polarToXY(startAngle+totalDeg,r).y}`;
  const valuePath  = pct === 0 ? '' : `M ${start.x} ${start.y} A ${r} ${r} 0 ${largeArc} 1 ${end.x} ${end.y}`;

  const color = safeScore >= 7 ? '#00e5a0' : safeScore >= 5 ? '#ffd166' : '#ff5c7c';
  const colorClass = safeScore >= 7 ? 'high' : safeScore >= 5 ? 'medium' : 'low';

  const ticks = [0,2,4,6,8,10];

  return (
    <div className="gauge-wrapper">
      <svg viewBox="0 0 200 115" width="220" height="120" aria-label={`Score: ${safeScore} out of 10`}>
        {/* Track */}
        <path d={trackPath} fill="none" stroke="#1e2f45" strokeWidth="12" strokeLinecap="round"/>
        {/* Value arc */}
        {pct > 0 && (
          <path d={valuePath} fill="none" stroke={color} strokeWidth="12"
                strokeLinecap="round"
                style={{ filter: `drop-shadow(0 0 6px ${color}88)` }}/>
        )}
        {/* Tick labels */}
        {ticks.map(t => {
          const deg = startAngle + (t / 10) * totalDeg;
          const pos = polarToXY(deg, r + 18);
          return (
            <text key={t} x={pos.x} y={pos.y} textAnchor="middle" dominantBaseline="middle"
                  fontSize="9" fill="#3a5570" fontFamily="Space Mono, monospace">
              {t}
            </text>
          );
        })}
      </svg>
      <div className={`gauge-score ${colorClass}`}>
        {score !== null ? `${safeScore.toFixed(1)}` : '--'}
        <span style={{ fontSize:'1rem', color:'var(--text-muted)' }}>/10</span>
      </div>
      <div className="gauge-sublabel">ATS Compatibility Score</div>
    </div>
  );
}
