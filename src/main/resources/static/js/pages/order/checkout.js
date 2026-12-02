// 6. 주문서 — POST /api/customer/orders
// 결제(PortOne)는 2단계라 아직 연결하지 않음: 주문만 결제대기로 만들고 안내를 띄운 뒤 주문 상세로 이동
import { api } from '../../common/api.js';
import { initLayout } from '../../common/layout.js';
import { $, esc, won, num, cid, oid, setFieldError, clearErrors, showServerErrors, toast, go, busy, errorHtml, notImplemented, flash } from '../../common/ui.js';

if (initLayout({ auth: true })) {
  let ids = [];
  try { ids = JSON.parse(sessionStorage.getItem('kt.checkout') || '[]'); } catch {}
  if (!ids.length) go('/cart', null, { replace: true });
  else load();

  async function load() {
    let items;
    try {
      items = ((await api.cart())?.cartItems || []).filter((i) => ids.includes(cid(i)));
    } catch (err) {
      $('#checkoutItems').innerHTML = errorHtml(err);
      return;
    }
    if (!items.length) return go('/cart', null, { replace: true });

    const sub = (i) => Number(i.subtotal ?? i.price * i.quantity);
    $('#checkoutItems').innerHTML = items
      .map((i) => `<div class="line"><span>${esc(i.productName)} × ${num(i.quantity)}</span><b>${won(sub(i))}</b></div>`).join('');
    $('#checkoutTotal').textContent = won(items.reduce((s, i) => s + sub(i), 0));

    const f = $('#checkoutForm');
    f.addEventListener('submit', (e) => e.preventDefault());
    const payBtn = $('#payBtn');
    payBtn.disabled = false;
    payBtn.onclick = () => busy(payBtn, async () => {
      clearErrors(f);
      const address = f.elements.shippingAddress.value.trim();
      if (!address) return setFieldError(f.elements.shippingAddress, '배송지를 입력해 주세요');
      if (address.length > 255) return setFieldError(f.elements.shippingAddress, '배송지는 255자 이하예요');

      let order;
      try {
        order = await api.createOrder(ids, address); // { orderId, orderNumber, totalAmount, status }
      } catch (err) {
        if (!showServerErrors(f, err)) toast(err.message, 'error'); // 409 OUT_OF_STOCK (메시지에 상품명)
        return;
      }
      sessionStorage.removeItem('kt.checkout');
      await notImplemented('결제', `주문 <b>${esc(order.orderNumber)}</b> (${won(order.totalAmount)})은 <b>결제대기</b> 상태로 저장됐어요. 30분 안에 결제하지 않으면 자동으로 만료되고 재고가 복구돼요.`);
      flash('주문이 결제대기로 저장됐어요');
      go(`/orders/${oid(order)}`);
    });
  }
}
