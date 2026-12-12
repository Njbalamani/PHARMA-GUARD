import type { MonthlyPoint, NameValue } from '../api/types';

function extent(values: number[], minFallback = 0): { min: number; max: number } {
  const max = Math.max(...values, 1);
  return { min: minFallback, max };
}

export function TrendChart({ data }: { data: MonthlyPoint[] }) {
  const width = 760;
  const height = 250;
  const padding = { top: 18, right: 22, bottom: 34, left: 38 };
  const innerW = width - padding.left - padding.right;
  const innerH = height - padding.top - padding.bottom;
  const max = Math.max(...data.map((point) => Math.max(point.cases, point.serious)), 1);
  const x = (index: number) => padding.left + (data.length <= 1 ? innerW / 2 : (index / (data.length - 1)) * innerW);
  const y = (value: number) => padding.top + innerH - (value / max) * innerH;

  const casePoints = data.map((point, index) => [x(index), y(point.cases)] as const);
  const seriousPoints = data.map((point, index) => [x(index), y(point.serious)] as const);
  const line = (points: readonly (readonly [number, number])[]) =>
    points.map(([px, py], index) => `${index === 0 ? 'M' : 'L'}${px.toFixed(1)},${py.toFixed(1)}`).join(' ');
  const area = `${line(casePoints)} L${x(data.length - 1).toFixed(1)},${(padding.top + innerH).toFixed(1)} L${x(0).toFixed(1)},${(padding.top + innerH).toFixed(1)} Z`;

  const grid = [0, 0.25, 0.5, 0.75, 1].map((ratio) => padding.top + innerH * ratio);

  return (
    <div className="chart-wrap">
      <div className="chart-legend">
        <span><i className="legend-dot teal" />Cases received</span>
        <span><i className="legend-dot gold" />Serious cases</span>
      </div>
      <svg viewBox={`0 0 ${width} ${height}`} className="trend-chart" role="img" aria-label="Monthly case trend">
        <defs>
          <linearGradient id="caseArea" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stopColor="#33e0c4" stopOpacity="0.28" />
            <stop offset="100%" stopColor="#33e0c4" stopOpacity="0" />
          </linearGradient>
        </defs>
        {grid.map((gy, index) => (
          <g key={index}>
            <line x1={padding.left} x2={width - padding.right} y1={gy} y2={gy} className="chart-grid" />
            <text x={padding.left - 10} y={gy + 4} textAnchor="end" className="chart-axis">
              {Math.round(max - (max * index) / 4)}
            </text>
          </g>
        ))}
        <path d={area} fill="url(#caseArea)" />
        <path d={line(casePoints)} className="line-cases" />
        <path d={line(seriousPoints)} className="line-serious" />
        {data.map((point, index) => (
          <g key={point.period}>
            <circle cx={x(index)} cy={y(point.cases)} r="2.6" className="dot-cases" />
            <circle cx={x(index)} cy={y(point.serious)} r="2.2" className="dot-serious" />
            {index % 2 === 0 || index === data.length - 1 ? (
              <text x={x(index)} y={height - 10} textAnchor="middle" className="chart-axis">
                {point.period.slice(0, 3)}
              </text>
            ) : null}
          </g>
        ))}
      </svg>
    </div>
  );
}

export function BarList({ items, tone = 'teal', empty = 'No data' }: { items: NameValue[]; tone?: 'teal' | 'gold' | 'violet'; empty?: string }) {
  const { max } = extent(items.map((item) => item.value));
  if (!items.length) return <p className="muted">{empty}</p>;
  return (
    <div className="bar-list">
      {items.map((item) => (
        <div className="bar-row" key={item.name}>
          <div className="bar-label">
            <span title={item.name}>{item.name}</span>
            <strong>{item.value}</strong>
          </div>
          <div className="bar-track">
            <div
              className={`bar-fill bar-${tone}`}
              style={{ width: `${Math.max((item.value / max) * 100, item.value > 0 ? 4 : 0)}%` }}
            />
          </div>
        </div>
      ))}
    </div>
  );
}

const DONUT_COLORS = ['#33e0c4', '#e8b45a', '#8d7bff', '#f07094', '#6aa8ff', '#7ad69a'];

export function Donut({ items, centerLabel }: { items: NameValue[]; centerLabel?: string }) {
  const total = items.reduce((sum, item) => sum + item.value, 0);
  if (!total) return <p className="muted">No data available</p>;
  let cursor = 0;
  const stops = items.map((item, index) => {
    const start = (cursor / total) * 100;
    cursor += item.value;
    const end = (cursor / total) * 100;
    return `${DONUT_COLORS[index % DONUT_COLORS.length]} ${start}% ${end}%`;
  });
  return (
    <div className="donut-wrap">
      <div
        className="donut"
        style={{ background: `conic-gradient(${stops.join(', ')})` }}
        role="img"
        aria-label="Distribution"
      >
        <div className="donut-center">
          <strong>{total}</strong>
          <span>{centerLabel ?? 'Total'}</span>
        </div>
      </div>
      <div className="donut-legend">
        {items.map((item, index) => (
          <div key={item.name}>
            <i style={{ background: DONUT_COLORS[index % DONUT_COLORS.length] }} />
            <span>{item.name}</span>
            <strong>{item.value}</strong>
          </div>
        ))}
      </div>
    </div>
  );
}

export function Gauge({ value, label }: { value: number; label: string }) {
  const clamped = Math.max(0, Math.min(100, value));
  return (
    <div className="gauge">
      <svg viewBox="0 0 120 70" aria-hidden>
        <path d="M10 60 A50 50 0 0 1 110 60" className="gauge-track" />
        <path
          d="M10 60 A50 50 0 0 1 110 60"
          className="gauge-fill"
          style={{ strokeDasharray: `${(clamped / 100) * 157} 157` }}
        />
      </svg>
      <strong>{value.toFixed(1)}</strong>
      <span>{label}</span>
    </div>
  );
}
