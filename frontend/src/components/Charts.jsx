import { useState } from 'react'
import { compactMoney, formatDate, money } from '../utils/format.js'

export function CashFlowChart({ data = [] }) {
  const [hoverIndex, setHoverIndex] = useState(null)
  if (!data.length) return null
  const max = Math.max(100, ...data.flatMap((d) => [d.income, d.expenses]))
  const width = 640
  const height = 220
  const padL = 56
  const padR = 16
  const padT = 18
  const padB = 34
  const plotW = width - padL - padR
  const plotH = height - padT - padB
  const stepX = plotW / data.length
  const barW = Math.min(20, Math.max(8, stepX * 0.28))

  const ticks = [0, 0.25, 0.5, 0.75, 1]
  const hovered = hoverIndex !== null ? data[hoverIndex] : null

  return (
    <div className="chart-shell">
      <div className="chart-legend-bar">
        <span><i className="dot-accent-2" /> Income</span>
        <span><i className="dot-primary" /> Expenses</span>
        {hovered && (
          <span className="chart-hover-readout tabular">
            <strong>{hovered.label}:</strong> In {money(hovered.income)} · Out {money(hovered.expenses)}
          </span>
        )}
      </div>
      <svg className="svg-chart" viewBox={`0 0 ${width} ${height}`} role="img" aria-label="Monthly income and expenses chart">
        {ticks.map((t) => {
          const y = padT + plotH * (1 - t)
          return (
            <g key={t}>
              <line x1={padL} y1={y} x2={width - padR} y2={y} className="chart-grid-line" />
              <text x={padL - 8} y={y + 4} textAnchor="end" className="chart-axis-text">
                {compactMoney(max * t)}
              </text>
            </g>
          )
        })}
        {data.map((d, idx) => {
          const cx = padL + stepX * idx + stepX / 2
          const inH = d.income ? Math.max(3, (d.income / max) * plotH) : 0
          const outH = d.expenses ? Math.max(3, (d.expenses / max) * plotH) : 0
          const active = hoverIndex === idx
          return (
            <g
              key={d.label}
              onMouseEnter={() => setHoverIndex(idx)}
              onMouseLeave={() => setHoverIndex(null)}
              className="chart-col-group"
            >
              <rect
                x={padL + stepX * idx}
                y={padT}
                width={stepX}
                height={plotH}
                rx="8"
                className={`chart-hover-band${active ? ' is-active' : ''}`}
              />
              <rect
                x={cx - barW - 2}
                y={padT + plotH - inH}
                width={barW}
                height={inH}
                rx="4"
                className="bar-income"
              >
                <title>{d.label} income: {money(d.income)}</title>
              </rect>
              <rect
                x={cx + 2}
                y={padT + plotH - outH}
                width={barW}
                height={outH}
                rx="4"
                className="bar-expense"
              >
                <title>{d.label} expenses: {money(d.expenses)}</title>
              </rect>
              <text x={cx} y={height - 10} textAnchor="middle" className="chart-axis-text">
                {d.label}
              </text>
            </g>
          )
        })}
      </svg>
    </div>
  )
}

