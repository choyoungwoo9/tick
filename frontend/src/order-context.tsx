import { createContext, useContext, useEffect, useRef, useState, type ReactNode } from 'react';
import { AccountApiError, createBuyOrder, getOrder, listOrders, type BuyOrderDetails, type BuyOrderRequest } from './api/account-api';
import { useBanking } from './banking-context';

type DetailRequest = { accountId: string; orderId: string };
type OrderList = { accountId: string; orders: BuyOrderDetails[]; error?: string };
type OrderDetail = { request: DetailRequest; order?: BuyOrderDetails; error?: string };

interface OrderContextValue {
  orders: BuyOrderDetails[];
  loading: boolean;
  error?: string;
  reload: () => void;
  submitting: boolean;
  submit: (accountId: string, request: BuyOrderRequest) => Promise<boolean>;
  detail: DetailRequest | null;
  detailOrder?: BuyOrderDetails;
  detailError?: string;
  openDetail: (orderId: string) => void;
  closeDetail: () => void;
  retryDetail: () => void;
  accountRefreshError?: string;
  retryAccount: () => void;
}

const OrderContext = createContext<OrderContextValue | null>(null);

function errorMessage(error: unknown) {
  return error instanceof Error ? error.message : '주문 정보를 불러올 수 없습니다.';
}

export function OrderProvider({ children }: { children: ReactNode }) {
  const { state, refreshAccount } = useBanking();
  const accountId = state.selectedId;
  const [revision, setRevision] = useState(0);
  const [list, setList] = useState<OrderList>();
  const [requestedDetail, setRequestedDetail] = useState<DetailRequest | null>(null);
  const [detailResult, setDetailResult] = useState<OrderDetail>();
  const [refreshError, setRefreshError] = useState<{ accountId: string; message: string }>();
  const pending = useRef(false);
  const [submitting, setSubmitting] = useState(false);
  const detail = requestedDetail?.accountId === accountId ? requestedDetail : null;

  useEffect(() => {
    setRequestedDetail(current => current?.accountId === accountId ? current : null);
  }, [accountId]);

  useEffect(() => {
    if (!accountId) return;
    let active = true;
    setList(undefined);
    void listOrders(accountId)
      .then(orders => { if (active) setList({ accountId, orders }); })
      .catch(error => { if (active) setList({ accountId, orders: [], error: errorMessage(error) }); });
    return () => { active = false; };
  }, [accountId, revision]);

  useEffect(() => {
    if (!detail) return;
    let active = true;
    void getOrder(detail.accountId, detail.orderId)
      .then(order => { if (active) setDetailResult({ request: detail, order }); })
      .catch(error => { if (active) setDetailResult({ request: detail, error: errorMessage(error) }); });
    return () => { active = false; };
  }, [detail]);

  const reload = () => setRevision(current => current + 1);

  const refreshCash = async (targetAccountId: string) => {
    try {
      await refreshAccount(targetAccountId);
      setRefreshError(current => current?.accountId === targetAccountId ? undefined : current);
    } catch {
      setRefreshError({ accountId: targetAccountId, message: '주문은 접수됐어요. 계좌 현금은 다시 불러와 주세요.' });
    }
  };

  const submit = async (targetAccountId: string, request: BuyOrderRequest) => {
    if (pending.current) return false;
    pending.current = true;
    setSubmitting(true);
    try {
      const accepted = await createBuyOrder(targetAccountId, request);
      if (!accepted?.orderId) throw new AccountApiError('NETWORK_ERROR', 0, '접수 결과를 확인할 수 없습니다.');
      reload();
      setRequestedDetail({ accountId: targetAccountId, orderId: accepted.orderId });
      await refreshCash(targetAccountId);
      return true;
    } finally {
      pending.current = false;
      setSubmitting(false);
    }
  };

  const currentList = list?.accountId === accountId ? list : undefined;
  const currentDetail = detailResult?.request === detail ? detailResult : undefined;
  return <OrderContext.Provider value={{
    orders: currentList?.orders ?? [], loading: !!accountId && !currentList, error: currentList?.error,
    reload, submitting, submit, detail, detailOrder: currentDetail?.order, detailError: currentDetail?.error,
    openDetail: orderId => { if (accountId) setRequestedDetail({ accountId, orderId }); },
    closeDetail: () => setRequestedDetail(null),
    retryDetail: () => setRequestedDetail(current => current && { ...current }),
    accountRefreshError: refreshError?.accountId === accountId ? refreshError.message : undefined,
    retryAccount: () => { if (accountId) void refreshCash(accountId); },
  }}>{children}</OrderContext.Provider>;
}

export function useOrders() {
  const value = useContext(OrderContext);
  if (!value) throw new Error('OrderProvider is required');
  return value;
}
