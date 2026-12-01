package com.kimleewontech.admin.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.kimleewontech.admin.entity.Admin;

public interface AdminRepository extends JpaRepository<Admin, Long> {

	boolean existsByUserIdAndDeletedAtIsNull(Long userId);

	Optional<Admin> findByUserIdAndDeletedAtIsNull(Long userId);

	Optional<Admin> findByUserId(Long userId);

	// 여러 회원 중에 해제되지 않은 관리자만 한 번에 조회합니다.
	List<Admin> findAllByUserIdInAndDeletedAtIsNull(List<Long> userIds);
}