export function AdminActivityChart({ data = [] }) {
  const [hoverIndex, setHoverIndex] = useState(null)
  if (!data.length) return null
  const max = Math.max(100, ...data.flatMap((d) => [Number(d.deposits || 0), Number(d.withdrawals || 0), Number(d.transfers || 0)]))
  const width = 660
  const height = 225
  const padL = 56
  const padR = 18
  const padT = 18
  const padB = 34
  const plotW = width - padL - padR
  const plotH = height - padT - padB
  const xFor = (i) => (data.length === 1 ? padL + plotW / 2 : padL + (i * plotW) / (data.length - 1))
  const yFor = (val) => padT + plotH - (Number(val || 0) / max) * plotH
  const polyline = (key) => data.map((d, i) => `${xFor(i)},${yFor(d[key])}`).join(' ')
  const ticks = [0, 0.25, 0.5, 0.75, 1]
  const hovered = hoverIndex !== null ? data[hoverIndex] : null
  const labelStep = Math.max(1, Math.ceil(data.length / 7))

  return (
    <div className="chart-shell">
      <div className="chart-legend-bar">
        <span><i className="dot-success" /> Deposits</span>
        <span><i className="dot-secondary" /> Transfers</span>
        <span><i className="dot-primary" /> Withdrawals</span>
        {hovered && (
          <span className="chart-hover-readout tabular">
            <strong>{formatDate(hovered.date)}:</strong> D {money(hovered.deposits)} · W {money(hovered.withdrawals)} · T {money(hovered.transfers)}
          </span>
        )}
      </div>
      <svg className="svg-chart" viewBox={`0 0 ${width} ${height}`} role="img" aria-label="Daily bank activity chart">
        {ticks.map((t) => {
          const y = padT + plotH * (1 - t)
          return (
            <g key={t}>
              <line x1={padL} y1={y} x2={width - padR} y2={y} className="chart-grid-line" />
              <text x={padL - 8} y={y + 4} textAnchor="end" className="chart-axis-text">
                {compactMoney(max * t)}
              </text>
            </g>
          )
        })}
        {data.length > 1 && (
          <>
            <polyline points={polyline('deposits')} className="line-deposits" />
            <polyline points={polyline('transfers')} className="line-transfers" />
            <polyline points={polyline('withdrawals')} className="line-withdrawals" />
          </>
        )}
        {data.map((d, i) => {
          const cx = xFor(i)
          const showLabel = i % labelStep === 0 || i === data.length - 1
          return (
            <g
              key={d.date}
              onMouseEnter={() => setHoverIndex(i)}
              onMouseLeave={() => setHoverIndex(null)}
            >
              <circle cx={cx} cy={yFor(d.deposits)} r={hoverIndex === i ? 5 : 3.5} className="pt-deposits">
                <title>{d.date} Deposits: {money(d.deposits)}</title>
              </circle>
              <circle cx={cx} cy={yFor(d.transfers)} r={hoverIndex === i ? 5 : 3.5} className="pt-transfers">
                <title>{d.date} Transfers: {money(d.transfers)}</title>
              </circle>
              <circle cx={cx} cy={yFor(d.withdrawals)} r={hoverIndex === i ? 5 : 3.5} className="pt-withdrawals">
                <title>{d.date} Withdrawals: {money(d.withdrawals)}</title>
              </circle>
              {showLabel && (
                <text x={cx} y={height - 10} textAnchor="middle" className="chart-axis-text">
                  {new Date(`${d.date}T12:00:00`).toLocaleDateString('en-IN', { day: 'numeric', month: 'short' })}
                </text>
              )}
            </g>
          )
        })}
      </svg>
    </div>
  )
}

export function VolumeDonutChart({ deposits = 0, withdrawals = 0, transfers = 0 }) {
  const d = Number(deposits || 0)
  const w = Number(withdrawals || 0)
  const t = Number(transfers || 0)
  const total = d + w + t
  const r = 64
  const c = 2 * Math.PI * r

  const seg = (val) => (total > 0 ? (val / total) * c : 0)
  const dLen = seg(d)
  const wLen = seg(w)
  const tLen = seg(t)

  return (
    <div className="donut-layout">
      <div className="donut-svg-wrap">
        <svg viewBox="0 0 170 170" className="donut-svg" role="img" aria-label="Transaction volume breakdown">
          <circle cx="85" cy="85" r={r} className="donut-track" />
          {total > 0 && (
            <>
              <circle
                cx="85"
                cy="85"
                r={r}
                className="donut-seg seg-deposits"
                strokeDasharray={`${dLen} ${c}`}
                strokeDashoffset={0}
              />
              <circle
                cx="85"
                cy="85"
                r={r}
                className="donut-seg seg-transfers"
                strokeDasharray={`${tLen} ${c}`}
                strokeDashoffset={-dLen}
              />
              <circle
                cx="85"
                cy="85"
                r={r}
                className="donut-seg seg-withdrawals"
                strokeDasharray={`${wLen} ${c}`}
                strokeDashoffset={-(dLen + tLen)}
              />
            </>
          )}
        </svg>
        <div className="donut-center">
          <small>Total volume</small>
          <strong className="tabular">{compactMoney(total)}</strong>
        </div>
      </div>
      <div className="donut-legend">
        <div>
          <i className="dot-success" />
          <span>Deposits<small className="tabular">{money(d)}</small></span>
          <b className="tabular">{total ? ((d / total) * 100).toFixed(1) : '0.0'}%</b>
        </div>
        <div>
          <i className="dot-secondary" />
          <span>Transfers<small className="tabular">{money(t)}</small></span>
          <b className="tabular">{total ? ((t / total) * 100).toFixed(1) : '0.0'}%</b>
        </div>
        <div>
          <i className="dot-primary" />
          <span>Withdrawals<small className="tabular">{money(w)}</small></span>
          <b className="tabular">{total ? ((w / total) * 100).toFixed(1) : '0.0'}%</b>
        </div>
      </div>
    </div>
  )
}
