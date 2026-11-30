package com.kimleewontech.user.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.user.dto.response.UserFindResponse;
import com.kimleewontech.user.entity.User;
import com.kimleewontech.user.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

	@Mock
	private UserRepository userRepository;

	@InjectMocks
	private UserService userService;

	// ===== 회원 조회 =====

	@Test
	void 회원조회_탈퇴하지_않은_회원이면_User_반환() {
		// given
		User user = mock(User.class);
		given(userRepository.findByIdAndDeletedAtIsNull(5L)).willReturn(Optional.of(user));

		// when
		User result = userService.findUser(5L);

		// then
		assertThat(result).isSameAs(user);
	}

	@Test
	void 회원조회_없거나_탈퇴한_회원이면_USER_NOT_FOUND_예외() {
		// given
		given(userRepository.findByIdAndDeletedAtIsNull(5L)).willReturn(Optional.empty());

		// when & then
		assertThatThrownBy(() -> userService.findUser(5L))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.USER_NOT_FOUND);
	}

	// ===== 내 정보 조회 =====

	@Test
	void 내정보조회_성공시_회원정보를_응답으로_반환() {
		// given
		LocalDateTime createdAt = LocalDateTime.of(2026, 11, 28, 14, 0);
		User user = mock(User.class);
		given(user.getId()).willReturn(5L);
		given(user.getName()).willReturn("김스파");
		given(user.getEmail()).willReturn("spa@example.com");
		given(user.getPhone()).willReturn("01012345678");
		given(user.getCreatedAt()).willReturn(createdAt);
		given(userRepository.findByIdAndDeletedAtIsNull(5L)).willReturn(Optional.of(user));

		// when
		UserFindResponse response = userService.findMyInfo(5L);

		// then
		assertThat(response.getUserId()).isEqualTo(5L);
		assertThat(response.getName()).isEqualTo("김스파");
		assertThat(response.getEmail()).isEqualTo("spa@example.com");
		assertThat(response.getPhone()).isEqualTo("01012345678");
		assertThat(response.getCreatedAt()).isEqualTo(createdAt);
	}
}