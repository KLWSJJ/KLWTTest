package com.kimleewontech.product.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimleewontech.admin.entity.Admin;
import com.kimleewontech.admin.service.AdminService;
import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.common.response.PageResponse;
import com.kimleewontech.common.util.EscapeUtil;
import com.kimleewontech.product.dto.info.ProductOrderInfo;
import com.kimleewontech.product.dto.request.ProductAdminPageRequest;
import com.kimleewontech.product.dto.request.ProductCreateRequest;
import com.kimleewontech.product.dto.request.ProductCustomerPageRequest;
import com.kimleewontech.product.dto.request.ProductStatusUpdateRequest;
import com.kimleewontech.product.dto.request.ProductStockUpdateRequest;
import com.kimleewontech.product.dto.request.ProductUpdateRequest;
import com.kimleewontech.product.dto.response.ProductAdminPageResponse;
import com.kimleewontech.product.dto.response.ProductCreateResponse;
import com.kimleewontech.product.dto.response.ProductCustomerDetailResponse;
import com.kimleewontech.product.dto.response.ProductCustomerPageResponse;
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
public class ProductService {

	// 속성
	private final ProductRepository productRepository;
	private final AdminService adminService;

	// 기능 : 주문 생성 시 상품 재고 차감
	@Transactional
	public void deductStock(Long productId, int quantity) {

		// 차감 수량 검증
		if (quantity <= 0) {
			throw new BusinessException(ErrorCode.INVALID_INPUT);
		}
		// 조건부 UPDATE로 재고 차감
		int updatedRows = productRepository.deductStock(productId, quantity);

		// 재고 차감 실패 시 원인 확인
		if (updatedRows == 0) {

			// 상품이 존재하지 않거나 삭제된 경우
			if (!productRepository.existsByIdAndDeletedAtIsNull(productId)) {
				throw new BusinessException(ErrorCode.PRODUCT_NOT_FOUND);
			}
			// 재고 부족 또는 주문 불가 상태인 경우
			throw new BusinessException(ErrorCode.OUT_OF_STOCK);
		}
	}

	// 기능 : 재고가 0인 상품 자동 품절 처리
	@Transactional
	public void markSoldOut(List<Long> productIds) {
		// 상품 ID 목록이 비어 있으면 처리하지 않음
		if (productIds.isEmpty()) {
			return;
		}
		productRepository.markAsSoldOut(productIds);
	}

	// 기능 : 주문 스냅샷용 상품 정보 조회
	public List<ProductOrderInfo> getOrderInfos(List<Long> productIds) {
		// 상품 ID 목록이 비어 있으면 빈 목록 반환
		if (productIds.isEmpty()) {
			return List.of();
		}

		// 주문에 필요한 상품 목록 조회
		List<Product> products = productRepository.findOrderProducts(productIds);

		// 요청한 상품이 모두 조회되었는지 확인
		if (productIds.size() != products.size()) {
			throw new BusinessException(ErrorCode.PRODUCT_NOT_FOUND);
		}

		// 주문 스냅샷용 DTO 목록 생성
		List<ProductOrderInfo> orderInfos = new ArrayList<>();

		// 상품 엔티티를 주문 스냅샷용 DTO로 변환
		for (Product product : products) {
			ProductOrderInfo orderInfo = ProductOrderInfo.from(product);
			orderInfos.add(orderInfo);
		}
		// 변환된 DTO 목록 반환
		return orderInfos;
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

	// 기능 : 주문 취소 및 환불 시 상품 재고 복구
	@Transactional
	public void restoreStock(Long productId, int quantity) {
		// 복구 수량 검증
		if (quantity <= 0) {
			throw new BusinessException(ErrorCode.INVALID_INPUT);
		}

		// 소프트 삭제된 상품을 포함하여 재고 복구
		int updatedRows = productRepository.restoreStock(productId, quantity);

		// 상품이 존재하지 않을 경우 예외 처리
		if (updatedRows == 0) {
			throw new BusinessException(ErrorCode.PRODUCT_NOT_FOUND);
		}

		// 재고가 복구된 품절 상품의 자동 판매 재개
		productRepository.markAsOnSale(productId);
	}

	// 기능 : 삭제되지 않은 상품 단건 조회
	public Product findProduct(Long productId) {
		return productRepository.findByIdAndDeletedAtIsNull(productId)
			.orElseThrow(() -> new BusinessException(ErrorCode.PRODUCT_NOT_FOUND));
	}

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

	// 기능 : 고객 상품 목록 조회 (검색 · 정렬 · 페이징)
	public PageResponse<ProductCustomerPageResponse> findProducts(ProductCustomerPageRequest request) {
		String keyword = EscapeUtil.escapeKeyword(request.getKeyword());
		return PageResponse.from(productRepository.searchProducts(request.toPageable(), keyword));
	}

	// 기능 : 고객 상품 상세 조회
	public ProductCustomerDetailResponse findCustomerProduct(Long productId) {
		// 삭제되지 않은 상품 조회
		Product product = findProduct(productId);

		// 판매 중단 상품은 제외
		if (product.getStatus() == ProductStatus.DISCONTINUED) {
			throw new BusinessException(ErrorCode.PRODUCT_NOT_FOUND);
		}

		return ProductCustomerDetailResponse.from(product);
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

	// 기능 : 관리자 상품 상태 변경
	@Transactional
	public ProductStatusUpdateResponse updateStatus(Long productId, ProductStatusUpdateRequest request) {
		// 삭제되지 않은 상품 조회 및 존재하지 않을 경우 예외 처리
		Product product = findProduct(productId);

		// 상품 판매 상태 변경
		product.updateStatus(request.getStatus());

		// 변경된 상품 정보를 응답 DTO로 변환하여 반환
		return ProductStatusUpdateResponse.from(product);
	}
}
