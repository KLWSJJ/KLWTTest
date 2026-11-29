package com.kimleewontech.cart.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimleewontech.cart.dto.info.CartItemInfo;
import com.kimleewontech.cart.entity.CartItem;
import com.kimleewontech.cart.repository.ACartItemRepository;
import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;

import lombok.RequiredArgsConstructor;

// 임시(코드 컨벤션 적용 안함)
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ACartService {

	private final ACartItemRepository aCartItemRepository;

	/**
	 * 주문 생성 시 장바구니 항목을 삭제하고, 삭제 전 주문에 필요한 정보를 반환한다.
	 *
	 * <p>같은 주문이 동시에 두 번 들어오면 늦게 온 요청은 삭제 건수가 맞지 않아 실패한다. (중복 주문 방지)
	 *
	 * @param userId      로그인한 회원 ID
	 * @param cartItemIds 주문할 장바구니 항목 ID 목록
	 * @return 삭제된 장바구니 항목의 상품 ID와 수량
	 * @throws BusinessException CART_ITEM_NOT_FOUND 없거나 남의 장바구니 항목이 섞인 경우(존재 여부 숨김), 중복 주문 요청
	 */
	@Transactional
	public List<CartItemInfo> removeCartItems(Long userId, List<Long> cartItemIds) {
		// 내 장바구니에 있는 요청 항목만 조회
		List<CartItem> cartItems = aCartItemRepository.findAllByIdInAndUserId(cartItemIds, userId);

		// 없는 항목이나 남의 항목이 섞여 있으면 404 (존재 여부 숨김)
		if (cartItems.size() != cartItemIds.size()) {
			throw new BusinessException(ErrorCode.CART_ITEM_NOT_FOUND);
		}

		// 삭제 전에 주문에 넘길 정보 생성
		List<CartItemInfo> cartItemInfos = new ArrayList<>();
		for (CartItem cartItem : cartItems) {
			CartItemInfo cartItemInfo = CartItemInfo.from(cartItem);
			cartItemInfos.add(cartItemInfo);
		}

		// 같은 주문이 동시에 2번 들어오면 늦게 온 쪽은 0건 삭제 → 예외 → 롤백
		int deletedCount = aCartItemRepository.deleteAllByIdIn(cartItemIds);
		if (deletedCount != cartItemIds.size()) {
			throw new BusinessException(ErrorCode.CART_ITEM_NOT_FOUND);
		}

		return cartItemInfos;
	}
}
