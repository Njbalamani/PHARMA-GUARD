import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { analyticsApi } from '../api/client';
import type { Dashboard } from '../api/types';
import { BarList, Donut, Gauge, TrendChart } from '../components/charts';
import {
  Badge,
  Button,
  Card,
  EmptyState,
  Icon,
  Notice,
  SectionHeader,
  Spinner,
  StatCard,
  errorMessage,
  formatDateTime,
  humanize
} from '../components/ui';

export function DashboardPage() {
  const [data, setData] = useState<Dashboard | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;
    analyticsApi
      .dashboard()
      .then((result) => active && setData(result))
      .catch((err) => active && setError(errorMessage(err)))
      .finally(() => active && setLoading(false));
    return () => {
      active = false;
    };
  }, []);

  if (loading) return <Spinner label="Assembling safety overview" />;
  if (error) return <Notice tone="danger" title="Unable to load dashboard">{error}</Notice>;
  if (!data) return <EmptyState title="No analytics available" />;

  return (
    <div className="page">
      <div className="page-hero">
        <div>
          <span className="eyebrow">Pharmacovigilance command center</span>
          <h1>Safety Overview</h1>
          <p>
            Live operational picture across adverse event intake, signal review, batch quality and
            regulatory commitments.
          </p>
        </div>
        <div className="hero-actions">
          <Link to="/cases">
            <Button variant="primary">
              <Icon name="plus" size={16} /> Review cases
            </Button>
          </Link>
          <Link to="/signals">
            <Button variant="secondary">
              <Icon name="radar" size={16} /> Signal queue
            </Button>
          </Link>
        </div>
      </div>

      <section className="stat-grid">
        <StatCard
          label="Total safety cases"
          value={data.totalCases}
          hint={`${data.openCases} open · ${data.seriousCases} serious`}
          icon="case"
          tone="teal"
        />
        <StatCard
          label="Active signals"
          value={data.openSignals}
          hint={`${data.totalSignals} total · ${data.aiGeneratedSignals} AI-assisted`}
          icon="radar"
          tone="gold"
        />
        <StatCard
          label="Batch records"
          value={data.totalBatches}
          hint={`${data.expiredBatches} expired · ${data.recalledBatches} recalled`}
          icon="boxes"
          tone="violet"
        />
        <StatCard
          label="Reports pending"
          value={data.reportsPending}
          hint={`${data.validatedInteractions} validated interaction records`}
          icon="file"
          tone="rose"
        />
      </section>

      <section className="dashboard-grid">
        <Card className="chart-card span-2">
          <SectionHeader
            title="Case intake trend"
            subtitle="Rolling 12-month view of received safety reports and seriousness mix"
            actions={<Badge tone="info">Last 12 months</Badge>}
          />
          <TrendChart data={data.monthlyTrend} />
        </Card>

        <Card className="chart-card">
          <SectionHeader title="Case severity" subtitle="Current distribution across the intake" />
          <Donut items={data.severityDistribution} centerLabel="Cases" />
        </Card>

        <Card className="chart-card">
          <SectionHeader title="Workflow status" subtitle="Where cases sit in the review lifecycle" />
          <BarList items={data.statusDistribution} tone="teal" />
        </Card>

        <Card className="chart-card">
          <SectionHeader title="Top reported reactions" subtitle="Most frequent event terms in the demo dataset" />
          <BarList items={data.topReactions} tone="gold" />
        </Card>

        <Card className="chart-card">
          <SectionHeader title="Batch quality posture" subtitle="Manufacturing and release status" />
          <BarList items={data.batchQuality} tone="violet" />
        </Card>

        <Card className="chart-card">
          <SectionHeader title="Processing efficiency" subtitle="Average case processing time" />
          <div className="gauge-block">
            <Gauge value={Math.min(data.avgCaseProcessingDays * 10, 100)} label="efficiency index" />
            <div>
              <strong className="big-number">{data.avgCaseProcessingDays.toFixed(1)} days</strong>
              <p className="muted">Average duration from receipt to closure across completed cases.</p>
              <div className="mini-facts">
                <div><span>Active drugs</span><strong>{data.activeDrugs}/{data.totalDrugs}</strong></div>
                <div><span>Open signals</span><strong>{data.openSignals}</strong></div>
              </div>
            </div>
          </div>
        </Card>
      </section>

      <section className="dashboard-lower">
        <Card>
          <SectionHeader
            title="Recent case activity"
            subtitle="Latest reports entering the safety workflow"
            actions={
              <Link to="/cases" className="text-link">
                View all <Icon name="arrow" size={14} />
              </Link>
            }
          />
          <div className="recent-list">
            {data.recentCases.map((item) => (
              <div className="recent-row" key={item.id}>
                <span className="recent-icon"><Icon name="case" size={16} /></span>
                <div className="recent-main">
                  <strong>{item.caseNumber}</strong>
                  <span>{item.drugName}</span>
                </div>
                <Badge status={item.severity} />
                <Badge status={item.status} />
                <span className="recent-time">{formatDateTime(item.createdAt)}</span>
              </div>
            ))}
            {!data.recentCases.length ? <EmptyState title="No recent cases" /> : null}
          </div>
        </Card>

        <Card>
          <SectionHeader title="Top products by case volume" subtitle="Products driving current safety workload" />
          <BarList
            items={data.topDrugs.map((item) => ({ name: item.name, value: item.cases }))}
            tone="teal"
          />
          <div className="divider" />
          <SectionHeader title="Manufacturer exposure" subtitle="Cases attributed to manufacturer" />
          <BarList
            items={data.manufacturerCases.map((item) => ({ name: item.name, value: item.cases }))}
            tone="gold"
          />
        </Card>
      </section>

      <Notice tone="warn" title="Decision-support transparency">
        {data.aiDisclaimer} {data.dataNote}
      </Notice>
    </div>
  );
}
