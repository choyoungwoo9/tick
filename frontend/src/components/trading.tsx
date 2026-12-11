import { CheckCircle2, Clock3, FileCheck2 } from 'lucide-react';
import { useMock } from '../context';
import { useBanking } from '../banking-context';
import { useOrders } from '../order-context';
import type { BuyOrderDetails } from '../api/account-api';
import { canCancel, money, remaining, sampleTime, stockByCode } from '../mocks/data';
import { Badge, Button, EmptyState, Modal, Notice, StatusBadge, StockIdentity, TableWrap, ViewStateContent } from './ui';

const orderTime = (value: string) => value.replace('T', ' ').slice(0, 19);

export function OrdersTable({ orders, compact = false }: { orders: BuyOrderDetails[]; compact?: boolean }) {
  const { state, loading: accountsLoading, error: accountError, reload: reloadAccounts } = useBanking();
  const { openDetail, loading, error, reload } = useOrders();
  const { navigate } = useMock();
  if (accountsLoading || loading) return <ViewStateContent state="loading" onRetry={reload}>{null}</ViewStateContent>;
  if (accountError && !state.selectedId) return <EmptyState title="계좌를 불러오지 못했어요" description={accountError} action={<Button onClick={reloadAccounts}>다시 불러오기</Button>} />;
  if (!state.selectedId) return <EmptyState title="모의 계좌를 먼저 개설해 주세요" description="선택한 계좌의 매수 주문을 이곳에서 확인할 수 있어요." action={<Button onClick={() => navigate('accounts')}>계좌 관리</Button>} />;
  if (error) return <EmptyState title="주문 내역을 불러오지 못했어요" description={error} action={<Button onClick={reload}>다시 불러오기</Button>} />;
  if (!orders.length) return <EmptyState title="조건에 맞는 주문이 없어요" description="선택한 계좌의 접수된 매수 주문을 이곳에서 볼 수 있어요." />;

  return <TableWrap><table className="data-table">
    <thead><tr><th>종목 / 접수 시각</th><th>구분</th><th className="number">주문 가격</th><th className="number">주문 수량</th><th>상태</th>{!compact && <th className="number">예약액</th>}<th><span className="sr-only">주문 작업</span></th></tr></thead>
    <tbody>{orders.map(order => <tr key={order.orderId}>
      <td><button className="stock-button" onClick={() => openDetail(order.orderId)}><StockIdentity stock={stockByCode(order.symbol)} compact /><small>{orderTime(order.acceptedAt)}</small></button></td>
      <td><span className="side-text buy">매수</span></td>
      <td className="number">{money(BigInt(order.limitPrice))}<span className="unit">원</span></td>
      <td className="number">{money(BigInt(order.quantity))}주</td>
      <td><StatusBadge status="accepted" /></td>
      {!compact && <td className="number">{money(BigInt(order.reservedCash))}원</td>}
      <td className="row-actions"><Button size="sm" variant="ghost" onClick={() => openDetail(order.orderId)}>상세</Button>{!compact && <Button size="sm" disabled title="취소 기능은 준비 중이에요.">취소</Button>}</td>
    </tr>)}</tbody>
  </table></TableWrap>;
}

export function OrderOverlays(){
  const { detail, detailOrder: order, detailError, closeDetail, retryDetail } = useOrders();
  const { state } = useBanking();
  if (!detail) return null;
  const account = state.accounts.find(item => item.id === detail.accountId);
  return <Modal drawer title="주문 상세" description={`주문번호 ${detail.orderId}`} onClose={closeDetail}>
    <div className="drawer-body">
      {detailError ? <EmptyState title="주문 상세를 불러오지 못했어요" description={detailError} action={<Button onClick={retryDetail}>다시 불러오기</Button>} /> : order ? <>
        <div className="detail-stock"><StockIdentity stock={stockByCode(order.symbol)} /><StatusBadge status="accepted" /></div>
        <dl className="detail-list">
          <div><dt>계좌</dt><dd>{account?.number}</dd></div>
          <div><dt>주문 구분</dt><dd className="side-text buy">지정가 매수</dd></div>
          <div><dt>지정가</dt><dd>{money(BigInt(order.limitPrice))}원</dd></div>
          <div><dt>주문 수량</dt><dd>{money(BigInt(order.quantity))}주</dd></div>
          <div><dt>주문 금액</dt><dd>{money(BigInt(order.orderAmount))}원</dd></div>
          <div><dt>예상 수수료</dt><dd>{money(BigInt(order.estimatedFee))}원</dd></div>
          <div><dt>예약액</dt><dd>{money(BigInt(order.reservedCash))}원</dd></div>
          <div><dt>접수 시각</dt><dd>{orderTime(order.acceptedAt)}</dd></div>
          <div><dt>유효기간</dt><dd>당일 유효</dd></div>
        </dl>
        <Notice>주문이 접수됐어요. 체결 기능은 준비 중이에요.</Notice>
      </> : <ViewStateContent state="loading" onRetry={retryDetail}>{null}</ViewStateContent>}
    </div>
    <div className="modal-footer"><Button onClick={closeDetail}>닫기</Button></div>
  </Modal>;
}

