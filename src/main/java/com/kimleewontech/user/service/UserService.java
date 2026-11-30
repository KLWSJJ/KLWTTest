package com.kimleewontech.user.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.user.dto.request.UserUpdateRequest;
import com.kimleewontech.user.dto.response.UserFindResponse;
import com.kimleewontech.user.dto.response.UserUpdateResponse;
import com.kimleewontech.user.entity.User;
import com.kimleewontech.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {
	// 속성
	private final UserRepository userRepository;

	// 기능
	// 1. 내 정보 조회
	public UserFindResponse findMyInfo(Long userId) {
		return UserFindResponse.from(findUser(userId));
	}

	// 2. 내 정보 변경
	@Transactional
	public UserUpdateResponse updateMyInfo(Long userId, UserUpdateRequest request) {
		User user = findUser(userId);
		user.updatePhone(request.getPhone());
		return UserUpdateResponse.from(user);
	}

	// 3. 회원 조회
	public User findUser(Long userId) {
		return userRepository.findByIdAndDeletedAtIsNull(userId)
			.orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
	}

}