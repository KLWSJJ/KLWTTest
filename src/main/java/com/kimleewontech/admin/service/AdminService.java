package com.kimleewontech.admin.service;

import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimleewontech.admin.dto.request.AdminCreateRequest;
import com.kimleewontech.admin.dto.response.AdminCreateResponse;
import com.kimleewontech.admin.entity.Admin;
import com.kimleewontech.admin.enums.AdminLevel;
import com.kimleewontech.admin.repository.AdminRepository;
import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.user.entity.User;
import com.kimleewontech.user.service.UserService;
import com.kimleewontech.cart.service.CartService;
import com.kimleewontech.order.service.OrderService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminService {

	private final AdminRepository adminRepository;
	private final UserService userService;
	private final OrderService orderService;
	private final CartService cartService;

	public boolean isAdmin(Long userId) {
		return adminRepository.existsByUserIdAndDeletedAtIsNull(userId);
	}

	public Optional<AdminLevel> findAdminLevel(Long userId) {
		return adminRepository.findByUserIdAndDeletedAtIsNull(userId).map(Admin::getAdminLevel);
	}

	public Admin findAdmin(Long userId) {
		return adminRepository.findByUserIdAndDeletedAtIsNull(userId)
			.orElseThrow(() -> new BusinessException(ErrorCode.ADMIN_NOT_FOUND));
	}

	@Transactional
	public AdminCreateResponse createAdmin(AdminCreateRequest request) {
		User user = userService.findUser(request.getUserId());
		Optional<Admin> foundAdmin = adminRepository.findByUserId(user.getId());

		if (foundAdmin.isEmpty()) {
			Admin admin = adminRepository.save(Admin.create(user, request.getAdminLevel()));
			return AdminCreateResponse.from(admin);
		}

		Admin admin = foundAdmin.get();
		if (!admin.isDeleted()) {
			throw new BusinessException(ErrorCode.ALREADY_ADMIN);
		}
		admin.reappoint(request.getAdminLevel());
		return AdminCreateResponse.from(admin);
	}

	@Transactional
	public void removeAdmin(Long loginUserId, Long userId) {
		if (loginUserId.equals(userId)) {
			throw new BusinessException(ErrorCode.CANNOT_REVOKE_SELF);
		}

		Admin admin = findAdmin(userId);
		admin.softDelete(loginUserId);
	}

	@Transactional
	public void removeUser(Long userId) {
		if (isAdmin(userId)) {
			throw new BusinessException(ErrorCode.ADMIN_USER);
		}
		if (orderService.hasOrderInProgress(userId)) {
			throw new BusinessException(ErrorCode.ORDER_IN_PROGRESS);
		}

		userService.removeUser(userId);
		cartService.clearCartByUser(userId);
	}
}
