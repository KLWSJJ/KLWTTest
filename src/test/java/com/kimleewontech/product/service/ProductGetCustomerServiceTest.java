package com.kimleewontech.product.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import com.kimleewontech.admin.service.AdminService;
import com.kimleewontech.common.response.PageResponse;
import com.kimleewontech.product.dto.request.ProductCustomerPageRequest;
import com.kimleewontech.product.dto.response.ProductCustomerPageResponse;
import com.kimleewontech.product.entity.Product;
import com.kimleewontech.product.enums.ProductStatus;
import com.kimleewontech.product.repository.ProductRepository;

// 고객 상품 목록 · 상세 조회 테스트
@ExtendWith(MockitoExtension.class)
class ProductCustomerServiceTest {

	private static final Long PRODUCT_ID = 1L;

	@Mock
	private ProductRepository productRepository;

	@Mock
	private AdminService adminService; // ProductService 생성자에 필요 (이 테스트에서는 사용 안 함)

	@InjectMocks
	private ProductService productService;

	private Product mockProduct(ProductStatus status) {
		Product product = mock(Product.class);
		given(product.getStatus()).willReturn(status);
		return product;
	}

	// ===== 상품 목록 조회 =====

	@Test
	void 목록조회_파라미터가_없으면_기본값으로_조회하고_페이지는_1부터_응답한다() {
		// given: 쿼리 파라미터 없음 → keyword null, latest, 1페이지, 20개
		ProductCustomerPageRequest request = new ProductCustomerPageRequest(null, null, null, null);
		List<ProductCustomerPageResponse> content = List.of(
			new ProductCustomerPageResponse(2L, "울트라북", 1290000L, "https://example.com/b.png", false),
			new ProductCustomerPageResponse(1L, "그래픽카드", 899000L, "https://example.com/a.png", true)
		);
		Page<ProductCustomerPageResponse> page = new PageImpl<>(content, PageRequest.of(0, 20), 2);
		given(productRepository.searchProducts(any(Pageable.class), isNull())).willReturn(page);

		// when
		PageResponse<ProductCustomerPageResponse> response = productService.getProducts(request);

		// then: Spring에는 0페이지 · 20개 · 최신순으로 요청
		ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
		then(productRepository).should().searchProducts(pageableCaptor.capture(), isNull());
		Pageable pageable = pageableCaptor.getValue();
		assertThat(pageable.getPageNumber()).isZero();
		assertThat(pageable.getPageSize()).isEqualTo(20);
		assertThat(pageable.getSort().getOrderFor("createdAt").getDirection()).isEqualTo(Sort.Direction.DESC);

		// 응답은 1페이지부터
		assertThat(response.getCurrentPage()).isEqualTo(1);
		assertThat(response.getTotalElements()).isEqualTo(2);
		assertThat(response.getContent()).hasSize(2);
		assertThat(response.getContent().get(1).isSoldOut()).isTrue();
	}

	@Test
	void 목록조회_가격_낮은순_2페이지를_요청하면_price_오름차순_1페이지로_변환된다() {
		// given
		ProductCustomerPageRequest request = new ProductCustomerPageRequest(" 노트북 ", "price_asc", 2, 5);
		given(productRepository.searchProducts(any(Pageable.class), eq("노트북")))
			.willReturn(new PageImpl<>(List.of(), PageRequest.of(1, 5), 0));

		// when
		productService.getProducts(request);

		// then: 검색어는 앞뒤 공백 제거, 페이지는 -1, 첫 정렬 기준은 price ASC
		ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
		then(productRepository).should().searchProducts(pageableCaptor.capture(), eq("노트북"));
		Pageable pageable = pageableCaptor.getValue();
		assertThat(pageable.getPageNumber()).isEqualTo(1);
		assertThat(pageable.getPageSize()).isEqualTo(5);
		assertThat(pageable.getSort().iterator().next())
			.isEqualTo(Sort.Order.asc("price"));
	}
}