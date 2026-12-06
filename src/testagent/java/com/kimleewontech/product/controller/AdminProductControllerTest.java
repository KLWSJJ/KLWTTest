package com.kimleewontech.product.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import com.kimleewontech.common.config.SecurityConfig;
import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.common.security.jwt.JwtProvider;
import com.kimleewontech.product.dto.request.ProductStatusUpdateRequest;
import com.kimleewontech.product.dto.response.ProductStatusUpdateResponse;
import com.kimleewontech.product.entity.Product;
import com.kimleewontech.product.enums.ProductStatus;
import com.kimleewontech.product.service.AdminProductService;

// 관리자 상품 상태 변경 API 컨트롤러 테스트
@WebMvcTest(AdminProductController.class)
@Import(SecurityConfig.class)
class AdminProductControllerTest {

	private static final String URL = "/api/admin/products/{productId}/statuses";
	private static final Long PRODUCT_ID = 1L;

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private AdminProductService adminProductService;

	@MockitoBean
	private JwtProvider jwtProvider;

	@Test
	@DisplayName("관리자가 상태를 SOLDOUT으로 변경하면 200과 변경 결과를 반환한다")
	void updateStatus_admin_returnsOk() throws Exception {
		// given
		Product product = Product.create(null, "상품", 1000L, 5, ProductStatus.SOLDOUT, null, null);
		ReflectionTestUtils.setField(product, "id", PRODUCT_ID);
		given(adminProductService.updateStatus(eq(PRODUCT_ID), any(ProductStatusUpdateRequest.class)))
			.willReturn(ProductStatusUpdateResponse.from(product));

		// when & then
		mockMvc.perform(patch(URL, PRODUCT_ID)
				.with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"status\":\"SOLDOUT\"}"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.code").value("SUCCESS"))
			.andExpect(jsonPath("$.data.productId").value(1))
			.andExpect(jsonPath("$.data.status").value("SOLDOUT"))
			.andExpect(jsonPath("$.data.stock").value(5))
			.andExpect(jsonPath("$.data.soldOut").value(true));
		then(adminProductService).should().updateStatus(eq(PRODUCT_ID), any(ProductStatusUpdateRequest.class));
	}

	@Test
	@DisplayName("인증 없이 요청하면 401을 반환하고 서비스를 호출하지 않는다")
	void updateStatus_unauthenticated_returnsUnauthorized() throws Exception {
		// given
		String body = "{\"status\":\"SOLDOUT\"}";

		// when & then
		mockMvc.perform(patch(URL, PRODUCT_ID)
				.contentType(MediaType.APPLICATION_JSON)
				.content(body))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.code").value(ErrorCode.USER_UNAUTHORIZED.name()));
		then(adminProductService).shouldHaveNoInteractions();
	}

	@Test
	@DisplayName("일반 사용자 권한으로 요청하면 403을 반환하고 서비스를 호출하지 않는다")
	void updateStatus_roleUser_returnsForbidden() throws Exception {
		// given
		String body = "{\"status\":\"SOLDOUT\"}";

		// when & then
		mockMvc.perform(patch(URL, PRODUCT_ID)
				.with(user("user").roles("USER"))
				.contentType(MediaType.APPLICATION_JSON)
				.content(body))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.code").value(ErrorCode.ACCESS_DENIED.name()));
		then(adminProductService).shouldHaveNoInteractions();
	}

	@Test
	@DisplayName("상태가 누락되면 400과 필드 에러를 반환하고 서비스를 호출하지 않는다")
	void updateStatus_statusMissing_returnsInvalidInput() throws Exception {
		// given
		String body = "{}";

		// when & then
		mockMvc.perform(patch(URL, PRODUCT_ID)
				.with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content(body))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value(ErrorCode.INVALID_INPUT.name()))
			.andExpect(jsonPath("$.validationErrors[0].field").value("status"))
			.andExpect(jsonPath("$.validationErrors[0].message").value("상품 상태는 필수입니다."));
		then(adminProductService).shouldHaveNoInteractions();
	}

	@Test
	@DisplayName("허용되지 않은 상태 값이면 400 요청 형식 오류를 반환한다")
	void updateStatus_invalidStatusValue_returnsFormatInvalid() throws Exception {
		// given
		String body = "{\"status\":\"INVALID\"}";

		// when & then
		mockMvc.perform(patch(URL, PRODUCT_ID)
				.with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content(body))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value(ErrorCode.REQUEST_FORMAT_INVALID.name()));
		then(adminProductService).shouldHaveNoInteractions();
	}

	@Test
	@DisplayName("존재하지 않는 상품이면 404를 반환한다")
	void updateStatus_productNotFound_returnsNotFound() throws Exception {
		// given
		given(adminProductService.updateStatus(eq(PRODUCT_ID), any(ProductStatusUpdateRequest.class)))
			.willThrow(new BusinessException(ErrorCode.PRODUCT_NOT_FOUND));

		// when & then
		mockMvc.perform(patch(URL, PRODUCT_ID)
				.with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"status\":\"SOLDOUT\"}"))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.code").value(ErrorCode.PRODUCT_NOT_FOUND.name()));
	}

	@Test
	@DisplayName("상품 ID가 숫자가 아니면 400 요청 형식 오류를 반환한다")
	void updateStatus_productIdNotNumber_returnsFormatInvalid() throws Exception {
		// given
		String invalidProductId = "abc";

		// when & then
		mockMvc.perform(patch(URL, invalidProductId)
				.with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"status\":\"SOLDOUT\"}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value(ErrorCode.REQUEST_FORMAT_INVALID.name()));
		then(adminProductService).shouldHaveNoInteractions();
	}
}
