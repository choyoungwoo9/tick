import { useState } from 'react';
import { Filter } from 'lucide-react';
import { useBanking } from '../banking-context';
import { money, stockByCode } from '../mocks/data';
import { useOrders } from '../order-context';
import { EmptyState, Panel, SearchField, Stat, Tabs } from '../components/ui';
import { OrdersTable } from '../components/trading';

export default function Orders() {
  const { state, accountLoading } = useBanking();
  const { orders, loading } = useOrders();
  const account = state.accounts.find(item => item.id === state.selectedId);
  const [tab, setTab] = useState('orders');
  const [query, setQuery] = useState('');
  const normalizedQuery = query.trim().toLowerCase();
  const filtered = orders.filter(order =>
    order.orderId.includes(normalizedQuery) || order.symbol.includes(normalizedQuery) ||
    stockByCode(order.symbol).name.toLowerCase().includes(normalizedQuery));

  return <>
    <div className="page-heading">
      <div><div className="eyebrow">ORDER HISTORY</div><h1>주문 · 체결</h1><p>선택한 계좌의 매수 주문을 확인하세요.</p></div>
      {account && <span className="date-pill">{account.name} · {account.number}</span>}
    </div>
    <div className="stats-grid">
      <Stat label="진행 중인 주문" value={account && !loading ? <>{orders.length}<small>건</small></> : '—'} sub="접수 확정된 매수 주문" />
      <Stat label="체결 내역" value="—" sub="준비 중" />
      <Stat label="예약 현금" value={account && !accountLoading ? <>{money(account.reservedCash)}<small>원</small></> : '—'} sub="선택 계좌의 주문에 예약된 현금" />
      <Stat label="결과 확인 필요" value="—" sub="준비 중" />
    </div>
    <Panel>
      <div className="table-toolbar">
        <Tabs value={tab} onChange={setTab} items={[
          { value: 'orders', label: '주문 내역' },
          { value: 'fills', label: '체결 내역' },
          { value: 'assets', label: '자산 변동' },
        ]} />
        {tab === 'orders' && <SearchField value={query} onChange={setQuery} placeholder="종목명 또는 주문번호 검색" />}
      </div>
      {tab === 'orders' ? <>
        <div className="filter-bar"><Filter size={14} /><button aria-pressed="true" className="selected">접수 확정</button></div>
        <OrdersTable orders={filtered} />
      </> : <EmptyState title={tab === 'fills' ? '체결 기능은 준비 중이에요' : '체결에 따른 자산 변동은 준비 중이에요'}
        description="접수된 매수 주문은 주문 내역에서 확인할 수 있어요." />}
    </Panel>
  </>;
}
