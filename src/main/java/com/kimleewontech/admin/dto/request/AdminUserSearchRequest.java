package com.kimleewontech.admin.dto.request;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// 관리자 회원 목록 검색 조건 (쿼리 파라미터 ?keyword=&page=&size=)
// 쿼리 파라미터는 Spring이 setter로 값을 넣어서 @Setter가 필요합니다. (JSON 본문을 받는 DTO와 다른 점)
@Getter
@Setter
@NoArgsConstructor
public class AdminUserSearchRequest {

	// 이름 또는 이메일 검색어 (없으면 전체)
	private String keyword;

	// 페이지 번호 (1부터)
	@Min(value = 1, message = "페이지는 1 이상이어야 합니다.")
	private int page = 1;

	// 페이지 크기
	@Min(value = 1, message = "페이지 크기는 1 이상이어야 합니다.")
	@Max(value = 100, message = "페이지 크기는 100 이하여야 합니다.")
	private int size = 20;

	// 화면의 1부터 시작하는 페이지를 Spring의 0부터 시작하는 페이지로 바꿉니다. (최근 가입한 회원부터)
	public Pageable toPageable() {
		return PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "createdAt"));
	}
}