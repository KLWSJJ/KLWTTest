package com.kimleewontech.product.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.AuditorAware;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionTemplate;

import com.kimleewontech.admin.service.AdminService;
import com.kimleewontech.cart.service.CartService;
import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.common.storage.ImageStorage;
import com.kimleewontech.product.dto.request.ProductStatusUpdateRequest;
import com.kimleewontech.product.dto.response.ProductStatusUpdateResponse;
import com.kimleewontech.product.entity.Product;
import com.kimleewontech.product.enums.ProductStatus;
import com.kimleewontech.product.repository.ProductRepository;

// 관리자 상품 서비스 테스트 (상태 변경, 삭제)
@ExtendWith(MockitoExtension.class)
class AdminProductServiceTest {

	private static final Long PRODUCT_ID = 1L;
	private static final Long MEMBER_ID = 10L;

	@Mock
	private ProductRepository productRepository;

	@Mock
	private CartService cartService;

	@Mock
	private AuditorAware<Long> auditorAware;

	// @InjectMocks 생성자 인자용 Mock (stubbing 없음)
	@Mock
	private AdminService adminService;

	@Mock
	private ImageStorage imageStorage;

	@Mock
	private TransactionTemplate transactionTemplate;

	@Mock
	private ApplicationEventPublisher eventPublisher;

	@InjectMocks
	private AdminProductService adminProductService;

	private Product createProduct(ProductStatus status, int stock) {
		Product product = Product.create(null, "상품", 1000L, stock, status, "설명", null);
		ReflectionTestUtils.setField(product, "id", PRODUCT_ID);
		return product;
	}

	private ProductStatusUpdateRequest statusRequest(ProductStatus status) {
		ProductStatusUpdateRequest request = mock(ProductStatusUpdateRequest.class);
		given(request.getStatus()).willReturn(status);
		return request;
	}

	// ===== updateStatus =====

	@Test
	@DisplayName("판매 중단 외 상태로 변경하면 변경된 상태를 반환하고 장바구니는 정리하지 않는다")
	void updateStatus_notDiscontinued_returnsStatusWithoutClearingCart() {
		// given
		ProductStatusUpdateRequest request = statusRequest(ProductStatus.SOLDOUT);
		Product product = createProduct(ProductStatus.SOLDOUT, 5);
		given(auditorAware.getCurrentAuditor()).willReturn(Optional.of(MEMBER_ID));
		given(productRepository.updateStatus(eq(PRODUCT_ID), eq("SOLDOUT"), any(LocalDateTime.class), eq(MEMBER_ID)))
			.willReturn(1);
		given(productRepository.findByIdAndDeletedAtIsNull(PRODUCT_ID)).willReturn(Optional.of(product));

		// when
		ProductStatusUpdateResponse response = adminProductService.updateStatus(PRODUCT_ID, request);

		// then
		assertThat(response.getProductId()).isEqualTo(PRODUCT_ID);
		assertThat(response.getStatus()).isEqualTo(ProductStatus.SOLDOUT);
		assertThat(response.isSoldOut()).isTrue();
		then(cartService).should(never()).clearCartByProduct(any());
	}

