import { ArrowRight, Info, Minus, Plus } from 'lucide-react';
import { useEffect, useState, type FormEvent } from 'react';
import { AccountApiError, type BuyOrderRequest } from '../api/account-api';
import { useBanking } from '../banking-context';
import { estimateBuyOrder, maxBuyQuantity, positiveInteger, stepPrice } from '../buy-order-model';
import { useMock } from '../context';
import { money, stockByCode, stocks } from '../mocks/data';
import { useOrders } from '../order-context';
import { Badge, Button, Change, Modal, Notice, Panel, StockIdentity, Tabs } from '../components/ui';
import { Sparkline } from '../components/charts';
import { OrdersTable } from '../components/trading';

const supportedSymbols = new Set(['005930', '000660', '035420']);

export default function Trade(){
  const { code, setCode, notify, connection, navigate } = useMock();
  const { state, selectAccount, loading, accountLoading, error: accountError, reload } = useBanking();
  const { orders, submit, submitting, accountRefreshError, retryAccount } = useOrders();
  const account = state.accounts.find(item => item.id === state.selectedId);
  const stock = stockByCode(code);
  const [priceInput, setPrice] = useState(String(stock.price));
  const [quantityInput, setQuantity] = useState('1');
  const [range, setRange] = useState('day');
  const [draft, setDraft] = useState<(BuyOrderRequest & { accountId: string }) | null>(null);
  const [error, setError] = useState('');
  useEffect(() => { setPrice(String(stock.price)); setQuantity('1'); setError(''); }, [stock.code, stock.price]);

  const price = positiveInteger(priceInput);
  const quantity = positiveInteger(quantityInput);
  const estimate = price !== null && quantity !== null ? estimateBuyOrder(price, quantity) : null;
  const maxQuantity = account && price !== null ? maxBuyQuantity(price, BigInt(account.availableCash)) : 0n;
  const canOrder = !!account && supportedSymbols.has(code) && !loading && !accountLoading && !submitting;
  const confirmation = draft?.accountId === account?.id ? draft : null;
  const confirmationEstimate = confirmation ? estimateBuyOrder(BigInt(confirmation.limitPrice), BigInt(confirmation.quantity)) : null;

  const confirmOrder = (event: FormEvent) => {
    event.preventDefault();
    if (!account || !canOrder) return;
    if (price === null || quantity === null) {
      setError('가격과 수량을 1 이상의 정수로 입력해 주세요.');
      return;
    }
    setError('');
    setDraft({ accountId: account.id, symbol: code, limitPrice: String(price), quantity: String(quantity) });
  };

  const complete = async () => {
    if (!confirmation || submitting) return;
    const { accountId, ...order } = confirmation;
    setDraft(null);
    try {
      if (await submit(accountId, order)) notify('매수 주문이 접수됐어요.');
    } catch (failure) {
      setError(failure instanceof AccountApiError && failure.code === 'NETWORK_ERROR'
        ? '접수 여부를 확인할 수 없어요. 다시 제출하기 전에 주문 내역을 확인해 주세요.'
        : failure instanceof Error ? failure.message : '주문을 처리하지 못했어요.');
    }
  };
  return <>
    <div className="page-heading"><div><div className="eyebrow">PLACE AN ORDER</div><h1>주문하기</h1><p>시세를 살펴보고 지정가 주문을 입력하세요.</p></div><Badge>모의 시장</Badge></div>
    <div className="stock-quick-list">{stocks.slice(0,4).map(s=><button key={s.code} className={code===s.code?'selected':''} onClick={()=>setCode(s.code)}><StockIdentity stock={s} compact/><span>{money(s.price)}</span><Change value={s.change}/></button>)}</div>
    {connection!=='connected'&&<Notice tone="warning">시세 연결이 지연되고 있어요. 표시 가격이 최신이 아닐 수 있으니 주문 가격을 직접 확인해 주세요.</Notice>}
    <div className="trade-layout"><div className="trade-main">
      <Panel className="quote-panel"><div className="quote-header"><div><StockIdentity stock={stock}/><div className="quote-price">{money(stock.price)}<small>원</small></div><div className="quote-change"><Change value={stock.change}/><span>전일 대비 · 예시</span></div></div><div className="quote-meta"><div><span>거래량</span><strong>{stock.volume}주</strong></div><div><span>시세 기준</span><strong>14:32:06</strong></div></div></div><div className="quote-chart-tabs"><Tabs value={range} onChange={setRange} items={[{value:'day',label:'1일'},{value:'week',label:'1주'},{value:'month',label:'1개월'}]}/><span className="subtle-label">가격 추이 예시</span></div><div className="chart-box quote-chart"><Sparkline series={range==='day'?stock.series:range==='week'?[...stock.series].reverse():stock.series.slice(0,12)} large/><div className="chart-axis"><span>{range==='day'?'09:00':'기간 시작'}</span><span>{range==='day'?'11:00':'기간 중간'}</span><span>{range==='day'?'13:00':''}</span><span>{range==='day'?'15:30':'현재'}</span></div></div></Panel>
      <div className="trade-bottom"><Panel title="호가" description="가격을 누르면 주문 가격에 적용돼요." actions={<Badge>5단계 예시</Badge>}><div className="book-head"><span>매도 잔량</span><span>가격</span><span>매수 잔량</span></div><div className="order-book">{[5,4,3,2,1,0,-1,-2,-3,-4].map((offset,i)=>{const sell=offset>0;const amount=[824,1206,628,943,1524,1846,1024,1368,582,764][i];let p=BigInt(stock.price);for(let n=0;n<Math.abs(offset);n++)p=stepPrice(p,offset>0?1:-1);return <button key={offset} className={`book-row ${sell?'ask':'bid'} ${price===p?'selected':''}`} onClick={()=>setPrice(String(p))} aria-label={`${money(p)}원 주문 가격 선택`}><span className="book-volume">{sell&&money(amount)}{sell&&<i style={{width:`${amount/20}%`}}/>}</span><strong>{money(p)}</strong><span className="book-volume">{!sell&&money(amount)}{!sell&&<i style={{width:`${amount/20}%`}}/>}</span></button>})}</div><div className="book-footer"><span>매도 5,125</span><span>잔량 단위: 주</span><span>매수 5,584</span></div></Panel>
      <Panel title="최근 체결" actions={<span className="subtle-label">예시</span>}><div className="trade-tape"><div className="tape-header"><span>시각</span><span>체결가</span><span>수량</span></div>{[0,1,2,3,4,5,6,7].map((n)=><div key={n}><span className="dim">{n<7?`14:32:${String(6-n).padStart(2,'0')}`:'14:31:59'}</span><strong className={n%3?'up':'down'}>{money(stock.price+(n%3-1)*100)}</strong><span>{[12,5,20,3,8,14,2,10][n]}주</span></div>)}</div></Panel></div>
    </div><aside className="order-ticket"><Panel title="주문 입력" actions={<Badge tone="green">모의투자</Badge>}>
      <form onSubmit={confirmOrder} noValidate>
        {account ? <label className="field">주문 계좌
          <select aria-label="주문 계좌" value={account.id} onChange={event => { selectAccount(event.target.value); setDraft(null); setError(''); }}>
            {state.accounts.map(item => <option key={item.id} value={item.id}>{item.name} · {item.number}</option>)}
          </select>
        </label> : loading ? <Notice>계좌를 불러오는 중이에요.</Notice> : accountError ? <Notice tone="warning">{accountError} <Button type="button" onClick={reload}>다시 불러오기</Button></Notice>
          : <Notice>매수하려면 모의 계좌를 개설해 주세요. <Button type="button" onClick={() => navigate('accounts')}>계좌 관리</Button></Notice>}
        {accountRefreshError && <Notice tone="warning">{accountRefreshError} <Button type="button" onClick={retryAccount}>다시 불러오기</Button></Notice>}
        <label className="field">종목<select aria-label="주문 종목" value={code} onChange={event => setCode(event.target.value)}>
          {stocks.map(item => <option key={item.code} value={item.code}>{item.name} · {item.code}</option>)}
        </select></label>
        <div className="side-switch buy" role="group" aria-label="매수 매도 선택">
          <button type="button" aria-pressed="true" className="selected">매수</button>
          <button type="button" aria-pressed="false" disabled title="매도 기능은 준비 중이에요.">매도</button>
        </div>
        <div className="order-type"><span>주문 방식</span><Badge>지정가</Badge></div>
        <label className="field">주문 가격<div className="number-input">
          <button type="button" aria-label="주문 가격 한 호가 줄이기" disabled={price === 1n} onClick={() => { setPrice(String(price === null ? stock.price : stepPrice(price, -1))); setError(''); }}><Minus size={15} /></button>
          <input aria-label="주문 가격" inputMode="numeric" value={priceInput} onChange={event => { setPrice(event.target.value); setError(''); }} />
          <span>원</span>
          <button type="button" aria-label="주문 가격 한 호가 늘리기" onClick={() => { setPrice(String(price === null ? stock.price : stepPrice(price, 1))); setError(''); }}><Plus size={15} /></button>
        </div></label>
        <label className="field">주문 수량<div className="number-input">
          <button type="button" aria-label="주문 수량 줄이기" disabled={quantity === null || quantity === 1n} onClick={() => setQuantity(String((quantity ?? 2n) - 1n))}><Minus size={15} /></button>
          <input aria-label="주문 수량" inputMode="numeric" value={quantityInput} onChange={event => { setQuantity(event.target.value); setError(''); }} />
          <span>주</span>
          <button type="button" aria-label="주문 수량 늘리기" onClick={() => setQuantity(String((quantity ?? 0n) + 1n))}><Plus size={15} /></button>
        </div></label>
        <div className="quantity-shortcuts">{[25n, 50n, 100n].map(percent => {
          const shortcut = maxQuantity * percent / 100n;
          return <button type="button" key={String(percent)} disabled={shortcut === 0n} onClick={() => { setQuantity(String(shortcut)); setError(''); }}>{percent === 100n ? '최대' : String(percent) + '%'}</button>;
        })}</div>
        <div className="ticket-available"><span>주문 가능 금액</span><strong>{account && !accountLoading ? money(account.availableCash) + '원' : '—'}</strong></div>
        <div className="ticket-total"><span>예상 예약 필요액</span><strong>{estimate ? money(estimate.requiredCash) : '—'}<small>원</small></strong></div>
        {!supportedSymbols.has(code) && <Notice>현재 이 종목은 매수할 수 없어요.</Notice>}
        {error && <p className="field-error" role="alert">{error}</p>}
        <Button className="order-submit buy" variant="primary" type="submit" icon={<ArrowRight size={16} />} disabled={!canOrder}>{submitting ? '주문 제출 중...' : stock.name + ' 매수하기'}</Button>
        <p className="ticket-help"><Info size={14} />매수 주문이 접수되면 주문에 필요한 현금이 예약돼요.</p>
      </form>
    </Panel></aside></div>
    <Panel title="이 종목의 주문" description="전체 내역은 주문·체결 메뉴에서 확인할 수 있어요."><OrdersTable orders={orders.filter(order => order.symbol === code).slice(0, 3)} compact /></Panel>
    {confirmation && confirmationEstimate && <Modal title={stockByCode(confirmation.symbol).name + ' 매수 주문을 확인해 주세요'} description={account?.name} onClose={() => setDraft(null)}>
      <div className="modal-body"><StockIdentity stock={stockByCode(confirmation.symbol)} /><dl className="detail-list">
        <div><dt>주문 방식</dt><dd>지정가 매수</dd></div>
        <div><dt>주문 가격</dt><dd>{money(BigInt(confirmation.limitPrice))}원</dd></div>
        <div><dt>주문 수량</dt><dd>{money(BigInt(confirmation.quantity))}주</dd></div>
        <div><dt>주문 금액</dt><dd>{money(confirmationEstimate.amount)}원</dd></div>
        <div><dt>예상 수수료</dt><dd>{money(confirmationEstimate.fee)}원</dd></div>
        <div className="total-line"><dt>예약 필요액</dt><dd>{money(confirmationEstimate.requiredCash)}원</dd></div>
      </dl></div>
      <div className="modal-footer"><Button onClick={() => setDraft(null)}>돌아가기</Button><Button variant="primary" onClick={complete} disabled={submitting}>주문 확인</Button></div>
    </Modal>}
  </>;
}
