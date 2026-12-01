package com.kimleewontech.product.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class ProductUpdateRequest {

	// 속성
	@Pattern(regexp = "^.*\\S.*$", message = "상품명은 공백으로만 구성될 수 없습니다.")
	@Size(min = 1, max = 100, message = "상품명은 1글자이상 100글자이하여야 합니다.")
	private String name;
	@Min(value = 0, message = "가격은 0원 이상이어야 합니다.")
	private Long price;
	private Integer stock;
	private String description;
	@Pattern(regexp = "^https?://[A-Za-z0-9-]+(?:\\.[A-Za-z0-9-]+)*(?::\\d+)?(?:[/?#]\\S*)?$",
		message = "올바른 URL 형식이어야 합니다.")
	@Size(max = 500, message = "URL길이가 500자 이하여야 합니다.")
	private String imageUrl;
}
