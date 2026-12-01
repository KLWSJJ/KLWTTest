package com.kimleewontech.product.dto.response;

import java.time.LocalDateTime;

import com.kimleewontech.product.entity.Product;
import com.kimleewontech.product.enums.ProductStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class ProductAdminPageResponse {

	// 속성
	private final Long productId;
	private final String name;
	private final Long price;
	private final Integer stock;
	private final ProductStatus status;
	private final Long adminId;
	private final String adminName;
	private final LocalDateTime createdAt;

	// 기능 : 상품 엔티티를 관리자 상품 목록 응답 DTO로 변환
	public static ProductAdminPageResponse from(Product product) {
		return new ProductAdminPageResponse(
			product.getId(),
			product.getName(),
			product.getPrice(),
			product.getStock(),
			product.getStatus(),
			product.getAdmin().getId(),
			product.getAdmin().getUser().getName(),
			product.getCreatedAt()
		);
	}
}
