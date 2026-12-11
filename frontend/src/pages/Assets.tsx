import { ArrowRight, Landmark, Wallet } from 'lucide-react';
import { useState } from 'react';
import { useBanking } from '../banking-context';
import { useOrders } from '../order-context';
import { useMock } from '../context';
import { holdings, money, reservedShares, stockByCode } from '../mocks/data';
import { Button, Change, Notice, Panel, Stat, StockIdentity, TableWrap, TextLink, ViewStateContent } from '../components/ui';
import { Sparkline } from '../components/charts';
import { OrdersTable } from '../components/trading';

export default function Assets(){
  const { orders: sampleOrders, view, setView, trade, navigate } = useMock();
  const { state, loading, accountLoading, error, reload } = useBanking();
  const { orders, accountRefreshError, retryAccount } = useOrders();
  const account = state.accounts.find(item => item.id === state.selectedId);
  const [range,setRange] = useState('1개월');
  const valuation = holdings.reduce((sum, holding) => sum + holding.quantity * stockByCode(holding.code).price, 0);
  const blockedCash = account?.balance ? account.reservedCash * 100 / account.balance : 0;
  const chart=range==='1주일'?[48,52,49,58,55,66,61,76,72,82]:range==='3개월'?[20,31,27,44,35,45,38,55,51,62,57,70,65,80]:[27,33,30,41,38,46,43,55,50,61,57,65,61,75,70,80];
  return <>
    <div className="page-heading"><div><div className="eyebrow">MY PORTFOLIO</div><h1>내 계좌</h1><p>자산부터 진행 중인 주문까지, 한눈에 확인하세요.</p></div><Button variant="primary" icon={<ArrowRight size={16}/>} onClick={()=>navigate('trade')}>주문하기</Button></div>
    {error || accountRefreshError ? <Notice tone="warning">{error ?? accountRefreshError} <Button onClick={error ? reload : retryAccount}>다시 불러오기</Button></Notice> : null}
    {!account && !loading && !error && <Notice>모의 계좌를 개설하면 보유 현금과 주문 가능 금액을 확인할 수 있어요. <Button onClick={() => navigate('accounts')}>계좌 관리</Button></Notice>}
    <div className="stats-grid">
      <Stat label="보유 현금" value={account && !accountLoading ? <>{money(account.balance)}<small>원</small></> : '—'} sub={account?.name} icon={<Landmark size={16} />}/>
      <Stat label="주문 가능 금액" value={account && !accountLoading ? <>{money(account.availableCash)}<small>원</small></> : '—'} sub="새 주문이나 출금에 쓸 수 있는 현금" icon={<Wallet size={16} />}/>
      <Stat label="주식 평가금액" value={<>{money(valuation)}<small>원</small></>} sub="보유 종목 예시"/>
      <Stat label="예약 현금" value={account && !accountLoading ? <>{money(account.reservedCash)}<small>원</small></> : '—'} sub="접수된 매수 주문에 예약된 현금"/>
    </div>
    <div className="overview-grid"><Panel title="자산 흐름" description="예시 차트" actions={<div className="segmented compact">{['1주일','1개월','3개월'].map(period => <button key={period} aria-pressed={range===period} className={range===period?'selected':''} onClick={()=>setRange(period)}>{period}</button>)}</div>}>
      <div className="chart-box"><Sparkline series={chart} large/><div className="chart-axis"><span>기간 시작</span><span>기간 중간</span><span>현재</span></div></div>
    </Panel><Panel title="현금 구성" actions={<TextLink onClick={() => navigate('accounts')}>계좌 관리</TextLink>}>
      <div className="allocation"><div className="allocation-ring" style={{ background: 'conic-gradient(var(--primary) ' + blockedCash + '%, var(--border) 0)' }}><div><span>보유 현금</span><strong>{account && !accountLoading ? money(Math.floor(account.balance / 10_000)) : '—'}<small>만 원</small></strong></div></div>
        <div className="allocation-legend"><div><span><i className="legend-dot green"/>예약 현금</span><strong>{account && !accountLoading ? money(account.reservedCash) + '원' : '—'}</strong></div><div><span><i className="legend-dot muted"/>주문 가능 금액</span><strong>{account && !accountLoading ? money(account.availableCash) + '원' : '—'}</strong></div></div></div>
      {account && <div className="account-strip"><span>{account.name}</span><span>{account.number}</span></div>}
    </Panel></div>
    <Panel title="보유 종목" description="보유 수량과 평가금액은 예시예요." actions={<span className="count">{holdings.length}종목</span>}>
      <ViewStateContent state={view} onRetry={()=>setView('normal')} emptyAction={<Button onClick={()=>navigate('trade')}>첫 주문 살펴보기</Button>}><TableWrap><table className="data-table"><thead><tr><th>종목</th><th className="number">보유 / 예약</th><th className="number">평균 매수가</th><th className="number">현재가</th><th className="number">평가금액</th><th className="number">평가손익</th><th><span className="sr-only">주문</span></th></tr></thead><tbody>{holdings.map(h=>{const stock=stockByCode(h.code),pnl=(stock.price-h.average)*h.quantity;return <tr key={h.code}><td><StockIdentity stock={stock}/></td><td className="number">{h.quantity}주<small className="cell-sub">예약 {reservedShares(sampleOrders,h.code)}주</small></td><td className="number">{money(h.average)}원</td><td className="number">{money(stock.price)}원</td><td className="number emphasis">{money(stock.price*h.quantity)}원</td><td className="number"><span className={pnl>=0?'up':'down'}>{pnl>=0?'+':''}{money(pnl)}원</span><small className={`cell-sub ${pnl>=0?'up':'down'}`}>{pnl>=0?'+':''}{((stock.price/h.average-1)*100).toFixed(2)}%</small></td><td className="row-actions"><Button size="sm" onClick={()=>trade(h.code)}>주문</Button></td></tr>})}</tbody></table></TableWrap></ViewStateContent>
    </Panel>
    <Panel title="최근 주문" actions={<TextLink onClick={()=>navigate('orders')}>전체 내역</TextLink>}><OrdersTable orders={orders.slice(0,3)} compact/></Panel>
  </>;
}
