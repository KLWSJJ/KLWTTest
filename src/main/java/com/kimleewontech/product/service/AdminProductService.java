package com.kimleewontech.product.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimleewontech.cart.service.CartService;
import com.kimleewontech.product.dto.request.ProductStatusUpdateRequest;
import com.kimleewontech.product.dto.response.ProductStatusUpdateResponse;
import com.kimleewontech.product.enums.ProductStatus;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdminProductService {

	// 속성
	private final ProductService productService;
	private final CartService cartService;

	// 기능 : 관리자 상품 상태 변경 및 장바구리 정리
	@Transactional
	public ProductStatusUpdateResponse updateStatus(Long productId, ProductStatusUpdateRequest request) {
		// 상품 상태 변경 및 변경된 상품 정보 반환받기
		ProductStatusUpdateResponse response = productService.updateStatus(productId, request);

		// 판매 중단 상품은 모든 장바구니에서 제거
		if (response.getStatus() == ProductStatus.DISCONTINUED) {
			cartService.clearCartByProduct(productId);
		}

		// 변경된 상품 정보 반환
		return response;
	}
}
