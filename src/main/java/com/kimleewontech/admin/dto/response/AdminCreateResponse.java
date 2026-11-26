package com.kimleewontech.admin.dto.response;

import java.time.LocalDateTime;

import com.kimleewontech.admin.entity.Admin;
import com.kimleewontech.admin.enums.AdminLevel;

import lombok.Getter;

@Getter
public class AdminCreateResponse {

	private final Long adminId;
	private final Long userId;
	private final AdminLevel adminLevel;
	private final LocalDateTime createdAt;

	private AdminCreateResponse(Long adminId, Long userId, AdminLevel adminLevel, LocalDateTime createdAt) {
		this.adminId = adminId;
		this.userId = userId;
		this.adminLevel = adminLevel;
		this.createdAt = createdAt;
	}

	public static AdminCreateResponse from(Admin admin) {
		return new AdminCreateResponse(admin.getId(), admin.getUser().getId(), admin.getAdminLevel(),
			admin.getCreatedAt());
	}
}