	@Test
	@DisplayName("상품이 존재하지 않거나 삭제되었으면 상태 변경에 실패한다")
	void updateStatus_noUpdatedRows_throwsProductNotFound() {
		// given
		ProductStatusUpdateRequest request = statusRequest(ProductStatus.SOLDOUT);
		given(auditorAware.getCurrentAuditor()).willReturn(Optional.of(MEMBER_ID));
		given(productRepository.updateStatus(eq(PRODUCT_ID), eq("SOLDOUT"), any(LocalDateTime.class), eq(MEMBER_ID)))
			.willReturn(0);

		// when & then
		assertThatThrownBy(() -> adminProductService.updateStatus(PRODUCT_ID, request))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ErrorCode.PRODUCT_NOT_FOUND);
		then(productRepository).should(never()).findByIdAndDeletedAtIsNull(any());
		then(cartService).should(never()).clearCartByProduct(any());
	}

	@Test
	@DisplayName("판매 중단으로 변경하면 모든 장바구니에서 해당 상품을 제거한다")
	void updateStatus_discontinued_clearsCart() {
		// given
		ProductStatusUpdateRequest request = statusRequest(ProductStatus.DISCONTINUED);
		Product product = createProduct(ProductStatus.DISCONTINUED, 5);
		given(auditorAware.getCurrentAuditor()).willReturn(Optional.of(MEMBER_ID));
		given(productRepository.updateStatus(eq(PRODUCT_ID), eq("DISCONTINUED"), any(LocalDateTime.class),
			eq(MEMBER_ID))).willReturn(1);
		given(productRepository.findByIdAndDeletedAtIsNull(PRODUCT_ID)).willReturn(Optional.of(product));

		// when
		ProductStatusUpdateResponse response = adminProductService.updateStatus(PRODUCT_ID, request);

		// then
		assertThat(response.getStatus()).isEqualTo(ProductStatus.DISCONTINUED);
		then(cartService).should().clearCartByProduct(PRODUCT_ID);
	}

	@Test
	@DisplayName("상태 변경 후 재조회했을 때 상품이 없으면 상태 변경에 실패한다")
	void updateStatus_productMissingAfterUpdate_throwsProductNotFound() {
		// given
		ProductStatusUpdateRequest request = statusRequest(ProductStatus.SOLDOUT);
		given(auditorAware.getCurrentAuditor()).willReturn(Optional.of(MEMBER_ID));
		given(productRepository.updateStatus(eq(PRODUCT_ID), eq("SOLDOUT"), any(LocalDateTime.class), eq(MEMBER_ID)))
			.willReturn(1);
		given(productRepository.findByIdAndDeletedAtIsNull(PRODUCT_ID)).willReturn(Optional.empty());

		// when & then
		assertThatThrownBy(() -> adminProductService.updateStatus(PRODUCT_ID, request))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ErrorCode.PRODUCT_NOT_FOUND);
		then(cartService).should(never()).clearCartByProduct(any());
	}

	@Test
	@DisplayName("상태를 변경하면 현재 관리자 ID 와 요청 상태명을 UPDATE 쿼리에 전달한다")
	void updateStatus_passesAuditorAndStatusNameToQuery() {
		// given
		ProductStatusUpdateRequest request = statusRequest(ProductStatus.SOLDOUT);
		Product product = createProduct(ProductStatus.SOLDOUT, 5);
		given(auditorAware.getCurrentAuditor()).willReturn(Optional.of(MEMBER_ID));
		given(productRepository.updateStatus(eq(PRODUCT_ID), eq("SOLDOUT"), any(LocalDateTime.class), eq(MEMBER_ID)))
			.willReturn(1);
		given(productRepository.findByIdAndDeletedAtIsNull(PRODUCT_ID)).willReturn(Optional.of(product));

		// when
		ProductStatusUpdateResponse response = adminProductService.updateStatus(PRODUCT_ID, request);

		// then
		assertThat(response.getStatus()).isEqualTo(ProductStatus.SOLDOUT);
		then(productRepository).should()
			.updateStatus(eq(PRODUCT_ID), eq("SOLDOUT"), any(LocalDateTime.class), eq(MEMBER_ID));
	}

	@Test
	@DisplayName("감사자가 없으면 updatedBy 를 null 로 전달하고 정상 처리한다")
	void updateStatus_noAuditor_passesNullUpdatedBy() {
		// given
		ProductStatusUpdateRequest request = statusRequest(ProductStatus.SOLDOUT);
		Product product = createProduct(ProductStatus.SOLDOUT, 5);
		given(auditorAware.getCurrentAuditor()).willReturn(Optional.empty());
		given(productRepository.updateStatus(eq(PRODUCT_ID), eq("SOLDOUT"), any(LocalDateTime.class), isNull()))
			.willReturn(1);
		given(productRepository.findByIdAndDeletedAtIsNull(PRODUCT_ID)).willReturn(Optional.of(product));

		// when
		ProductStatusUpdateResponse response = adminProductService.updateStatus(PRODUCT_ID, request);

		// then
		assertThat(response.getStatus()).isEqualTo(ProductStatus.SOLDOUT);
		then(productRepository).should()
			.updateStatus(eq(PRODUCT_ID), eq("SOLDOUT"), any(LocalDateTime.class), isNull());
	}

	// ===== deleteProduct =====

	@Test
	@DisplayName("상품을 삭제하면 삭제 일시와 삭제자가 기록된다")
	void deleteProduct_success_recordsDeletedAtAndDeletedBy() {
		// given
		Product product = createProduct(ProductStatus.ON_SALE, 5);
		given(productRepository.findByIdAndDeletedAtIsNull(PRODUCT_ID)).willReturn(Optional.of(product));

		// when
		adminProductService.deleteProduct(PRODUCT_ID, MEMBER_ID);

		// then
		assertThat(product.getDeletedAt()).isNotNull();
		assertThat(product.getDeletedBy()).isEqualTo(MEMBER_ID);
	}

	@Test
	@DisplayName("상품을 삭제하면 모든 장바구니에서 해당 상품을 제거한다")
	void deleteProduct_success_clearsCart() {
		// given
		Product product = createProduct(ProductStatus.ON_SALE, 5);
		given(productRepository.findByIdAndDeletedAtIsNull(PRODUCT_ID)).willReturn(Optional.of(product));

		// when
		adminProductService.deleteProduct(PRODUCT_ID, MEMBER_ID);

		// then
		assertThat(product.isDeleted()).isTrue();
		then(cartService).should().clearCartByProduct(PRODUCT_ID);
	}

	@Test
	@DisplayName("존재하지 않거나 이미 삭제된 상품이면 삭제에 실패한다")
	void deleteProduct_notFound_throwsProductNotFound() {
		// given
		given(productRepository.findByIdAndDeletedAtIsNull(PRODUCT_ID)).willReturn(Optional.empty());

		// when & then
		assertThatThrownBy(() -> adminProductService.deleteProduct(PRODUCT_ID, MEMBER_ID))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ErrorCode.PRODUCT_NOT_FOUND);
		then(cartService).should(never()).clearCartByProduct(any());
	}
}
