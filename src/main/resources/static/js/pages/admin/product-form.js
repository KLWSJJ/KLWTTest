// A5. 상품 등록 (POST /api/admin/products) · A7. 상품 수정 (PATCH /api/admin/products/{productId}, 바뀐 값만)
// 두 화면이 같은 스크립트를 씀: <form data-mode="new|edit">
import { api } from '../../common/api.js';
import { initLayout } from '../../common/layout.js';
import { $, setFieldError, clearErrors, showServerErrors, toast, flash, go, busy, pathId } from '../../common/ui.js';
import { findAdminProduct, forget } from './product-store.js';

if (initLayout({ admin: true })) {
  const f = $('#productForm');
  const isNew = f.dataset.mode === 'new';
  const btn = $('#submit');
  let original = null;

  if (!isNew) {
    btn.disabled = true;
    try {
      original = await findAdminProduct(pathId());
      $('#formTitle').textContent = `${original.name} 수정`;
      ['name', 'price', 'imageUrl', 'description'].forEach((k) => (f.elements[k].value = original[k] ?? ''));
      btn.disabled = false;
    } catch (err) {
      toast(err.message, 'error');
    }
  }

  f.onsubmit = (e) => {
    e.preventDefault();
    const v = read();
    if (!v) return;
    busy(btn, async () => {
      try {
        if (isNew) {
          const body = { name: v.name, price: v.price, stock: v.stock, status: v.status };
          if (v.description) body.description = v.description;
          if (v.imageUrl) body.imageUrl = v.imageUrl;
          await api.admin.createProduct(body);
          flash('상품을 등록했어요', 'success');
        } else {
          const body = {};
          ['name', 'price', 'description', 'imageUrl'].forEach((k) => { if ((v[k] ?? '') !== (original[k] ?? '')) body[k] = v[k]; });
          if (!Object.keys(body).length) return toast('바뀐 내용이 없어요');
          await api.admin.updateProduct(pathId(), body);
          forget(pathId());
          flash('저장했어요', 'success');
        }
        go('/admin/products');
      } catch (err) {
        if (!showServerErrors(f, err)) toast(err.message, 'error');
      }
    });
  };

  function read() {
    clearErrors(f);
    const el = f.elements;
    const v = {
      name: el.name.value.trim(),
      price: el.price.value === '' ? NaN : Number(el.price.value),
      imageUrl: el.imageUrl.value.trim(),
      description: el.description.value.trim(),
    };
    let ok = true;
    const bad = (n, m) => { setFieldError(el[n], m); ok = false; };
    if (!v.name || v.name.length > 100) bad('name', '상품명을 1~100자로 입력해 주세요');
    if (!Number.isInteger(v.price) || v.price < 0) bad('price', '0 이상의 숫자를 입력해 주세요');
    if (v.imageUrl && (!/^https?:\/\/\S+$/.test(v.imageUrl) || v.imageUrl.length > 500)) bad('imageUrl', 'http(s)로 시작하는 500자 이하 URL이에요');
    if (isNew) {
      v.stock = el.stock.value === '' ? NaN : Number(el.stock.value);
      v.status = el.status.value;
      if (!Number.isInteger(v.stock) || v.stock < 0) bad('stock', '0 이상의 숫자를 입력해 주세요');
    }
    return ok ? v : null;
  }
}
