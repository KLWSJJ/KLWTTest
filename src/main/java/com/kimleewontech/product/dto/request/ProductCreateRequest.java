package com.kimleewontech.product.dto.request;

import com.kimleewontech.product.enums.ProductStatus;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class ProductCreateRequest {

	// 속성
	@NotBlank(message = "상품명은 NULL이거나 비어있으면 안됩니다.")
	@Size(min = 1, max = 100, message = "상품명은 1글자이상 100글자이하여야 합니다.")
	private String name;
	@NotNull(message = "가격은 필수입니다.")
	@Min(value = 0, message = "가격은 0원 이상이어야 합니다.")
	private Integer price;
	@NotNull(message = "재고 수량은 필수입니다.")
	@Min(value = 0, message = "재고는 0개 이상이어야 합니다.")
	private Integer stock;
	private ProductStatus status;
	private String description;
	@Pattern(regexp = "^https?://[A-Za-z0-9-]+(?:\\.[A-Za-z0-9-]+)*(?::\\d+)?(?:[/?#]\\S*)?$",
		message = "올바른 URL 형식이어야 합니다.")
	@Size(max = 500, message = "URL길이가 500자 이하여야 합니다.")
	private String imageUrl;
}

