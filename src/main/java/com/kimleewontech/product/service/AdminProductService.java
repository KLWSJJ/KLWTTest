package com.kimleewontech.product.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimleewontech.admin.entity.Admin;
import com.kimleewontech.admin.service.AdminService;
import com.kimleewontech.cart.service.CartService;
import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.common.response.PageResponse;
import com.kimleewontech.common.util.EscapeUtil;
import com.kimleewontech.product.dto.request.ProductAdminPageRequest;
import com.kimleewontech.product.dto.request.ProductCreateRequest;
import com.kimleewontech.product.dto.request.ProductStatusUpdateRequest;
import com.kimleewontech.product.dto.request.ProductStockUpdateRequest;
import com.kimleewontech.product.dto.request.ProductUpdateRequest;
import com.kimleewontech.product.dto.response.ProductAdminPageResponse;
import com.kimleewontech.product.dto.response.ProductCreateResponse;
import com.kimleewontech.product.dto.response.ProductStatusUpdateResponse;
import com.kimleewontech.product.dto.response.ProductStockUpdateResponse;
import com.kimleewontech.product.dto.response.ProductUpdateResponse;
import com.kimleewontech.product.entity.Product;
import com.kimleewontech.product.enums.ProductStatus;
import com.kimleewontech.product.repository.ProductRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminProductService {

	// 속성
	private final ProductRepository productRepository;
	private final AdminService adminService;
	private final CartService cartService;

	// 기능 : 관리자 상품 등록
	@Transactional
	public ProductCreateResponse createProduct(Long userId, ProductCreateRequest request) {
		// 상품을 등록하는 관리자 조회
		Admin admin = adminService.findAdmin(userId);

		// 상품 객체 생성
		Product product = Product.create(
			admin,
			request.getName(),
			request.getPrice(),
			request.getStock(),
			request.getStatus(),
			request.getDescription(),
			request.getImageUrl()
		);

		// 상품 DB 저장
		Product savedProduct = productRepository.save(product);

		// 저장된 상품 정보를 응답 DTO로 변환하여 반환
		return ProductCreateResponse.from(savedProduct);
	}

	// 기능 : 관리자 상품 정보 수정
	@Transactional
	public ProductUpdateResponse updateProduct(Long productId, ProductUpdateRequest request) {
		// 상품 정보 수정 시 재고 변경 요청 차단
		if (request.getStock() != null) {
			throw new BusinessException(ErrorCode.STOCK_NOT_ALLOWED);
		}

		// 삭제되지 않은 상품 조회 및 존재하지 않을 경우 예외 처리
		Product product = findProduct(productId);

		// 전달받은 상품 정보만 변경
		product.updateProduct(
			request.getName(),
			request.getPrice(),
			request.getDescription(),
			request.getImageUrl()
		);

		// 변경된 상품 정보를 응답 DTO로 변환하여 반환
		return ProductUpdateResponse.from(product);
	}

	// 기능 : 관리자 상품 상태 변경 및 장바구니 정리
	@Transactional
	public ProductStatusUpdateResponse updateStatus(Long productId, ProductStatusUpdateRequest request) {
		// 삭제되지 않은 상품 조회 및 존재하지 않을 경우 예외 처리
		Product product = findProduct(productId);

		// 상품 판매 상태 변경
		product.updateStatus(request.getStatus());

		// 판매 중단 상품은 모든 장바구니에서 제거
		if (product.getStatus() == ProductStatus.DISCONTINUED) {
			cartService.clearCartByProduct(productId);
		}

		// 변경된 상품 정보 반환
		return ProductStatusUpdateResponse.from(product);
	}

	// 기능 : 관리자 상품 재고 변경
	@Transactional
	public ProductStockUpdateResponse updateStock(Long productId, ProductStockUpdateRequest request) {
		// 삭제되지 않은 상품 조회 및 존재하지 않을 경우 예외 처리
		Product product = findProduct(productId);

		// 상품 재고 및 판매 상태 변경
		product.updateStock(request.getStock());

		// 변경된 상품 정보를 응답 DTO로 변환하여 반환
		return ProductStockUpdateResponse.from(product);
	}

	// 기능 : 관리자 상품 목록 조회 (검색 정렬 페이징)
	public PageResponse<ProductAdminPageResponse> findAdminProducts(ProductAdminPageRequest request) {
		// 페이징 및 정렬 조건 가져오기
		Pageable pageable = request.toPageable();

		// 상품명 검색어 특수문자 처리
		String keyword = EscapeUtil.escapeKeyword(request.getKeyword());

		// 검색 조건에 따른 상품 목록 조회
		Page<Product> products = productRepository.searchAdminProducts(
			pageable,
			keyword,
			request.getStockLte(),
			request.getStatus()
		);

		// 조회한 상품을 응답 DTO로 변환하여 페이징 정보와 함께 반환
		return PageResponse.from(products, ProductAdminPageResponse::from);
	}

	// 기능 : 관리자 상품 삭제
	@Transactional
	public void deleteProduct(Long productId, Long memberId) {
		// soft delete
		Product product = findProduct(productId);

		// deleted_at, deleted_by 기록
		product.softDelete(memberId);

		//삭제된 상품은 모든 장바구니에서 제거
		cartService.clearCartByProduct(productId);
	}

	// 삭제되지 않은 상품 조회 (없거나 삭제됨 → PRODUCT_NOT_FOUND)
	private Product findProduct(Long productId) {
		return productRepository.findByIdAndDeletedAtIsNull(productId)
			.orElseThrow(() -> new BusinessException(ErrorCode.PRODUCT_NOT_FOUND));
	}

}