export function MockOrderOverlays(){
  const {orders,detailId,setDetailId,cancelId,setCancelId,cancel,resolve}=useMock();
  const selected=orders.find(o=>o.id===detailId);const target=orders.find(o=>o.id===cancelId);
  return <>{selected&&!target&&<Modal drawer title="주문 상세" description={selected.id} onClose={()=>setDetailId(null)}>
    <div className="drawer-body"><div className="detail-stock"><StockIdentity stock={stockByCode(selected.code)}/><StatusBadge status={selected.status}/></div>
    {selected.status==='checking'&&<Notice tone="warning">아직 접수 여부를 확인하지 못했어요. 같은 주문을 새로 제출하기 전에 결과를 확인해 주세요.</Notice>}
    {selected.status==='rejected'&&<Notice tone="warning">{selected.reason}</Notice>}
    <dl className="detail-list"><div><dt>주문 구분</dt><dd className={`side-text ${selected.side}`}>지정가 {selected.side==='buy'?'매수':'매도'}</dd></div><div><dt>주문 가격</dt><dd>{money(selected.price)}원</dd></div><div><dt>주문 시각</dt><dd>2026.10.25 {selected.time}</dd></div><div><dt>계좌</dt><dd>TICK 1000-0001</dd></div></dl>
    <h3 className="subheading">수량 현황</h3><div className="quantity-grid">{[['주문',selected.quantity],['체결',selected.filled],['취소',selected.cancelled],['미체결',['checking','rejected'].includes(selected.status)?'—':remaining(selected)]].map(([label,value])=><div key={label}><span>{label}</span><strong>{value}<small>{value==='—'?'':'주'}</small></strong></div>)}</div>
    {!['rejected','checking'].includes(selected.status)&&<p className="helper-text">주문 {selected.quantity} = 체결 {selected.filled} + 취소 {selected.cancelled} + 미체결 {remaining(selected)}</p>}
    <h3 className="subheading">체결 내역 <span className="count">{selected.fills.length}</span></h3>
    {selected.fills.length?<div className="fill-list">{selected.fills.map(fill=><div key={fill.id}><span className="timeline-icon"><CheckCircle2 size={16}/></span><div><strong>{money(fill.price)}원 · {fill.quantity}주</strong><small>{fill.time} · {fill.id}</small></div><Badge tone="green">반영 완료</Badge></div>)}</div>:<div className="quiet-empty"><Clock3 size={18}/><span>아직 체결된 내역이 없어요.</span></div>}
    <div className="detail-note"><FileCheck2 size={17}/><div><strong>접수와 체결은 달라요</strong><p>주문이 접수되어도 조건에 맞는 상대 주문이 있어야 체결돼요. 취소된 주문도 기존 체결 내역은 유지돼요.</p></div></div>
    <p className="helper-text">{sampleTime} 기준 예시 · 화면 데이터는 새로고침하면 초기화됩니다.</p>
    </div><div className="modal-footer">{selected.status==='checking'?<Button variant="primary" onClick={()=>resolve(selected.id)}>기존 주문 결과 확인</Button>:canCancel(selected)?<Button variant="danger" onClick={()=>setCancelId(selected.id)}>미체결 {remaining(selected)}주 취소</Button>:<Button onClick={()=>setDetailId(null)}>닫기</Button>}</div>
  </Modal>}
  {target&&<Modal title="미체결 잔량을 취소할까요?" description="취소가 확정된 수량은 더 이상 체결되지 않아요." onClose={()=>setCancelId(null)}><div className="modal-body"><StockIdentity stock={stockByCode(target.code)}/><dl className="detail-list"><div><dt>이미 체결된 수량</dt><dd>{target.filled}주</dd></div><div><dt>취소 요청 수량</dt><dd>{remaining(target)}주</dd></div></dl><Notice>이미 체결된 {target.filled}주는 유지돼요. 이 초안에서는 취소 확정 예시를 바로 보여드려요.</Notice></div><div className="modal-footer"><Button onClick={()=>setCancelId(null)}>돌아가기</Button><Button variant="danger" onClick={cancel}>잔량 취소 확인</Button></div></Modal>}
  </>;
}
