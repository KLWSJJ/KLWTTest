package com.kimleewontech.user.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.user.entity.User;
import com.kimleewontech.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

// 임시: 주문 생성에 필요한 회원 기능 (회원 담당자 확인 후 회원 Service로 옮기고 이 파일은 삭제)
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AUserService {

	private final UserRepository userRepository;

	// 탈퇴·삭제되지 않은 회원 조회 (토큰 만료 전이라도 탈퇴한 회원이면 401)
	public User findUser(Long userId) {
		User user = userRepository.findById(userId)
			.orElseThrow(() -> new BusinessException(ErrorCode.USER_UNAUTHORIZED));

		if (user.isDeleted()) {
			throw new BusinessException(ErrorCode.USER_UNAUTHORIZED);
		}
		return user;
	}
}
